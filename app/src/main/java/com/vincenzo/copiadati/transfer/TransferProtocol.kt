package com.vincenzo.copiadati.transfer

import com.vincenzo.copiadati.data.TransferCategory
import com.vincenzo.copiadati.data.TransferItem
import com.vincenzo.copiadati.ui.Strings
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Binary protocol over a TCP socket:
 *
 * Handshake (the client speaks first):
 *   client -> "CD1-HELLO" + device name + intent + pairing code
 *   server -> "CD1-OK"    + device name + intent + pairing code
 *
 * The pairing code is the one shown by the receiver and entered or scanned by
 * the sender: each side checks that the other's code matches its own, so an
 * unpaired couple is rejected.
 *
 * Then a stream of items:
 *   int        number of items
 *   for each item:
 *     byte     category
 *     UTF      file name
 *     UTF      JSON metadata (e.g. mime)
 *     long     payload size
 *     payload  raw size bytes
 *
 * Closing: the sender writes "CD1-DONE".
 */
object TransferProtocol {

    const val PORT = 42108

    /** Port used by the Wi-Fi network fallback (mDNS), kept separate from the Wi-Fi Direct port. */
    const val NETWORK_PORT = 42109
    private const val BUF_SIZE = 256 * 1024

    /** Progress of a single item. */
    data class ItemProgress(
        val itemName: String,
        val category: TransferCategory,
        val metadataJson: String,
        val sizeBytes: Long,
    )

    /** Handshake result: name and intent of the other device. */
    data class Handshake(val peerName: String, val peerIntent: TransferIntent)

    class TransferCancelledException : IOException("Transfer cancelled")

    // ----------------------------------------------------------------- Handshake

    /** Server side: reads the greeting, checks intents and code, replies. */
    fun serverHandshake(
        socket: Socket,
        myName: String,
        myIntent: TransferIntent,
        myCode: String,
        strings: Strings,
    ): Triple<DataInputStream, DataOutputStream, Handshake> {
        val input = DataInputStream(BufferedInputStream(socket.getInputStream(), BUF_SIZE))
        val output = DataOutputStream(BufferedOutputStream(socket.getOutputStream(), BUF_SIZE))
        val hello = input.readUTF()
        val peerName = input.readUTF()
        val peerIntent = TransferIntent.valueOf(input.readUTF())
        val peerCode = input.readUTF()
        if (hello != "CD1-HELLO") throw IOException(strings.invalidHandshake)
        val mismatch = mismatchMessage(myIntent, peerIntent, strings)
        if (mismatch != null) {
            runCatching {
                output.writeUTF("CD1-ERR")
                output.writeUTF(mismatch)
                output.flush()
            }
            throw IOException(mismatch)
        }
        codeMismatch(myCode, peerCode, strings)?.let { error ->
            runCatching {
                output.writeUTF("CD1-ERR")
                output.writeUTF(error)
                output.flush()
            }
            throw IOException(error)
        }
        output.writeUTF("CD1-OK")
        output.writeUTF(myName)
        output.writeUTF(myIntent.name)
        output.writeUTF(myCode)
        output.flush()
        return Triple(input, output, Handshake(peerName, peerIntent))
    }

    /** Client side: sends the greeting, checks intents and code, reads the reply. */
    fun clientHandshake(
        socket: Socket,
        myName: String,
        myIntent: TransferIntent,
        myCode: String,
        strings: Strings,
    ): Triple<DataOutputStream, DataInputStream, Handshake> {
        val output = DataOutputStream(BufferedOutputStream(socket.getOutputStream(), BUF_SIZE))
        val input = DataInputStream(BufferedInputStream(socket.getInputStream(), BUF_SIZE))
        output.writeUTF("CD1-HELLO")
        output.writeUTF(myName)
        output.writeUTF(myIntent.name)
        output.writeUTF(myCode)
        output.flush()
        val resp = input.readUTF()
        if (resp == "CD1-ERR") {
            throw IOException(input.readUTF())
        }
        if (resp != "CD1-OK") throw IOException(strings.invalidHandshake)
        val peerName = input.readUTF()
        val peerIntent = TransferIntent.valueOf(input.readUTF())
        val peerCode = input.readUTF()
        val mismatch = mismatchMessage(myIntent, peerIntent, strings)
        if (mismatch != null) throw IOException(mismatch)
        codeMismatch(myCode, peerCode, strings)?.let { throw IOException(it) }
        return Triple(output, input, Handshake(peerName, peerIntent))
    }

    private fun mismatchMessage(myIntent: TransferIntent, peerIntent: TransferIntent, strings: Strings): String? =
        when {
            myIntent == peerIntent && myIntent == TransferIntent.SEND -> strings.bothSending
            myIntent == peerIntent && myIntent == TransferIntent.RECEIVE -> strings.bothWaiting
            else -> null
        }

    /**
     * The pairing code must match on both sides: the sender enters (or scans)
     * the one shown by the receiver.
     */
    private fun codeMismatch(myCode: String, peerCode: String, strings: Strings): String? = when {
        myCode.isBlank() -> strings.myCodeMissing
        peerCode.isBlank() -> strings.peerCodeMissing
        myCode != peerCode -> strings.codeInvalid
        else -> null
    }

    // ------------------------------------------------------------------- Invio

    suspend fun sendItems(
        input: DataInputStream,
        output: DataOutputStream,
        items: List<TransferItem>,
        cancelled: AtomicBoolean,
        strings: Strings,
        onProgress: (sentBytes: Long, totalBytes: Long, itemName: String) -> Unit,
    ) {
        val total = items.sumOf { it.sizeBytes }
        output.writeInt(items.size)
        output.flush()

        var sent = 0L
        var lastReported = 0L
        for (item in items) {
            checkCancelled(cancelled)
            // The receiver reads exactly sizeBytes: an unknown size (0) would
            // misalign the stream and corrupt the following items.
            if (item.sizeBytes <= 0) {
                throw IOException(strings.unknownSize(item.displayName))
            }
            output.writeByte(item.category.code)
            output.writeUTF(item.displayName)
            output.writeUTF(item.metadataJson)
            output.writeLong(item.sizeBytes)
            output.flush()

            item.openStream().use { stream ->
                copyWithCancellation(
                    input = stream,
                    output = output,
                    total = item.sizeBytes,
                    cancelled = cancelled,
                    strings = strings,
                ) { copied ->
                    sent += copied
                    if (sent - lastReported >= REPORT_EVERY_BYTES) {
                        lastReported = sent
                        onProgress(sent, total, item.displayName)
                    }
                }
            }
            onProgress(sent, total, item.displayName)
        }
        output.flush()
        output.writeUTF("CD1-DONE")
        output.flush()
        // Wait for the receiver's ack for a clean close. Not critical:
        // the data is already sent, so a missing ack (e.g. the connection was
        // closed by the receiver right after the copy) must not become an error.
        runCatching {
            val ack = input.readUTF()
            if (ack != "CD1-DONE") throw IOException("Invalid ACK")
        }
        // But if the user cancelled while the ack was in flight, honour it.
        if (cancelled.get()) throw TransferCancelledException()
    }

    // ---------------------------------------------------------------- Ricezione

    suspend fun receiveItems(
        input: DataInputStream,
        output: DataOutputStream,
        cancelled: AtomicBoolean,
        onItemHeader: (ItemProgress) -> Unit,
        onItemPayload: suspend (ItemProgress, InputStream) -> Unit,
        onItemCompleted: (ItemProgress) -> Unit,
        onProgress: (receivedBytes: Long, totalExpected: Long) -> Unit,
    ) {
        val count = input.readInt()
        var totalExpected = 0L
        var received = 0L
        var lastReported = 0L

        for (i in 0 until count) {
            checkCancelled(cancelled)
            val category = TransferCategory.fromCode(input.readByte().toInt())
            val name = input.readUTF()
            val metadata = input.readUTF()
            val size = input.readLong().coerceAtLeast(0)
            totalExpected += size
            val header = ItemProgress(name, category, metadata, size)

            onItemHeader(header)
            val payloadInput = PayloadInputStream(input, size, cancelled) { n ->
                received += n
                if (received - lastReported >= REPORT_EVERY_BYTES) {
                    lastReported = received
                    onProgress(received, totalExpected)
                }
            }
            onItemPayload(header, payloadInput)
            // The sink consumes the whole payload; make sure it was all read.
            payloadInput.drain()
            onProgress(received, totalExpected)
            onItemCompleted(header)
        }
        // The final ack is only a courtesy to the sender: if it fails (e.g. the
        // sender closes right after the last file) the data is already saved.
        runCatching {
            output.writeUTF("CD1-DONE")
            output.flush()
        }
    }

    // ---------------------------------------------------------------- Helpers

    /**
     * Stream that wraps exactly `size` bytes of the socket: it reads up to
     * `size` bytes and then behaves like EOF, so the receiving sink can copy
     * without knowing the length.
     */
    private class PayloadInputStream(
        private val input: DataInputStream,
        private val size: Long,
        private val cancelled: AtomicBoolean,
        private val onBytesRead: (Long) -> Unit,
    ) : InputStream() {

        private var remaining = size

        override fun read(): Int {
            if (remaining <= 0) return -1
            val b = input.read()
            if (b >= 0) {
                remaining--
                checkCancelled(cancelled)
                onBytesRead(1)
            }
            return b
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (remaining <= 0) return -1
            if (len == 0) return 0
            val toRead = minOf(len.toLong(), remaining).toInt()
            val n = input.read(b, off, toRead)
            if (n > 0) {
                remaining -= n
                checkCancelled(cancelled)
                onBytesRead(n.toLong())
            }
            return n
        }

        override fun available(): Int = minOf(remaining, Int.MAX_VALUE.toLong()).toInt()

        fun drain() {
            // If the sink did not consume everything, empty the socket.
            val buffer = ByteArray(BUF_SIZE)
            while (remaining > 0) {
                val n = read(buffer)
                if (n < 0) break
            }
        }
    }

    private suspend fun copyWithCancellation(
        input: InputStream,
        output: DataOutputStream,
        total: Long,
        cancelled: AtomicBoolean,
        strings: Strings,
        onChunk: (Long) -> Unit,
    ) {
        val buffer = ByteArray(BUF_SIZE)
        var copied = 0L
        if (total <= 0) {
            // Unknown size: copy until EOF.
            while (true) {
                checkCancelled(cancelled)
                val n = input.read(buffer)
                if (n < 0) break
                output.write(buffer, 0, n)
                copied += n
                onChunk(n.toLong())
            }
        } else {
            while (copied < total) {
                checkCancelled(cancelled)
                val toRead = minOf(BUF_SIZE.toLong(), total - copied).toInt()
                val n = input.read(buffer, 0, toRead)
                if (n < 0) throw IOException(strings.streamEndedEarly)
                output.write(buffer, 0, n)
                copied += n
                onChunk(n.toLong())
            }
        }
    }

    private fun checkCancelled(cancelled: AtomicBoolean) {
        if (cancelled.get()) throw TransferCancelledException()
    }

    private const val REPORT_EVERY_BYTES = 512 * 1024L
}
