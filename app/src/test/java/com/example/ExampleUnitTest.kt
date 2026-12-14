package com.example

import com.example.crypto.CryptoManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class ExampleUnitTest {
  init {
    com.example.crypto.CryptoManager.pepper = { input ->
      javax.crypto.Mac.getInstance("HmacSHA256").run {
        init(javax.crypto.spec.SecretKeySpec(ByteArray(32) { 1 }, "HmacSHA256"))
        doFinal(input)
      }
    }
  }

    @Test
    fun testPinKeyDerivationAndVerificationRouting() {
        val vault1Id = UUID.randomUUID().toString()
        val vault2Id = UUID.randomUUID().toString()
        val salt1 = CryptoManager.generateRandomSalt()
        val salt2 = CryptoManager.generateRandomSalt()
        val pin1 = "1234".toCharArray()
        val pin2 = "5678".toCharArray()
        val wrongPin = "9999".toCharArray()

        // Derive keys
        val key1 = CryptoManager.deriveVaultMasterKey(pin1, salt1)
        val key2 = CryptoManager.deriveVaultMasterKey(pin2, salt2)

        // Keys for different PINs must not match
        assertFalse(key1.contentEquals(key2))

        // Create verifier blocks
        val verifier1 = CryptoManager.createVerifierBlock(vault1Id, key1)
        val verifier2 = CryptoManager.createVerifierBlock(vault2Id, key2)

        // 1. PIN 1234 unlocks Vault 1
        val unlocked1WithPin1 = CryptoManager.testVerifierBlock(
            verifier1.cipherBase64,
            verifier1.ivBase64,
            vault1Id,
            CryptoManager.deriveVaultMasterKey(pin1, salt1)
        )
        assertTrue("PIN 1234 should unlock Vault 1", unlocked1WithPin1)

        // 2. PIN 1234 fails on Vault 2
        val unlocked2WithPin1 = CryptoManager.testVerifierBlock(
            verifier2.cipherBase64,
            verifier2.ivBase64,
            vault2Id,
            CryptoManager.deriveVaultMasterKey(pin1, salt2)
        )
        assertFalse("PIN 1234 must NOT unlock Vault 2", unlocked2WithPin1)

        // 3. PIN 5678 unlocks Vault 2
        val unlocked2WithPin2 = CryptoManager.testVerifierBlock(
            verifier2.cipherBase64,
            verifier2.ivBase64,
            vault2Id,
            CryptoManager.deriveVaultMasterKey(pin2, salt2)
        )
        assertTrue("PIN 5678 should unlock Vault 2", unlocked2WithPin2)

        // 4. Invalid PIN 9999 fails on both vaults without leaking anything
        val unlocked1WithWrong = CryptoManager.testVerifierBlock(
            verifier1.cipherBase64,
            verifier1.ivBase64,
            vault1Id,
            CryptoManager.deriveVaultMasterKey(wrongPin, salt1)
        )
        val unlocked2WithWrong = CryptoManager.testVerifierBlock(
            verifier2.cipherBase64,
            verifier2.ivBase64,
            vault2Id,
            CryptoManager.deriveVaultMasterKey(wrongPin, salt2)
        )
        assertFalse("Wrong PIN should not unlock Vault 1", unlocked1WithWrong)
        assertFalse("Wrong PIN should not unlock Vault 2", unlocked2WithWrong)
    }

    @Test
    fun testAesGcmStringEncryption() {
        val salt = CryptoManager.generateRandomSalt()
        val key = CryptoManager.deriveVaultMasterKey("1234".toCharArray(), salt)
        val plaintext = "Sensitive Personal Document 2026"
        val encrypted = CryptoManager.encryptString(plaintext, key)
        assertNotEquals(plaintext, encrypted.ciphertextBase64)
        val decrypted = CryptoManager.decryptString(encrypted.ciphertextBase64, encrypted.ivBase64, key)
        assertEquals(plaintext, decrypted)
    }

    @Test
    fun testVariableLengthPinsFrom1To10Digits() {
        val vault1Id = UUID.randomUUID().toString()
        val vault2Id = UUID.randomUUID().toString()
        val salt1 = CryptoManager.generateRandomSalt()
        val salt2 = CryptoManager.generateRandomSalt()

        // Test 1-digit PIN
        val pin1Digit = "7".toCharArray()
        val key1 = CryptoManager.deriveVaultMasterKey(pin1Digit, salt1)
        val verifier1 = CryptoManager.createVerifierBlock(vault1Id, key1)
        assertTrue(CryptoManager.testVerifierBlock(verifier1.cipherBase64, verifier1.ivBase64, vault1Id, key1))

        // Test 10-digit PIN
        val pin10Digits = "1928374650".toCharArray()
        val key2 = CryptoManager.deriveVaultMasterKey(pin10Digits, salt2)
        val verifier2 = CryptoManager.createVerifierBlock(vault2Id, key2)
        assertTrue(CryptoManager.testVerifierBlock(verifier2.cipherBase64, verifier2.ivBase64, vault2Id, key2))

        // Mismatched check
        assertFalse(CryptoManager.testVerifierBlock(verifier1.cipherBase64, verifier1.ivBase64, vault1Id, key2))
    }

    @Test
    fun testChunkedStreamEncryptionEdgeSizesAndMultiChunk() {
        val key = ByteArray(32) { (it * 7 + 3).toByte() }
        val chunkSize = com.example.crypto.CryptoConstants.CHUNKED_STREAM_CHUNK_SIZE
        val sizes = listOf(0, 1, 17, chunkSize - 1, chunkSize, chunkSize + 1, chunkSize * 3 + 12345)

        for (size in sizes) {
            val plain = ByteArray(size) { ((it * 31 + 17) and 0xFF).toByte() }
            val encOut = java.io.ByteArrayOutputStream()
            val encryptedLen = CryptoManager.encryptStream(
                java.io.ByteArrayInputStream(plain),
                encOut,
                key
            )
            assertEquals("Returned plaintext length mismatch for size $size", size.toLong(), encryptedLen)

            val decOut = java.io.ByteArrayOutputStream()
            CryptoManager.decryptStream(
                java.io.ByteArrayInputStream(encOut.toByteArray()),
                decOut,
                key
            )
            org.junit.Assert.assertArrayEquals("Round-trip mismatch for size $size", plain, decOut.toByteArray())
        }
    }

    @Test
    fun testLegacySingleShotBlobRemainsDecryptable() {
        val key = ByteArray(32) { (it + 11).toByte() }
        val plain = "Legacy vault file content before chunked streaming upgrade".toByteArray(Charsets.UTF_8)

        // Produce a legacy format blob: 12-byte IV + single-shot AES-GCM ciphertext
        val iv = ByteArray(12) { (it + 1).toByte() }
        val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            javax.crypto.Cipher.ENCRYPT_MODE,
            javax.crypto.spec.SecretKeySpec(key, "AES"),
            javax.crypto.spec.GCMParameterSpec(128, iv)
        )
        val legacyBlob = java.io.ByteArrayOutputStream().apply {
            write(iv)
            write(cipher.doFinal(plain))
        }.toByteArray()

        val decOut = java.io.ByteArrayOutputStream()
        CryptoManager.decryptStream(java.io.ByteArrayInputStream(legacyBlob), decOut, key)
        org.junit.Assert.assertArrayEquals(plain, decOut.toByteArray())

        // Also verify reEncryptStream upgrades legacy blobs to new key
        val newKey = ByteArray(32) { (it + 99).toByte() }
        val reEncOut = java.io.ByteArrayOutputStream()
        CryptoManager.reEncryptStream(java.io.ByteArrayInputStream(legacyBlob), reEncOut, key, newKey)

        val reDecOut = java.io.ByteArrayOutputStream()
        CryptoManager.decryptStream(java.io.ByteArrayInputStream(reEncOut.toByteArray()), reDecOut, newKey)
        org.junit.Assert.assertArrayEquals(plain, reDecOut.toByteArray())
    }

    @Test
    fun testChunkedStreamReEncryptionAndTamperDetection() {
        val oldKey = ByteArray(32) { (it * 3).toByte() }
        val newKey = ByteArray(32) { (it * 5 + 1).toByte() }
        val chunkSize = com.example.crypto.CryptoConstants.CHUNKED_STREAM_CHUNK_SIZE
        val plain = ByteArray(chunkSize * 2 + 500) { (it and 0xFF).toByte() }

        val encOut = java.io.ByteArrayOutputStream()
        CryptoManager.encryptStream(java.io.ByteArrayInputStream(plain), encOut, oldKey)
        val encryptedBytes = encOut.toByteArray()

        // Re-encrypt under new key
        val reEncOut = java.io.ByteArrayOutputStream()
        CryptoManager.reEncryptStream(java.io.ByteArrayInputStream(encryptedBytes), reEncOut, oldKey, newKey)
        val decOut = java.io.ByteArrayOutputStream()
        CryptoManager.decryptStream(java.io.ByteArrayInputStream(reEncOut.toByteArray()), decOut, newKey)
        org.junit.Assert.assertArrayEquals(plain, decOut.toByteArray())

        // Verify wrong key fails
        var wrongKeyFailed = false
        try {
            CryptoManager.decryptStream(
                java.io.ByteArrayInputStream(encryptedBytes),
                java.io.ByteArrayOutputStream(),
                newKey
            )
        } catch (_: Throwable) {
            wrongKeyFailed = true
        }
        assertTrue("Decryption with wrong key must fail", wrongKeyFailed)

        // Verify bit-flip tampering fails
        val tampered = encryptedBytes.copyOf()
        tampered[tampered.size - 10] = (tampered[tampered.size - 10].toInt() xor 0xFF).toByte()
        var tamperFailed = false
        try {
            CryptoManager.decryptStream(
                java.io.ByteArrayInputStream(tampered),
                java.io.ByteArrayOutputStream(),
                oldKey
            )
        } catch (_: Throwable) {
            tamperFailed = true
        }
        assertTrue("Decryption of tampered chunk must fail", tamperFailed)

        // Verify truncation fails
        val truncated = encryptedBytes.copyOf(chunkSize + 40)
        var truncateFailed = false
        try {
            CryptoManager.decryptStream(
                java.io.ByteArrayInputStream(truncated),
                java.io.ByteArrayOutputStream(),
                oldKey
            )
        } catch (_: Throwable) {
            truncateFailed = true
        }
        assertTrue("Decryption of truncated stream must fail", truncateFailed)
    }
}
