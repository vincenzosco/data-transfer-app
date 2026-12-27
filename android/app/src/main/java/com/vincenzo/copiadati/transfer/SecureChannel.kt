package com.vincenzo.copiadati.transfer

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.spec.ECGenParameterSpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** Keys derived for one transfer session. Each direction has its own AES key. */
internal data class SessionKeys(
    val clientToServer: ByteArray,
    val serverToClient: ByteArray,
    val clientConfirm: ByteArray,
    val serverConfirm: ByteArray,
)

/**
 * Ephemeral ECDH (P-256) key agreement with HKDF-SHA256 key derivation and
 * HMAC confirmation tags bound to the pairing code. No third-party crypto is
 * needed: all primitives ship with Android since API 26.
 */
internal object SecureChannel {

    private const val KEY_SIZE = 32
    private const val CURVE = "secp256r1"
    private const val FRAME_SIZE = 64 * 1024
    private const val NONCE_SIZE = 12
    private const val TAG_BITS = 128

    fun generateKeyPair(): KeyPair {
        val generator = KeyPairGenerator.getInstance("EC")
        generator.initialize(ECGenParameterSpec(CURVE), SecureRandom())
        return generator.generateKeyPair()
    }

    fun encodePublicKey(key: PublicKey): ByteArray = key.encoded

    fun decodePublicKey(bytes: ByteArray): PublicKey =
        KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(bytes))

    fun sharedSecret(privateKey: PrivateKey, peerPublicKey: PublicKey): ByteArray {
        val agreement = KeyAgreement.getInstance("ECDH")
        agreement.init(privateKey)
        agreement.doPhase(peerPublicKey, true)
        return agreement.generateSecret()
    }

    fun sha256(data: ByteArray): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(data)

    fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(data)
    }

    /**
     * Derives independent keys for both directions and for the two handshake
     * confirmation tags. The pairing code and the handshake transcript are part
     * of the key material, so a peer that does not know the code derives
     * different keys and cannot forge either confirmation.
     */
    fun deriveKeys(sharedSecret: ByteArray, transcript: ByteArray, pairingCode: String): SessionKeys {
        val transcriptHash = sha256(transcript)
        val salt = "CopiaDati-CD2|$pairingCode".toByteArray(Charsets.UTF_8)
        val prk = hmacSha256(salt, sharedSecret)
        val okm = hkdfExpand(prk, transcriptHash, KEY_SIZE * 4)
        return SessionKeys(
            clientToServer = okm.copyOfRange(0, KEY_SIZE),
            serverToClient = okm.copyOfRange(KEY_SIZE, KEY_SIZE * 2),
            clientConfirm = okm.copyOfRange(KEY_SIZE * 2, KEY_SIZE * 3),
            serverConfirm = okm.copyOfRange(KEY_SIZE * 3, KEY_SIZE * 4),
        )
    }

    fun confirmation(key: ByteArray, label: String, transcript: ByteArray): ByteArray =
        hmacSha256(key, label.toByteArray(Charsets.UTF_8) + sha256(transcript))

    private fun hkdfExpand(prk: ByteArray, info: ByteArray, length: Int): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(prk, "HmacSHA256"))
        val output = ByteArray(length)
        var previous = ByteArray(0)
        var offset = 0
        var counter = 1
        while (offset < length) {
            mac.reset()
            mac.update(previous)
            mac.update(info)
            mac.update(counter.toByte())
            previous = mac.doFinal()
            val take = minOf(previous.size, length - offset)
            System.arraycopy(previous, 0, output, offset, take)
            offset += take
            counter++
        }
        return output
    }

    /**
     * Buffered AES-256-GCM output stream. Plaintext is split into frames; every
     * frame has its own counter-derived nonce (also used as AAD), so frames
     * cannot be reordered, replayed or modified without failing decryption.
     */
    internal class EncryptingOutputStream(
        private val out: DataOutputStream,
        key: ByteArray,
        private val frameSize: Int = FRAME_SIZE,
    ) : OutputStream() {

        private val secretKey = SecretKeySpec(key, "AES")
        private val buffer = ByteArray(frameSize)
        private val oneByte = ByteArray(1)
        private var buffered = 0
        private var counter = 0L
        private var closed = false

        override fun write(b: Int) {
            oneByte[0] = b.toByte()
            write(oneByte, 0, 1)
        }

        override fun write(b: ByteArray, off: Int, len: Int) {
            if (closed) throw IOException("Stream closed")
            var offset = off
            var remaining = len
            while (remaining > 0) {
                val take = minOf(frameSize - buffered, remaining)
                System.arraycopy(b, offset, buffer, buffered, take)
                buffered += take
                offset += take
                remaining -= take
                if (buffered == frameSize) flushFrame()
            }
        }

        override fun flush() {
            if (buffered > 0) flushFrame()
            out.flush()
        }

        private fun flushFrame() {
            val nonce = nonceFor(counter++)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(TAG_BITS, nonce))
            cipher.updateAAD(nonce)
            val ciphertext = cipher.doFinal(buffer, 0, buffered)
            out.writeInt(ciphertext.size)
            out.write(ciphertext)
            buffered = 0
        }

        override fun close() {
            if (closed) return
            runCatching { flush() }
            closed = true
        }
    }

    /**
     * Decrypting counterpart of [EncryptingOutputStream]. A tampered or
     * out-of-order frame fails the GCM tag check and surfaces as an IOException.
     */
    internal class DecryptingInputStream(
        private val input: DataInputStream,
        key: ByteArray,
        private val frameSize: Int = FRAME_SIZE,
    ) : InputStream() {

        private val secretKey = SecretKeySpec(key, "AES")
        private val plain = ByteArray(frameSize)
        private var plainLength = 0
        private var plainOffset = 0
        private var counter = 0L
        private var eof = false

        override fun read(): Int {
            val one = ByteArray(1)
            val n = read(one, 0, 1)
            return if (n < 0) -1 else one[0].toInt() and 0xFF
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (len == 0) return 0
            if (!fillIfNeeded()) return -1
            val take = minOf(len, plainLength - plainOffset)
            System.arraycopy(plain, plainOffset, b, off, take)
            plainOffset += take
            return take
        }

        private fun fillIfNeeded(): Boolean {
            if (plainOffset < plainLength) return true
            if (eof) return false
            val cipherLength = try {
                input.readInt()
            } catch (e: EOFException) {
                eof = true
                return false
            }
            if (cipherLength < TAG_BITS / 8 || cipherLength > frameSize + TAG_BITS / 8) {
                throw IOException("Invalid encrypted frame length")
            }
            val ciphertext = ByteArray(cipherLength)
            input.readFully(ciphertext)
            val nonce = nonceFor(counter++)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(TAG_BITS, nonce))
            cipher.updateAAD(nonce)
            val decrypted = try {
                cipher.doFinal(ciphertext)
            } catch (e: Exception) {
                throw IOException("Encrypted frame failed verification", e)
            }
            if (decrypted.size > frameSize) throw IOException("Invalid decrypted frame")
            System.arraycopy(decrypted, 0, plain, 0, decrypted.size)
            plainLength = decrypted.size
            plainOffset = 0
            if (plainLength == 0) {
                // Never emitted by our writer, but tolerate an empty frame.
                return fillIfNeeded()
            }
            return true
        }

        override fun close() {
            eof = true
        }
    }

    private fun nonceFor(counter: Long): ByteArray {
        val nonce = ByteArray(NONCE_SIZE)
        for (i in 0 until 8) {
            nonce[NONCE_SIZE - 1 - i] = ((counter ushr (8 * i)) and 0xFF).toByte()
        }
        return nonce
    }
}
