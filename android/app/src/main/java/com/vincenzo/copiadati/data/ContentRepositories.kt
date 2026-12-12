package com.vincenzo.copiadati.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.CallLog
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds
import android.provider.MediaStore
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.vincenzo.copiadati.ui.Language
import com.vincenzo.copiadati.ui.Strings
import org.json.JSONArray
import org.json.JSONObject

/** A media item (photo, video, track or document) read from the MediaStore. */
data class MediaItem(
    val id: Long,
    val displayName: String,
    val mimeType: String?,
    val sizeBytes: Long,
    val uri: Uri,
    val category: TransferCategory,
    val albumName: String? = null,
    /** Date added to the MediaStore, in epoch seconds (0 if unavailable). */
    val dateAdded: Long = 0,
)

/** An album of photos/videos, with the volume it lives on. */
data class AlbumInfo(
    val volume: String,
    val bucketId: Long,
    val name: String,
    val itemCount: Long,
    val sizeBytes: Long,
) {
    val isSd: Boolean get() = volume != ContentRepositories.PRIMARY_VOLUME_NAME
}

/** A contact ready for serialization. */
data class ContactDto(
    val name: String,
    val phones: List<PhoneDto> = emptyList(),
    val emails: List<String> = emptyList(),
    val company: String? = null,
    val note: String? = null,
)

data class PhoneDto(val type: Int, val number: String)

/**
 * Repository that reads content from the device. All reads must happen off the
 * main thread.
 */
class ContentRepositories(
    private val context: Context,
    private val strings: () -> Strings = { Strings(Language.ITALIAN) },
) {

    private val resolver get() = context.contentResolver

    private fun imageUri(volume: String): Uri =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(volume)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }

    private fun videoUri(volume: String): Uri =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(volume)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

    private fun audioUri(volume: String): Uri =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(volume)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

    private fun filesUri(volume: String): Uri =
        MediaStore.Files.getContentUri(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) volume else LEGACY_VOLUME_NAME,
        )

    // ---------------------------------------------------------------- Media

    /** Names of the external volumes: "external_primary" (internal storage) + any SD cards. */
    fun externalVolumeNames(): List<String> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return listOf(PRIMARY_VOLUME_NAME)
        }
        return try {
            MediaStore.getExternalVolumeNames(context).toList()
        } catch (e: Exception) {
            listOf(PRIMARY_VOLUME_NAME)
        }
    }

    fun hasRemovableVolume(): Boolean =
        externalVolumeNames().any { it != PRIMARY_VOLUME_NAME }

    fun queryImages(volume: String? = null): List<MediaItem> = if (volume != null) {
        queryMedia(imageUri(volume), TransferCategory.IMAGE)
    } else {
        queryMediaAcrossVolumes(TransferCategory.IMAGE)
    }

    fun queryVideos(volume: String? = null): List<MediaItem> = if (volume != null) {
        queryMedia(videoUri(volume), TransferCategory.VIDEO)
    } else {
        queryMediaAcrossVolumes(TransferCategory.VIDEO)
    }

    fun queryAudio(volume: String? = null): List<MediaItem> = if (volume != null) {
        queryMedia(
            audioUri(volume),
            TransferCategory.AUDIO,
            selection = "${MediaStore.Audio.AudioColumns.IS_MUSIC} != 0",
        )
    } else {
        queryMediaAcrossVolumes(
            TransferCategory.AUDIO,
            selection = "${MediaStore.Audio.AudioColumns.IS_MUSIC} != 0",
        )
    }

    /** Photos and videos of a volume (or of all if [volume] is null). */
    fun queryImagesAndVideos(volume: String? = null): List<MediaItem> {
        val volumes = if (volume != null) listOf(volume) else externalVolumeNames()
        val result = mutableListOf<MediaItem>()
        for (v in volumes) {
            result += queryMedia(imageUri(v), TransferCategory.IMAGE)
            result += queryMedia(videoUri(v), TransferCategory.VIDEO)
        }
        return result
    }

    /** Photos and videos of a volume (or of all if [volume] is null), grouped into albums. */
    fun queryAlbums(volume: String?): List<AlbumInfo> {
        val volumes = if (volume != null) listOf(volume) else externalVolumeNames()
        val albums = LinkedHashMap<Pair<String, Long>, AlbumInfo>()
        for (v in volumes) {
            collectBuckets(imageUri(v), v, albums)
            collectBuckets(videoUri(v), v, albums)
        }
        return albums.values.sortedWith(compareByDescending<AlbumInfo> { it.itemCount }.thenBy { it.name })
    }

    private fun collectBuckets(
        collection: Uri,
        volume: String,
        albums: MutableMap<Pair<String, Long>, AlbumInfo>,
    ) {
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.BUCKET_ID,
            MediaStore.MediaColumns.BUCKET_DISPLAY_NAME,
            MediaStore.MediaColumns.SIZE,
        )
        resolver.query(collection, projection, null, null, null)?.use { c ->
            val bucketCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.BUCKET_ID)
            val nameCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
            val sizeCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
            while (c.moveToNext()) {
                val bucketId = c.getLong(bucketCol)
                val key = volume to bucketId
                val current = albums[key]
                if (current == null) {
                    albums[key] = AlbumInfo(
                        volume = volume,
                        bucketId = bucketId,
                        name = c.getString(nameCol)?.takeIf { it.isNotBlank() }
                            ?: strings().albumFallback,
                        itemCount = 1,
                        sizeBytes = c.getLong(sizeCol).coerceAtLeast(0),
                    )
                } else {
                    albums[key] = current.copy(
                        itemCount = current.itemCount + 1,
                        sizeBytes = current.sizeBytes + c.getLong(sizeCol).coerceAtLeast(0),
                    )
                }
            }
        }
    }

    /** Photos and videos contained in a specific album. */
    fun queryAlbumItems(volume: String, bucketId: Long): List<MediaItem> {
        val selection = "${MediaStore.MediaColumns.BUCKET_ID}=?"
        val images = queryMedia(
            imageUri(volume),
            TransferCategory.IMAGE,
            selection = selection,
            selectionArgs = arrayOf(bucketId.toString()),
        )
        val videos = queryMedia(
            videoUri(volume),
            TransferCategory.VIDEO,
            selection = selection,
            selectionArgs = arrayOf(bucketId.toString()),
        )
        return (images + videos).sortedByDescending { it.id }
    }

    /** All-files access (required for documents on Android 11+). */
    fun hasAllFilesAccess(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED
        }

    /** Documents (Word, PDF, Excel, text...) on all volumes. Requires all-files access. */
    fun queryDocuments(): List<MediaItem> {
        if (!hasAllFilesAccess()) return emptyList()
        val items = mutableListOf<MediaItem>()
        val selection = DOC_MIMES.joinToString(" OR ") { "${MediaStore.MediaColumns.MIME_TYPE}=?" }
        val args = DOC_MIMES.toTypedArray()
        for (volume in externalVolumeNames()) {
            val collection = filesUri(volume)
            resolver.query(collection, DOC_PROJECTION, selection, args, null)?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val mimeCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
                val sizeCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                val dateCol = c.getColumnIndex(MediaStore.MediaColumns.DATE_ADDED)
                while (c.moveToNext()) {
                    val name = c.getString(nameCol) ?: continue
                    if (!isDocumentName(name)) continue
                    val id = c.getLong(idCol)
                    items += MediaItem(
                        id = id,
                        displayName = name,
                        mimeType = c.getString(mimeCol),
                        sizeBytes = c.getLong(sizeCol).coerceAtLeast(0),
                        uri = ContentUris.withAppendedId(collection, id),
                        category = TransferCategory.DOCUMENTS,
                        dateAdded = dateCol.takeIf { it >= 0 }?.let { c.getLong(it) } ?: 0,
                    )
                }
            }
        }
        return items.sortedByDescending { it.sizeBytes }
    }

    private fun queryMediaAcrossVolumes(
        category: TransferCategory,
        selection: String? = null,
    ): List<MediaItem> {
        val result = mutableListOf<MediaItem>()
        for (volume in externalVolumeNames()) {
            val collection = when (category) {
                TransferCategory.IMAGE -> imageUri(volume)
                TransferCategory.VIDEO -> videoUri(volume)
                TransferCategory.AUDIO -> audioUri(volume)
                else -> filesUri(volume)
            }
            result += queryMedia(collection, category, selection = selection)
        }
        return result
    }

    private fun queryMedia(
        collection: Uri,
        category: TransferCategory,
        selection: String? = null,
        selectionArgs: Array<String>? = null,
        albumName: String? = null,
    ): List<MediaItem> {
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.MIME_TYPE,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.BUCKET_DISPLAY_NAME,
            MediaStore.MediaColumns.DATE_ADDED,
        )
        val items = mutableListOf<MediaItem>()
        resolver.query(collection, projection, selection, selectionArgs, null)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
            val bucketCol = cursor.getColumnIndex(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
            val dateCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_ADDED)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                items += MediaItem(
                    id = id,
                    displayName = cursor.getString(nameCol) ?: "file_$id",
                    mimeType = cursor.getString(mimeCol),
                    sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0),
                    uri = ContentUris.withAppendedId(collection, id),
                    category = category,
                    albumName = albumName ?: bucketCol.takeIf { it >= 0 }?.let { cursor.getString(it) },
                    dateAdded = dateCol.takeIf { it >= 0 }?.let { cursor.getLong(it) } ?: 0,
                )
            }
        }
        return items
    }

    fun countImages(): Long = count(MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
    fun countVideos(): Long = count(MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
    fun countAudio(): Long = count(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI)

    fun imagesStat(): CategoryStat = stat(MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
    fun videosStat(): CategoryStat = stat(MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
    fun audioStat(): CategoryStat = stat(
        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
        "${MediaStore.Audio.AudioColumns.IS_MUSIC} != 0",
    )

    /** Photo+video statistics (count and size) on a volume, or on all if [volume] is null. */
    fun imagesVideosStat(volume: String? = null): CategoryStat {
        val volumes = if (volume != null) listOf(volume) else externalVolumeNames()
        var count = 0L
        var totalSize = 0L
        for (v in volumes) {
            val img = stat(imageUri(v))
            val vid = stat(videoUri(v))
            count += img.count + vid.count
            totalSize += img.sizeBytes + vid.sizeBytes
        }
        return CategoryStat(count, totalSize)
    }

    // ---------------------------------------------------------- Contacts

    fun readContacts(): List<ContactDto> {
        val byId = LinkedHashMap<Long, MutableContact>()
        val projection = arrayOf(
            ContactsContract.Data.CONTACT_ID,
            ContactsContract.Data.DISPLAY_NAME,
            ContactsContract.Data.MIMETYPE,
            CommonDataKinds.Phone.NUMBER,
            CommonDataKinds.Phone.TYPE,
            CommonDataKinds.Email.ADDRESS,
            CommonDataKinds.Organization.COMPANY,
            CommonDataKinds.Note.NOTE,
        )
        resolver.query(ContactsContract.Data.CONTENT_URI, projection, null, null, null)?.use { c ->
            val idCol = c.getColumnIndexOrThrow(ContactsContract.Data.CONTACT_ID)
            val nameCol = c.getColumnIndexOrThrow(ContactsContract.Data.DISPLAY_NAME)
            val mimeCol = c.getColumnIndexOrThrow(ContactsContract.Data.MIMETYPE)
            val phoneCol = c.getColumnIndexOrThrow(CommonDataKinds.Phone.NUMBER)
            val phoneTypeCol = c.getColumnIndexOrThrow(CommonDataKinds.Phone.TYPE)
            val emailCol = c.getColumnIndexOrThrow(CommonDataKinds.Email.ADDRESS)
            val companyCol = c.getColumnIndexOrThrow(CommonDataKinds.Organization.COMPANY)
            val noteCol = c.getColumnIndexOrThrow(CommonDataKinds.Note.NOTE)

            while (c.moveToNext()) {
                val contactId = c.getLong(idCol)
                val mime = c.getString(mimeCol) ?: continue
                val contact = byId.getOrPut(contactId) { MutableContact(c.getString(nameCol) ?: "") }
                when (mime) {
                    CommonDataKinds.Phone.CONTENT_ITEM_TYPE -> {
                        val number = c.getString(phoneCol)?.trim().orEmpty()
                        if (number.isNotEmpty()) {
                            contact.phones += PhoneDto(c.getInt(phoneTypeCol), number)
                        }
                    }

                    CommonDataKinds.Email.CONTENT_ITEM_TYPE -> {
                        val email = c.getString(emailCol)?.trim().orEmpty()
                        if (email.isNotEmpty()) contact.emails += email
                    }

                    CommonDataKinds.Organization.CONTENT_ITEM_TYPE -> {
                        c.getString(companyCol)?.takeIf { it.isNotBlank() }?.let { contact.company = it }
                    }

                    CommonDataKinds.Note.CONTENT_ITEM_TYPE -> {
                        c.getString(noteCol)?.takeIf { it.isNotBlank() }?.let { contact.note = it }
                    }
                }
            }
        }
        return byId.values.map { it.toDto() }
    }

    fun countContacts(): Long =
        resolver.query(ContactsContract.Contacts.CONTENT_URI, arrayOf(ContactsContract.Contacts._ID), null, null, null)
            ?.use { it.count.toLong() } ?: 0

    // ------------------------------------------------------------------- SMS

    fun readSmsJson(): ByteArray {
        val array = JSONArray()
        val projection = arrayOf(
            Telephony.Sms._ID,
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE,
            Telephony.Sms.TYPE,
            Telephony.Sms.READ,
        )
        resolver.query(Telephony.Sms.CONTENT_URI, projection, null, null, "${Telephony.Sms.DATE} ASC")?.use { c ->
            val addressCol = c.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
            val bodyCol = c.getColumnIndexOrThrow(Telephony.Sms.BODY)
            val dateCol = c.getColumnIndexOrThrow(Telephony.Sms.DATE)
            val typeCol = c.getColumnIndexOrThrow(Telephony.Sms.TYPE)
            val readCol = c.getColumnIndexOrThrow(Telephony.Sms.READ)
            while (c.moveToNext()) {
                val obj = JSONObject()
                obj.put("address", c.getString(addressCol) ?: "")
                obj.put("body", c.getString(bodyCol) ?: "")
                obj.put("date", c.getLong(dateCol))
                obj.put("type", c.getInt(typeCol))
                obj.put("read", c.getInt(readCol))
                array.put(obj)
            }
        }
        return array.toString().toByteArray(Charsets.UTF_8)
    }

    fun countSms(): Long =
        resolver.query(Telephony.Sms.CONTENT_URI, arrayOf(Telephony.Sms._ID), null, null, null)
            ?.use { it.count.toLong() } ?: 0

    // --------------------------------------------------------- Call log

    fun readCallLogJson(): ByteArray {
        val array = JSONArray()
        val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.NUMBER,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION,
        )
        resolver.query(CallLog.Calls.CONTENT_URI, projection, null, null, "${CallLog.Calls.DATE} ASC")?.use { c ->
            val numberCol = c.getColumnIndexOrThrow(CallLog.Calls.NUMBER)
            val typeCol = c.getColumnIndexOrThrow(CallLog.Calls.TYPE)
            val dateCol = c.getColumnIndexOrThrow(CallLog.Calls.DATE)
            val durationCol = c.getColumnIndexOrThrow(CallLog.Calls.DURATION)
            while (c.moveToNext()) {
                val obj = JSONObject()
                obj.put("number", c.getString(numberCol) ?: "")
                obj.put("type", c.getInt(typeCol))
                obj.put("date", c.getLong(dateCol))
                obj.put("duration", c.getLong(durationCol))
                array.put(obj)
            }
        }
        return array.toString().toByteArray(Charsets.UTF_8)
    }

    fun countCalls(): Long =
        resolver.query(CallLog.Calls.CONTENT_URI, arrayOf(CallLog.Calls._ID), null, null, null)
            ?.use { it.count.toLong() } ?: 0

    // ---------------------------------------------- Contacts serialization

    fun serializeContacts(contacts: List<ContactDto>): ByteArray {
        val array = JSONArray()
        contacts.forEach { c ->
            val obj = JSONObject()
            obj.put("name", c.name)
            val phones = JSONArray()
            c.phones.forEach { p ->
                phones.put(JSONObject().put("type", p.type).put("number", p.number))
            }
            obj.put("phones", phones)
            val emails = JSONArray()
            c.emails.forEach { emails.put(it) }
            obj.put("emails", emails)
            obj.put("company", c.company ?: "")
            obj.put("note", c.note ?: "")
            array.put(obj)
        }
        return array.toString().toByteArray(Charsets.UTF_8)
    }

    // ---------------------------------------------------------------- Helpers

    private fun count(uri: Uri): Long =
        resolver.query(uri, arrayOf(MediaStore.MediaColumns._ID), null, null, null)
            ?.use { it.count.toLong() } ?: 0

    private fun stat(uri: Uri, selection: String? = null): CategoryStat {
        var count = 0L
        var totalSize = 0L
        resolver.query(uri, arrayOf(MediaStore.MediaColumns.SIZE), selection, null, null)?.use { c ->
            val sizeCol = c.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
            while (c.moveToNext()) {
                count++
                totalSize += c.getLong(sizeCol).coerceAtLeast(0)
            }
        }
        return CategoryStat(count, totalSize)
    }

    private class MutableContact(val name: String) {
        val phones = mutableListOf<PhoneDto>()
        val emails = mutableListOf<String>()
        var company: String? = null
        var note: String? = null

        fun toDto(): ContactDto =
            ContactDto(name, phones.toList(), emails.toList(), company, note)
    }

    companion object {
        const val PRIMARY_VOLUME_NAME = "external_primary"
        private const val LEGACY_VOLUME_NAME = "external"

        private val DOC_PROJECTION = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.MIME_TYPE,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_ADDED,
        )

        private val DOC_MIMES = listOf(
            "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.ms-excel",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
            "application/vnd.ms-powerpoint",
            "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            "text/plain",
            "text/csv",
            "text/markdown",
            "text/html",
            "application/rtf",
            "application/epub+zip",
            "application/vnd.oasis.opendocument.text",
            "application/vnd.oasis.opendocument.spreadsheet",
            "application/vnd.oasis.opendocument.presentation",
        )

        private val DOC_EXTS = setOf(
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
            "txt", "md", "csv", "rtf", "epub", "odt", "ods", "odp", "html",
        )

        private fun isDocumentName(name: String): Boolean =
            name.substringAfterLast('.', "").lowercase() in DOC_EXTS
    }
}
