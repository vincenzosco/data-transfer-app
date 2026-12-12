package com.vincenzo.copiadati.data

import android.content.ContentProviderOperation
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds
import android.provider.MediaStore
import com.vincenzo.copiadati.ui.Strings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.io.InputStream

/**
 * Writes the content received from the other phone onto this device.
 */
class ContentImporters(
    private val context: Context,
    private val database: ReceivedDatabase,
    private val strings: () -> Strings,
) {

    private val resolver get() = context.contentResolver

    /** Saves a media file into the MediaStore (Gallery / Music). Returns the created Uri. */
    suspend fun saveMedia(
        category: TransferCategory,
        displayName: String,
        mimeType: String?,
        input: InputStream,
    ): Uri? = withContext(Dispatchers.IO) {
        val collection = when (category) {
            TransferCategory.IMAGE -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Images.Media.getContentUri(ContentRepositories.PRIMARY_VOLUME_NAME)
            } else {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }
            TransferCategory.VIDEO -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Video.Media.getContentUri(ContentRepositories.PRIMARY_VOLUME_NAME)
            } else {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            }
            TransferCategory.AUDIO -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Audio.Media.getContentUri(ContentRepositories.PRIMARY_VOLUME_NAME)
            } else {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }
            TransferCategory.DOCUMENTS -> MediaStore.Files.getContentUri(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ContentRepositories.PRIMARY_VOLUME_NAME
                } else {
                    "external"
                },
            )
            else -> return@withContext null
        }
        val relativePath = when (category) {
            TransferCategory.IMAGE -> "Pictures/CopiaDati/"
            TransferCategory.VIDEO -> "Movies/CopiaDati/"
            TransferCategory.AUDIO -> "Music/CopiaDati/"
            TransferCategory.DOCUMENTS -> "Documents/CopiaDati/"
            else -> ""
        }
        val safeName = displayName.replace(Regex("[/\\\\:*?\"<>|]"), "_")
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, safeName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType ?: "application/octet-stream")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            } else {
                val legacyDirectory = relativePath.substringBefore('/')
                val directory = File(
                    Environment.getExternalStoragePublicDirectory(legacyDirectory),
                    "CopiaDati",
                )
                if (!directory.exists() && !directory.mkdirs()) {
                    throw IllegalStateException(strings().writeStreamFailed)
                }
                put(MediaStore.MediaColumns.DATA, File(directory, safeName).absolutePath)
            }
        }
        val uri = resolver.insert(collection, values) ?: return@withContext null
        try {
            resolver.openOutputStream(uri)?.use { out ->
                input.copyTo(out, 256 * 1024)
            } ?: throw IllegalStateException(strings().writeStreamFailed)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
                resolver.update(uri, done, null, null)
            }
            uri
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
    }

    /** Imports the contacts (JSON) into the device address book. Returns the number created. */
    suspend fun importContacts(jsonBytes: ByteArray): Int = withContext(Dispatchers.IO) {
        val array = JSONArray(String(jsonBytes, Charsets.UTF_8))
        var imported = 0
        val ops = ArrayList<ContentProviderOperation>(64)

        fun flush() {
            if (ops.isNotEmpty()) {
                resolver.applyBatch(ContactsContract.AUTHORITY, ops)
                ops.clear()
            }
        }

        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            ops += ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
                .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
                .build()

            ops += dataOp(
                0,
                CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE,
                CommonDataKinds.StructuredName.DISPLAY_NAME to obj.optString("name"),
            )

            val phones = obj.optJSONArray("phones")
            if (phones != null) {
                for (p in 0 until phones.length()) {
                    val phone = phones.getJSONObject(p)
                    ops += dataOp(
                        0,
                        CommonDataKinds.Phone.CONTENT_ITEM_TYPE,
                        CommonDataKinds.Phone.NUMBER to phone.optString("number"),
                        CommonDataKinds.Phone.TYPE to phone.optInt("type", CommonDataKinds.Phone.TYPE_MOBILE),
                    )
                }
            }

            val emails = obj.optJSONArray("emails")
            if (emails != null) {
                for (e in 0 until emails.length()) {
                    ops += dataOp(
                        0,
                        CommonDataKinds.Email.CONTENT_ITEM_TYPE,
                        CommonDataKinds.Email.ADDRESS to emails.optString(e),
                    )
                }
            }

            obj.optString("company").takeIf { it.isNotBlank() }?.let {
                ops += dataOp(
                    0,
                    CommonDataKinds.Organization.CONTENT_ITEM_TYPE,
                    CommonDataKinds.Organization.COMPANY to it,
                )
            }

            obj.optString("note").takeIf { it.isNotBlank() }?.let {
                ops += dataOp(
                    0,
                    CommonDataKinds.Note.CONTENT_ITEM_TYPE,
                    CommonDataKinds.Note.NOTE to it,
                )
            }

            imported++
            if (ops.size >= 80) flush()
        }
        flush()
        imported
    }

    /** Saves the received SMS (JSON) into the app database. */
    suspend fun importSms(jsonBytes: ByteArray): Int {
        val array = JSONArray(String(jsonBytes, Charsets.UTF_8))
        val list = ArrayList<ReceivedSmsEntity>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            list += ReceivedSmsEntity(
                address = obj.optString("address"),
                body = obj.optString("body"),
                date = obj.optLong("date"),
                type = obj.optInt("type"),
            )
        }
        if (list.isNotEmpty()) database.dao().insertSmsAll(list)
        return list.size
    }

    /** Saves the received call log (JSON) into the app database. */
    suspend fun importCalls(jsonBytes: ByteArray): Int {
        val array = JSONArray(String(jsonBytes, Charsets.UTF_8))
        val list = ArrayList<ReceivedCallEntity>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            list += ReceivedCallEntity(
                number = obj.optString("number"),
                type = obj.optInt("type"),
                date = obj.optLong("date"),
                durationSeconds = obj.optLong("duration"),
            )
        }
        if (list.isNotEmpty()) database.dao().insertCallsAll(list)
        return list.size
    }

    private fun dataOp(
        rawContactBackRef: Int,
        mimeType: String,
        vararg values: Pair<String, Any?>,
    ): ContentProviderOperation {
        val builder = ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
            .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, rawContactBackRef)
            .withValue(ContactsContract.Data.MIMETYPE, mimeType)
        for ((key, value) in values) {
            if (value != null) builder.withValue(key, value)
        }
        return builder.build()
    }
}
