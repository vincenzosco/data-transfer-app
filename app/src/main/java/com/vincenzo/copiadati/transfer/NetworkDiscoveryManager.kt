package com.vincenzo.copiadati.transfer

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import com.vincenzo.copiadati.data.PeerDevice
import java.util.concurrent.ConcurrentHashMap

/**
 * Fallback discovery over the local Wi-Fi network, used when Wi-Fi Direct is not
 * available: both phones must be connected to the same Wi-Fi network.
 *
 * The receiver advertises an mDNS service on [TransferProtocol.NETWORK_PORT]; the
 * sender discovers it, resolves it to the receiver's host and port, and connects
 * a plain TCP socket. The rest (pairing code handshake, transfer) is identical
 * to the Wi-Fi Direct path.
 */
class NetworkDiscoveryManager(private val context: Context) {

    interface Listener {
        fun onPeersChanged(peers: List<PeerDevice>)
    }

    private val nsdManager: NsdManager =
        context.getSystemService(Context.NSD_SERVICE) as NsdManager

    private var listener: Listener? = null
    private var discovering = false
    private var registered = false
    private val foundPeers = ConcurrentHashMap<String, PeerDevice>()

    /** Registers our service (receiver side) and/or starts discovery (sender side). */
    fun start(
        advertise: Boolean,
        deviceName: String,
        listener: Listener,
    ) {
        this.listener = listener
        if (advertise) {
            registerService(deviceName)
        }
        startDiscovery()
    }

    fun stop() {
        listener = null
        foundPeers.clear()
        stopDiscovery()
        unregisterService()
    }

    /** Restarts discovery to pick up newly advertised services. */
    fun refresh() {
        stopDiscovery()
        foundPeers.clear()
        listener?.onPeersChanged(emptyList())
        startDiscovery()
    }

    // ---------------------------------------------------------------- Advertising

    private fun registerService(deviceName: String) {
        if (registered) return
        registerWithName(deviceName.ifBlank { "Android" }, attempt = 0)
    }

    private fun registerWithName(name: String, attempt: Int) {
        if (registered || attempt > 9) return
        val info = NsdServiceInfo().apply {
            serviceName = name
            serviceType = SERVICE_TYPE
            setPort(TransferProtocol.NETWORK_PORT)
        }
        try {
            nsdManager.registerService(
                info,
                NsdManager.PROTOCOL_DNS_SD,
                object : NsdManager.RegistrationListener {
                    override fun onServiceRegistered(serviceInfo: NsdServiceInfo) {
                        registered = true
                    }

                    override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                        // Name conflict or failure: retry with a numbered suffix.
                        registerWithName("$name-${attempt + 1}", attempt + 1)
                    }

                    override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) = Unit
                    override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
                },
            )
        } catch (e: Exception) {
            // Registration failed (e.g. no network): fall back to Wi-Fi Direct only.
        }
    }

    private fun unregisterService() {
        if (!registered) return
        runCatching { nsdManager.unregisterService(null) }
        registered = false
    }

    // ---------------------------------------------------------------- Discovery

    private val discoveryListener = object : NsdManager.DiscoveryListener {
        override fun onServiceFound(serviceInfo: NsdServiceInfo) {
            if (serviceInfo.serviceType != SERVICE_TYPE) return
            nsdManager.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit

                override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                    val host = serviceInfo.host ?: return
                    val address = host.hostAddress ?: return
                    val peer = PeerDevice(
                        name = serviceInfo.serviceName,
                        address = address,
                        port = serviceInfo.port,
                    )
                    foundPeers[serviceInfo.serviceName] = peer
                    listener?.onPeersChanged(foundPeers.values.toList())
                }
            })
        }

        override fun onServiceLost(serviceInfo: NsdServiceInfo) {
            foundPeers.remove(serviceInfo.serviceName)
            listener?.onPeersChanged(foundPeers.values.toList())
        }

        override fun onDiscoveryStarted(serviceType: String) = Unit
        override fun onDiscoveryStopped(serviceType: String) = Unit
        override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
        override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
    }

    private fun startDiscovery() {
        if (discovering) return
        val result = runCatching {
            nsdManager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, discoveryListener)
        }
        if (result.isSuccess) discovering = true
    }

    private fun stopDiscovery() {
        if (!discovering) return
        runCatching { nsdManager.stopServiceDiscovery(discoveryListener) }
        discovering = false
    }

    companion object {
        /** mDNS service type of the app; the trailing dot is required by NsdManager. */
        private const val SERVICE_TYPE = "_copia._tcp."
    }
}
