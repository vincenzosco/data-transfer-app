package com.vincenzo.copiadati.transfer

import com.vincenzo.copiadati.data.TransferCategory
import com.vincenzo.copiadati.data.TransferItem
import com.vincenzo.copiadati.ui.Strings
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.Socket
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Binary protocol over a TCP socket.
 *
 * Handshake (version 2, the client speaks first):
 *   client -> "CD2-HELLO" + device name + intent + ephemeral ECDH public key
 *   server -> "CD2-OK"    + device name + intent + ephemeral ECDH public key
 *                          + key-confirmation tag bound to the pairing code
 *   client -> "CD2-AUTH"  + its key-confirmation tag
 *   server -> "CD2-AUTH-OK"
 *
 * Both sides derive per-direction AES-256-GCM keys from the ECDH shared secret,
 * the full handshake transcript and the pairing code (HKDF-SHA256). The pairing
 * code is never sent over the wire; a peer that does not know it cannot produce
 * the confirmation tags. Every subsequent byte travels inside authenticated
 * encrypted frames.
 *
 * Transfer (repeated after a reconnect with the same transfer id):
 *   sender   -> "CD2-PLAN" + transfer id + item count + item headers
 *   receiver -> "CD2-RESUME" + bytes already on disk for every item
 *   sender   -> remaining bytes of the non-completed items
 *   sender   -> "CD2-DONE"
 *   receiver -> "CD2-DONE"
 *
 * On reconnect the receiver reports the length of its partial files, so the
 * sender skips the bytes that already arrived and continues without starting
 * the file over.
 */
object TransferProtocol {

    const val PORT = 42108

    /** Port used by the Wi-Fi network fallback (mDNS), kept separate from the Wi-Fi Direct port. */
    const val NETWORK_PORT = 42109
    private const val BUF_SIZE = 256 * 1024
    private const val MAX_PLAN_ITEMS = 50_000
    private const val MAX_KEY_BYTES = 4_096
    private const val CONFIRM_BYTES = 32

    private const val MARKER_HELLO = "CD2-HELLO"
    private const val MARKER_OK = "CD2-OK"
    private const val MARKER_AUTH = "CD2-AUTH"
    private const val MARKER_AUTH_OK = "CD2-AUTH-OK"
    private const val MARKER_ERR = "CD2-ERR"
    private const val MARKER_PLAN = "CD2-PLAN"
    private const val MARKER_RESUME = "CD2-RESUME"
    private const val MARKER_DONE = "CD2-DONE"

    private const val ERROR_BOTH_SENDING = "BOTH_SENDING"
    private const val ERROR_BOTH_WAITING = "BOTH_WAITING"
    private const val ERROR_CODE_INVALID = "CODE_INVALID"
    private const val ERROR_CODE_MISSING = "CODE_MISSING"

    /** Progress of a single item. */
    data class ItemProgress(
        val itemName: String,
        val category: TransferCategory,
        val metadataJson: String,
        val sizeBytes: Long,
    )

    /** Handshake result: name and intent of the other device. */
    data class Handshake(val peerName: String, val peerIntent: TransferIntent)

    /** Complete list of items of one logical transfer, reused across reconnects. */
    data class TransferPlan(
        val transferId: String,
        val items: List<ItemProgress>,
    )

    class TransferCancelledException : IOException("Transfer cancelled")

    // ----------------------------------------------------------------- Handshake

    /** Server side: authenticates the client and returns encrypted streams. */
    fun serverHandshake(
        socket: Socket,
        myName: String,
        myIntent: TransferIntent,
        myCode: String,
        strings: Strings,
    ): Triple<DataInputStream, DataOutputStream, Handshake> {
        val rawInput = DataInputStream(BufferedInputStream(socket.getInputStream(), BUF_SIZE))
        val rawOutput = DataOutputStream(BufferedOutputStream(socket.getOutputStream(), BUF_SIZE))

        val hello = rawInput.readUTF()
        if (hello != MARKER_HELLO) throw IOException(strings.invalidHandshake)
        val peerName = rawInput.readUTF()
        val peerIntent = try {
            TransferIntent.valueOf(rawInput.readUTF())
        } catch (e: Exception) {
            throw IOException(strings.invalidHandshake)
        }
        val clientPubBytes = readBytes(rawInput)

        val mismatch = mismatchCode(myIntent, peerIntent)
        if (mismatch != null) {
            sendHandshakeError(rawOutput, mismatch)
            throw IOException(handshakeErrorMessage(mismatch, strings))
        }
        if (myCode.isBlank()) {
            sendHandshakeError(rawOutput, ERROR_CODE_MISSING)
            throw IOException(strings.myCodeMissing)
        }

        val serverKeys = try {
            SecureChannel.generateKeyPair()
        } catch (e: Exception) {
            throw IOException(strings.invalidHandshake, e)
        }
        val serverPubBytes = SecureChannel.encodePublicKey(serverKeys.public)
        val transcript = buildTranscript(
            clientName = peerName,
            clientIntent = peerIntent,
            clientPublicKey = clientPubBytes,
            serverName = myName,
            serverIntent = myIntent,
            serverPublicKey = serverPubBytes,
        )
        val keys = try {
            val clientPublicKey = SecureChannel.decodePublicKey(clientPubBytes)
            val shared = SecureChannel.sharedSecret(serverKeys.private, clientPublicKey)
            SecureChannel.deriveKeys(shared, transcript, myCode)
        } catch (e: Exception) {
            throw IOException(strings.invalidHandshake, e)
        }
        val serverConfirm = SecureChannel.confirmation(keys.serverConfirm, "server-confirm", transcript)

        rawOutput.writeUTF(MARKER_OK)
        rawOutput.writeUTF(myName)
        rawOutput.writeUTF(myIntent.name)
        writeBytes(rawOutput, serverPubBytes)
        writeBytes(rawOutput, serverConfirm)
        rawOutput.flush()

        val auth = rawInput.readUTF()
        if (auth == MARKER_ERR) {
            val code = rawInput.readUTF()
            throw IOException(handshakeErrorMessage(code, strings))
        }
        if (auth != MARKER_AUTH) throw IOException(strings.invalidHandshake)
        val clientConfirm = readBytes(rawInput)
        val expectedConfirm = SecureChannel.confirmation(keys.clientConfirm, "client-confirm", transcript)
        if (!MessageDigest.isEqual(expectedConfirm, clientConfirm)) {
            sendHandshakeError(rawOutput, ERROR_CODE_INVALID)
            throw IOException(strings.codeInvalid)
        }

        rawOutput.writeUTF(MARKER_AUTH_OK)
        rawOutput.flush()

        val secureInput = SecureChannel.DecryptingInputStream(rawInput, keys.clientToServer)
        val secureOutput = SecureChannel.EncryptingOutputStream(rawOutput, keys.serverToClient)
        return Triple(
            DataInputStream(BufferedInputStream(secureInput)),
            DataOutputStream(BufferedOutputStream(secureOutput)),
            Handshake(peerName, peerIntent),
        )
    }

    /** Client side: authenticates the server and returns encrypted streams. */
    fun clientHandshake(
        socket: Socket,
        myName: String,
        myIntent: TransferIntent,
        myCode: String,
        strings: Strings,
    ): Triple<DataOutputStream, DataInputStream, Handshake> {
        val rawOutput = DataOutputStream(BufferedOutputStream(socket.getOutputStream(), BUF_SIZE))
        val rawInput = DataInputStream(BufferedInputStream(socket.getInputStream(), BUF_SIZE))

        if (myCode.isBlank()) throw IOException(strings.myCodeMissing)
        val clientKeys = try {
            SecureChannel.generateKeyPair()
        } catch (e: Exception) {
            throw IOException(strings.invalidHandshake, e)
        }
        val clientPubBytes = SecureChannel.encodePublicKey(clientKeys.public)

        rawOutput.writeUTF(MARKER_HELLO)
        rawOutput.writeUTF(myName)
        rawOutput.writeUTF(myIntent.name)
        writeBytes(rawOutput, clientPubBytes)
        rawOutput.flush()

        val response = rawInput.readUTF()
        if (response == MARKER_ERR) {
            val code = rawInput.readUTF()
            throw IOException(handshakeErrorMessage(code, strings))
        }
        if (response != MARKER_OK) throw IOException(strings.invalidHandshake)

        val peerName = rawInput.readUTF()
        val peerIntent = try {
            TransferIntent.valueOf(rawInput.readUTF())
        } catch (e: Exception) {
            throw IOException(strings.invalidHandshake)
        }
        val serverPubBytes = readBytes(rawInput)
        val serverConfirm = readConfirmation(rawInput)

        val mismatch = mismatchCode(myIntent, peerIntent)
        if (mismatch != null) throw IOException(handshakeErrorMessage(mismatch, strings))

        val transcript = buildTranscript(
            clientName = myName,
            clientIntent = myIntent,
            clientPublicKey = clientPubBytes,
            serverName = peerName,
            serverIntent = peerIntent,
            serverPublicKey = serverPubBytes,
        )
        val keys = try {
            val serverPublicKey = SecureChannel.decodePublicKey(serverPubBytes)
            val shared = SecureChannel.sharedSecret(clientKeys.private, serverPublicKey)
            SecureChannel.deriveKeys(shared, transcript, myCode)
        } catch (e: Exception) {
            throw IOException(strings.invalidHandshake, e)
        }
        val expectedServerConfirm = SecureChannel.confirmation(keys.serverConfirm, "server-confirm", transcript)
        if (!MessageDigest.isEqual(expectedServerConfirm, serverConfirm)) {
            sendHandshakeError(rawOutput, ERROR_CODE_INVALID)
            throw IOException(strings.codeInvalid)
        }

        rawOutput.writeUTF(MARKER_AUTH)
        writeBytes(rawOutput, SecureChannel.confirmation(keys.clientConfirm, "client-confirm", transcript))
        rawOutput.flush()

        val authResponse = rawInput.readUTF()
        if (authResponse == MARKER_ERR) {
            val code = rawInput.readUTF()
            throw IOException(handshakeErrorMessage(code, strings))
        }
        if (authResponse != MARKER_AUTH_OK) throw IOException(strings.invalidHandshake)

        val secureOutput = SecureChannel.EncryptingOutputStream(rawOutput, keys.clientToServer)
        val secureInput = SecureChannel.DecryptingInputStream(rawInput, keys.serverToClient)
        return Triple(
            DataOutputStream(BufferedOutputStream(secureOutput)),
            DataInputStream(BufferedInputStream(secureInput)),
            Handshake(peerName, peerIntent),
        )
    }

    private fun mismatchCode(myIntent: TransferIntent, peerIntent: TransferIntent): String? =
        when {
            myIntent == peerIntent && myIntent == TransferIntent.SEND -> ERROR_BOTH_SENDING
            myIntent == peerIntent && myIntent == TransferIntent.RECEIVE -> ERROR_BOTH_WAITING
            else -> null
        }

    private fun handshakeErrorMessage(code: String, strings: Strings): String = when (code) {
        ERROR_BOTH_SENDING -> strings.bothSending
        ERROR_BOTH_WAITING -> strings.bothWaiting
        ERROR_CODE_INVALID -> strings.codeInvalid
        ERROR_CODE_MISSING -> strings.myCodeMissing
        else -> strings.invalidHandshake
    }

    private fun sendHandshakeError(output: DataOutputStream, code: String) {
        runCatching {
            output.writeUTF(MARKER_ERR)
            output.writeUTF(code)
            output.flush()
        }
    }

    private fun buildTranscript(
        clientName: String,
        clientIntent: TransferIntent,
        clientPublicKey: ByteArray,
        serverName: String,
        serverIntent: TransferIntent,
        serverPublicKey: ByteArray,
    ): ByteArray {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { out ->
            out.writeUTF("CopiaDati-CD2")
            out.writeUTF(clientName)
            out.writeUTF(clientIntent.name)
            writeBytes(out, clientPublicKey)
            out.writeUTF(serverName)
            out.writeUTF(serverIntent.name)
            writeBytes(out, serverPublicKey)
        }
        return bytes.toByteArray()
    }

    private fun writeBytes(output: DataOutputStream, bytes: ByteArray) {
        output.writeInt(bytes.size)
        output.write(bytes)
    }

    private fun readBytes(input: DataInputStream, maxBytes: Int = MAX_KEY_BYTES): ByteArray {
        val length = input.readInt()
        if (length !in 0..maxBytes) throw IOException("Invalid field length")
        val bytes = ByteArray(length)
        input.readFully(bytes)
        return bytes
    }

    private fun readConfirmation(input: DataInputStream): ByteArray {
        val bytes = readBytes(input, CONFIRM_BYTES)
        if (bytes.size != CONFIRM_BYTES) throw IOException("Invalid confirmation tag")
        return bytes
    }

    // ------------------------------------------------------------------- Invio

    suspend fun sendItems(
        input: DataInputStream,
        output: DataOutputStream,
        items: List<TransferItem>,
        transferId: String,
        cancelled: AtomicBoolean,
        strings: Strings,
        onProgress: (sentBytes: Long, totalBytes: Long, itemName: String) -> Unit,
        onActiveTransfer: () -> Unit = {},
    ) {
        if (items.size > MAX_PLAN_ITEMS) throw IOException(strings.invalidHandshake)
        for (item in items) {
            // The receiver reads exactly sizeBytes: an unknown size (0) would
            // misalign the stream and corrupt the following items.
            if (item.sizeBytes <= 0) {
                throw IOException(strings.unknownSize(item.displayName))
            }
        }
        val plan = TransferPlan(
            transferId = transferId,
            items = items.map {
                ItemProgress(it.displayName, it.category, it.metadataJson, it.sizeBytes)
            },
        )
        output.write(serializePlan(plan))
        output.flush()

        val resume = input.readUTF()
        if (resume != MARKER_RESUME) throw IOException(strings.invalidHandshake)
        val offsets = LongArray(items.size)
        for (i in items.indices) {
            val offset = input.readLong()
            if (offset < 0 || offset > items[i].sizeBytes) {
                throw IOException(strings.invalidHandshake)
            }
            offsets[i] = offset
        }
        onActiveTransfer()

        val total = items.sumOf { it.sizeBytes }
        var sent = offsets.sum()
        val firstIncomplete = items.indices.firstOrNull { offsets[it] < items[it].sizeBytes }
        val initialName = firstIncomplete?.let { items[it].displayName }
            ?: items.lastOrNull()?.displayName
            ?: ""
        onProgress(sent, total, initialName)
        var lastReported = sent

        for (i in items.indices) {
            checkCancelled(cancelled)
            val item = items[i]
            val offset = offsets[i]
            if (offset >= item.sizeBytes) continue
            val remaining = item.sizeBytes - offset

            item.openStream().use { stream ->
                if (offset > 0) skipFully(stream, offset, cancelled, strings)
                copyWithCancellation(
                    input = stream,
                    output = output,
                    total = remaining,
                    cancelled = cancelled,
                    strings = strings,
                ) { copied ->
                    sent += copied
                    if (sent - lastReported >= REPORT_EVERY_BYTES || sent == total) {
                        lastReported = sent
                        onProgress(sent, total, item.displayName)
                    }
                }
            }
            output.flush()
            if (sent > lastReported) {
                lastReported = sent
                onProgress(sent, total, item.displayName)
            }
        }
        output.writeUTF(MARKER_DONE)
        output.flush()
        val ack = input.readUTF()
        if (ack != MARKER_DONE) throw IOException("Invalid ACK")
        if (cancelled.get()) throw TransferCancelledException()
    }

    // ---------------------------------------------------------------- Ricezione

    suspend fun receiveItems(
        input: DataInputStream,
        output: DataOutputStream,
        cancelled: AtomicBoolean,
        checkpointStore: TransferCheckpointStore,
        strings: Strings,
        onItemReady: suspend (ItemProgress, File) -> Unit,
        onProgress: (receivedBytes: Long, totalExpected: Long, itemName: String) -> Unit,
        onActiveTransfer: () -> Unit = {},
    ) {
        val plan = readPlan(input, strings)
        val checkpoint = checkpointStore.begin(plan)
        val offsets = checkpoint.offsets

        output.writeUTF(MARKER_RESUME)
        for (offset in offsets) output.writeLong(offset)
        output.flush()
        onActiveTransfer()

        val total = plan.items.sumOf { it.sizeBytes }
        var received = offsets.sum()
        var lastReported = received
        val currentName = plan.items.indices.firstOrNull {
            offsets[it] < plan.items[it].sizeBytes || !checkpoint.isCompleted(it)
        }?.let { plan.items[it].itemName } ?: plan.items.lastOrNull()?.itemName ?: ""
        onProgress(received, total, currentName)

        for (i in plan.items.indices) {
            checkCancelled(cancelled)
            val header = plan.items[i]
            val size = header.sizeBytes
            val offset = offsets[i]

            if (offset >= size && checkpoint.isCompleted(i)) continue

            if (offset < size) {
                val out = checkpoint.openPartForAppend(i, offset)
                var itemReceived = offset
                try {
                    val buffer = ByteArray(BUF_SIZE)
                    while (itemReceived < size) {
                        checkCancelled(cancelled)
                        val toRead = minOf(buffer.size.toLong(), size - itemReceived).toInt()
                        val n = input.read(buffer, 0, toRead)
                        if (n < 0) {
                            if (cancelled.get()) throw TransferCancelledException()
                            throw EOFException(strings.streamEndedEarly)
                        }
                        if (n == 0) continue
                        out.write(buffer, 0, n)
                        itemReceived += n
                        received += n
                        if (received - lastReported >= REPORT_EVERY_BYTES) {
                            lastReported = received
                            onProgress(received, total, header.itemName)
                        }
                    }
                    out.flush()
                } finally {
                    runCatching { out.close() }
                }
            }

            // The complete file is on disk: import it, then mark it done so a
            // later reconnect neither re-imports nor re-downloads it.
            if (!checkpoint.isCompleted(i)) {
                onItemReady(header, checkpoint.partFile(i))
                checkpoint.markCompleted(i)
            }
            onProgress(received, total, header.itemName)
        }

        val done = input.readUTF()
        if (done != MARKER_DONE) throw IOException(strings.invalidHandshake)
        output.writeUTF(MARKER_DONE)
        output.flush()
        checkCancelled(cancelled)
    }

    // ------------------------------------------------------------ Plan helpers

    /** Serializes the plan exactly as it travels on the wire (also stored on disk). */
    fun serializePlan(plan: TransferPlan): ByteArray {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { out ->
            out.writeUTF(MARKER_PLAN)
            out.writeUTF(plan.transferId)
            out.writeInt(plan.items.size)
            for (item in plan.items) {
                out.writeByte(item.category.code)
                out.writeUTF(item.itemName)
                out.writeUTF(item.metadataJson)
                out.writeLong(item.sizeBytes)
            }
        }
        return bytes.toByteArray()
    }

    private fun readPlan(input: DataInputStream, strings: Strings): TransferPlan {
        val marker = input.readUTF()
        if (marker != MARKER_PLAN) throw IOException(strings.invalidHandshake)
        val transferId = input.readUTF()
        if (transferId.isBlank()) throw IOException(strings.invalidHandshake)
        val count = input.readInt()
        if (count !in 1..MAX_PLAN_ITEMS) throw IOException(strings.invalidHandshake)
        val items = ArrayList<ItemProgress>(count)
        for (i in 0 until count) {
            val category = TransferCategory.fromCode(input.readByte().toInt())
            val name = input.readUTF()
            val metadata = input.readUTF()
            val size = input.readLong()
            if (size <= 0) throw IOException(strings.unknownSize(name))
            items += ItemProgress(name, category, metadata, size)
        }
        return TransferPlan(transferId, items)
    }

    // ---------------------------------------------------------------- Helpers

    private suspend fun skipFully(
        input: InputStream,
        bytes: Long,
        cancelled: AtomicBoolean,
        strings: Strings,
    ) {
        var remaining = bytes
        val buffer = ByteArray(minOf(BUF_SIZE.toLong(), maxOf(remaining, 1L)).toInt())
        while (remaining > 0) {
            checkCancelled(cancelled)
            val skipped = input.skip(remaining)
            if (skipped > 0) {
                remaining -= skipped
                continue
            }
            val toRead = minOf(buffer.size.toLong(), remaining).toInt()
            val n = input.read(buffer, 0, toRead)
            if (n < 0) throw IOException(strings.streamEndedEarly)
            remaining -= n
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
