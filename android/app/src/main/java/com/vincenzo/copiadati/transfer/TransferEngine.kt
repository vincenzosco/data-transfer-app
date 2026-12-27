package com.vincenzo.copiadati.transfer

import android.content.Context
import android.net.wifi.p2p.WifiP2pInfo
import com.vincenzo.copiadati.data.ContentImporters
import com.vincenzo.copiadati.data.ReceivedDatabase
import com.vincenzo.copiadati.data.TransferCategory
import com.vincenzo.copiadati.data.TransferItem
import com.vincenzo.copiadati.data.TransferSummary
import com.vincenzo.copiadati.ui.Strings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.net.SocketTimeoutException
import java.util.Collections
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

enum class TransferIntent { SEND, RECEIVE }

/** Transfer error with a user-readable message. */
class TransferException(message: String, cause: Throwable? = null) : IOException(message, cause)

/**
 * Opens a TCP socket over the Wi-Fi Direct link (or over the shared Wi-Fi
 * network fallback), performs the encrypted handshake and then transfers the
 * data. If the socket drops mid-transfer the engine reconnects on its own and
 * resumes from the receiver's partial files instead of starting over.
 */
class TransferEngine(
    private val context: Context,
    private val strings: () -> Strings,
) {

    private val importers by lazy {
        ContentImporters(context, ReceivedDatabase.get(context), strings)
    }

    private val cancelled = AtomicBoolean(false)
    private val activeSockets = Collections.synchronizedSet(HashSet<Socket>())
    private val activeServers = Collections.synchronizedSet(HashSet<ServerSocket>())

    fun cancel() {
        cancelled.set(true)
        // Both the fallback listener and a Wi-Fi Direct socket may be open at
        // the same time: close every one of them.
        synchronized(activeSockets) { activeSockets.toList() }.forEach {
            runCatching { it.close() }
        }
        synchronized(activeServers) { activeServers.toList() }.forEach {
            runCatching { it.close() }
        }
    }

    internal data class SocketSession(
        val socket: Socket,
        val input: DataInputStream,
        val output: DataOutputStream,
        val peerName: String,
    )

    internal interface Transport {
        suspend fun open(timeoutMs: Long): SocketSession
    }

    /**
     * Accepts a connection on the fixed/server port and runs the server
     * handshake. The pairing code is fetched after accepting, right before the
     * handshake, so a code that expired while waiting is refreshed (BUG-501).
     */
    private fun acceptAndEstablish(
        port: Int,
        timeoutMs: Long,
        myName: String,
        myIntent: TransferIntent,
        pairingCodeProvider: () -> String,
    ): SocketSession {
        if (cancelled.get()) throw TransferProtocol.TransferCancelledException()
        val server = ServerSocket()
        try {
            server.reuseAddress = true
            server.bind(InetSocketAddress(port))
            server.soTimeout = timeoutMs.coerceIn(1L, Int.MAX_VALUE.toLong()).toInt()
            activeServers += server
            val socket = try {
                server.accept()
            } catch (e: SocketTimeoutException) {
                if (cancelled.get()) throw TransferProtocol.TransferCancelledException()
                throw TransferException(strings().noPeerConnected, e)
            } catch (e: Exception) {
                if (cancelled.get()) throw TransferProtocol.TransferCancelledException()
                throw TransferException(e.message ?: strings().connectionFailed, e)
            }
            val code = pairingCodeProvider()
            return establishSession(socket, serverSide = true, myName, myIntent, code)
        } catch (e: TransferProtocol.TransferCancelledException) {
            throw e
        } catch (e: TransferException) {
            throw e
        } catch (e: Exception) {
            if (cancelled.get()) throw TransferProtocol.TransferCancelledException()
            throw TransferException(e.message ?: strings().connectionFailed, e)
        } finally {
            activeServers -= server
            runCatching { server.close() }
        }
    }

    private inner class ServerTransport(
        private val port: Int,
        private val myName: String,
        private val myIntent: TransferIntent,
        private val pairingCodeProvider: () -> String,
    ) : Transport {
        /** Code used by the established session, kept stable across reconnects. */
        private var sessionCode: String? = null

        override suspend fun open(timeoutMs: Long): SocketSession {
            var usedCode: String? = null
            val session = acceptAndEstablish(port, timeoutMs, myName, myIntent) {
                (sessionCode ?: pairingCodeProvider()).also { usedCode = it }
            }
            if (sessionCode == null) sessionCode = usedCode
            return session
        }
    }

    private inner class ClientTransport(
        private val host: String,
        private val port: Int,
        private val myName: String,
        private val myIntent: TransferIntent,
        private val pairingCodeProvider: () -> String,
    ) : Transport {
        /** Code used by the established session, kept stable across reconnects. */
        private var sessionCode: String? = null

        override suspend fun open(timeoutMs: Long): SocketSession {
            if (cancelled.get()) throw TransferProtocol.TransferCancelledException()
            val socket = Socket()
            activeSockets += socket
            try {
                socket.connect(
                    InetSocketAddress(host, port),
                    timeoutMs.coerceIn(1L, Int.MAX_VALUE.toLong()).toInt(),
                )
            } catch (e: Exception) {
                activeSockets -= socket
                runCatching { socket.close() }
                if (cancelled.get()) throw TransferProtocol.TransferCancelledException()
                throw TransferException(strings().peerUnreachable, e)
            }
            // Evaluate the code only at handshake time, after connect completed:
            // for the receiver this refreshes a code that expired meanwhile.
            val code = sessionCode ?: pairingCodeProvider()
            val session = establishSession(socket, serverSide = false, myName, myIntent, code)
            if (sessionCode == null) sessionCode = code
            return session
        }
    }

    /**
     * Opens the Wi-Fi Direct connection and performs the handshake. Returns a
     * session ready for [ConnectedSession.send] or [ConnectedSession.receive].
     *
     * [pairingCode] is the code shown by the receiver and entered/scanned by the
     * sender: it is verified during the handshake and never sent in cleartext.
     */
    suspend fun connect(
        info: WifiP2pInfo,
        myName: String,
        myIntent: TransferIntent,
        pairingCode: String,
        pairingCodeProvider: () -> String = { pairingCode },
    ): ConnectedSession = withContext(Dispatchers.IO) {
        cancelled.set(false)
        if (info.isGroupOwner) {
            val transport = ServerTransport(
                TransferProtocol.PORT, myName, myIntent, pairingCodeProvider,
            )
            ConnectedSession(transport, transport.open(INITIAL_ACCEPT_TIMEOUT_MS))
        } else {
            val address = info.groupOwnerAddress?.hostAddress
                ?: throw TransferException(strings().networkAddressUnavailable)
            val transport = ClientTransport(
                address, TransferProtocol.PORT, myName, myIntent, pairingCodeProvider,
            )
            ConnectedSession(transport, transport.open(INITIAL_CONNECT_TIMEOUT_MS))
        }
    }

    /**
     * Receiver side of the Wi-Fi network fallback: binds the mDNS-advertised
     * port, accepts one connection and performs the handshake. The pairing code
     * is fetched through [pairingCodeProvider] right before the handshake, so a
     * code that expired while waiting for the connection is regenerated.
     */
    suspend fun listen(
        myName: String,
        myIntent: TransferIntent,
        pairingCodeProvider: () -> String,
    ): ConnectedSession = withContext(Dispatchers.IO) {
        cancelled.set(false)
        val transport = ServerTransport(
            TransferProtocol.NETWORK_PORT, myName, myIntent, pairingCodeProvider,
        )
        ConnectedSession(transport, transport.open(INITIAL_ACCEPT_TIMEOUT_MS))
    }

    /**
     * Sender side of the Wi-Fi network fallback: connects to the host/port
     * advertised by the receiver over mDNS and performs the handshake.
     */
    suspend fun connectToHost(
        host: String,
        port: Int,
        myName: String,
        myIntent: TransferIntent,
        pairingCode: String,
    ): ConnectedSession = withContext(Dispatchers.IO) {
        cancelled.set(false)
        val transport = ClientTransport(host, port, myName, myIntent) { pairingCode }
        ConnectedSession(transport, transport.open(INITIAL_CONNECT_TIMEOUT_MS))
    }

    /** Wraps the socket with the encrypted handshake and returns a ready session. */
    private fun establishSession(
        socket: Socket,
        serverSide: Boolean,
        myName: String,
        myIntent: TransferIntent,
        pairingCode: String,
    ): SocketSession {
        activeSockets += socket
        runCatching {
            socket.tcpNoDelay = true
            socket.keepAlive = true
            socket.soTimeout = HANDSHAKE_TIMEOUT_MS
        }
        try {
            val (input, output, handshake) = if (serverSide) {
                TransferProtocol.serverHandshake(socket, myName, myIntent, pairingCode, strings())
            } else {
                val (out, inp, hs) = TransferProtocol.clientHandshake(socket, myName, myIntent, pairingCode, strings())
                Triple(inp, out, hs)
            }
            if (cancelled.get()) throw TransferProtocol.TransferCancelledException()
            // Reads always have a finite timeout so a silently dropped link is
            // detected (and reconnected) instead of blocking forever.
            socket.soTimeout = ACTIVE_READ_TIMEOUT_MS
            return SocketSession(socket, input, output, handshake.peerName)
        } catch (e: Exception) {
            activeSockets -= socket
            runCatching { socket.close() }
            if (cancelled.get() || e is TransferProtocol.TransferCancelledException) {
                throw TransferProtocol.TransferCancelledException()
            }
            if (e is TransferException) throw e
            if (e is SocketTimeoutException) throw TransferException(strings().handshakeFailed, e)
            throw TransferException(e.message ?: strings().handshakeFailed, e)
        }
    }

    private fun closeSocket(session: SocketSession) {
        activeSockets -= session.socket
        runCatching { session.socket.close() }
    }

    private fun isRecoverable(e: Exception): Boolean =
        e is EOFException || e is SocketException || e is SocketTimeoutException

    /** Reopens the same transport with backoff for a bounded window. */
    private suspend fun reconnect(transport: Transport): SocketSession {
        val deadline = System.currentTimeMillis() + RECONNECT_WINDOW_MS
        var attempt = 0
        var lastError: Exception? = null
        while (true) {
            if (cancelled.get()) throw TransferProtocol.TransferCancelledException()
            val remaining = deadline - System.currentTimeMillis()
            if (remaining <= 0) {
                throw lastError ?: TransferException(strings().connectionFailed)
            }
            try {
                val session = transport.open(remaining)
                if (cancelled.get()) {
                    runCatching { session.socket.close() }
                    throw TransferProtocol.TransferCancelledException()
                }
                return session
            } catch (e: TransferProtocol.TransferCancelledException) {
                throw e
            } catch (e: Exception) {
                if (cancelled.get()) throw TransferProtocol.TransferCancelledException()
                lastError = if (e is TransferException) {
                    e
                } else {
                    TransferException(e.message ?: strings().connectionFailed, e)
                }
                attempt++
                val wait = minOf(1000L * attempt, 3_000L, deadline - System.currentTimeMillis())
                if (wait > 0) delayCheckingCancel(wait)
            }
        }
    }

    private suspend fun delayCheckingCancel(ms: Long) {
        val until = System.currentTimeMillis() + ms
        while (true) {
            if (cancelled.get()) throw TransferProtocol.TransferCancelledException()
            val remaining = until - System.currentTimeMillis()
            if (remaining <= 0) return
            delay(minOf(remaining, 100L))
        }
    }

    /** Open transfer session. Not thread-safe: use one sender/receiver at a time. */
    inner class ConnectedSession internal constructor(
        private val transport: Transport,
        initial: SocketSession,
    ) {
        private var streams: SocketSession = initial
        val peerName: String = initial.peerName

        fun close() {
            closeSocket(streams)
        }

        suspend fun send(
            buildItems: suspend () -> List<TransferItem>,
            onProgress: (sent: Long, total: Long, itemName: String) -> Unit,
        ): TransferSummary = withContext(Dispatchers.IO) {
            val startedAt = System.currentTimeMillis()
            try {
                val items = buildItems()
                if (items.isEmpty()) throw TransferException(strings().noDataToSend)
                val transferId = UUID.randomUUID().toString()
                var maxReported = 0L

                while (true) {
                    val current = streams
                    try {
                        TransferProtocol.sendItems(
                            input = current.input,
                            output = current.output,
                            items = items,
                            transferId = transferId,
                            cancelled = cancelled,
                            strings = strings(),
                            onProgress = { sent, total, item ->
                                val clamped = maxOf(maxReported, sent)
                                maxReported = clamped
                                onProgress(clamped, total, item)
                            },
                            onActiveTransfer = {
                                runCatching { current.socket.soTimeout = ACTIVE_READ_TIMEOUT_MS }
                            },
                        )
                        break
                    } catch (e: TransferProtocol.TransferCancelledException) {
                        throw e
                    } catch (e: Exception) {
                        if (cancelled.get()) throw TransferProtocol.TransferCancelledException()
                        if (e is SecurityException) throw TransferException(strings().insufficientPermissions)
                        if (!isRecoverable(e)) throw e
                        closeSocket(current)
                        val next = reconnect(transport)
                        streams = next
                    }
                }

                val perCategory = items.groupingBy { it.category }.eachCount()
                val details = buildList {
                    add(strings().sentSummary(items.size, elapsed(startedAt)))
                    perCategory.forEach { (cat, n) ->
                        add(strings().categoryCount(categoryLabel(cat), n))
                    }
                }
                TransferSummary(
                    transferredItems = items.size,
                    transferredBytes = items.sumOf { it.sizeBytes },
                    perCategory = perCategory,
                    details = details,
                )
            } catch (e: TransferProtocol.TransferCancelledException) {
                throw e
            } catch (e: TransferException) {
                throw e
            } catch (e: SecurityException) {
                throw TransferException(strings().insufficientPermissions)
            } catch (e: Exception) {
                if (cancelled.get()) throw TransferProtocol.TransferCancelledException()
                throw TransferException(strings().sendInterrupted(e.message ?: "error"), e)
            }
        }

        suspend fun receive(
            onProgress: (received: Long, total: Long, itemName: String) -> Unit,
        ): TransferSummary = withContext(Dispatchers.IO) {
            val startedAt = System.currentTimeMillis()
            val perCategory = mutableMapOf<TransferCategory, Int>()
            val failures = mutableListOf<String>()
            var savedBytes = 0L
            var maxReported = 0L
            val checkpointStore = TransferCheckpointStore(File(context.filesDir, PARTIALS_DIR))
            checkpointStore.cleanupStale()

            try {
                while (true) {
                    val current = streams
                    try {
                        TransferProtocol.receiveItems(
                            input = current.input,
                            output = current.output,
                            cancelled = cancelled,
                            checkpointStore = checkpointStore,
                            strings = strings(),
                            onItemReady = { header, file ->
                                try {
                                    val ok = consumePayloadFile(header, file)
                                    if (ok) {
                                        savedBytes += header.sizeBytes
                                        perCategory[header.category] =
                                            (perCategory[header.category] ?: 0) + 1
                                    } else {
                                        failures += strings().itemNotSaved(header.itemName)
                                    }
                                } catch (e: TransferProtocol.TransferCancelledException) {
                                    throw e
                                } catch (e: Exception) {
                                    if (cancelled.get()) throw TransferProtocol.TransferCancelledException()
                                    failures += "${header.itemName}: ${e.message ?: "error"}"
                                }
                            },
                            onProgress = { received, total, name ->
                                val clamped = maxOf(maxReported, received)
                                maxReported = clamped
                                onProgress(clamped, total, name)
                            },
                            onActiveTransfer = {
                                runCatching { current.socket.soTimeout = ACTIVE_READ_TIMEOUT_MS }
                            },
                        )
                        break
                    } catch (e: TransferProtocol.TransferCancelledException) {
                        throw e
                    } catch (e: Exception) {
                        if (cancelled.get()) throw TransferProtocol.TransferCancelledException()
                        if (!isRecoverable(e)) throw e
                        closeSocket(current)
                        val next = reconnect(transport)
                        streams = next
                    }
                }

                checkpointStore.cleanupAll()
                val details = buildList {
                    add(strings().receivedSummary(perCategory.values.sum(), elapsed(startedAt)))
                    perCategory.forEach { (cat, n) ->
                        add(strings().categoryCount(categoryLabel(cat), n))
                    }
                    failures.take(5).forEach { add("! $it") }
                    if (failures.isNotEmpty()) add(strings().failedItemsSummary(failures.size))
                }
                TransferSummary(
                    transferredItems = perCategory.values.sum(),
                    transferredBytes = savedBytes,
                    perCategory = perCategory,
                    details = details,
                )
            } catch (e: TransferProtocol.TransferCancelledException) {
                checkpointStore.cleanupAll()
                throw e
            } catch (e: TransferException) {
                checkpointStore.cleanupAll()
                throw e
            } catch (e: Exception) {
                checkpointStore.cleanupAll()
                if (cancelled.get()) throw TransferProtocol.TransferCancelledException()
                throw TransferException(strings().receiveInterrupted, e)
            }
        }
    }

    /** Imports a completed item that was assembled in its resumable partial file. */
    private suspend fun consumePayloadFile(
        header: TransferProtocol.ItemProgress,
        file: File,
    ): Boolean {
        return when (header.category) {
            TransferCategory.IMAGE, TransferCategory.VIDEO,
            TransferCategory.AUDIO, TransferCategory.DOCUMENTS -> {
                val mime = runCatching {
                    org.json.JSONObject(header.metadataJson).optString("mime").ifBlank { null }
                }.getOrNull()
                FileInputStream(file).use { input ->
                    importers.saveMedia(header.category, header.itemName, mime, input) != null
                }
            }

            TransferCategory.CONTACTS -> importers.importContacts(file.readBytes()) > 0
            TransferCategory.SMS -> importers.importSms(file.readBytes()) > 0
            TransferCategory.CALLS -> importers.importCalls(file.readBytes()) > 0
        }
    }

    private fun elapsed(startedAt: Long): Long = (System.currentTimeMillis() - startedAt) / 1000

    private fun categoryLabel(category: TransferCategory): String = when (category) {
        TransferCategory.IMAGE -> strings().photo
        TransferCategory.VIDEO -> strings().video
        TransferCategory.AUDIO -> strings().musicLabel
        TransferCategory.CONTACTS -> strings().contacts
        TransferCategory.SMS -> strings().sms
        TransferCategory.CALLS -> strings().calls
        TransferCategory.DOCUMENTS -> strings().documentsLabel
    }

    companion object {
        private const val PARTIALS_DIR = "transfer_partials"
        private const val INITIAL_ACCEPT_TIMEOUT_MS = 60_000L
        private const val INITIAL_CONNECT_TIMEOUT_MS = 30_000L
        private const val HANDSHAKE_TIMEOUT_MS = 20_000
        private const val ACTIVE_READ_TIMEOUT_MS = 60_000
        private const val RECONNECT_WINDOW_MS = 60_000L
    }
}
