package com.vincenzo.copiadati.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.net.wifi.p2p.WifiP2pInfo
import android.os.Build
import android.provider.MediaStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vincenzo.copiadati.data.AlbumInfo
import com.vincenzo.copiadati.data.CategoryStat
import com.vincenzo.copiadati.data.ContentImporters
import com.vincenzo.copiadati.data.ContentRepositories
import com.vincenzo.copiadati.data.MediaItem
import com.vincenzo.copiadati.data.PeerDevice
import com.vincenzo.copiadati.data.ReceivedCallEntity
import com.vincenzo.copiadati.data.ReceivedDatabase
import com.vincenzo.copiadati.data.ReceivedSmsEntity
import com.vincenzo.copiadati.data.TransferCategory
import com.vincenzo.copiadati.data.TransferItem
import com.vincenzo.copiadati.data.TransferSummary
import com.vincenzo.copiadati.transfer.NetworkDiscoveryManager
import com.vincenzo.copiadati.transfer.TransferEngine
import com.vincenzo.copiadati.transfer.TransferException
import com.vincenzo.copiadati.transfer.TransferIntent
import com.vincenzo.copiadati.transfer.TransferProtocol
import com.vincenzo.copiadati.transfer.UsbHostManager
import com.vincenzo.copiadati.transfer.UsbLinkState
import com.vincenzo.copiadati.transfer.UsbMediaFile
import com.vincenzo.copiadati.transfer.WifiDirectManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean    // ------------------------------------------------------- Esplorazione galleria

    /** Sorting of the file list inside a browse scope. */
    enum class SortOrder {
        NEWEST,
        OLDEST,
        SIZE_DESC,
        SIZE_ASC,
    }

    /** A view of the browse screen: all media, a volume, an album, etc. */
    sealed interface BrowseScope {
    data object AllMedia : BrowseScope
    data object Internal : BrowseScope
    data class Sd(val volume: String) : BrowseScope
    data class Album(val volume: String, val bucketId: Long, val name: String) : BrowseScope
    data object Music : BrowseScope
    data object Documents : BrowseScope
    data object Data : BrowseScope
}

// ------------------------------------------------------------------ Schermate

sealed interface Screen {
    data object Home : Screen
    data object ConnectSend : Screen
    data object ConnectReceive : Screen
    data object SelectContent : Screen
    data object Transfer : Screen
    data object Received : Screen
    data object UsbConnect : Screen
    data object UsbSelect : Screen
}

/** Direction of the USB copy. */
enum class UsbDirection { PULL, PUSH }

// -------------------------------------------------------------- Stato trasferimento

sealed interface TransferUiState {
    data object Idle : TransferUiState
    data object Connecting : TransferUiState

    data class Running(
        val sentBytes: Long,
        val totalBytes: Long,
        val itemName: String,
        val speedBps: Long,
    ) : TransferUiState

    data class Done(val summary: TransferSummary) : TransferUiState
    data object Cancelled : TransferUiState
    data class Failed(val message: String) : TransferUiState
}

// ---------------------------------------------------------------- Permessi

object Permissions {
    fun needed(): List<String> = buildList {
        add(Manifest.permission.READ_CONTACTS)
        add(Manifest.permission.WRITE_CONTACTS)
        add(Manifest.permission.READ_SMS)
        add(Manifest.permission.READ_CALL_LOG)
        add(Manifest.permission.CAMERA)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.READ_MEDIA_IMAGES)
            add(Manifest.permission.READ_MEDIA_VIDEO)
            add(Manifest.permission.READ_MEDIA_AUDIO)
            add(Manifest.permission.NEARBY_WIFI_DEVICES)
        } else {
            add(Manifest.permission.READ_EXTERNAL_STORAGE)
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }
}

// ------------------------------------------------------------------ ViewModel

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application
    private val repos = ContentRepositories(app) { strings }
    private val db = ReceivedDatabase.get(app)
    private val importers by lazy { ContentImporters(app, db) { strings } }

    // ------------------------------------------------------------- Lingua

    /** Current UI language; persisted across sessions. */
    var language by mutableStateOf(loadLanguage())
        private set

    private var cachedStrings: Strings? = null

    /** Active strings: always in the current language. */
    val strings: Strings
        get() = cachedStrings ?: Strings(language).also { cachedStrings = it }

    fun changeLanguage(lang: Language) {
        if (lang == language) return
        language = lang
        cachedStrings = null
        app.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
            .edit()
            .putString(PREFS_LANGUAGE, lang.tag)
            .apply()
    }

    private fun loadLanguage(): Language {
        val tag = app.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
            .getString(PREFS_LANGUAGE, null)
        return Language.fromTag(tag)
    }

    private val engine = TransferEngine(app) { strings }
    private val wifi = WifiDirectManager(app) { strings }
    private val network = NetworkDiscoveryManager(app)

    // Navigazione
    var screen by mutableStateOf<Screen>(Screen.Home)
        private set

    // Permessi
    var missingPermissions by mutableStateOf<List<String>>(emptyList())
        private set

    fun refreshPermissions() {
        missingPermissions = Permissions.needed().filter { !isGranted(it) }
    }

    fun isGranted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(app, permission) == PackageManager.PERMISSION_GRANTED

    // Scoperta e connessione
    var myDeviceName by mutableStateOf(Build.MODEL)
        private set
    var peers by mutableStateOf<List<PeerDevice>>(emptyList())
        private set
    var discoveryError by mutableStateOf<String?>(null)
        private set
    var isConnecting by mutableStateOf(false)
        private set
    var peerName by mutableStateOf<String?>(null)
        private set

    /** Pairing code shown by the receiver (QR or digits). */
    var receiveCode by mutableStateOf("")
        private set

    /** Expiry (epoch ms) of the current pairing code; 0 if none was generated. */
    var receiveCodeExpiresAt by mutableStateOf(0L)
        private set

    /** True when the current pairing code is blank or past its expiry. */
    val receiveCodeExpired: Boolean
        get() = receiveCode.isBlank() || System.currentTimeMillis() >= receiveCodeExpiresAt

    private var currentIntent: TransferIntent? = null
    private var connectedInfo: WifiP2pInfo? = null
    private var currentSession: TransferEngine.ConnectedSession? = null
    private var pairingCode: String = ""
    private var networkReceiveJob: Job? = null
    private var p2pSessionJob: Job? = null
    private var p2pConnectTimeoutJob: Job? = null

    /** True while data is actually moving (Wi-Fi or USB): keeps the screen awake. */
    val isTransferActive: Boolean
        get() = transferState is TransferUiState.Connecting ||
            transferState is TransferUiState.Running

    // Content selection (data categories and USB copy)
    var stats by mutableStateOf<Map<TransferCategory, CategoryStat>>(emptyMap())
        private set
    var selected by mutableStateOf<Set<TransferCategory>>(emptySet())
        private set
    var selectError by mutableStateOf<String?>(null)
        private set
    /** True while the USB category statistics are still being enumerated. */
    var usbStatsLoading by mutableStateOf(false)
        private set

    // Gallery browse: volumes, albums, current scope and per-file selection
    var volumes by mutableStateOf<List<String>>(emptyList())
        private set
    var albums by mutableStateOf<List<AlbumInfo>>(emptyList())
        private set
    var drawerStats by mutableStateOf<Map<BrowseScope, CategoryStat>>(emptyMap())
        private set
    var currentScope by mutableStateOf<BrowseScope>(BrowseScope.AllMedia)
        private set
    var scopeItems by mutableStateOf<List<MediaItem>>(emptyList())
        private set
    var scopeLoading by mutableStateOf(false)
        private set
    var sortOrder by mutableStateOf(SortOrder.NEWEST)
        private set
    var selectedUris by mutableStateOf<Set<String>>(emptySet())
        private set
    var allFilesAccess by mutableStateOf(false)
        private set
    var dataStats by mutableStateOf<Map<TransferCategory, CategoryStat>>(emptyMap())
        private set

    /** Selected media items, as a list to build the transfer packets. */
    var selectedMedia by mutableStateOf<List<MediaItem>>(emptyList())
        private set

    // Transfer
    var transferState by mutableStateOf<TransferUiState>(TransferUiState.Idle)
        private set
    var isSending by mutableStateOf(false)
        private set

    private var lastProgressAt = 0L
    private var lastProgressBytes = 0L

    // Received data
    val receivedSms: Flow<List<ReceivedSmsEntity>> = db.dao().smsFlow()
    val receivedCalls: Flow<List<ReceivedCallEntity>> = db.dao().callsFlow()

    // ---------------------------------------------------------------- USB
    var isUsb by mutableStateOf(false)
        private set
    var usbState by mutableStateOf<UsbLinkState>(UsbLinkState.NoDevice)
        private set
    var usbDirection by mutableStateOf<UsbDirection?>(null)
        private set

    private val usb = UsbHostManager(app) { strings }
    private var usbFiles: List<UsbMediaFile> = emptyList()
    private var usbJob: Job? = null
    private val usbCancelled = AtomicBoolean(false)

    // --------------------------------------------------------------- Actions

    fun startSend() {
        currentIntent = TransferIntent.SEND
        screen = Screen.ConnectSend
        startWifi()
    }

    fun startReceive() {
        currentIntent = TransferIntent.RECEIVE
        generatePairingCode()
        screen = Screen.ConnectReceive
        startWifi()
    }

    /** New pairing code for the ongoing reception. */
    fun regeneratePairingCode() {
        generatePairingCode()
    }

    /** Connects to a device after entering/scanning its code. */
    fun connectToPeer(peer: PeerDevice, code: String) {
        if (code.length != 6) return
        isConnecting = true
        discoveryError = null
        pairingCode = code
        if (peer.port > 0) {
            connectNetworkPeer(peer, code)
        } else {
            wifi.connectTo(peer)
            scheduleP2pConnectTimeout()
        }
    }

    /**
     * A Wi-Fi Direct connect request can be accepted by the framework without
     * the group ever forming: clear the spinner after a bounded wait (BUG-506).
     */
    private fun scheduleP2pConnectTimeout() {
        p2pConnectTimeoutJob?.cancel()
        p2pConnectTimeoutJob = viewModelScope.launch {
            delay(P2P_CONNECT_TIMEOUT_MS)
            if (isConnecting && currentSession == null) {
                isConnecting = false
                discoveryError = strings.connectionFailed
                updatePeers()
            }
        }
    }

    /** Generates a fresh six-digit code and schedules its expiry. */
    private fun generatePairingCode() {
        receiveCode = String.format(
            java.util.Locale.ROOT, "%06d", kotlin.random.Random.nextInt(1_000_000),
        )
        receiveCodeExpiresAt = System.currentTimeMillis() + PAIRING_CODE_TTL_MS
    }

    fun refreshDiscovery() {
        discoveryError = null
        wifi.startDiscoveryLoop()
        network.refresh()
    }

    fun openReceived() {
        screen = Screen.Received
    }

    /** Opens the USB mode: detects the connected phone as USB storage (MTP). */
    fun openUsbMode() {
        isUsb = true
        usbDirection = null
        usbState = UsbLinkState.NoDevice
        screen = Screen.UsbConnect
        usb.start(object : UsbHostManager.Listener {
            override fun onUsbState(state: UsbLinkState) {
                usbState = state
            }

            override fun onPermissionResult(granted: Boolean) {
                if (!granted && usbState is UsbLinkState.PermissionNeeded) {
                    usbState = UsbLinkState.Error(strings.usbAccessDenied)
                }
            }
        })
    }

    fun requestUsbPermission() {
        usb.requestPermission()
    }

    fun refreshUsb() {
        usb.refresh()
    }

    /** Chooses the USB copy direction and loads the statistics. */
    fun chooseUsbDirection(direction: UsbDirection) {
        usbDirection = direction
        selectError = null
        screen = Screen.UsbSelect
        stats = emptyMap()
        selected = emptySet()
        usbStatsLoading = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val loaded = if (direction == UsbDirection.PULL) {
                    val files = usb.enumerateMedia()
                    if (usbDirection == direction) usbFiles = files
                    files.groupBy { it.category }
                        .mapValues { (_, list) ->
                            CategoryStat(list.size.toLong(), list.sumOf { it.sizeBytes })
                        }
                } else {
                    mediaStatsFromDevice()
                }
                // Same stale-result guard as selectScope: an enumeration for a
                // direction the user already left must not overwrite the current one.
                if (usbDirection == direction) {
                    stats = loaded
                    selected = loaded.filterValues { it.count > 0 }.keys
                }
            } catch (e: Exception) {
                if (usbDirection == direction) {
                    selectError = strings.usbReadFailed(e.message ?: "error")
                }
            } finally {
                if (usbDirection == direction) usbStatsLoading = false
            }
        }
    }

    /** Starts the USB copy in the chosen direction. */
    fun startUsbTransfer() {
        val direction = usbDirection ?: return
        if (selected.isEmpty()) return
        isSending = direction == UsbDirection.PUSH
        usbCancelled.set(false)
        transferState = TransferUiState.Connecting
        resetSpeed()
        screen = Screen.Transfer
        usbJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val summary = if (direction == UsbDirection.PUSH) runUsbPush() else runUsbPull()
                if (screen == Screen.Transfer) {
                    transferState = TransferUiState.Done(summary)
                }
            } catch (e: Exception) {
                if (screen != Screen.Transfer) return@launch
                if (usbCancelled.get()) {
                    transferState = TransferUiState.Cancelled
                } else {
                    transferState = TransferUiState.Failed(e.message ?: strings.usbCopyFailed)
                }
            }
        }
    }

    fun goHome() {
        networkReceiveJob?.cancel()
        networkReceiveJob = null
        p2pSessionJob?.cancel()
        p2pSessionJob = null
        p2pConnectTimeoutJob?.cancel()
        p2pConnectTimeoutJob = null
        engine.cancel()
        currentSession?.close()
        currentSession = null
        wifi.stop()
        network.stop()
        usb.stop()
        usbJob?.cancel()
        usbJob = null
        usbCancelled.set(true)
        resetConnectionState()
        transferState = TransferUiState.Idle
        isSending = false
        isUsb = false
        usbDirection = null
        usbState = UsbLinkState.NoDevice
        usbFiles = emptyList()
        stats = emptyMap()
        selected = emptySet()
        selectError = null
        volumes = emptyList()
        albums = emptyList()
        drawerStats = emptyMap()
        currentScope = BrowseScope.AllMedia
        scopeItems = emptyList()
        scopeLoading = false
        selectedUris = emptySet()
        selectedMedia = emptyList()
        allFilesAccess = false
        dataStats = emptyMap()
        networkPeers = emptyList()
        networkNotice = null
        screen = Screen.Home
    }

    fun toggleCategory(category: TransferCategory, enabled: Boolean) {
        selected = if (enabled) selected + category else selected - category
    }

    // --------------------------------------------------- Gallery browse

    /** Switches to the given scope and loads its items. */
    fun selectScope(scope: BrowseScope) {
        currentScope = scope
        viewModelScope.launch(Dispatchers.IO) {
            scopeLoading = true
            try {
                val items = when (scope) {
                    BrowseScope.AllMedia -> repos.queryImagesAndVideos()
                    BrowseScope.Internal ->
                        repos.queryImagesAndVideos(ContentRepositories.PRIMARY_VOLUME_NAME)

                    is BrowseScope.Sd -> repos.queryImagesAndVideos(scope.volume)
                    is BrowseScope.Album ->
                        repos.queryAlbumItems(scope.volume, scope.bucketId)

                    BrowseScope.Music -> repos.queryAudio()
                    BrowseScope.Documents -> repos.queryDocuments()
                    BrowseScope.Data -> emptyList()
                }
                // Files with SIZE=0 in the MediaStore (not indexed yet) would show
                // "0 B" and under-estimate the total: compute the real size by
                // reading the stream, as it happens later during the send.
                val withSizes = withRealSizes(items)
                // A slow response from a previous scope must not overwrite the items
                // of the current scope (quick scope switching).
                if (currentScope == scope) {
                    scopeItems = sorted(withSizes)
                }
            } catch (e: SecurityException) {
                if (currentScope == scope) {
                    selectError = strings.missingPermissionsError
                }
            } catch (e: Exception) {
                if (currentScope == scope) {
                    selectError = strings.readContentFailed(e.message ?: "error")
                }
            } finally {
                if (currentScope == scope) {
                    scopeLoading = false
                }
            }
        }
    }

    /** Changes the list ordering and applies it to the current scope. */
    fun changeSortOrder(order: SortOrder) {
        sortOrder = order
        scopeItems = sorted(scopeItems)
    }

    private fun sorted(items: List<MediaItem>): List<MediaItem> = when (sortOrder) {
        SortOrder.NEWEST -> items.sortedByDescending { it.dateAdded }
        SortOrder.OLDEST -> items.sortedBy { it.dateAdded }
        SortOrder.SIZE_DESC -> items.sortedByDescending { it.sizeBytes }
        SortOrder.SIZE_ASC -> items.sortedBy { it.sizeBytes }
    }

    /** Selects or deselects a single file. The selection stays valid across scopes. */
    fun toggleMediaItem(item: MediaItem) {
        val uri = item.uri.toString()
        val isSelected = uri in selectedUris
        selectedUris = if (isSelected) selectedUris - uri else selectedUris + uri
        selectedMedia = if (isSelected) {
            selectedMedia.filterNot { it.uri.toString() == uri }
        } else {
            selectedMedia + item
        }
    }

    /** Selects/deselects all the items of the current scope. */
    fun toggleAllInScope() {
        if (scopeItems.isEmpty()) return
        val uris = scopeItems.map { it.uri.toString() }.toSet()
        val allSelected = uris.all { it in selectedUris }
        if (allSelected) {
            selectedUris = selectedUris - uris
            selectedMedia = selectedMedia.filterNot { it.uri.toString() in uris }
        } else {
            selectedUris = selectedUris + uris
            val existing = selectedMedia.map { it.uri.toString() }.toSet()
            selectedMedia = selectedMedia + scopeItems.filter { it.uri.toString() !in existing }
        }
    }

    /** After all-files access is granted: refresh state and lists. */
    fun refreshAllFilesAccess() {
        allFilesAccess = repos.hasAllFilesAccess()
        if (allFilesAccess && currentScope == BrowseScope.Documents) {
            selectScope(currentScope)
        }
        viewModelScope.launch(Dispatchers.IO) {
            refreshDrawerStats()
        }
    }

    val packageName: String get() = app.packageName

    fun startTransfer() {
        val session = currentSession ?: return
        if (selectedMedia.isEmpty() && selected.isEmpty()) return
        isSending = true
        transferState = TransferUiState.Connecting
        resetSpeed()
        screen = Screen.Transfer
        viewModelScope.launch {
            try {
                val summary = session.send(buildItems = { buildItems() }, onProgress = ::onProgress)
                // Apply the state only if we are still on the transfer screen:
                // an obsolete job (e.g. cancelled and restarted) must not
                // overwrite the current transfer state.
                if (screen == Screen.Transfer) {
                    transferState = TransferUiState.Done(summary)
                    wifi.removeGroup()
                }
            } catch (e: TransferProtocol.TransferCancelledException) {
                if (screen == Screen.Transfer) transferState = TransferUiState.Cancelled
            } catch (e: TransferException) {
                if (screen == Screen.Transfer) {
                    transferState = TransferUiState.Failed(e.message ?: strings.sendFailed)
                }
            } catch (e: Exception) {
                if (screen == Screen.Transfer) {
                    transferState = TransferUiState.Failed(strings.sendFailed)
                }
            }
        }
    }

    fun cancelTransfer() {
        if (isUsb) {
            usbCancelled.set(true)
            usbJob?.cancel()
        } else {
            engine.cancel()
        }
        // Only a still-running transfer is cancelled: a terminal Failed or Done
        // keeps its real outcome instead of being rewritten as Cancelled.
        when (transferState) {
            TransferUiState.Idle,
            is TransferUiState.Connecting,
            is TransferUiState.Running -> transferState = TransferUiState.Cancelled
            else -> Unit
        }
    }

    fun clearReceivedSms() = viewModelScope.launch { db.dao().clearSms() }
    fun clearReceivedCalls() = viewModelScope.launch { db.dao().clearCalls() }

    override fun onCleared() {
        networkReceiveJob?.cancel()
        p2pSessionJob?.cancel()
        p2pConnectTimeoutJob?.cancel()
        wifi.stop()
        network.stop()
        usb.stop()
        engine.cancel()
        currentSession?.close()
        super.onCleared()
    }

    // -------------------------------------------------------------- Internals

    private var lastP2pPeers: List<PeerDevice> = emptyList()
    private var networkPeers: List<PeerDevice> = emptyList()

    /** Informational note shown when the app falls back to the Wi-Fi network. */
    var networkNotice by mutableStateOf<String?>(null)
        private set

    private fun startWifi() {
        networkReceiveJob?.cancel()
        networkReceiveJob = null
        p2pSessionJob?.cancel()
        p2pSessionJob = null
        p2pConnectTimeoutJob?.cancel()
        p2pConnectTimeoutJob = null
        discoveryError = null
        networkNotice = null
        isConnecting = false
        peers = emptyList()
        lastP2pPeers = emptyList()
        networkPeers = emptyList()

        // Wi-Fi Direct discovery (works without any shared network).
        wifi.start(object : WifiDirectManager.Listener {
            override fun onPeersChanged(peers: List<PeerDevice>) {
                lastP2pPeers = peers
                updatePeers()
            }

            override fun onConnectionInfo(info: WifiP2pInfo) {
                p2pConnectTimeoutJob?.cancel()
                p2pConnectTimeoutJob = null
                isConnecting = false
                connectedInfo = info
                onGroupFormed()
            }

            override fun onThisDeviceChanged(name: String) {
                myDeviceName = name
            }

            override fun onError(message: String) {
                p2pConnectTimeoutJob?.cancel()
                p2pConnectTimeoutJob = null
                discoveryError = message
                isConnecting = false
            }

            override fun onWifiDirectUnavailable() {
                // Not fatal: the Wi-Fi network fallback takes over.
                networkNotice = strings.networkFallbackNote
                updatePeers()
            }

            override fun onWifiDirectUnsupported() {
                networkNotice = strings.networkFallbackNote
                updatePeers()
            }
        })

        // Fallback over the same Wi-Fi network: the receiver advertises its
        // service (mDNS), the sender discovers peers and can connect via TCP.
        val isReceive = currentIntent == TransferIntent.RECEIVE
        network.start(
            advertise = isReceive,
            deviceName = myDeviceName.ifBlank { android.os.Build.MODEL },
            listener = object : NetworkDiscoveryManager.Listener {
                override fun onPeersChanged(peers: List<PeerDevice>) {
                    networkPeers = peers.filter { it.name != myDeviceName }
                    updatePeers()
                }
            },
        )
        if (isReceive) {
            startNetworkReceive()
        }
    }

    /** Merges Wi-Fi Direct peers (preferred) with same-network peers, de-duplicated by name. */
    private fun updatePeers() {
        val merged = buildList {
            addAll(lastP2pPeers)
            val known = lastP2pPeers.map { it.name }.toSet()
            networkPeers.forEach { peer ->
                if (peer.name !in known) add(peer)
            }
        }
        peers = merged
        // Discovery owns only the "no devices found" hint: a real connection or
        // handshake error stays on screen until the next explicit action.
        if (discoveryError == strings.noDevicesFound) discoveryError = null
        if (merged.isEmpty() && !isConnecting && discoveryError == null) {
            discoveryError = strings.noDevicesFound
        }
    }

    /**
     * Receiver side of the Wi-Fi network fallback: accept one connection on the
     * advertised port, run the handshake (regenerating an expired code) and wait
     * for the data, exactly like the Wi-Fi Direct path.
     */
    private fun startNetworkReceive() {
        networkReceiveJob?.cancel()
        networkReceiveJob = viewModelScope.launch {
            // Keep re-arming the listener: a timeout or a failed handshake must
            // not leave the receive screen showing "listening" with no socket.
            while (currentIntent == TransferIntent.RECEIVE && screen == Screen.ConnectReceive) {
                if (currentSession != null) return@launch
                try {
                    val session = engine.listen(
                        myName = myDeviceName,
                        myIntent = TransferIntent.RECEIVE,
                        pairingCodeProvider = {
                            if (receiveCodeExpired) generatePairingCode()
                            receiveCode
                        },
                    )
                    if (currentIntent !== TransferIntent.RECEIVE || currentSession != null) {
                        session.close()
                        return@launch
                    }
                    currentSession = session
                    peerName = session.peerName
                    discoveryError = null
                    screen = Screen.Transfer
                    startReceiving(session)
                    return@launch
                } catch (e: TransferProtocol.TransferCancelledException) {
                    if (currentIntent !== TransferIntent.RECEIVE) return@launch
                    if (screen == Screen.ConnectReceive) {
                        discoveryError = strings.transferCancelledMessage
                    }
                    return@launch
                } catch (e: TransferException) {
                    if (currentIntent !== TransferIntent.RECEIVE) return@launch
                    if (screen == Screen.ConnectReceive) {
                        discoveryError = e.message ?: strings.connectionFailed
                    }
                } catch (e: Exception) {
                    if (currentIntent !== TransferIntent.RECEIVE) return@launch
                    if (screen == Screen.ConnectReceive) {
                        discoveryError = strings.connectionFailedDetail(e.message ?: "error")
                    }
                }
                delay(300)
            }
        }
    }

    /**
     * Sender side of the Wi-Fi network fallback: connect to the advertised
     * host/port and continue like the Wi-Fi Direct path (pick content, send).
     */
    private fun connectNetworkPeer(peer: PeerDevice, code: String) {
        viewModelScope.launch {
            try {
                val session = engine.connectToHost(
                    host = peer.address,
                    port = peer.port,
                    myName = myDeviceName,
                    myIntent = TransferIntent.SEND,
                    pairingCode = code,
                )
                if (currentIntent !== TransferIntent.SEND || currentSession != null) {
                    session.close()
                    return@launch
                }
                currentSession = session
                peerName = session.peerName
                discoveryError = null
                screen = Screen.SelectContent
                loadBrowseData()
            } catch (e: TransferProtocol.TransferCancelledException) {
                if (screen == Screen.ConnectSend) discoveryError = strings.transferCancelledMessage
            } catch (e: TransferException) {
                if (screen == Screen.ConnectSend) {
                    discoveryError = e.message ?: strings.connectionFailed
                }
            } catch (e: Exception) {
                if (screen == Screen.ConnectSend) {
                    discoveryError = strings.connectionFailedDetail(e.message ?: "error")
                }
            } finally {
                isConnecting = false
            }
        }
    }

    private fun onGroupFormed() {
        val info = connectedInfo ?: return
        val intent = currentIntent ?: return
        if (currentSession != null || p2pSessionJob?.isActive == true) return
        p2pSessionJob = viewModelScope.launch {
            // If the user went back in the meantime, the session is obsolete:
            // close it and give up without touching the current navigation.
            if (currentIntent !== intent || currentSession != null) return@launch
            try {
                // The pairing code expires after a few minutes: the engine asks
                // for it right before the handshake (after accept/connect), so
                // an expired code is regenerated and a stale snapshot can never
                // complete a handshake (BUG-501). The sender keeps the code
                // entered/scanned by the user, the receiver its own on-screen code.
                val session = engine.connect(
                    info = info,
                    myName = myDeviceName,
                    myIntent = intent,
                    pairingCode = if (intent == TransferIntent.SEND) pairingCode else receiveCode,
                    pairingCodeProvider = {
                        if (intent == TransferIntent.RECEIVE && receiveCodeExpired) {
                            generatePairingCode()
                        }
                        if (intent == TransferIntent.RECEIVE) receiveCode else pairingCode
                    },
                )
                if (currentIntent !== intent || currentSession != null) {
                    session.close()
                    return@launch
                }
                currentSession = session
                peerName = session.peerName
                discoveryError = null
                when (intent) {
                    TransferIntent.SEND -> {
                        screen = Screen.SelectContent
                        loadBrowseData()
                    }

                    TransferIntent.RECEIVE -> {
                        screen = Screen.Transfer
                        startReceiving(session)
                    }
                }
            } catch (e: TransferProtocol.TransferCancelledException) {
                if (currentIntent === intent) discoveryError = strings.transferCancelledMessage
            } catch (e: TransferException) {
                if (currentIntent === intent) discoveryError = e.message ?: strings.connectionFailed
            } catch (e: Exception) {
                if (currentIntent === intent) {
                    discoveryError = strings.connectionFailedDetail(e.message ?: "error")
                }
            }
        }
    }

    private fun startReceiving(session: TransferEngine.ConnectedSession) {
        isSending = false
        transferState = TransferUiState.Connecting
        resetSpeed()
        viewModelScope.launch {
            try {
                val summary = session.receive(onProgress = ::onProgress)
                if (screen == Screen.Transfer) {
                    transferState = TransferUiState.Done(summary)
                    wifi.removeGroup()
                }
            } catch (e: TransferProtocol.TransferCancelledException) {
                if (screen == Screen.Transfer) transferState = TransferUiState.Cancelled
            } catch (e: TransferException) {
                if (screen == Screen.Transfer) {
                    transferState = TransferUiState.Failed(e.message ?: strings.receiveFailed)
                }
            } catch (e: Exception) {
                if (screen == Screen.Transfer) {
                    transferState = TransferUiState.Failed(strings.receiveFailed)
                }
            }
        }
    }

    /** Loads volumes, albums, drawer stats and data (contacts/SMS/calls). */
    private fun loadBrowseData() {
        selectError = null
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val vols = repos.externalVolumeNames()
                val alb = repos.queryAlbums(null)
                val docs = if (repos.hasAllFilesAccess()) repos.queryDocuments() else emptyList()
                val dataCategories = mapOf(
                    TransferCategory.CONTACTS to CategoryStat(repos.countContacts()),
                    TransferCategory.SMS to CategoryStat(repos.countSms()),
                    TransferCategory.CALLS to CategoryStat(repos.countCalls()),
                )
                val drawer = mutableMapOf<BrowseScope, CategoryStat>()
                drawer[BrowseScope.AllMedia] = repos.imagesVideosStat()
                drawer[BrowseScope.Internal] =
                    repos.imagesVideosStat(ContentRepositories.PRIMARY_VOLUME_NAME)
                for (v in vols) {
                    if (v != ContentRepositories.PRIMARY_VOLUME_NAME) {
                        drawer[BrowseScope.Sd(v)] = repos.imagesVideosStat(v)
                    }
                }
                for (a in alb) {
                    drawer[BrowseScope.Album(a.volume, a.bucketId, a.name)] =
                        CategoryStat(a.itemCount, a.sizeBytes)
                }
                drawer[BrowseScope.Music] = repos.audioStat()
                drawer[BrowseScope.Documents] =
                    CategoryStat(docs.size.toLong(), docs.sumOf { it.sizeBytes })
                drawer[BrowseScope.Data] = CategoryStat(
                    dataCategories.values.sumOf { it.count },
                )

                volumes = vols
                albums = alb
                drawerStats = drawer
                allFilesAccess = repos.hasAllFilesAccess()
                dataStats = dataCategories
                selected = dataCategories.filterValues { it.count > 0 }.keys

                // Load the initial scope (all media) if we are not browsing yet.
                if (currentScope == BrowseScope.AllMedia || currentScope is BrowseScope.Data) {
                    selectScope(BrowseScope.AllMedia)
                } else {
                    selectScope(currentScope)
                }
            } catch (e: SecurityException) {
                selectError = strings.missingPermissionsError
            } catch (e: Exception) {
                selectError = strings.readContentFailed(e.message ?: "error")
            }
        }
    }

    private fun refreshDrawerStats() {
        try {
            val docs = if (repos.hasAllFilesAccess()) repos.queryDocuments() else emptyList()
            val drawer = drawerStats.toMutableMap()
            drawer[BrowseScope.AllMedia] = repos.imagesVideosStat()
            drawer[BrowseScope.Internal] =
                repos.imagesVideosStat(ContentRepositories.PRIMARY_VOLUME_NAME)
            for (v in volumes) {
                if (v != ContentRepositories.PRIMARY_VOLUME_NAME) {
                    drawer[BrowseScope.Sd(v)] = repos.imagesVideosStat(v)
                }
            }
            drawer[BrowseScope.Documents] =
                CategoryStat(docs.size.toLong(), docs.sumOf { it.sizeBytes })
            drawerStats = drawer
        } catch (e: Exception) {
            // Keep the previously loaded stats; never block.
        }
    }

    private suspend fun buildItems(): List<TransferItem> {
        val items = buildSelectedMediaItems().toMutableList()

        if (TransferCategory.CONTACTS in selected) {
            val bytes = repos.serializeContacts(repos.readContacts())
            items += TransferItem(
                TransferCategory.CONTACTS, "Contatti.json", "{}", bytes.size.toLong(),
            ) { ByteArrayInputStream(bytes) }
        }
        if (TransferCategory.SMS in selected) {
            val bytes = repos.readSmsJson()
            items += TransferItem(TransferCategory.SMS, "SMS.json", "{}", bytes.size.toLong()) {
                ByteArrayInputStream(bytes)
            }
        }
        if (TransferCategory.CALLS in selected) {
            val bytes = repos.readCallLogJson()
            items += TransferItem(TransferCategory.CALLS, "Chiamate.json", "{}", bytes.size.toLong()) {
                ByteArrayInputStream(bytes)
            }
        }
        return items
    }

    /** Builds the items from the files selected in the gallery browse. */
    private fun buildSelectedMediaItems(): List<TransferItem> {
        val items = mutableListOf<TransferItem>()
        for (media in selectedMedia) {
            // The protocol needs an exact size: if the MediaStore does not
            // report it (SIZE=0), compute it by reading the stream, otherwise the
            // transfer would misalign and corrupt the following files.
            val size = if (media.sizeBytes > 0) media.sizeBytes else mediaActualSize(media)
            items += TransferItem(
                category = media.category,
                displayName = media.displayName,
                metadataJson = "{\"mime\":\"${media.mimeType.orEmpty()}\"}",
                sizeBytes = size,
                openStream = {
                    app.contentResolver.openInputStream(media.uri)
                        ?: throw IOException(strings.fileUnreadable(media.displayName))
                },
            )
        }
        return items
    }

    /** Builds the items from the files of a list of categories (used by the USB copy). */
    private suspend fun buildMediaItems(categories: Set<TransferCategory>): List<TransferItem> {
        val items = mutableListOf<TransferItem>()

        fun addMedia(category: TransferCategory, list: List<com.vincenzo.copiadati.data.MediaItem>) {
            for (media in list) {
                val size = if (media.sizeBytes > 0) media.sizeBytes else mediaActualSize(media)
                items += TransferItem(
                    category = category,
                    displayName = media.displayName,
                    metadataJson = "{\"mime\":\"${media.mimeType.orEmpty()}\"}",
                    sizeBytes = size,
                    openStream = {
                        app.contentResolver.openInputStream(media.uri)
                            ?: throw IOException(strings.fileUnreadable(media.displayName))
                    },
                )
            }
        }

        if (TransferCategory.IMAGE in categories) addMedia(TransferCategory.IMAGE, repos.queryImages())
        if (TransferCategory.VIDEO in categories) addMedia(TransferCategory.VIDEO, repos.queryVideos())
        if (TransferCategory.AUDIO in categories) addMedia(TransferCategory.AUDIO, repos.queryAudio())
        if (TransferCategory.DOCUMENTS in categories) {
            addMedia(TransferCategory.DOCUMENTS, repos.queryDocuments())
        }
        return items
    }

    // ------------------------------------------------------------ USB copy

    private fun mediaStatsFromDevice(): Map<TransferCategory, CategoryStat> = mapOf(
        TransferCategory.IMAGE to repos.imagesStat(),
        TransferCategory.VIDEO to repos.videosStat(),
        TransferCategory.AUDIO to repos.audioStat(),
        TransferCategory.DOCUMENTS to mediaDocumentsStat(),
    )

    private fun mediaDocumentsStat(): CategoryStat {
        if (!repos.hasAllFilesAccess()) return CategoryStat(0)
        val docs = repos.queryDocuments()
        return CategoryStat(docs.size.toLong(), docs.sumOf { it.sizeBytes })
    }

    private suspend fun runUsbPush(): TransferSummary {
        val items = buildMediaItems(selected)
        if (items.isEmpty()) throw IOException(strings.noFilesToSend)
        val total = items.sumOf { it.sizeBytes }
        val startedAt = System.currentTimeMillis()
        var sent = 0L
        var completed = 0
        val perCategory = mutableMapOf<TransferCategory, Int>()
        val failures = mutableListOf<String>()

        for (item in items) {
            checkUsbCancelled()
            onProgress(sent, total, item.displayName)
            val tmp = File.createTempFile("push_", ".tmp", app.cacheDir)
            try {
                item.openStream().use { input -> input.copyTo(FileOutputStream(tmp)) }
                val ok = usb.pushFile(tmp, item.displayName, item.category)
                if (ok) {
                    completed++
                    sent += item.sizeBytes
                    perCategory[item.category] = (perCategory[item.category] ?: 0) + 1
                } else {
                    failures += "${item.displayName}: ${strings.notCopied}"
                }
            } catch (e: Exception) {
                failures += "${item.displayName}: ${e.message ?: "error"}"
            } finally {
                tmp.delete()
            }
        }
        onProgress(sent, total, items.lastOrNull()?.displayName ?: "")
        return usbSummary(completed, items.size, sent, startedAt, perCategory, failures)
    }

    private suspend fun runUsbPull(): TransferSummary {
        val files = usbFiles.filter { it.category in selected }
        if (files.isEmpty()) throw IOException(strings.noFilesToSend)
        val total = files.sumOf { it.sizeBytes }
        val startedAt = System.currentTimeMillis()
        var received = 0L
        var completed = 0
        val perCategory = mutableMapOf<TransferCategory, Int>()
        val failures = mutableListOf<String>()

        for (file in files) {
            checkUsbCancelled()
            onProgress(received, total, file.name)
            val tmp = File.createTempFile("pull_", ".tmp", app.cacheDir)
            try {
                val ok = usb.pullFile(file, tmp)
                if (ok && tmp.length() > 0) {
                    FileInputStream(tmp).use { input ->
                        importers.saveMedia(file.category, file.name, null, input)
                    }
                    completed++
                    received += file.sizeBytes
                    perCategory[file.category] = (perCategory[file.category] ?: 0) + 1
                } else {
                    failures += "${file.name}: ${strings.notCopied}"
                }
            } catch (e: Exception) {
                failures += "${file.name}: ${e.message ?: "error"}"
            } finally {
                tmp.delete()
            }
        }
        onProgress(received, total, files.lastOrNull()?.name ?: "")
        return usbSummary(completed, files.size, received, startedAt, perCategory, failures)
    }

    private fun usbSummary(
        completed: Int,
        totalItems: Int,
        bytes: Long,
        startedAt: Long,
        perCategory: Map<TransferCategory, Int>,
        failures: List<String>,
    ): TransferSummary {
        val elapsed = (System.currentTimeMillis() - startedAt) / 1000
        val details = buildList {
            add(strings.copiedSummary(completed, totalItems, elapsed))
            perCategory.forEach { (cat, n) -> add(strings.categoryCount(categoryLabel(cat), n)) }
            failures.take(5).forEach { add("! $it") }
            if (failures.isNotEmpty()) add(strings.failedItemsSummary(failures.size))
        }
        return TransferSummary(completed, bytes, perCategory, details)
    }

    /** Replaces missing sizes (0) with the real ones, read from the stream. */
    private fun withRealSizes(items: List<MediaItem>): List<MediaItem> {
        var changed = false
        val fixed = items.map { item ->
            if (item.sizeBytes <= 0) {
                val actual = mediaActualSize(item)
                if (actual > 0) {
                    changed = true
                    item.copy(sizeBytes = actual)
                } else {
                    item
                }
            } else {
                item
            }
        }
        return if (changed) fixed else items
    }

    private fun mediaActualSize(media: com.vincenzo.copiadati.data.MediaItem): Long {
        return try {
            app.contentResolver.openInputStream(media.uri)?.use { input ->
                var total = 0L
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                }
                total
            } ?: 0L
        } catch (e: Exception) {
            0L
        }
    }

    private fun checkUsbCancelled() {
        if (usbCancelled.get()) throw TransferProtocol.TransferCancelledException()
    }

    private fun categoryLabel(category: TransferCategory): String = when (category) {
        TransferCategory.IMAGE -> strings.photo
        TransferCategory.VIDEO -> strings.video
        TransferCategory.AUDIO -> strings.musicLabel
        TransferCategory.CONTACTS -> strings.contacts
        TransferCategory.SMS -> strings.sms
        TransferCategory.CALLS -> strings.calls
        TransferCategory.DOCUMENTS -> strings.documentsLabel
    }

    private fun onProgress(sent: Long, total: Long, itemName: String) {
        val now = System.currentTimeMillis()
        val speed = if (lastProgressAt > 0 && now > lastProgressAt) {
            ((sent - lastProgressBytes) * 1000 / (now - lastProgressAt)).coerceAtLeast(0)
        } else 0L
        lastProgressAt = now
        lastProgressBytes = sent
        transferState = TransferUiState.Running(
            sentBytes = sent,
            totalBytes = total,
            itemName = itemName,
            speedBps = speed,
        )
    }

    private fun resetSpeed() {
        lastProgressAt = 0L
        lastProgressBytes = 0L
    }

    private fun resetConnectionState() {
        peers = emptyList()
        discoveryError = null
        isConnecting = false
        peerName = null
        connectedInfo = null
        currentIntent = null
        pairingCode = ""
    }

    companion object {
        private const val PREFS_NAME = "copia_dati_settings"
        private const val PREFS_LANGUAGE = "language"

        /** Pairing codes are only valid for this long, then they expire. */
        private const val PAIRING_CODE_TTL_MS = 5 * 60_000L

        /** Maximum wait for a Wi-Fi Direct group to form after a connect request. */
        private const val P2P_CONNECT_TIMEOUT_MS = 30_000L
    }
}
