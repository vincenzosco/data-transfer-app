package com.vincenzo.copiadati.transfer

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException

/** Unit tests for the ECDH/HKDF/AES-GCM primitives. */
class SecureChannelTest {

    private val transcript = "handshake-transcript".toByteArray()

    @Test
    fun keyAgreementDerivesIdenticalDirectionalKeys() {
        val alice = SecureChannel.generateKeyPair()
        val bob = SecureChannel.generateKeyPair()

        val secretA = SecureChannel.sharedSecret(alice.private, bob.public)
        val secretB = SecureChannel.sharedSecret(bob.private, alice.public)
        assertArrayEquals(secretA, secretB)

        val keysA = SecureChannel.deriveKeys(secretA, transcript, "123456")
        val keysB = SecureChannel.deriveKeys(secretB, transcript, "123456")
        assertArrayEquals(keysA.clientToServer, keysB.clientToServer)
        assertArrayEquals(keysA.serverToClient, keysB.serverToClient)
        assertFalse(keysA.clientToServer.contentEquals(keysA.serverToClient))

        val wrongCode = SecureChannel.deriveKeys(secretA, transcript, "999999")
        assertFalse(keysA.clientToServer.contentEquals(wrongCode.clientToServer))
        assertFalse(keysA.serverConfirm.contentEquals(wrongCode.serverConfirm))
    }

    @Test
    fun encryptedStreamRoundTripIsNotPlaintextOnTheWire() {
        val key = ByteArray(32) { it.toByte() }
        val payload = ByteArray(5_000) { i -> (i * 17 + 5).toByte() }
        val wire = ByteArrayOutputStream()

        val encrypting = SecureChannel.EncryptingOutputStream(
            DataOutputStream(wire),
            key,
            frameSize = 1_024,
        )
        encrypting.write(payload)
        encrypting.flush()

        val raw = wire.toByteArray()
        assertFalse("ciphertext must differ from plaintext", raw.contentEquals(payload))
        val marker = "contenuto-in-chiaro".toByteArray()
        val withMarker = payload.copyOf()
        System.arraycopy(marker, 0, withMarker, 100, marker.size)
        val wire2 = ByteArrayOutputStream()
        val encrypting2 = SecureChannel.EncryptingOutputStream(
            DataOutputStream(wire2),
            key,
            frameSize = 1_024,
        )
        encrypting2.write(withMarker)
        encrypting2.flush()
        val wireText = String(wire2.toByteArray(), Charsets.ISO_8859_1)
        assertFalse(wireText.contains("contenuto-in-chiaro"))

        val decrypting = SecureChannel.DecryptingInputStream(
            DataInputStream(ByteArrayInputStream(raw)),
            key,
            frameSize = 1_024,
        )
        val decrypted = decrypting.readBytes()
        assertArrayEquals(payload, decrypted)
    }

    @Test
    fun tamperedCiphertextFailsAuthentication() {
        val key = ByteArray(32) { (it * 3).toByte() }
        val wire = ByteArrayOutputStream()
        val encrypting = SecureChannel.EncryptingOutputStream(
            DataOutputStream(wire),
            key,
            frameSize = 256,
        )
        encrypting.write(ByteArray(1_000) { 42 })
        encrypting.flush()

        val tampered = wire.toByteArray()
        tampered[tampered.size - 1] = (tampered[tampered.size - 1].toInt() xor 0xFF).toByte()

        try {
            SecureChannel.DecryptingInputStream(
                DataInputStream(ByteArrayInputStream(tampered)),
                key,
                frameSize = 256,
            ).readBytes()
            fail("tampered ciphertext must fail")
        } catch (e: IOException) {
            assertTrue(e.message?.contains("verification") == true)
        }
    }

    @Test
    fun framesCannotBeReordered() {
        val key = ByteArray(32) { 9 }
        val first = ByteArray(512) { 1 }
        val second = ByteArray(512) { 2 }
        val wire = ByteArrayOutputStream()
        val out = DataOutputStream(wire)
        val encrypting = SecureChannel.EncryptingOutputStream(out, key, frameSize = 512)
        encrypting.write(first)
        encrypting.flush()
        val cut = wire.size()
        encrypting.write(second)
        encrypting.flush()

        val frames = wire.toByteArray()
        val firstFrame = frames.copyOfRange(0, cut)
        val secondFrame = frames.copyOfRange(cut, frames.size)
        val swapped = ByteArrayOutputStream()
        swapped.write(secondFrame)
        swapped.write(firstFrame)

        try {
            val input = SecureChannel.DecryptingInputStream(
                DataInputStream(ByteArrayInputStream(swapped.toByteArray())),
                key,
                frameSize = 512,
            )
            assertEquals(512, input.readNBytes(512).size)
            fail("swapped frames must fail authentication")
        } catch (e: IOException) {
            // expected
        }
    }

    @Test
    fun hmacConfirmationDependsOnCodeAndDirection() {
        val a = SecureChannel.hmacSha256(byteArrayOf(1, 2, 3), transcript)
        val b = SecureChannel.hmacSha256(byteArrayOf(1, 2, 3), transcript)
        assertArrayEquals(a, b)
        assertEquals(32, a.size)
        val c = SecureChannel.hmacSha256(byteArrayOf(1, 2, 4), transcript)
        assertFalse(a.contentEquals(c))
    }
}
