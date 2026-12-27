package com.vincenzo.copiadati.transfer

import com.vincenzo.copiadati.data.TransferCategory
import com.vincenzo.copiadati.data.TransferItem
import com.vincenzo.copiadati.ui.Language
import com.vincenzo.copiadati.ui.Strings
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.FilterOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.ServerSocket
import java.net.Socket
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

/**
 * Verifies the v2 protocol end to end over loopback TCP sockets, including the
 * encrypted handshake, the encrypted payload and resuming after a dropped link.
 */
class TransferProtocolTest {

    private val strings = Strings(Language.ITALIAN)
    private val tempDirs = mutableListOf<File>()

    @After
    fun cleanupTempDirs() {
        tempDirs.forEach { it.deleteRecursively() }
    }

    private data class SentFile(
        val name: String,
        val category: TransferCategory,
        val content: ByteArray,
    )

    /** Transfers many files of different sizes and verifies byte-exact integrity. */
    @Test
    fun transferManyFiles_byteExact() {
        val files = buildManyFiles(count = 60, maxSize = 1024 * 1024)
        val expectedTotal = files.sumOf { it.content.size.toLong() }

        val pair = openSecurePair()
        val store = TransferCheckpointStore(newTempDir())
        val received = AtomicReference<List<SentFile>>(emptyList())
        val receivedTotal = AtomicLong(0)
        val receiverError = AtomicReference<Throwable?>()

        val receiverThread = Thread {
            try {
                runBlocking {
                    val items = mutableListOf<SentFile>()
                    TransferProtocol.receiveItems(
                        input = pair.receiverIn,
                        output = pair.receiverOut,
                        cancelled = AtomicBoolean(false),
                        checkpointStore = store,
                        strings = strings,
                        onItemReady = { header, file ->
                            items += SentFile(header.itemName, header.category, file.readBytes())
                        },
                        onProgress = { receivedBytes, _, _ -> receivedTotal.set(receivedBytes) },
                    )
                    received.set(items)
                }
            } catch (e: Throwable) {
                receiverError.set(e)
            } finally {
                runCatching { pair.receiverSocket.close() }
            }
        }
        receiverThread.isDaemon = true
        receiverThread.start()

        runBlocking {
            TransferProtocol.sendItems(
                input = pair.senderIn,
                output = pair.senderOut,
                items = files.map { it.toItem() },
                transferId = "many-files",
                cancelled = AtomicBoolean(false),
                strings = strings,
                onProgress = { _, _, _ -> },
            )
        }
        receiverThread.join(60_000)
        val error = receiverError.get()
        assertTrue("the receiver must finish without errors, got: $error", error == null)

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
        pair.close()
    }

    /** Cancelling mid-transfer must abort both sides. */
    @Test
    fun cancellation_abortsBothSides() {
        val files = buildManyFiles(minSize = 256 * 1024, maxSize = 512 * 1024, count = 24)
        val cancelled = AtomicBoolean(false)

        val pair = openSecurePair()
        val store = TransferCheckpointStore(newTempDir())
        val receiverError = AtomicReference<Throwable?>()

        val receiverThread = Thread {
            try {
                runBlocking {
                    TransferProtocol.receiveItems(
                        input = pair.receiverIn,
                        output = pair.receiverOut,
                        cancelled = cancelled,
                        checkpointStore = store,
                        strings = strings,
                        onItemReady = { _, _ -> },
                        onProgress = { _, _, _ -> },
                    )
                }
                fail("the receiver must observe the cancellation")
            } catch (e: Throwable) {
                receiverError.set(e)
            } finally {
                runCatching { pair.receiverSocket.close() }
            }
        }
        receiverThread.isDaemon = true
        receiverThread.start()

        runBlocking {
            try {
                TransferProtocol.sendItems(
                    input = pair.senderIn,
                    output = pair.senderOut,
                    items = files.map { it.toItem() },
                    transferId = "cancel-test",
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
                // Unblock the receiver if it is between files.
                runCatching { pair.senderSocket.close() }
            }
        }
        receiverThread.join(60_000)
        val error = receiverError.get()
        assertTrue(
            "the receiver must observe the cancellation, got: $error",
            error is TransferProtocol.TransferCancelledException ||
                (cancelled.get() && error is IOException),
        )
        pair.close()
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
        val pair = openSecurePair()
        val store = TransferCheckpointStore(newTempDir())

        val receiverThread = Thread {
            runCatching {
                runBlocking {
                    TransferProtocol.receiveItems(
                        input = pair.receiverIn,
                        output = pair.receiverOut,
                        cancelled = AtomicBoolean(false),
                        checkpointStore = store,
                        strings = strings,
                        onItemReady = { _, _ -> },
                        onProgress = { _, _, _ -> },
                    )
                }
            }
            runCatching { pair.receiverSocket.close() }
        }
        receiverThread.isDaemon = true
        receiverThread.start()

        runBlocking {
            try {
                TransferProtocol.sendItems(
                    input = pair.senderIn,
                    output = pair.senderOut,
                    items = listOf(item),
                    transferId = "unknown-size",
                    cancelled = AtomicBoolean(false),
                    strings = strings,
                    onProgress = { _, _, _ -> },
                )
                fail("a size of 0 must be rejected")
            } catch (e: IOException) {
                // expected: unknown size
            }
        }
        pair.close()
        receiverThread.join(10_000)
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

    /**
     * After the handshake every byte on the wire is encrypted and the pairing
     * code never appears in cleartext in either direction.
     */
    @Test
    fun handshake_payloadIsEncryptedAndCodeNeverSentInClear() {
        val server = ServerSocket(0)
        val rawClient = Socket("127.0.0.1", server.localPort)
        val rawServer = server.accept()
        server.close()
        val clientSocket = RecordingSocket(rawClient)
        val serverSocket = RecordingSocket(rawServer)

        val serverResult = AtomicReference<Result<Triple<DataInputStream, DataOutputStream, TransferProtocol.Handshake>>>()
        val serverThread = Thread {
            serverResult.set(runCatching {
                TransferProtocol.serverHandshake(
                    serverSocket, "PhoneA", TransferIntent.RECEIVE, "654321", strings,
                )
            })
        }
        serverThread.isDaemon = true
        serverThread.start()

        val (clientOut, clientIn, _) = TransferProtocol.clientHandshake(
            clientSocket, "PhoneB", TransferIntent.SEND, "654321", strings,
        )
        serverThread.join(10_000)
        val (serverIn, serverOut, _) = serverResult.get().getOrThrow()

        val serverPayload = "risposta-riservata-server"
        val clientPayload = "contenuto-segreto-client"
        serverOut.writeUTF(serverPayload)
        serverOut.flush()
        assertEquals(serverPayload, clientIn.readUTF())

        clientOut.writeUTF(clientPayload)
        clientOut.flush()
        assertEquals(clientPayload, serverIn.readUTF())

        val clientWire = String(clientSocket.sentBytes(), Charsets.ISO_8859_1)
        val serverWire = String(serverSocket.sentBytes(), Charsets.ISO_8859_1)
        assertFalse("pairing code must not travel in clear", clientWire.contains("654321"))
        assertFalse("pairing code must not travel in clear", serverWire.contains("654321"))
        assertFalse("payload must be encrypted", clientWire.contains(clientPayload))
        assertFalse("payload must be encrypted", serverWire.contains(serverPayload))

        clientSocket.close()
        serverSocket.close()
    }

    /**
     * A connection that drops mid-file reconnects with the same transfer id and
     * resumes from the partial file: the completed item is not re-imported and
     * the second item continues from the bytes already on disk.
     */
    @Test
    fun resume_afterDroppedConnectionContinuesMidFile() {
        val files = listOf(
            SentFile(
                name = "primo.bin",
                category = TransferCategory.IMAGE,
                content = ByteArray(300_000) { i -> (i * 13 + 7).toByte() },
            ),
            SentFile(
                name = "secondo.bin",
                category = TransferCategory.DOCUMENTS,
                content = ByteArray(6_000_000) { i -> (i * 29 + 3).toByte() },
            ),
        )
        val transferId = "resume-transfer-1"
        val store = TransferCheckpointStore(newTempDir())
        val expectedTotal = files.sumOf { it.content.size.toLong() }

        // ---- First connection: transfer item 0, then drop during item 1.
        val pair1 = openSecurePair()
        val firstReceived = mutableListOf<String>()
        val receiverCancel = AtomicBoolean(false)

        val receiverError1 = AtomicReference<Throwable?>()
        val receiverThread1 = Thread {
            try {
                runBlocking {
                    TransferProtocol.receiveItems(
                        input = pair1.receiverIn,
                        output = pair1.receiverOut,
                        cancelled = receiverCancel,
                        checkpointStore = store,
                        strings = strings,
                        onItemReady = { header, _ -> firstReceived += header.itemName },
                        onProgress = { received, _, _ ->
                            if (received > files[0].content.size + 250_000L) {
                                receiverCancel.set(true)
                            }
                        },
                    )
                }
            } catch (e: Throwable) {
                receiverError1.set(e)
            } finally {
                runCatching { pair1.receiverSocket.close() }
            }
        }
        receiverThread1.isDaemon = true
        receiverThread1.start()

        val senderError1 = AtomicReference<Throwable?>()
        val senderThread1 = Thread {
            try {
                runBlocking {
                    TransferProtocol.sendItems(
                        input = pair1.senderIn,
                        output = pair1.senderOut,
                        items = files.map { it.toItem() },
                        transferId = transferId,
                        cancelled = AtomicBoolean(false),
                        strings = strings,
                        onProgress = { _, _, _ -> },
                    )
                }
            } catch (e: Throwable) {
                senderError1.set(e)
            } finally {
                runCatching { pair1.senderSocket.close() }
            }
        }
        senderThread1.isDaemon = true
        senderThread1.start()

        receiverThread1.join(60_000)
        senderThread1.join(60_000)
        pair1.close()

        assertEquals(listOf("primo.bin"), firstReceived)
        assertNotNull("the sender must observe the dropped link", senderError1.get())
        assertTrue(
            "the receiver must stop on cancellation, got: ${receiverError1.get()}",
            receiverError1.get() is TransferProtocol.TransferCancelledException,
        )

        val checkpointDir = tempDir().listFiles()?.singleOrNull()
        assertNotNull("checkpoint directory must exist", checkpointDir)
        val part1 = File(checkpointDir, "1.part")
        assertTrue("partial file must remain on disk", part1.isFile)
        assertTrue("partial file must contain received bytes", part1.length() > 0)
        assertTrue("partial file must be incomplete", part1.length() < files[1].content.size)
        val partialBytes = part1.length()

        // ---- Second connection with the same transfer id: resume.
        val pair2 = openSecurePair()
        val secondReceived = mutableListOf<SentFile>()
        val receiverProgress2 = mutableListOf<Long>()
        val senderProgress2 = mutableListOf<Long>()
        val receiverError2 = AtomicReference<Throwable?>()
        val senderError2 = AtomicReference<Throwable?>()

        val receiverThread2 = Thread {
            try {
                runBlocking {
                    TransferProtocol.receiveItems(
                        input = pair2.receiverIn,
                        output = pair2.receiverOut,
                        cancelled = AtomicBoolean(false),
                        checkpointStore = store,
                        strings = strings,
                        onItemReady = { header, file ->
                            secondReceived += SentFile(
                                header.itemName, header.category, file.readBytes(),
                            )
                        },
                        onProgress = { received, _, _ -> receiverProgress2 += received },
                    )
                }
            } catch (e: Throwable) {
                receiverError2.set(e)
            } finally {
                runCatching { pair2.receiverSocket.close() }
            }
        }
        receiverThread2.isDaemon = true
        receiverThread2.start()

        val senderThread2 = Thread {
            try {
                runBlocking {
                    TransferProtocol.sendItems(
                        input = pair2.senderIn,
                        output = pair2.senderOut,
                        items = files.map { it.toItem() },
                        transferId = transferId,
                        cancelled = AtomicBoolean(false),
                        strings = strings,
                        onProgress = { sent, _, _ -> senderProgress2 += sent },
                    )
                }
            } catch (e: Throwable) {
                senderError2.set(e)
            } finally {
                runCatching { pair2.senderSocket.close() }
            }
        }
        senderThread2.isDaemon = true
        senderThread2.start()

        receiverThread2.join(60_000)
        senderThread2.join(60_000)
        pair2.close()

        assertTrue(
            "receiver failed on resume: ${receiverError2.get()}",
            receiverError2.get() == null,
        )
        assertTrue(
            "sender failed on resume: ${senderError2.get()}",
            senderError2.get() == null,
        )
        assertEquals("completed item must not be imported again", 1, secondReceived.size)
        val resumedFile = secondReceived.single()
        assertEquals("secondo.bin", resumedFile.name)
        assertTrue(
            "resumed content must be byte-exact",
            files[1].content.contentEquals(resumedFile.content),
        )

        val expectedOffset = files[0].content.size + partialBytes
        assertTrue(
            "sender must start from the resumed offset, got ${senderProgress2.first()}",
            senderProgress2.first() == expectedOffset,
        )
        assertTrue(
            "receiver must report the resumed offset, got ${receiverProgress2.first()}",
            receiverProgress2.first() == expectedOffset,
        )
        assertEquals(expectedTotal, receiverProgress2.last())
    }

    // ---------------------------------------------------------------- Helpers

    private data class SecurePair(
        val senderSocket: Socket,
        val receiverSocket: Socket,
        val senderOut: DataOutputStream,
        val senderIn: DataInputStream,
        val receiverOut: DataOutputStream,
        val receiverIn: DataInputStream,
    ) {
        fun close() {
            runCatching { senderSocket.close() }
            runCatching { receiverSocket.close() }
        }
    }

    /** Runs the real encrypted handshake over loopback and returns both sides. */
    private fun openSecurePair(): SecurePair {
        val server = ServerSocket(0)
        val rawClient = Socket("127.0.0.1", server.localPort)
        val rawServer = server.accept()
        server.close()

        val serverResult = AtomicReference<Result<Triple<DataInputStream, DataOutputStream, TransferProtocol.Handshake>>>()
        val serverThread = Thread {
            serverResult.set(runCatching {
                TransferProtocol.serverHandshake(
                    rawServer, "Receiver", TransferIntent.RECEIVE, PAIRING_CODE, strings,
                )
            })
        }
        serverThread.isDaemon = true
        serverThread.start()

        val (clientOut, clientIn, _) = TransferProtocol.clientHandshake(
            rawClient, "Sender", TransferIntent.SEND, PAIRING_CODE, strings,
        )
        serverThread.join(10_000)
        val (serverIn, serverOut, _) = serverResult.get().getOrThrow()
        return SecurePair(
            senderSocket = rawClient,
            receiverSocket = rawServer,
            senderOut = clientOut,
            senderIn = clientIn,
            receiverOut = serverOut,
            receiverIn = serverIn,
        )
    }

    private fun newTempDir(): File =
        Files.createTempDirectory("copia-test").toFile().also { tempDirs += it }

    private fun tempDir(): File = tempDirs.last()

    private fun buildManyFiles(
        count: Int = 60,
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

    /** Socket wrapper that records every byte written to the wire. */
    private class RecordingSocket(private val delegate: Socket) : Socket() {
        private val sent = ByteArrayOutputStream()
        private val output = object : FilterOutputStream(delegate.getOutputStream()) {
            override fun write(b: Int) {
                synchronized(sent) { sent.write(b) }
                out.write(b)
            }

            override fun write(b: ByteArray, off: Int, len: Int) {
                synchronized(sent) { sent.write(b, off, len) }
                out.write(b, off, len)
            }
        }
        private val input: InputStream = delegate.getInputStream()

        override fun getInputStream(): InputStream = input
        override fun getOutputStream(): OutputStream = output
        override fun close() {
            runCatching { delegate.close() }
        }

        fun sentBytes(): ByteArray = synchronized(sent) { sent.toByteArray() }
    }

    companion object {
        private const val PAIRING_CODE = "123456"
    }
}
