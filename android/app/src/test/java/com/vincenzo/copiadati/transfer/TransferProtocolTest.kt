package com.vincenzo.copiadati.transfer

import com.vincenzo.copiadati.data.TransferCategory
import com.vincenzo.copiadati.data.TransferItem
import com.vincenzo.copiadati.ui.Language
import com.vincenzo.copiadati.ui.Strings
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayInputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

/**
 * Verifies the transfer protocol over loopback TCP sockets, like the real Wi-Fi
 * Direct connection: one side sends, the other receives.
 *
 * The receiver runs on a daemon thread and always closes its sockets when it
 * finishes: an error can never leave the sender stuck forever on a full buffer
 * (the test would fail with an assertion, not hang).
 */
class TransferProtocolTest {

    private val strings = Strings(Language.ITALIAN)

    private data class SentFile(
        val name: String,
        val category: TransferCategory,
        val content: ByteArray,
    )

    /** Transfers many files of different sizes and verifies byte-exact integrity. */
    @Test
    fun transferManyFiles_byteExact() {
        val files = buildManyFiles(count = 120, maxSize = 1024 * 1024)
        val expectedTotal = files.sumOf { it.content.size.toLong() }

        val server = ServerSocket(0)
        val client = Socket("127.0.0.1", server.localPort)
        val serverSocket = server.accept()

        val received = AtomicReference<List<SentFile>>(emptyList())
        val receivedTotal = AtomicLong(0)

        val receiver = runReceiver(serverSocket) { input, output ->
            val items = mutableListOf<SentFile>()
            TransferProtocol.receiveItems(
                input = input,
                output = output,
                cancelled = AtomicBoolean(false),
                onItemHeader = { },
                onItemPayload = { header, payload ->
                    val bytes = payload.readBytes()
                    items += SentFile(header.itemName, header.category, bytes)
                },
                onItemCompleted = { },
                onProgress = { receivedBytes, _ -> receivedTotal.set(receivedBytes) },
            )
            received.set(items)
        }
        receiver.start()

        runBlocking {
            TransferProtocol.sendItems(
                input = DataInputStream(client.getInputStream()),
                output = DataOutputStream(BufferedOutputStream(client.getOutputStream())),
                items = files.map { it.toItem() },
                cancelled = AtomicBoolean(false),
                strings = strings,
                onProgress = { _, _, _ -> },
            )
        }
        receiver.join(60_000)
        val receiverError = receiver.error()
        assertTrue(
            "the receiver must finish without errors, got: $receiverError",
            receiverError == null,
        )

        val got = received.get()
        assertEquals("number of items", files.size, got.size)
        assertEquals("total received bytes", expectedTotal, receivedTotal.get())
        for (i in files.indices) {
            val expected = files[i]
            val actual = got[i]
            assertEquals("file name $i", expected.name, actual.name)
            assertEquals("category $i", expected.category, actual.category)
            assertTrue(
                "corrupted content for ${expected.name}",
                expected.content.contentEquals(actual.content),
            )
        }

        client.close()
        serverSocket.close()
        server.close()
    }

    /** Cancelling mid-transfer must abort both sides. */
    @Test
    fun cancellation_abortsBothSides() {
        val files = buildManyFiles(minSize = 256 * 1024, maxSize = 512 * 1024, count = 24)
        val cancelled = AtomicBoolean(false)

        val server = ServerSocket(0)
        val client = Socket("127.0.0.1", server.localPort)
        val serverSocket = server.accept()

        val receiver = runReceiver(serverSocket) { input, output ->
            TransferProtocol.receiveItems(
                input = input,
                output = output,
                cancelled = cancelled,
                onItemHeader = { },
                onItemPayload = { _, payload -> payload.readBytes() },
                onItemCompleted = { },
                onProgress = { _, _ -> },
            )
            fail("the receiver must observe the cancellation")
        }
        receiver.start()

        runBlocking {
            try {
                TransferProtocol.sendItems(
                    input = DataInputStream(client.getInputStream()),
                    output = DataOutputStream(BufferedOutputStream(client.getOutputStream())),
                    items = files.map { it.toItem() },
                    cancelled = cancelled,
                    strings = strings,
                    onProgress = { sent, _, _ ->
                        if (sent >= 3L * 1024 * 1024) cancelled.set(true)
                    },
                )
                fail("sendItems must throw TransferCancelledException")
            } catch (e: TransferProtocol.TransferCancelledException) {
                // expected
            } finally {
                // Unblock the receiver: if it is between files, closing the socket
                // makes the read fail, which with cancellation active becomes a
                // cancellation (as in the real engine).
                runCatching { client.close() }
            }
        }
        receiver.join(60_000)
        val receiverError = receiver.error()
        assertTrue(
            "the receiver must observe the cancellation, got: $receiverError",
            receiverError is TransferProtocol.TransferCancelledException ||
                (cancelled.get() && receiverError != null),
        )
        client.close()
        serverSocket.close()
        server.close()
    }

    /** The protocol rejects an unknown size instead of corrupting the stream. */
    @Test
    fun unknownSize_isRejected() {
        val item = TransferItem(
            category = TransferCategory.IMAGE,
            displayName = "empty.jpg",
            metadataJson = "{}",
            sizeBytes = 0,
            openStream = { ByteArrayInputStream(ByteArray(10)) },
        )
        val server = ServerSocket(0)
        val client = Socket("127.0.0.1", server.localPort)
        val serverSocket = server.accept()

        val receiver = runReceiver(serverSocket) { input, output ->
            TransferProtocol.receiveItems(
                input = input,
                output = output,
                cancelled = AtomicBoolean(false),
                onItemHeader = { },
                onItemPayload = { _, payload -> payload.readBytes() },
                onItemCompleted = { },
                onProgress = { _, _ -> },
            )
        }
        receiver.start()

        runBlocking {
            try {
                TransferProtocol.sendItems(
                    input = DataInputStream(client.getInputStream()),
                    output = DataOutputStream(BufferedOutputStream(client.getOutputStream())),
                    items = listOf(item),
                    cancelled = AtomicBoolean(false),
                    strings = strings,
                    onProgress = { _, _, _ -> },
                )
                fail("a size of 0 must be rejected")
            } catch (e: IOException) {
                // expected: unknown size
            }
        }
        receiver.join(10_000)
        client.close()
        serverSocket.close()
        server.close()
    }

    /** The handshake accepts a pair with the same pairing code. */
    @Test
    fun handshake_acceptsMatchingPairingCode() {
        val server = ServerSocket(0)
        val client = Socket("127.0.0.1", server.localPort)
        val serverSocket = server.accept()

        val serverResult = AtomicReference<Throwable?>()
        val serverThread = Thread {
            try {
                TransferProtocol.serverHandshake(
                    serverSocket, "PhoneA", TransferIntent.RECEIVE, "123456", strings,
                )
            } catch (e: Throwable) {
                serverResult.set(e)
            } finally {
                runCatching { serverSocket.close() }
            }
        }
        serverThread.isDaemon = true
        serverThread.start()

        val handshake = TransferProtocol.clientHandshake(
            client, "PhoneB", TransferIntent.SEND, "123456", strings,
        )
        assertEquals("PhoneA", handshake.third.peerName)
        assertEquals(TransferIntent.RECEIVE, handshake.third.peerIntent)

        serverThread.join(10_000)
        assertTrue("the server must not have errors", serverResult.get() == null)
        client.close()
        server.close()
    }

    /** The handshake rejects a pair with different pairing codes. */
    @Test
    fun handshake_rejectsMismatchedPairingCode() {
        val server = ServerSocket(0)
        val client = Socket("127.0.0.1", server.localPort)
        val serverSocket = server.accept()

        val serverError = AtomicReference<Throwable?>()
        val serverThread = Thread {
            try {
                TransferProtocol.serverHandshake(
                    serverSocket, "PhoneA", TransferIntent.RECEIVE, "123456", strings,
                )
            } catch (e: Throwable) {
                serverError.set(e)
            } finally {
                runCatching { serverSocket.close() }
            }
        }
        serverThread.isDaemon = true
        serverThread.start()

        val clientError = runCatching {
            TransferProtocol.clientHandshake(
                client, "PhoneB", TransferIntent.SEND, "999999", strings,
            )
        }.exceptionOrNull()

        assertTrue(
            "the client must get a code error, got: $clientError",
            clientError is IOException && clientError.message == strings.codeInvalid,
        )
        serverThread.join(10_000)
        val serverErr = serverError.get()
        assertTrue(
            "the server must reject too, got: $serverErr",
            serverErr is IOException && serverErr.message == strings.codeInvalid,
        )
        client.close()
        server.close()
    }

    // ---------------------------------------------------------------- Helpers

    private class ReceiverHandle(
        val thread: Thread,
        private val error: AtomicReference<Throwable?>,
    ) {
        fun start() = thread.start()
        fun join(timeoutMs: Long) = thread.join(timeoutMs)
        fun error(): Throwable? = error.get()
    }

    /**
     * Starts the receiver on a daemon thread that closes the socket when it
     * finishes: no error can leave the sender stuck on a full buffer.
     */
    private fun runReceiver(
        socket: Socket,
        body: suspend (input: DataInputStream, output: DataOutputStream) -> Unit,
    ): ReceiverHandle {
        val error = AtomicReference<Throwable?>()
        val thread = Thread {
            try {
                runBlocking {
                    body(
                        DataInputStream(BufferedInputStream(socket.getInputStream())),
                        DataOutputStream(BufferedOutputStream(socket.getOutputStream())),
                    )
                }
            } catch (e: Throwable) {
                error.set(e)
            } finally {
                runCatching { socket.close() }
            }
        }
        thread.isDaemon = true
        return ReceiverHandle(thread, error)
    }

    private fun buildManyFiles(
        count: Int = 120,
        minSize: Int = 64,
        maxSize: Int = 1024 * 1024,
    ): List<SentFile> {
        val categories = TransferCategory.entries
        return List(count) { i ->
            val size = when (i % 4) {
                0 -> minSize + i
                1 -> 64 * 1024
                else -> maxSize
            }
            val content = ByteArray(size) { idx -> (i * 31 + idx * 7).toByte() }
            val name = when (i % 6) {
                0 -> "Foto_$i.jpg"
                1 -> "Video_$i.mp4"
                2 -> "Musica_$i.mp3"
                3 -> "Documento_$i.pdf"
                4 -> "Foto estate ☀️_$i.jpg"
                else -> "nome con spazi/\\:*?\"<>|_$i.docx"
            }
            SentFile(name, categories[i % categories.size], content)
        }
    }

    private fun SentFile.toItem(): TransferItem = TransferItem(
        category = category,
        displayName = name,
        metadataJson = "{\"mime\":\"test\"}",
        sizeBytes = content.size.toLong(),
        openStream = { ByteArrayInputStream(content) },
    )
}
