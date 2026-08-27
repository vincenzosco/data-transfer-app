package com.vincenzo.copiadati.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.LruCache
import android.util.Size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Carica le miniature di foto e video tramite [android.content.ContentResolver.loadThumbnail]
 * (usando la cache di sistema del MediaStore) con una cache LRU in memoria: scorrere la
 * lista avanti e indietro non ricarica le stesse immagini.
 */
class ThumbnailLoader(context: Context) {

    private val resolver = context.applicationContext.contentResolver

    private val cache = object : LruCache<String, Bitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    /** Returns the item's thumbnail, or null if unavailable. Call from a coroutine. */
    suspend fun load(uri: Uri): Bitmap? {
        val key = uri.toString()
        cache.get(key)?.let { return it }
        val bitmap = withContext(Dispatchers.IO) {
            try {
                resolver.loadThumbnail(uri, THUMB_SIZE, null)
            } catch (e: Exception) {
                null
            }
        }
        if (bitmap != null) cache.put(key, bitmap)
        return bitmap
    }

    companion object {
        private val THUMB_SIZE = Size(256, 256)
        private const val MAX_CACHE_BYTES = 8 * 1024 * 1024
    }
}
