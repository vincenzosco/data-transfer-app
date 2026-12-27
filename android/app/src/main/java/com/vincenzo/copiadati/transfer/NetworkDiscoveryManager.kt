package com.vincenzo.copiadati.transfer

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Handler
import android.os.Looper
import com.vincenzo.copiadati.data.PeerDevice
import java.util.concurrent.ConcurrentHashMap

/**
 * Fallback discovery over a Wi-Fi network shared by the two phones (same LAN
 * or one phone's portable hotspot), used when Wi-Fi Direct is not available.
 *
 * The receiver advertises an mDNS service on [TransferProtocol.NETWORK_PORT]; the
 * sender discovers it, resolves it to the receiver's host and port, and connects
 * an encrypted TCP socket. The rest (handshake, encryption, resume) is identical
 * to the Wi-Fi Direct path.
 */
class NetworkDiscoveryManager(private val context: Context) {

    interface Listener {
        fun onPeersChanged(peers: List<PeerDevice>)
    }

    private data class PendingResolve(val info: NsdServiceInfo, val attempts: Int)

    private val nsdManager: NsdManager =
        context.getSystemService(Context.NSD_SERVICE) as NsdManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var listener: Listener? = null
    private var discovering = false
    private var advertising = false
    private var registered = false
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var registrationName = ""
    private var registeredServiceName: String? = null
    private var discoveryGeneration = 0
    private var resolving = false
    private val resolveQueue = ArrayDeque<PendingResolve>()
    private val foundPeers = ConcurrentHashMap<String, PeerDevice>()

    /** Registers our service (receiver side) and/or starts discovery (sender side). */
    fun start(
        advertise: Boolean,
        deviceName: String,
        listener: Listener,
    ) {
        mainHandler.post {
            startOnMain(advertise, deviceName, listener)
        }
    }

    fun stop() {
        mainHandler.post {
            stopOnMain()
        }
    }

    /** Restarts discovery to pick up newly advertised services. */
    fun refresh() {
        mainHandler.post {
            refreshOnMain()
        }
    }

    private fun startOnMain(advertise: Boolean, deviceName: String, caller: Listener) {
        this.listener = caller
        advertising = advertise
        if (advertise) {
            registrationName = deviceName.ifBlank { "Android" }
            registerServiceOnMain()
        }
        startDiscoveryOnMain()
    }

    private fun stopOnMain() {
        listener = null
        advertising = false
        foundPeers.clear()
        stopDiscoveryOnMain()
        unregisterServiceOnMain()
    }

    private fun refreshOnMain() {
        if (listener == null) return
        stopDiscoveryOnMain()
        foundPeers.clear()
        listener?.onPeersChanged(emptyList())
        startDiscoveryOnMain()
    }

    // ---------------------------------------------------------------- Advertising

    private fun registerServiceOnMain() {
        if (registered || registrationListener != null) return
        registerWithName(registrationName, attempt = 0)
    }

    private fun registerWithName(name: String, attempt: Int) {
        if (!advertising || registered || attempt > 9) return
        val serviceName = if (attempt == 0) name else "$name-$attempt"
        val info = NsdServiceInfo().apply {
            this.serviceName = serviceName
            serviceType = SERVICE_TYPE
            setPort(TransferProtocol.NETWORK_PORT)
        }
        val callback = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(serviceInfo: NsdServiceInfo) {
                mainHandler.post {
                    if (!advertising || registrationListener !== this) {
                        runCatching { nsdManager.unregisterService(this) }
                        return@post
                    }
                    registered = true
                    registeredServiceName = serviceInfo.serviceName
                    if (foundPeers.remove(serviceInfo.serviceName) != null) {
                        notifyPeers()
                    }
                }
            }

            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                mainHandler.post {
                    if (registrationListener !== this) return@post
                    registrationListener = null
                    if (advertising) {
                        mainHandler.postDelayed(
                            { registerWithName(name, attempt + 1) },
                            REGISTRATION_RETRY_MS,
                        )
                    }
                }
            }

            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) {
                mainHandler.post {
                    if (registrationListener === this) registrationListener = null
                }
            }

            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                mainHandler.post {
                    if (registrationListener === this) registrationListener = null
                }
            }
        }
        registrationListener = callback
        try {
            nsdManager.registerService(info, NsdManager.PROTOCOL_DNS_SD, callback)
        } catch (e: Exception) {
            if (registrationListener === callback) registrationListener = null
            if (advertising) {
                mainHandler.postDelayed(
                    { registerWithName(name, attempt + 1) },
                    REGISTRATION_RETRY_MS,
                )
            }
        }
    }

    private fun unregisterServiceOnMain() {
        val callback = registrationListener
        registrationListener = null
        registered = false
        registeredServiceName = null
        if (callback != null) {
            runCatching { nsdManager.unregisterService(callback) }
        }
    }

    // ---------------------------------------------------------------- Discovery

    private val discoveryListener = object : NsdManager.DiscoveryListener {
        override fun onServiceFound(serviceInfo: NsdServiceInfo) {
            if (serviceInfo.serviceType != SERVICE_TYPE) return
            mainHandler.post {
                if (!discovering) return@post
                if (serviceInfo.serviceName == registeredServiceName) return@post
                enqueueResolve(PendingResolve(serviceInfo, 0))
            }
        }

        override fun onServiceLost(serviceInfo: NsdServiceInfo) {
            mainHandler.post {
                if (foundPeers.remove(serviceInfo.serviceName) != null) {
                    notifyPeers()
                }
            }
        }

        override fun onDiscoveryStarted(serviceType: String) = Unit
        override fun onDiscoveryStopped(serviceType: String) = Unit

        override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
            mainHandler.post {
                discovering = false
                scheduleDiscoveryRetry()
            }
        }

        override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
    }

    private fun enqueueResolve(resolve: PendingResolve) {
        if (!discovering) return
        if (resolve.info.serviceName == registeredServiceName) return
        resolveQueue.addLast(resolve)
        resolveNext()
    }

    private fun resolveNext() {
        if (resolving || !discovering) return
        val next = resolveQueue.removeFirstOrNull() ?: return
        if (next.info.serviceName == registeredServiceName) {
            resolveNext()
            return
        }
        resolving = true
        val generation = discoveryGeneration
        try {
            nsdManager.resolveService(next.info, object : NsdManager.ResolveListener {
                override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                    mainHandler.post {
                        if (generation != discoveryGeneration) return@post
                        resolving = false
                        if (discovering && next.attempts < MAX_RESOLVE_ATTEMPTS) {
                            mainHandler.postDelayed(
                                {
                                    if (discovering && generation == discoveryGeneration) {
                                        enqueueResolve(PendingResolve(next.info, next.attempts + 1))
                                    }
                                },
                                RESOLVE_RETRY_MS,
                            )
                        }
                        resolveNext()
                    }
                }

                override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                    mainHandler.post {
                        if (generation != discoveryGeneration) return@post
                        resolving = false
                        if (discovering && serviceInfo.serviceName != registeredServiceName) {
                            val address = serviceInfo.host?.hostAddress
                            if (!address.isNullOrBlank()) {
                                foundPeers[serviceInfo.serviceName] = PeerDevice(
                                    name = serviceInfo.serviceName,
                                    address = address,
                                    port = serviceInfo.port,
                                )
                                notifyPeers()
                            }
                        }
                        resolveNext()
                    }
                }
            })
        } catch (e: Exception) {
            resolving = false
            if (discovering && next.attempts < MAX_RESOLVE_ATTEMPTS) {
                mainHandler.postDelayed(
                    {
                        if (discovering && generation == discoveryGeneration) {
                            enqueueResolve(PendingResolve(next.info, next.attempts + 1))
                        }
                    },
                    RESOLVE_RETRY_MS,
                )
            }
            resolveNext()
        }
    }

    private fun startDiscoveryOnMain() {
        if (discovering) return
        discoveryGeneration++
        val result = runCatching {
            nsdManager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, discoveryListener)
        }
        if (result.isSuccess) {
            discovering = true
        } else {
            discovering = false
            scheduleDiscoveryRetry()
        }
    }

    private fun scheduleDiscoveryRetry() {
        if (listener == null) return
        mainHandler.postDelayed(
            {
                if (listener != null && !discovering) startDiscoveryOnMain()
            },
            DISCOVERY_RETRY_MS,
        )
    }

    private fun stopDiscoveryOnMain() {
        discoveryGeneration++
        resolving = false
        resolveQueue.clear()
        if (!discovering) return
        runCatching { nsdManager.stopServiceDiscovery(discoveryListener) }
        discovering = false
    }

    private fun notifyPeers() {
        listener?.onPeersChanged(foundPeers.values.toList())
    }

    companion object {
        /** mDNS service type of the app; the trailing dot is required by NsdManager. */
        private const val SERVICE_TYPE = "_copia._tcp."
        private const val MAX_RESOLVE_ATTEMPTS = 4
        private const val RESOLVE_RETRY_MS = 1_500L
        private const val DISCOVERY_RETRY_MS = 2_000L
        private const val REGISTRATION_RETRY_MS = 1_000L
    }
}
