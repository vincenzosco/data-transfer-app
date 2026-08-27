package com.vincenzo.copiadati.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PhotoAlbum
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.SdCard
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import android.provider.CallLog
import com.vincenzo.copiadati.data.TransferCategory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.getDefault(), "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(Locale.getDefault(), "%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.getDefault(), "%.2f GB", gb)
}

fun formatCount(count: Long): String = String.format(Locale.getDefault(), "%,d", count)

fun formatSpeed(bps: Long): String = "${formatBytes(bps)}/s"

fun formatDateTime(timestamp: Long): String =
    SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(timestamp))

/** Short date (epoch seconds, like the MediaStore DATE_ADDED). */
fun formatDate(seconds: Long): String =
    if (seconds <= 0) "—"
    else SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(seconds * 1000))

/** mm:ss countdown for the pairing code expiry. */
fun formatCountdown(seconds: Long): String {
    val s = seconds.coerceAtLeast(0)
    return "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
}

fun formatDuration(seconds: Long): String {
    if (seconds < 60) return "$seconds s"
    val minutes = seconds / 60
    if (minutes < 60) return "$minutes min"
    return "${minutes / 60} h ${minutes % 60} min"
}

@Composable
fun callTypeLabel(type: Int): String {
    val t = LocalStrings.current
    return when (type) {
        CallLog.Calls.INCOMING_TYPE -> t.incoming
        CallLog.Calls.OUTGOING_TYPE -> t.outgoing
        CallLog.Calls.MISSED_TYPE -> t.missed
        CallLog.Calls.REJECTED_TYPE -> t.rejected
        else -> t.call
    }
}

data class CategoryInfo(
    val label: String,
    val icon: ImageVector,
    val color: Color,
)

@Composable
fun categoryInfo(category: TransferCategory): CategoryInfo {
    val t = LocalStrings.current
    return when (category) {
        TransferCategory.IMAGE -> CategoryInfo(t.photo, Icons.Rounded.Image, Color(0xFF0EA5E9))
        TransferCategory.VIDEO -> CategoryInfo(t.video, Icons.Rounded.VideoLibrary, Color(0xFF8B5CF6))
        TransferCategory.AUDIO -> CategoryInfo(t.musicLabel, Icons.Rounded.MusicNote, Color(0xFFF59E0B))
        TransferCategory.CONTACTS -> CategoryInfo(t.contacts, Icons.Rounded.Contacts, Color(0xFF10B981))
        TransferCategory.SMS -> CategoryInfo(t.sms, Icons.Rounded.Sms, Color(0xFFEF4444))
        TransferCategory.CALLS -> CategoryInfo(t.calls, Icons.Rounded.Call, Color(0xFF6366F1))
        TransferCategory.DOCUMENTS -> CategoryInfo(t.documentsLabel, Icons.Rounded.Description, Color(0xFF14B8A6))
    }
}

/** Icon for the browse scopes of the drawer. */
fun scopeIcon(scope: com.vincenzo.copiadati.ui.BrowseScope): ImageVector = when (scope) {
    com.vincenzo.copiadati.ui.BrowseScope.AllMedia -> Icons.Rounded.PhotoLibrary
    com.vincenzo.copiadati.ui.BrowseScope.Internal -> Icons.Rounded.PhoneAndroid
    is com.vincenzo.copiadati.ui.BrowseScope.Sd -> Icons.Rounded.SdCard
    is com.vincenzo.copiadati.ui.BrowseScope.Album -> Icons.Rounded.PhotoAlbum
    com.vincenzo.copiadati.ui.BrowseScope.Music -> Icons.Rounded.MusicNote
    com.vincenzo.copiadati.ui.BrowseScope.Documents -> Icons.Rounded.Description
    com.vincenzo.copiadati.ui.BrowseScope.Data -> Icons.Rounded.Contacts
}
