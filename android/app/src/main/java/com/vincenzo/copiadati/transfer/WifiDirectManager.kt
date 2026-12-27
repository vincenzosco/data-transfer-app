package com.vincenzo.copiadati.transfer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pInfo
import android.net.wifi.p2p.WifiP2pManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.vincenzo.copiadati.data.PeerDevice
import com.vincenzo.copiadati.ui.Strings

/**
 * Handles device discovery and the Wi-Fi Direct connection.
 *
 * Both phones use Wi-Fi Direct: one device calls [connectTo] on the other and
 * the system forms a direct P2P group. When the group is ready,
 * [Listener.onConnectionInfo] is invoked with the network info (who is the
 * group owner and its IP address), which the TransferEngine uses to open the
 * TCP socket.
 */
class WifiDirectManager(
    private val context: Context,
    private val strings: () -> Strings,
) {

    interface Listener {
        fun onPeersChanged(peers: List<PeerDevice>)
        fun onConnectionInfo(info: WifiP2pInfo)
        fun onThisDeviceChanged(name: String)
        fun onError(message: String)

        /** Wi-Fi Direct is present but disabled (e.g. the radio is off). */
        fun onWifiDirectUnavailable() {}

        /** The device has no Wi-Fi Direct support at all. */
        fun onWifiDirectUnsupported() {}
    }

    private val manager: WifiP2pManager? =
        context.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager

    /** Whether the device reports any Wi-Fi Direct support. */
    val isSupported: Boolean
        get() = manager != null &&
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI_DIRECT)

    private var channel: WifiP2pManager.Channel? = null
    private var listener: Listener? = null
    private var registered = false
    private var discovering = false
    private var unsupported = false
    private var lastPeers = mutableListOf<WifiP2pDevice>()

    private val mainHandler = Handler(Looper.getMainLooper())

    private val discoveryRunnable = object : Runnable {
        override fun run() {
            if (!discovering) return
            discoverOnce()
            mainHandler.postDelayed(this, DISCOVERY_INTERVAL_MS)
        }
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION -> {
                    val state = intent.getIntExtra(WifiP2pManager.EXTRA_WIFI_STATE, -1)
                    if (state != WifiP2pManager.WIFI_P2P_STATE_ENABLED) {
                        listener?.onWifiDirectUnavailable()
                    } else if (!unsupported) {
                        startDiscoveryLoop()
                    }
                }

                WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION -> requestPeers()

                WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION -> {
                    val info = intent.getParcelableExtraCompat<WifiP2pInfo>(WifiP2pManager.EXTRA_WIFI_P2P_INFO)
                    if (info != null && info.groupFormed) {
                        listener?.onConnectionInfo(info)
                    }
                }

                WifiP2pManager.WIFI_P2P_THIS_DEVICE_CHANGED_ACTION -> {
                    val device = intent.getParcelableExtraCompat<WifiP2pDevice>(WifiP2pManager.EXTRA_WIFI_P2P_DEVICE)
                    device?.deviceName?.takeIf { it.isNotBlank() }?.let { listener?.onThisDeviceChanged(it) }
                }
            }
        }
    }

    fun start(listener: Listener) {
        this.listener = listener
        unsupported = false
        val mgr = manager
        if (mgr == null || !isSupported) {
            unsupported = true
            listener.onWifiDirectUnsupported()
            return
        }
        channel = mgr.initialize(context, Looper.getMainLooper(), null)
        if (!registered) {
            val filter = IntentFilter().apply {
                addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION)
                addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION)
                addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION)
                addAction(WifiP2pManager.WIFI_P2P_THIS_DEVICE_CHANGED_ACTION)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                context.registerReceiver(receiver, filter)
            }
            registered = true
        }
        startDiscoveryLoop()
    }

    fun stop() {
        discovering = false
        unsupported = false
        mainHandler.removeCallbacks(discoveryRunnable)
        if (registered) {
            runCatching { context.unregisterReceiver(receiver) }
            registered = false
        }
        val mgr = manager
        val ch = channel
        if (mgr != null && ch != null) {
            runCatching { mgr.cancelConnect(ch, null) }
            runCatching { mgr.removeGroup(ch, null) }
        }
        listener = null
    }

    /** Starts searching for nearby devices, repeated until stopped. */
    fun startDiscoveryLoop() {
        val mgr = manager ?: return
        val ch = channel ?: return
        if (unsupported) return
        if (!discovering) {
            discovering = true
            mainHandler.post(discoveryRunnable)
        }
    }

    private fun discoverOnce() {
        val mgr = manager ?: return
        val ch = channel ?: return
        if (unsupported) return
        try {
            mgr.discoverPeers(ch, object : WifiP2pManager.ActionListener {
                override fun onSuccess() = Unit
                override fun onFailure(reason: Int) {
                    if (reason == WifiP2pManager.P2P_UNSUPPORTED) {
                        unsupported = true
                        discovering = false
                        mainHandler.removeCallbacks(discoveryRunnable)
                        listener?.onWifiDirectUnsupported()
                    } else if (reason == WifiP2pManager.BUSY) {
                        // Retry on the next loop.
                    } else {
                        listener?.onError(strings().discoveryFailed(reason))
                    }
                }
            })
        } catch (e: SecurityException) {
            listener?.onError(strings().locationDenied)
        }
    }

    private fun requestPeers() {
        val mgr = manager ?: return
        val ch = channel ?: return
        try {
            mgr.requestPeers(ch) { peerList ->
                lastPeers = peerList.deviceList.toMutableList()
                listener?.onPeersChanged(
                    lastPeers
                        .filter { it.deviceName.isNotBlank() }
                        .map {
                            PeerDevice(
                                name = it.deviceName,
                                address = it.deviceAddress,
                                isConnected = it.status == WifiP2pDevice.CONNECTED,
                            )
                        }
                )
            }
        } catch (e: SecurityException) {
            listener?.onError(strings().wifiPermissionDenied)
        }
    }

    /** Starts the connection to the selected device. */
    fun connectTo(peer: PeerDevice) {
        val mgr = manager ?: return
        val ch = channel ?: return
        val config = WifiP2pConfig().apply { deviceAddress = peer.address }
        try {
            mgr.connect(ch, config, object : WifiP2pManager.ActionListener {
                override fun onSuccess() = Unit
                override fun onFailure(reason: Int) {
                    listener?.onError(strings().connectionRejected(reason))
                }
            })
        } catch (e: SecurityException) {
            listener?.onError(strings().wifiConnectDenied)
        }
    }

    /** Cleans up the P2P group; call at the end of a transfer. */
    fun removeGroup() {
        val mgr = manager ?: return
        val ch = channel ?: return
        runCatching { mgr.removeGroup(ch, null) }
    }

    @Suppress("DEPRECATION")
    private inline fun <reified T : Any> Intent.getParcelableExtraCompat(name: String): T? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getParcelableExtra(name, T::class.java)
        } else {
            getParcelableExtra(name)
        }

    companion object {
        private const val DISCOVERY_INTERVAL_MS = 8_000L
    }
}
