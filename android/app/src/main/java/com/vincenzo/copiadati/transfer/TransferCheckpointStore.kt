package com.vincenzo.copiadati.transfer

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.security.MessageDigest

/**
 * Persists partial files so an interrupted transfer can resume from the last
 * byte actually written to disk. Each transfer gets its own directory keyed by
 * a hash of the transfer id; the receiver reports the length of its `.part`
 * files back to the sender on reconnect.
 */
class TransferCheckpointStore(private val rootDir: File) {

    /**
     * Loads (or creates) the checkpoint directory for [plan]. If a directory for
     * the same transfer id exists with a different plan it is discarded, so a
     * stale partial file can never be glued to different content.
     */
    fun begin(plan: TransferProtocol.TransferPlan): TransferCheckpoint {
        val dir = File(rootDir, sha256Hex(plan.transferId))
        val planBytes = TransferProtocol.serializePlan(plan)
        val planFile = File(dir, "plan.bin")

        if (dir.exists()) {
            val existingPlan = runCatching { planFile.readBytes() }.getOrNull()
            if (existingPlan == null || !existingPlan.contentEquals(planBytes)) {
                dir.deleteRecursively()
            }
        }
        if (!dir.exists() && !dir.mkdirs()) {
            throw IOException("Unable to create the resume directory")
        }
        if (!planFile.exists()) {
            val tmp = File(dir, "plan.tmp")
            tmp.writeBytes(planBytes)
            if (!tmp.renameTo(planFile)) {
                planFile.writeBytes(planBytes)
                tmp.delete()
            }
        }

        val offsets = LongArray(plan.items.size)
        for (i in plan.items.indices) {
            val size = plan.items[i].sizeBytes
            val done = File(dir, "$i.done")
            val part = File(dir, "$i.part")
            when {
                done.isFile -> {
                    offsets[i] = size
                    if (part.exists()) part.delete()
                }

                part.isFile -> {
                    val length = part.length()
                    if (length in 0..size) {
                        if (length > 0) {
                            RandomAccessFile(part, "rw").use { it.setLength(length) }
                        }
                        offsets[i] = length
                    } else {
                        part.delete()
                        offsets[i] = 0
                    }
                }

                else -> offsets[i] = 0
            }
        }
        return TransferCheckpoint(dir, plan, offsets)
    }

    /** Removes leftover directories from previous sessions (older than [maxAgeMs]). */
    fun cleanupStale(maxAgeMs: Long = STALE_MAX_AGE_MS) {
        val now = System.currentTimeMillis()
        rootDir.listFiles()?.forEach { dir ->
            if (now - dir.lastModified() > maxAgeMs) dir.deleteRecursively()
        }
    }

    /** Removes every checkpoint directory; used when a receive ends or is cancelled. */
    fun cleanupAll() {
        rootDir.listFiles()?.forEach { it.deleteRecursively() }
    }

    private fun sha256Hex(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it.toInt() and 0xFF) }
    }

    companion object {
        private const val STALE_MAX_AGE_MS = 24 * 60 * 60 * 1000L
    }
}

/** Active checkpoint for one transfer plan: offsets plus partial/done files. */
class TransferCheckpoint internal constructor(
    private val dir: File,
    val plan: TransferProtocol.TransferPlan,
    val offsets: LongArray,
) {

    fun partFile(index: Int): File = File(dir, "$index.part")

    private fun doneFile(index: Int): File = File(dir, "$index.done")

    fun isCompleted(index: Int): Boolean = doneFile(index).isFile

    /**
     * Opens the partial file positioned at [offset]. Returns an appending stream
     * when continuing an earlier attempt, or a fresh stream when starting over.
     */
    fun openPartForAppend(index: Int, offset: Long): FileOutputStream {
        val part = partFile(index)
        if (offset == 0L) return FileOutputStream(part, false)
        if (!part.isFile || part.length() != offset) {
            throw IOException("Partial file length changed unexpectedly")
        }
        return FileOutputStream(part, true)
    }

    /** Marks an item as fully received and imported (or recorded as failed). */
    fun markCompleted(index: Int) {
        val done = doneFile(index)
        if (!done.exists() && !done.createNewFile()) {
            throw IOException("Unable to mark item as completed")
        }
        partFile(index).delete()
        dir.setLastModified(System.currentTimeMillis())
    }
}
