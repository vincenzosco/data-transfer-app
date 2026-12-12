package com.vincenzo.copiadati.data

import java.io.InputStream

/** Transferable content types. The code matches the one used by the network protocol. */
enum class TransferCategory(val code: Int) {
    IMAGE(1),
    VIDEO(2),
    AUDIO(3),
    CONTACTS(4),
    SMS(5),
    CALLS(6),
    DOCUMENTS(7);

    companion object {
        fun fromCode(code: Int): TransferCategory =
            entries.firstOrNull { it.code == code } ?: IMAGE
    }
}

/** A single item to transfer (photo, video, track, contact...) or to receive. */
class TransferItem(
    val category: TransferCategory,
    val displayName: String,
    val metadataJson: String,
    val sizeBytes: Long,
    /** Opens the content stream: media reads from the ContentResolver, small data is a ByteArray. */
    val openStream: () -> InputStream,
)

/**
 * A peer found on the network. [address] is the Wi-Fi Direct MAC for P2P peers
 * or the host IP for peers found on the same Wi-Fi network; [port] is the TCP
 * port for network peers (0 for Wi-Fi Direct, whose port is fixed).
 */
data class PeerDevice(
    val name: String,
    val address: String,
    val isConnected: Boolean = false,
    val port: Int = 0,
)

/** Statistics of a category for the selection screen. */
data class CategoryStat(
    val count: Long,
    val sizeBytes: Long = 0,
)

/** Final summary of a transfer. */
data class TransferSummary(
    val transferredItems: Int,
    val transferredBytes: Long,
    val perCategory: Map<TransferCategory, Int> = emptyMap(),
    val details: List<String> = emptyList(),
)
