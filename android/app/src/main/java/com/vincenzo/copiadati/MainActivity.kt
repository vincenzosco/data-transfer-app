package com.vincenzo.copiadati

import android.Manifest
import android.content.ContentUris
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import android.util.Size
import android.view.WindowManager
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.ViewModelProvider
import androidx.compose.runtime.snapshots.SnapshotStateObserver
import io.flutter.embedding.android.FlutterFragmentActivity
import androidx.lifecycle.lifecycleScope
import com.vincenzo.copiadati.data.PeerDevice
import com.vincenzo.copiadati.data.TransferCategory
import com.vincenzo.copiadati.transfer.UsbLinkState
import com.vincenzo.copiadati.ui.AppViewModel
import com.vincenzo.copiadati.ui.BrowseScope
import com.vincenzo.copiadati.ui.Language
import com.vincenzo.copiadati.ui.Screen
import com.vincenzo.copiadati.ui.SortOrder
import com.vincenzo.copiadati.ui.TransferUiState
import com.vincenzo.copiadati.ui.UsbDirection
import com.vincenzo.copiadati.ui.decodeQrCode
import com.vincenzo.copiadati.ui.qrBitmap
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.EventChannel
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

class MainActivity : FlutterFragmentActivity() {
    private lateinit var viewModel: AppViewModel
    private val mainHandler = Handler(Looper.getMainLooper())
    private var eventSink: EventChannel.EventSink? = null
    private var receivedSms: List<Map<String, Any?>> = emptyList()
    private var receivedCalls: List<Map<String, Any?>> = emptyList()
    private var pendingQrResult: MethodChannel.Result? = null
    private val stateObserver = SnapshotStateObserver { command -> mainHandler.post(command) }
    private val stateChanged: (Any) -> Unit = { emitState() }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        viewModel.refreshPermissions()
        emitState()
    }

    private val qrPhotoPicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val result = pendingQrResult
        pendingQrResult = null
        if (result == null) return@registerForActivityResult
        if (uri == null) {
            result.success(null)
            return@registerForActivityResult
        }
        lifecycleScope.launch {
            val code = withContext(Dispatchers.IO) { decodeQrCode(this@MainActivity, uri) }
            result.success(code)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel = ViewModelProvider(this, ViewModelProvider.AndroidViewModelFactory.getInstance(application))
            .get(AppViewModel::class.java)
        viewModel.refreshPermissions()
        stateObserver.start()
        lifecycleScope.launch {
            viewModel.receivedSms.collect { rows ->
                receivedSms = rows.map { row ->
                    mapOf("id" to row.id, "address" to row.address, "body" to row.body, "date" to row.date, "type" to row.type)
                }
                emitState()
            }
        }
        lifecycleScope.launch {
            viewModel.receivedCalls.collect { rows ->
                receivedCalls = rows.map { row ->
                    mapOf("id" to row.id, "number" to row.number, "type" to row.type, "date" to row.date, "durationSeconds" to row.durationSeconds)
                }
                emitState()
            }
        }
    }

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, APP_CHANNEL)
            .setMethodCallHandler(::handleMethod)
        EventChannel(flutterEngine.dartExecutor.binaryMessenger, STATE_CHANNEL)
            .setStreamHandler(object : EventChannel.StreamHandler {
                override fun onListen(arguments: Any?, events: EventChannel.EventSink) {
                    eventSink = events
                    emitState()
                }

                override fun onCancel(arguments: Any?) {
                    eventSink = null
                    stateObserver.clear(this@MainActivity)
                }
            })
    }

    override fun onResume() {
        super.onResume()
        if (::viewModel.isInitialized) {
            viewModel.refreshPermissions()
            viewModel.refreshAllFilesAccess()
            updateKeepScreenOn()
            emitState()
        }
    }

    override fun onDestroy() {
        stateObserver.stop()
        stateObserver.clear(this)
        pendingQrResult?.success(null)
        pendingQrResult = null
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        super.onDestroy()
    }

    /** Keeps both phones' screens awake while a transfer is connecting or running. */
    private fun updateKeepScreenOn() {
        if (!::viewModel.isInitialized) return
        if (viewModel.isTransferActive) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    private fun handleMethod(call: MethodCall, result: MethodChannel.Result) {
        try {
            when (call.method) {
                "getState" -> result.success(snapshot())
                "startSend" -> viewModel.startSend().done(result)
                "startReceive" -> viewModel.startReceive().done(result)
                "openUsbMode" -> viewModel.openUsbMode().done(result)
                "openReceived" -> viewModel.openReceived().done(result)
                "goHome" -> viewModel.goHome().done(result)
                "refreshDiscovery" -> viewModel.refreshDiscovery().done(result)
                "regeneratePairingCode" -> viewModel.regeneratePairingCode().done(result)
                "refreshPermissions" -> viewModel.refreshPermissions().done(result)
                "requestPermissions" -> {
                    permissionLauncher.launch(viewModel.missingPermissions.toTypedArray())
                    result.success(null)
                }
                "openAllFilesSettings" -> {
                    openAllFilesSettings()
                    result.success(null)
                }
                "refreshAllFilesAccess" -> viewModel.refreshAllFilesAccess().done(result)
                "requestUsbPermission" -> viewModel.requestUsbPermission().done(result)
                "refreshUsb" -> viewModel.refreshUsb().done(result)
                "startTransfer" -> viewModel.startTransfer().done(result)
                "startUsbTransfer" -> viewModel.startUsbTransfer().done(result)
                "cancelTransfer" -> viewModel.cancelTransfer().done(result)
                "toggleAllInScope" -> viewModel.toggleAllInScope().done(result)
                "clearReceivedSms" -> viewModel.clearReceivedSms().done(result)
                "clearReceivedCalls" -> viewModel.clearReceivedCalls().done(result)
                "connectToPeer" -> {
                    val args = call.argumentsMap()
                    val peer = PeerDevice(
                        name = args.requiredString("name"),
                        address = args.requiredString("address"),
                        port = args.int("port", 0),
                    )
                    val code = args.requiredString("code")
                    require(code.length == 6 && code.all(Char::isDigit)) { "Pairing code must contain six digits" }
                    viewModel.connectToPeer(peer, code).done(result)
                }
                "chooseUsbDirection" -> {
                    val direction = when (call.argumentsMap().requiredString("direction")) {
                        "pull" -> UsbDirection.PULL
                        "push" -> UsbDirection.PUSH
                        else -> throw IllegalArgumentException("Unknown USB direction")
                    }
                    viewModel.chooseUsbDirection(direction).done(result)
                }
                "toggleCategory" -> {
                    val args = call.argumentsMap()
                    val category = category(args.requiredString("category"))
                    viewModel.toggleCategory(category, args["enabled"] as? Boolean ?: false).done(result)
                }
                "selectScope" -> {
                    val args = call.argumentsMap()
                    val scope = when (args.requiredString("type")) {
                        "all" -> BrowseScope.AllMedia
                        "internal" -> BrowseScope.Internal
                        "sd" -> BrowseScope.Sd(args.requiredString("volume"))
                        "album" -> BrowseScope.Album(
                            args.requiredString("volume"),
                            args.long("bucketId"),
                            args.requiredString("name"),
                        )
                        "music" -> BrowseScope.Music
                        "documents" -> BrowseScope.Documents
                        "data" -> BrowseScope.Data
                        else -> throw IllegalArgumentException("Unknown content scope")
                    }
                    viewModel.selectScope(scope).done(result)
                }
                "toggleMediaItem" -> {
                    val uri = call.argumentsMap().requiredString("uri")
                    val item = viewModel.scopeItems.firstOrNull { it.uri.toString() == uri }
                        ?: throw IllegalArgumentException("Media item is no longer available")
                    viewModel.toggleMediaItem(item).done(result)
                }
                "changeSortOrder" -> {
                    val order = when (call.argumentsMap().requiredString("order")) {
                        "newest" -> SortOrder.NEWEST
                        "oldest" -> SortOrder.OLDEST
                        "sizeDesc" -> SortOrder.SIZE_DESC
                        "sizeAsc" -> SortOrder.SIZE_ASC
                        else -> throw IllegalArgumentException("Unknown sort order")
                    }
                    viewModel.changeSortOrder(order).done(result)
                }
                "changeLanguage" -> {
                    val lang = Language.fromTag(call.argumentsMap().requiredString("language"))
                    viewModel.changeLanguage(lang).done(result)
                }
                "qrImage" -> {
                    val code = call.argumentsMap().requiredString("code")
                    require(code.length == 6 && code.all(Char::isDigit)) { "Pairing code must contain six digits" }
                    val bitmap = qrBitmap(code) ?: throw IllegalStateException("Unable to create QR image")
                    val stream = ByteArrayOutputStream()
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)
                    bitmap.recycle()
                    result.success(stream.toByteArray())
                }
                "scanQrPhoto" -> {
                    if (pendingQrResult != null) throw IllegalStateException("QR scan is already open")
                    pendingQrResult = result
                    qrPhotoPicker.launch("image/*")
                }
                "loadThumbnail" -> {
                    val uri = Uri.parse(call.argumentsMap().requiredString("uri"))
                    val thumbnail = loadThumbnailCompat(uri)
                    val stream = ByteArrayOutputStream()
                    thumbnail.compress(android.graphics.Bitmap.CompressFormat.JPEG, 78, stream)
                    thumbnail.recycle()
                    result.success(stream.toByteArray())
                }
                else -> result.notImplemented()
            }
        } catch (error: IllegalArgumentException) {
            result.error("invalid_arguments", error.message, null)
        } catch (error: Exception) {
            result.error("native_error", error.message ?: "Native action failed", null)
        }
    }

    private fun snapshot(): Map<String, Any?> = with(viewModel) {
        mapOf(
            "screen" to screen.wireName(),
            "language" to language.tag,
            "deviceName" to myDeviceName,
            "mode" to when {
                isUsb -> "usb"
                screen == Screen.ConnectReceive || !isSending && screen == Screen.Transfer -> "receive"
                else -> "send"
            },
            "peers" to peers.map { peer ->
                mapOf("name" to peer.name, "address" to peer.address, "port" to peer.port, "connected" to peer.isConnected)
            },
            "discoveryError" to discoveryError,
            "networkNotice" to networkNotice,
            "connecting" to isConnecting,
            "peerName" to peerName,
            "receiveCode" to receiveCode,
            "receiveCodeExpiresAt" to receiveCodeExpiresAt,
            "receiveCodeExpired" to receiveCodeExpired,
            "missingPermissions" to missingPermissions,
            "allFilesAccess" to allFilesAccess,
            "usbState" to usbState.wireValue(),
            "usbDirection" to usbDirection?.name?.lowercase(),
            "usbLoading" to usbStatsLoading,
            "stats" to stats.mapKeys { it.key.name.lowercase() }.mapValues { it.value.wireValue() },
            "selectedCategories" to selected.map { it.name.lowercase() },
            "selectError" to selectError,
            "volumes" to volumes,
            "albums" to albums.map { album ->
                mapOf("volume" to album.volume, "bucketId" to album.bucketId, "name" to album.name, "count" to album.itemCount, "sizeBytes" to album.sizeBytes, "isSd" to album.isSd)
            },
            "drawerStats" to drawerStats.mapKeys { (scope, _) -> scope.wireKey() }.mapValues { it.value.wireValue() },
            "dataStats" to dataStats.mapKeys { it.key.name.lowercase() }.mapValues { it.value.wireValue() },
            "currentScope" to currentScope.wireValue(),
            "scopeItems" to scopeItems.map { item ->
                mapOf("id" to item.id, "uri" to item.uri.toString(), "name" to item.displayName, "mimeType" to item.mimeType, "sizeBytes" to item.sizeBytes, "category" to item.category.name.lowercase(), "album" to item.albumName, "dateAdded" to item.dateAdded, "selected" to (item.uri.toString() in selectedUris))
            },
            "scopeLoading" to scopeLoading,
            "sortOrder" to sortOrder.name.lowercase(),
            "selectedUris" to selectedUris.toList(),
            "selectedMediaCount" to selectedMedia.size,
            "transfer" to transferState.wireValue(),
            "isSending" to isSending,
            "receivedSms" to this@MainActivity.receivedSms,
            "receivedCalls" to this@MainActivity.receivedCalls,
        )
    }

    private fun emitState() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post(::emitState)
            return
        }
        updateKeepScreenOn()
        if (eventSink == null) return
        stateObserver.observeReads(this, stateChanged) {
            eventSink?.success(snapshot())
        }
    }

    private fun openAllFilesSettings() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) !=
                android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                permissionLauncher.launch(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE))
            }
            return
        }
        if (Environment.isExternalStorageManager()) return
        val packageUri = Uri.parse("package:$packageName")
        val candidates = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, packageUri))
            }
            add(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
            add(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri))
        }
        val intent = candidates.firstOrNull { it.resolveActivity(packageManager) != null }
            ?: throw IllegalStateException("No system settings page is available")
        startActivity(intent)
    }

    @Suppress("DEPRECATION")
    private fun loadThumbnailCompat(uri: Uri): Bitmap {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return contentResolver.loadThumbnail(uri, Size(128, 128), null)
        }

        val mimeType = contentResolver.getType(uri).orEmpty()
        val id = runCatching { ContentUris.parseId(uri) }.getOrNull()
        if (id != null && mimeType.startsWith("image/")) {
            MediaStore.Images.Thumbnails.getThumbnail(
                contentResolver,
                id,
                MediaStore.Images.Thumbnails.MINI_KIND,
                null,
            )?.let { return it }
        }
        if (id != null && mimeType.startsWith("video/")) {
            MediaStore.Video.Thumbnails.getThumbnail(
                contentResolver,
                id,
                MediaStore.Video.Thumbnails.MINI_KIND,
                null,
            )?.let { return it }
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        check(bounds.outWidth > 0 && bounds.outHeight > 0) { "Unable to read thumbnail" }
        var sampleSize = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sampleSize > 256) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: throw IllegalStateException("Unable to read thumbnail")
    }

    private fun MethodCall.argumentsMap(): Map<String, Any?> {
        @Suppress("UNCHECKED_CAST")
        return (arguments as? Map<String, Any?>) ?: emptyMap()
    }

    private fun Map<String, Any?>.requiredString(key: String): String =
        (this[key] as? String)?.takeIf { it.isNotBlank() }
            ?: throw IllegalArgumentException("Missing or invalid '$key'")

    private fun Map<String, Any?>.int(key: String, default: Int): Int = when (val value = this[key]) {
        null -> default
        is Int -> value
        is Number -> value.toInt()
        else -> throw IllegalArgumentException("Invalid '$key'")
    }

    private fun Map<String, Any?>.long(key: String): Long = when (val value = this[key]) {
        is Int -> value.toLong()
        is Long -> value
        is Number -> value.toLong()
        else -> throw IllegalArgumentException("Missing or invalid '$key'")
    }

    private fun category(value: String): TransferCategory =
        TransferCategory.entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
            ?: throw IllegalArgumentException("Unknown category '$value'")

    private fun Screen.wireName(): String = when (this) {
        Screen.Home -> "home"
        Screen.ConnectSend -> "connectSend"
        Screen.ConnectReceive -> "connectReceive"
        Screen.SelectContent -> "selectContent"
        Screen.Transfer -> "transfer"
        Screen.Received -> "received"
        Screen.UsbConnect -> "usbConnect"
        Screen.UsbSelect -> "usbSelect"
    }

    private fun BrowseScope.wireKey(): String = when (this) {
        BrowseScope.AllMedia -> "all"
        BrowseScope.Internal -> "internal"
        is BrowseScope.Sd -> "sd:$volume"
        is BrowseScope.Album -> "album:$volume:$bucketId"
        BrowseScope.Music -> "music"
        BrowseScope.Documents -> "documents"
        BrowseScope.Data -> "data"
    }

    private fun BrowseScope.wireValue(): Map<String, Any?> = when (this) {
        BrowseScope.AllMedia -> mapOf("type" to "all")
        BrowseScope.Internal -> mapOf("type" to "internal")
        is BrowseScope.Sd -> mapOf("type" to "sd", "volume" to volume)
        is BrowseScope.Album -> mapOf("type" to "album", "volume" to volume, "bucketId" to bucketId, "name" to name)
        BrowseScope.Music -> mapOf("type" to "music")
        BrowseScope.Documents -> mapOf("type" to "documents")
        BrowseScope.Data -> mapOf("type" to "data")
    }

    private fun Map.Entry<*, *>.wireValue(): Map<String, Any?> = when (val value = value) {
        else -> mapOf("count" to value)
    }

    private fun com.vincenzo.copiadati.data.CategoryStat.wireValue(): Map<String, Any?> =
        mapOf("count" to count, "sizeBytes" to sizeBytes)

    private fun TransferUiState.wireValue(): Map<String, Any?> = when (this) {
        TransferUiState.Idle -> mapOf("status" to "idle")
        TransferUiState.Connecting -> mapOf("status" to "connecting")
        is TransferUiState.Running -> mapOf("status" to "running", "sentBytes" to sentBytes, "totalBytes" to totalBytes, "itemName" to itemName, "speedBps" to speedBps)
        is TransferUiState.Done -> mapOf("status" to "done", "summary" to mapOf("items" to summary.transferredItems, "bytes" to summary.transferredBytes, "perCategory" to summary.perCategory.mapKeys { it.key.name.lowercase() }.mapValues { it.value }, "details" to summary.details))
        TransferUiState.Cancelled -> mapOf("status" to "cancelled")
        is TransferUiState.Failed -> mapOf("status" to "failed", "message" to message)
    }

    private fun UsbLinkState.wireValue(): Map<String, Any?> = when (this) {
        UsbLinkState.NoDevice -> mapOf("status" to "noDevice")
        is UsbLinkState.PermissionNeeded -> mapOf("status" to "permissionNeeded", "deviceName" to deviceName)
        is UsbLinkState.Ready -> mapOf("status" to "ready", "deviceName" to deviceName)
        is UsbLinkState.Error -> mapOf("status" to "error", "message" to message)
    }

    private fun <T> T.done(result: MethodChannel.Result) {
        result.success(null)
        emitState()
    }

    companion object {
        private const val APP_CHANNEL = "com.vincenzo.copiadati/app"
        private const val STATE_CHANNEL = "com.vincenzo.copiadati/state"
    }
}
