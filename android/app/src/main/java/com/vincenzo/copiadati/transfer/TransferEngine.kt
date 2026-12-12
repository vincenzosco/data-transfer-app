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
import kotlinx.coroutines.withContext
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.util.concurrent.atomic.AtomicBoolean

enum class TransferIntent { SEND, RECEIVE }

/** Transfer error with a user-readable message. */
class TransferException(message: String) : IOException(message)

/**
 * Opens a TCP socket over the Wi-Fi Direct link (the group owner acts as server,
 * the other device as client), performs the handshake and then transfers the data.
 * The socket is opened as soon as the P2P group is ready: the sender can then pick
 * the content at its own pace, while the receiver keeps waiting for the data.
 */
class TransferEngine(
    private val context: Context,
    private val strings: () -> Strings,
) {

    private val importers by lazy {
        ContentImporters(context, ReceivedDatabase.get(context), strings)
    }

    private val cancelled = AtomicBoolean(false)
    private var activeSocket: Socket? = null
    private var activeServer: ServerSocket? = null

    fun cancel() {
        cancelled.set(true)
        runCatching { activeSocket?.close() }
        runCatching { activeServer?.close() }
    }

    /**
     * Opens the Wi-Fi Direct connection and performs the handshake. Returns a
     * session ready for [ConnectedSession.send] or [ConnectedSession.receive].
     *
     * [pairingCode] is the code shown by the receiver and entered/scanned by the
     * sender: it is verified during the handshake.
     */
    suspend fun connect(
        info: WifiP2pInfo,
        myName: String,
        myIntent: TransferIntent,
        pairingCode: String,
    ): ConnectedSession = withContext(Dispatchers.IO) {
        cancelled.set(false)
        if (info.isGroupOwner) {
            listenInternal(TransferProtocol.PORT, myName, myIntent) { pairingCode }
        } else {
            val address = info.groupOwnerAddress?.hostAddress
                ?: throw TransferException(strings().networkAddressUnavailable)
            connectToHostInternal(address, TransferProtocol.PORT, myName, myIntent, pairingCode)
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
        listenInternal(TransferProtocol.NETWORK_PORT, myName, myIntent, pairingCodeProvider)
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
        connectToHostInternal(host, port, myName, myIntent, pairingCode)
    }

    private suspend fun listenInternal(
        port: Int,
        myName: String,
        myIntent: TransferIntent,
        pairingCodeProvider: () -> String,
    ): ConnectedSession {
        val server = ServerSocket(port)
        server.soTimeout = 60_000
        activeServer = server
        val socket = try {
            server.accept()
        } catch (e: SocketTimeoutException) {
            throw TransferException(strings().noPeerConnected)
        } finally {
            activeServer = null
            runCatching { server.close() }
        }
        return establishSession(socket, serverSide = true, myName, myIntent, pairingCodeProvider())
    }

    private suspend fun connectToHostInternal(
        host: String,
        port: Int,
        myName: String,
        myIntent: TransferIntent,
        pairingCode: String,
    ): ConnectedSession {
        val socket = Socket()
        activeSocket = socket
        try {
            socket.connect(InetSocketAddress(host, port), 30_000)
        } catch (e: Exception) {
            runCatching { socket.close() }
            activeSocket = null
            throw TransferException(strings().peerUnreachable)
        }
        return establishSession(socket, serverSide = false, myName, myIntent, pairingCode)
    }

    /** Wraps the socket with the handshake and returns a ready session. */
    private suspend fun establishSession(
        socket: Socket,
        serverSide: Boolean,
        myName: String,
        myIntent: TransferIntent,
        pairingCode: String,
    ): ConnectedSession {
        activeSocket = socket
        socket.soTimeout = 0
        socket.keepAlive = true
        try {
            val (input, output, handshake) = if (serverSide) {
                TransferProtocol.serverHandshake(socket, myName, myIntent, pairingCode, strings())
            } else {
                val (out, inp, hs) = TransferProtocol.clientHandshake(socket, myName, myIntent, pairingCode, strings())
                Triple(inp, out, hs)
            }
            return ConnectedSession(socket, input, output, handshake.peerName)
        } catch (e: Exception) {
            runCatching { socket.close() }
            activeSocket = null
            if (e is TransferException) throw e
            throw TransferException(e.message ?: strings().handshakeFailed)
        }
    }

    /** Open transfer session. Not thread-safe: use one sender/receiver at a time. */
    inner class ConnectedSession(
        private val socket: Socket,
        private val input: DataInputStream,
        private val output: DataOutputStream,
        val peerName: String,
    ) {
        fun close() {
            runCatching { socket.close() }
            if (activeSocket === socket) activeSocket = null
        }

        suspend fun send(
            buildItems: suspend () -> List<TransferItem>,
            onProgress: (sent: Long, total: Long, itemName: String) -> Unit,
        ): TransferSummary = withContext(Dispatchers.IO) {
            val startedAt = System.currentTimeMillis()
            try {
                val items = buildItems()
                if (items.isEmpty()) throw TransferException(strings().noDataToSend)
                TransferProtocol.sendItems(
                    input = input,
                    output = output,
                    items = items,
                    cancelled = cancelled,
                    strings = strings(),
                    onProgress = { sent, total, item -> onProgress(sent, total, item) },
                )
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
                throw TransferException(strings().sendInterrupted(e.message ?: "error"))
            }
        }

        suspend fun receive(
            onProgress: (received: Long, total: Long, itemName: String) -> Unit,
        ): TransferSummary = withContext(Dispatchers.IO) {
            val startedAt = System.currentTimeMillis()
            var currentItemName: String? = null
            val perCategory = mutableMapOf<TransferCategory, Int>()
            val failures = mutableListOf<String>()
            var savedBytes = 0L

            try {
                TransferProtocol.receiveItems(
                    input = input,
                    output = output,
                    cancelled = cancelled,
                    onItemHeader = { header -> currentItemName = header.itemName },
                    onItemPayload = { header, payload ->
                        try {
                            val ok = consumePayload(header, payload)
                            if (ok) {
                                savedBytes += header.sizeBytes
                                perCategory[header.category] = (perCategory[header.category] ?: 0) + 1
                            } else {
                                failures += strings().itemNotSaved(header.itemName)
                            }
                        } catch (e: TransferProtocol.TransferCancelledException) {
                            throw e
                        } catch (e: Exception) {
                            failures += "${header.itemName}: ${e.message ?: "error"}"
                        }
                    },
                    onItemCompleted = { },
                    onProgress = { received, total ->
                        onProgress(received, total, currentItemName ?: "")
                    },
                )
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
                throw e
            } catch (e: TransferException) {
                throw e
            } catch (e: Exception) {
                if (cancelled.get()) throw TransferProtocol.TransferCancelledException()
                throw TransferException(strings().receiveInterrupted)
            }
        }
    }

    /** Consumes the received item payload and saves it on the device. */
    private suspend fun consumePayload(header: TransferProtocol.ItemProgress, payload: InputStream): Boolean {
        return when (header.category) {
            TransferCategory.IMAGE, TransferCategory.VIDEO, TransferCategory.AUDIO, TransferCategory.DOCUMENTS -> {
                val mime = runCatching {
                    org.json.JSONObject(header.metadataJson).optString("mime").ifBlank { null }
                }.getOrNull()
                val uri = importers.saveMedia(header.category, header.itemName, mime, payload)
                uri != null
            }

            TransferCategory.CONTACTS -> {
                val bytes = payload.readBytes()
                importers.importContacts(bytes) > 0
            }

            TransferCategory.SMS -> {
                val bytes = payload.readBytes()
                importers.importSms(bytes) > 0
            }

            TransferCategory.CALLS -> {
                val bytes = payload.readBytes()
                importers.importCalls(bytes) > 0
            }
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
}
