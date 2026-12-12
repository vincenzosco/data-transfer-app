package com.vincenzo.copiadati.transfer

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbDeviceConnection
import android.hardware.usb.UsbManager
import android.mtp.MtpConstants
import android.mtp.MtpDevice
import android.mtp.MtpObjectInfo
import android.os.ParcelFileDescriptor
import androidx.core.content.ContextCompat
import com.vincenzo.copiadati.data.TransferCategory
import com.vincenzo.copiadati.ui.Strings
import java.io.File

/** A media file present on the MTP device connected via cable. */
data class UsbMediaFile(
    val handle: Int,
    val name: String,
    val sizeBytes: Long,
    val category: TransferCategory,
    val storageId: Int,
)

/** State of the USB host link. */
sealed interface UsbLinkState {
    data object NoDevice : UsbLinkState
    data class PermissionNeeded(val deviceName: String) : UsbLinkState
    data class Ready(val deviceName: String) : UsbLinkState
    data class Error(val message: String) : UsbLinkState
}

/**
 * Handles the cable link: this phone acts as a USB host and sees the other
 * phone as a storage (MTP). The transfer covers media files (photos, videos,
 * music, documents): contacts, SMS and calls are not files and therefore only
 * travel via Wi-Fi.
 */
class UsbHostManager(
    private val context: Context,
    private val strings: () -> Strings,
) {

    interface Listener {
        fun onUsbState(state: UsbLinkState)
        fun onPermissionResult(granted: Boolean)
    }

    private val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
    private var listener: Listener? = null
    private var mtp: MtpDevice? = null
    private var connection: UsbDeviceConnection? = null
    private var receiverRegistered = false

    private val attachReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == UsbManager.ACTION_USB_DEVICE_ATTACHED) refresh()
        }
    }

    private val permissionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != ACTION_USB_PERMISSION) return
            val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
            listener?.onPermissionResult(granted)
            if (granted) refresh()
        }
    }

    fun start(listener: Listener) {
        this.listener = listener
        if (!receiverRegistered) {
            ContextCompat.registerReceiver(
                context,
                attachReceiver,
                IntentFilter(UsbManager.ACTION_USB_DEVICE_ATTACHED),
                ContextCompat.RECEIVER_EXPORTED,
            )
            ContextCompat.registerReceiver(
                context,
                permissionReceiver,
                IntentFilter(ACTION_USB_PERMISSION),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            receiverRegistered = true
        }
        refresh()
    }

    fun stop() {
        listener = null
        if (receiverRegistered) {
            runCatching { context.unregisterReceiver(attachReceiver) }
            runCatching { context.unregisterReceiver(permissionReceiver) }
            receiverRegistered = false
        }
        closeMtp()
    }

    fun refresh() {
        val device = usbManager.deviceList.values.firstOrNull()
        if (device == null) {
            closeMtp()
            listener?.onUsbState(UsbLinkState.NoDevice)
            return
        }
        if (!usbManager.hasPermission(device)) {
            listener?.onUsbState(UsbLinkState.PermissionNeeded(device.deviceName ?: "dispositivo USB"))
            return
        }
        openMtp(device)
    }

    /** Asks the user for permission to access the connected USB device. */
    fun requestPermission() {
        val device = usbManager.deviceList.values.firstOrNull() ?: return
        val pi = PendingIntent.getBroadcast(
            context,
            0,
            Intent(ACTION_USB_PERMISSION).setPackage(context.packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        usbManager.requestPermission(device, pi)
    }

    /** Enumerates the media files of the connected device. Run on an IO thread. */
    fun enumerateMedia(): List<UsbMediaFile> {
        val m = mtp ?: return emptyList()
        val files = mutableListOf<UsbMediaFile>()
        for (storageId in m.getStorageIds() ?: return emptyList()) {
            walk(m, storageId, 0, 0, files)
        }
        return files
    }

    /** Downloads a file from the connected device into [dest]. */
    fun pullFile(file: UsbMediaFile, dest: File): Boolean {
        val m = mtp ?: return false
        dest.parentFile?.mkdirs()
        return m.importFile(file.handle, dest.absolutePath)
    }

    /** Uploads [src] to the connected device into the most suitable folder. */
    fun pushFile(src: File, name: String, category: TransferCategory): Boolean {
        val m = mtp ?: return false
        val storageId = m.getStorageIds()?.firstOrNull() ?: return false
        val parent = findPreferredParent(m, storageId, category)
        val safeName = name.replace(Regex("[/\\\\:*?\"<>|]"), "_")
        val created = m.sendObjectInfo(
            MtpObjectInfo.Builder()
                .setName(safeName)
                .setFormat(MtpConstants.FORMAT_UNDEFINED)
                .setParent(parent)
                .setStorageId(storageId)
                .build(),
        ) ?: return false
        val handle = created.objectHandle
        return try {
            ParcelFileDescriptor.open(src, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                m.sendObject(handle, src.length(), pfd)
            }
        } catch (e: Exception) {
            runCatching { m.deleteObject(handle) }
            false
        }
    }

    // ---------------------------------------------------------------- Interni

    private fun openMtp(device: UsbDevice) {
        closeMtp()
        val conn = usbManager.openDevice(device)
        if (conn == null) {
            listener?.onUsbState(UsbLinkState.Error(strings().usbOpenFailed))
            return
        }
        val m = MtpDevice(device)
        if (m.open(conn)) {
            connection = conn
            mtp = m
            val model = m.deviceInfo?.model?.takeIf { it.isNotBlank() }
            val name = model ?: device.deviceName ?: "dispositivo USB"
            listener?.onUsbState(UsbLinkState.Ready(name))
        } else {
            runCatching { conn.close() }
            listener?.onUsbState(UsbLinkState.Error(strings().mtpModeRequired))
        }
    }

    private fun closeMtp() {
        runCatching { mtp?.close() }
        runCatching { connection?.close() }
        mtp = null
        connection = null
    }

    private fun walk(
        m: MtpDevice,
        storageId: Int,
        parent: Int,
        depth: Int,
        out: MutableList<UsbMediaFile>,
    ) {
        if (depth > 14) return
        val handles = m.getObjectHandles(storageId, 0, parent) ?: return
        for (h in handles) {
            val info = m.getObjectInfo(h) ?: continue
            val name = info.name ?: continue
            if (info.format == MtpConstants.FORMAT_ASSOCIATION) {
                if (name in SKIP_DIRS) continue
                walk(m, storageId, h, depth + 1, out)
            } else {
                val category = categorize(name, info.format) ?: continue
                out += UsbMediaFile(h, name, info.compressedSizeLong, category, storageId)
            }
        }
    }

    private fun categorize(name: String, format: Int): TransferCategory? {
        val ext = name.substringAfterLast('.', "").lowercase()
        return when {
            ext in IMAGE_EXTS -> TransferCategory.IMAGE
            ext in VIDEO_EXTS -> TransferCategory.VIDEO
            ext in AUDIO_EXTS -> TransferCategory.AUDIO
            ext in DOC_EXTS -> TransferCategory.DOCUMENTS
            else -> when (format) {
                MtpConstants.FORMAT_EXIF_JPEG,
                MtpConstants.FORMAT_PNG,
                MtpConstants.FORMAT_BMP,
                MtpConstants.FORMAT_GIF,
                -> TransferCategory.IMAGE

                MtpConstants.FORMAT_MP4_CONTAINER,
                MtpConstants.FORMAT_3GP_CONTAINER,
                MtpConstants.FORMAT_AVI,
                MtpConstants.FORMAT_MPEG,
                MtpConstants.FORMAT_ASF,
                MtpConstants.FORMAT_WMV,
                -> TransferCategory.VIDEO

                MtpConstants.FORMAT_MP3,
                MtpConstants.FORMAT_WAV,
                MtpConstants.FORMAT_WMA,
                MtpConstants.FORMAT_FLAC,
                MtpConstants.FORMAT_AAC,
                MtpConstants.FORMAT_OGG,
                -> TransferCategory.AUDIO

                else -> null
            }
        }
    }

    private fun findPreferredParent(m: MtpDevice, storageId: Int, category: TransferCategory): Int {
        val preferred = when (category) {
            TransferCategory.IMAGE -> listOf("DCIM", "Pictures", "Download")
            TransferCategory.VIDEO -> listOf("Movies", "DCIM", "Download")
            TransferCategory.AUDIO -> listOf("Music", "Download")
            TransferCategory.DOCUMENTS -> listOf("Documents", "Download")
            else -> emptyList()
        }
        val handles = m.getObjectHandles(storageId, 0, 0) ?: return 0
        for (h in handles) {
            val info = m.getObjectInfo(h) ?: continue
            if (info.format == MtpConstants.FORMAT_ASSOCIATION && info.name in preferred) return h
        }
        return 0
    }

    companion object {
        private const val ACTION_USB_PERMISSION = "com.vincenzo.copiadati.USB_PERMISSION"

        private val SKIP_DIRS = setOf(
            "Android", "LOST.DIR", ".thumbnails", ".android_secure",
            "backups", "Download/Music", "obb", "data",
        )

        private val IMAGE_EXTS = setOf(
            "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "tif", "tiff",
        )
        private val VIDEO_EXTS = setOf(
            "mp4", "mkv", "mov", "avi", "3gp", "3g2", "webm", "m4v", "ts", "mts", "wmv", "flv",
        )
        private val AUDIO_EXTS = setOf(
            "mp3", "wav", "flac", "aac", "m4a", "ogg", "opus", "wma", "amr",
        )
        private val DOC_EXTS = setOf(
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
            "txt", "md", "csv", "rtf", "epub", "odt", "ods", "odp", "html",
        )
    }
}
