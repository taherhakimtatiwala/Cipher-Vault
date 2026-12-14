package com.example.crypto

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class EncryptedData(
    val ciphertextBase64: String,
    val ivBase64: String
)

data class VerifierBlock(
    val cipherBase64: String,
    val ivBase64: String
)

/**
 * Enterprise Cryptographic Engine.
 * Implements hardware-backed Keystore binding, PBKDF2-HMAC-SHA256 key stretching,
 * and AES-256-GCM authenticated encryption for zero-knowledge plausible deniability.
 */
object CryptoManager {
    private val secureRandom = SecureRandom()

    /** Device-bound HMAC step. Replaceable so JVM tests can run without AndroidKeyStore. */
    internal var pepper: (ByteArray) -> ByteArray = ::keystorePepper

    @Synchronized
    private fun getOrCreatePepperKey(): SecretKey {
        val keyStore = KeyStore.getInstance(CryptoConstants.KEYSTORE_PROVIDER).apply { load(null) }
        (keyStore.getKey(CryptoConstants.KEYSTORE_PEPPER_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_HMAC_SHA256,
            CryptoConstants.KEYSTORE_PROVIDER
        )
        generator.init(
            KeyGenParameterSpec.Builder(
                CryptoConstants.KEYSTORE_PEPPER_ALIAS,
                KeyProperties.PURPOSE_SIGN
            ).build()
        )
        return generator.generateKey()
    }

    // No software fallback: if the Keystore fails, derivation fails.
    private fun keystorePepper(input: ByteArray): ByteArray {
        val mac = javax.crypto.Mac.getInstance("HmacSHA256")
        mac.init(getOrCreatePepperKey())
        return mac.doFinal(input)
    }

    /**
     * Generates a cryptographically strong 256-bit random salt.
     */
    fun generateRandomSalt(): ByteArray {
        val salt = ByteArray(CryptoConstants.KDF_SALT_LENGTH_BYTES)
        secureRandom.nextBytes(salt)
        return salt
    }

    /**
     * Derives an AES-256 key from a user PIN and vault-specific salt using PBKDF2-HMAC-SHA256,
     * then binds it to this device with a Keystore HMAC key.
     */
    fun deriveVaultMasterKey(pin: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin, salt, CryptoConstants.KDF_ITERATIONS, CryptoConstants.AES_KEY_SIZE_BITS)
        val skf = SecretKeyFactory.getInstance(CryptoConstants.KDF_ALGORITHM)
        val pbkdf2Key = skf.generateSecret(spec).encoded
        spec.clearPassword()
        return try {
            pepper(pbkdf2Key)
        } finally {
            pbkdf2Key.fill(0)
        }
    }

    /**
     * Creates a verification block (canary) for a vault.
     * When a PIN is tested, decrypting this block proves ownership without revealing the PIN.
     */
    fun createVerifierBlock(vaultId: String, derivedKey: ByteArray): VerifierBlock {
        val payload = "${CryptoConstants.CANARY_MAGIC}:$vaultId".toByteArray(StandardCharsets.UTF_8)
        val encrypted = encryptBytes(payload, derivedKey)
        return VerifierBlock(encrypted.ciphertextBase64, encrypted.ivBase64)
    }

    /**
     * Tests whether a derived key decrypts a vault's verification block.
     * Performs constant-time comparison on the decrypted magic string.
     */
    fun testVerifierBlock(
        cipherBase64: String,
        ivBase64: String,
        vaultId: String,
        derivedKey: ByteArray
    ): Boolean {
        return try {
            val decryptedBytes = decryptBytes(cipherBase64, ivBase64, derivedKey)
            val expected = "${CryptoConstants.CANARY_MAGIC}:$vaultId".toByteArray(StandardCharsets.UTF_8)
            MessageDigest.isEqual(decryptedBytes, expected)
        } catch (_: Throwable) {
            false
        }
    }

    fun base64Encode(bytes: ByteArray): String {
        return try {
            java.util.Base64.getEncoder().encodeToString(bytes)
        } catch (_: Throwable) {
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        }
    }

    fun base64Decode(str: String): ByteArray {
        return try {
            java.util.Base64.getDecoder().decode(str)
        } catch (_: Throwable) {
            Base64.decode(str, Base64.NO_WRAP)
        }
    }

    /**
     * Encrypts plaintext bytes using AES-256-GCM.
     */
    fun encryptBytes(plaintext: ByteArray, keyBytes: ByteArray): EncryptedData {
        val iv = ByteArray(CryptoConstants.GCM_IV_LENGTH_BYTES)
        secureRandom.nextBytes(iv)
        val cipher = Cipher.getInstance(CryptoConstants.AES_CIPHER_ALGORITHM)
        val keySpec = SecretKeySpec(keyBytes, "AES")
        val gcmSpec = GCMParameterSpec(CryptoConstants.GCM_TAG_LENGTH_BITS, iv)
        cipher.init(Cipher.ENCRYPT_MODE, keySpec, gcmSpec)
        val ciphertext = cipher.doFinal(plaintext)
        return EncryptedData(
            ciphertextBase64 = base64Encode(ciphertext),
            ivBase64 = base64Encode(iv)
        )
    }

    /**
     * Decrypts ciphertext bytes using AES-256-GCM.
     * Throws exception if authenticated tag is invalid or tampered with.
     */
    fun decryptBytes(ciphertextBase64: String, ivBase64: String, keyBytes: ByteArray): ByteArray {
        val ciphertext = base64Decode(ciphertextBase64)
        val iv = base64Decode(ivBase64)
        val cipher = Cipher.getInstance(CryptoConstants.AES_CIPHER_ALGORITHM)
        val keySpec = SecretKeySpec(keyBytes, "AES")
        val gcmSpec = GCMParameterSpec(CryptoConstants.GCM_TAG_LENGTH_BITS, iv)
        cipher.init(Cipher.DECRYPT_MODE, keySpec, gcmSpec)
        return cipher.doFinal(ciphertext)
    }

    /**
     * Encrypts a UTF-8 string with AES-256-GCM.
     */
    fun encryptString(plaintext: String, keyBytes: ByteArray): EncryptedData {
        return encryptBytes(plaintext.toByteArray(StandardCharsets.UTF_8), keyBytes)
    }

    /**
     * Decrypts a UTF-8 string with AES-256-GCM.
     */
    fun decryptString(ciphertextBase64: String, ivBase64: String, keyBytes: ByteArray): String {
        val decryptedBytes = decryptBytes(ciphertextBase64, ivBase64, keyBytes)
        return String(decryptedBytes, StandardCharsets.UTF_8)
    }

    /**
     * Encrypts an arbitrary InputStream into an OutputStream using chunked AES-256-GCM.
     *
     * Android's Conscrypt AES/GCM Cipher buffers the entire payload in heap until doFinal(),
     * causing OutOfMemoryError on large files (e.g., 100MB+ .zip archives or videos).
     * Chunked AEAD processes fixed 256 KB chunks with unique derived nonces and chunk-bound AAD
     * (including a final-chunk flag to prevent truncation or reordering), keeping RAM usage constant.
     *
     * @return Total number of plaintext bytes encrypted.
     */
    fun encryptStream(
        input: InputStream,
        output: OutputStream,
        keyBytes: ByteArray,
        onBytesProcessed: ((Long) -> Unit)? = null
    ): Long {
        val chunkSize = CryptoConstants.CHUNKED_STREAM_CHUNK_SIZE
        val tagLen = CryptoConstants.GCM_TAG_LENGTH_BYTES
        val baseNonce = ByteArray(CryptoConstants.CHUNKED_STREAM_BASE_NONCE_BYTES)
        secureRandom.nextBytes(baseNonce)

        // Write 20-byte chunked stream header: magic (8B) || chunkSize (4B BE) || baseNonce (8B)
        output.write(CryptoConstants.CHUNKED_STREAM_MAGIC)
        writeIntBigEndian(output, chunkSize)
        output.write(baseNonce)

        val cipher = Cipher.getInstance(CryptoConstants.AES_CIPHER_ALGORITHM)
        val keySpec = SecretKeySpec(keyBytes, "AES")
        val plainBuf = ByteArray(chunkSize)
        val cipherBuf = ByteArray(chunkSize + tagLen)
        val chunkIv = ByteArray(CryptoConstants.GCM_IV_LENGTH_BYTES)
        val aad = ByteArray(5) // 4-byte chunkIndex + 1-byte finalFlag
        System.arraycopy(baseNonce, 0, chunkIv, 0, baseNonce.size)

        var totalPlainBytes = 0L
        try {
            fun encryptAndWriteChunk(chunkIndex: Int, isFinal: Boolean, plainLen: Int) {
                putIntBigEndian(chunkIv, CryptoConstants.CHUNKED_STREAM_BASE_NONCE_BYTES, chunkIndex)
                putIntBigEndian(aad, 0, chunkIndex)
                aad[4] = if (isFinal) 1 else 0

                val gcmSpec = GCMParameterSpec(CryptoConstants.GCM_TAG_LENGTH_BITS, chunkIv)
                cipher.init(Cipher.ENCRYPT_MODE, keySpec, gcmSpec)
                cipher.updateAAD(aad)
                val cipherLen = cipher.doFinal(plainBuf, 0, plainLen, cipherBuf, 0)

                output.write(if (isFinal) 1 else 0)
                writeIntBigEndian(output, cipherLen)
                output.write(cipherBuf, 0, cipherLen)
            }

            var carryByte = input.read()
            if (carryByte == -1) {
                // Empty input stream: emit a single authenticated empty final chunk
                encryptAndWriteChunk(chunkIndex = 0, isFinal = true, plainLen = 0)
            } else {
                var chunkIndex = 0
                while (carryByte != -1) {
                    if (chunkIndex < 0) {
                        throw IllegalStateException("Encrypted stream exceeded maximum chunk count")
                    }
                    plainBuf[0] = carryByte.toByte()
                    var filled = 1
                    while (filled < chunkSize) {
                        val r = input.read(plainBuf, filled, chunkSize - filled)
                        if (r == -1) break
                        filled += r
                    }
                    carryByte = if (filled == chunkSize) input.read() else -1
                    val isFinal = (carryByte == -1)
                    encryptAndWriteChunk(chunkIndex, isFinal, filled)
                    totalPlainBytes += filled
                    onBytesProcessed?.invoke(totalPlainBytes)
                    chunkIndex++
                }
            }
            output.flush()
            return totalPlainBytes
        } finally {
            zeroize(plainBuf)
        }
    }

    /**
     * Decrypts an encrypted stream created by encryptStream into an output stream.
     * Supports both the chunked AES-256-GCM format (constant RAM for arbitrarily large files)
     * and legacy single-shot 12-byte-IV AES-256-GCM blobs for backwards compatibility.
     */
    fun decryptStream(
        input: InputStream,
        output: OutputStream,
        keyBytes: ByteArray
    ) {
        val magicLen = CryptoConstants.CHUNKED_STREAM_MAGIC.size
        val headerPrefix = ByteArray(magicLen)
        if (!readExactBytes(input, headerPrefix, 0, magicLen)) {
            throw IllegalArgumentException("Premature EOF while reading stream header")
        }

        if (headerPrefix.contentEquals(CryptoConstants.CHUNKED_STREAM_MAGIC)) {
            decryptChunkedStreamBody(input, output, keyBytes)
        } else {
            // Legacy single-shot AES-GCM blob: headerPrefix holds first 8 bytes of the 12-byte IV
            val iv = ByteArray(CryptoConstants.GCM_IV_LENGTH_BYTES)
            System.arraycopy(headerPrefix, 0, iv, 0, magicLen)
            if (!readExactBytes(input, iv, magicLen, iv.size - magicLen)) {
                throw IllegalArgumentException("Premature EOF while reading legacy IV header")
            }
            val cipher = Cipher.getInstance(CryptoConstants.AES_CIPHER_ALGORITHM)
            val keySpec = SecretKeySpec(keyBytes, "AES")
            val gcmSpec = GCMParameterSpec(CryptoConstants.GCM_TAG_LENGTH_BITS, iv)
            cipher.init(Cipher.DECRYPT_MODE, keySpec, gcmSpec)
            val cipherIn = CipherInputStream(input, cipher)
            val buffer = ByteArray(CryptoConstants.STREAM_BUFFER_SIZE)
            try {
                var bytesRead: Int
                while (cipherIn.read(buffer).also { bytesRead = it } != -1) {
                    output.write(buffer, 0, bytesRead)
                }
                output.flush()
            } finally {
                zeroize(buffer)
                cipherIn.close()
            }
        }
    }

    /**
     * Re-encrypts an encrypted blob stream from oldKeyBytes to newKeyBytes in constant memory
     * without writing plaintext to disk or buffering the full file in RAM.
     */
    fun reEncryptStream(
        input: InputStream,
        output: OutputStream,
        oldKeyBytes: ByteArray,
        newKeyBytes: ByteArray
    ) {
        val magicLen = CryptoConstants.CHUNKED_STREAM_MAGIC.size
        val headerPrefix = ByteArray(magicLen)
        if (!readExactBytes(input, headerPrefix, 0, magicLen)) {
            throw IllegalArgumentException("Premature EOF while reading stream header")
        }

        if (headerPrefix.contentEquals(CryptoConstants.CHUNKED_STREAM_MAGIC)) {
            val chunkSize = readIntBigEndian(input)
            if (chunkSize <= 0 || chunkSize > CryptoConstants.CHUNKED_STREAM_MAX_CHUNK_SIZE) {
                throw IllegalArgumentException("Invalid encrypted stream chunk size: $chunkSize")
            }
            val oldBaseNonce = ByteArray(CryptoConstants.CHUNKED_STREAM_BASE_NONCE_BYTES)
            if (!readExactBytes(input, oldBaseNonce, 0, oldBaseNonce.size)) {
                throw IllegalArgumentException("Premature EOF while reading base nonce")
            }

            val newBaseNonce = ByteArray(CryptoConstants.CHUNKED_STREAM_BASE_NONCE_BYTES)
            secureRandom.nextBytes(newBaseNonce)
            output.write(CryptoConstants.CHUNKED_STREAM_MAGIC)
            writeIntBigEndian(output, chunkSize)
            output.write(newBaseNonce)

            val tagLen = CryptoConstants.GCM_TAG_LENGTH_BYTES
            val decCipher = Cipher.getInstance(CryptoConstants.AES_CIPHER_ALGORITHM)
            val encCipher = Cipher.getInstance(CryptoConstants.AES_CIPHER_ALGORITHM)
            val oldKeySpec = SecretKeySpec(oldKeyBytes, "AES")
            val newKeySpec = SecretKeySpec(newKeyBytes, "AES")
            val oldIv = ByteArray(CryptoConstants.GCM_IV_LENGTH_BYTES)
            val newIv = ByteArray(CryptoConstants.GCM_IV_LENGTH_BYTES)
            System.arraycopy(oldBaseNonce, 0, oldIv, 0, oldBaseNonce.size)
            System.arraycopy(newBaseNonce, 0, newIv, 0, newBaseNonce.size)
            val aad = ByteArray(5)

            val cipherInBuf = ByteArray(chunkSize + tagLen)
            val plainBuf = ByteArray(chunkSize)
            val cipherOutBuf = ByteArray(chunkSize + tagLen)

            try {
                var chunkIndex = 0
                var sawFinal = false
                while (!sawFinal) {
                    val flagByte = input.read()
                    if (flagByte == -1) {
                        throw IllegalArgumentException("Truncated encrypted stream before final chunk")
                    }
                    if (flagByte != 0 && flagByte != 1) {
                        throw IllegalArgumentException("Invalid encrypted chunk flag: $flagByte")
                    }
                    val isFinal = (flagByte == 1)
                    val cipherLen = readIntBigEndian(input)
                    if (cipherLen < tagLen || cipherLen > chunkSize + tagLen) {
                        throw IllegalArgumentException("Invalid encrypted chunk length: $cipherLen")
                    }
                    if (!readExactBytes(input, cipherInBuf, 0, cipherLen)) {
                        throw IllegalArgumentException("Premature EOF inside encrypted chunk $chunkIndex")
                    }

                    putIntBigEndian(oldIv, CryptoConstants.CHUNKED_STREAM_BASE_NONCE_BYTES, chunkIndex)
                    putIntBigEndian(newIv, CryptoConstants.CHUNKED_STREAM_BASE_NONCE_BYTES, chunkIndex)
                    putIntBigEndian(aad, 0, chunkIndex)
                    aad[4] = flagByte.toByte()

                    decCipher.init(Cipher.DECRYPT_MODE, oldKeySpec, GCMParameterSpec(CryptoConstants.GCM_TAG_LENGTH_BITS, oldIv))
                    decCipher.updateAAD(aad)
                    val plainLen = decCipher.doFinal(cipherInBuf, 0, cipherLen, plainBuf, 0)

                    encCipher.init(Cipher.ENCRYPT_MODE, newKeySpec, GCMParameterSpec(CryptoConstants.GCM_TAG_LENGTH_BITS, newIv))
                    encCipher.updateAAD(aad)
                    val outCipherLen = encCipher.doFinal(plainBuf, 0, plainLen, cipherOutBuf, 0)

                    output.write(flagByte)
                    writeIntBigEndian(output, outCipherLen)
                    output.write(cipherOutBuf, 0, outCipherLen)

                    if (isFinal) {
                        if (input.read() != -1) {
                            throw IllegalArgumentException("Unexpected trailing data after final encrypted chunk")
                        }
                        sawFinal = true
                    }
                    chunkIndex++
                }
                output.flush()
            } finally {
                zeroize(plainBuf)
            }
        } else {
            // Upgrade legacy single-shot blob into chunked format while re-encrypting
            val iv = ByteArray(CryptoConstants.GCM_IV_LENGTH_BYTES)
            System.arraycopy(headerPrefix, 0, iv, 0, magicLen)
            if (!readExactBytes(input, iv, magicLen, iv.size - magicLen)) {
                throw IllegalArgumentException("Premature EOF while reading legacy IV header")
            }
            val decCipher = Cipher.getInstance(CryptoConstants.AES_CIPHER_ALGORITHM)
            val oldKeySpec = SecretKeySpec(oldKeyBytes, "AES")
            decCipher.init(Cipher.DECRYPT_MODE, oldKeySpec, GCMParameterSpec(CryptoConstants.GCM_TAG_LENGTH_BITS, iv))
            CipherInputStream(input, decCipher).use { cipherIn ->
                encryptStream(cipherIn, output, newKeyBytes)
            }
        }
    }

    private fun decryptChunkedStreamBody(
        input: InputStream,
        output: OutputStream,
        keyBytes: ByteArray
    ) {
        val chunkSize = readIntBigEndian(input)
        if (chunkSize <= 0 || chunkSize > CryptoConstants.CHUNKED_STREAM_MAX_CHUNK_SIZE) {
            throw IllegalArgumentException("Invalid encrypted stream chunk size: $chunkSize")
        }
        val baseNonce = ByteArray(CryptoConstants.CHUNKED_STREAM_BASE_NONCE_BYTES)
        if (!readExactBytes(input, baseNonce, 0, baseNonce.size)) {
            throw IllegalArgumentException("Premature EOF while reading base nonce")
        }

        val tagLen = CryptoConstants.GCM_TAG_LENGTH_BYTES
        val cipher = Cipher.getInstance(CryptoConstants.AES_CIPHER_ALGORITHM)
        val keySpec = SecretKeySpec(keyBytes, "AES")
        val chunkIv = ByteArray(CryptoConstants.GCM_IV_LENGTH_BYTES)
        System.arraycopy(baseNonce, 0, chunkIv, 0, baseNonce.size)
        val aad = ByteArray(5)

        val cipherBuf = ByteArray(chunkSize + tagLen)
        val plainBuf = ByteArray(chunkSize)

        try {
            var chunkIndex = 0
            var sawFinal = false
            while (!sawFinal) {
                val flagByte = input.read()
                if (flagByte == -1) {
                    throw IllegalArgumentException("Truncated encrypted stream before final chunk")
                }
                if (flagByte != 0 && flagByte != 1) {
                    throw IllegalArgumentException("Invalid encrypted chunk flag: $flagByte")
                }
                val isFinal = (flagByte == 1)
                val cipherLen = readIntBigEndian(input)
                if (cipherLen < tagLen || cipherLen > chunkSize + tagLen) {
                    throw IllegalArgumentException("Invalid encrypted chunk length: $cipherLen")
                }
                if (!readExactBytes(input, cipherBuf, 0, cipherLen)) {
                    throw IllegalArgumentException("Premature EOF inside encrypted chunk $chunkIndex")
                }

                putIntBigEndian(chunkIv, CryptoConstants.CHUNKED_STREAM_BASE_NONCE_BYTES, chunkIndex)
                putIntBigEndian(aad, 0, chunkIndex)
                aad[4] = flagByte.toByte()

                val gcmSpec = GCMParameterSpec(CryptoConstants.GCM_TAG_LENGTH_BITS, chunkIv)
                cipher.init(Cipher.DECRYPT_MODE, keySpec, gcmSpec)
                cipher.updateAAD(aad)
                val plainLen = cipher.doFinal(cipherBuf, 0, cipherLen, plainBuf, 0)
                if (plainLen > 0) {
                    output.write(plainBuf, 0, plainLen)
                }

                if (isFinal) {
                    if (input.read() != -1) {
                        throw IllegalArgumentException("Unexpected trailing data after final encrypted chunk")
                    }
                    sawFinal = true
                }
                chunkIndex++
            }
            output.flush()
        } finally {
            zeroize(plainBuf)
        }
    }

    private fun readExactBytes(input: InputStream, dest: ByteArray, offset: Int, length: Int): Boolean {
        var total = 0
        while (total < length) {
            val r = input.read(dest, offset + total, length - total)
            if (r == -1) return false
            total += r
        }
        return true
    }

    private fun putIntBigEndian(dest: ByteArray, offset: Int, value: Int) {
        dest[offset] = (value ushr 24).toByte()
        dest[offset + 1] = (value ushr 16).toByte()
        dest[offset + 2] = (value ushr 8).toByte()
        dest[offset + 3] = value.toByte()
    }

    private fun writeIntBigEndian(output: OutputStream, value: Int) {
        output.write((value ushr 24) and 0xFF)
        output.write((value ushr 16) and 0xFF)
        output.write((value ushr 8) and 0xFF)
        output.write(value and 0xFF)
    }

    private fun readIntBigEndian(input: InputStream): Int {
        val b0 = input.read()
        val b1 = input.read()
        val b2 = input.read()
        val b3 = input.read()
        if ((b0 or b1 or b2 or b3) < 0) {
            throw IllegalArgumentException("Premature EOF while reading 32-bit integer")
        }
        return (b0 shl 24) or (b1 shl 16) or (b2 shl 8) or b3
    }

    /**
     * Securely overwrites sensitive memory arrays in RAM.
     */
    fun zeroize(bytes: ByteArray) {
        bytes.fill(0)
    }

    fun zeroize(chars: CharArray) {
        chars.fill('0')
    }

    private const val BIOMETRIC_KEY_ALIAS = "CipherVault_BiometricKey"

    private fun getOrCreateBiometricKeystoreKey(): SecretKey? {
        return try {
            val keyStore = KeyStore.getInstance(CryptoConstants.KEYSTORE_PROVIDER)
            keyStore.load(null)
            if (!keyStore.containsAlias(BIOMETRIC_KEY_ALIAS)) {
                val keyGenerator = KeyGenerator.getInstance(
                    KeyProperties.KEY_ALGORITHM_AES,
                    CryptoConstants.KEYSTORE_PROVIDER
                )
                val spec = KeyGenParameterSpec.Builder(
                    BIOMETRIC_KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(CryptoConstants.AES_KEY_SIZE_BITS)
                    .build()
                keyGenerator.init(spec)
                keyGenerator.generateKey()
            }
            keyStore.getKey(BIOMETRIC_KEY_ALIAS, null) as? SecretKey
        } catch (_: Throwable) {
            null
        }
    }

    fun encryptBiometricSecret(secret: ByteArray): EncryptedData? {
        return try {
            val key = getOrCreateBiometricKeystoreKey() ?: return null
            val cipher = Cipher.getInstance(CryptoConstants.AES_CIPHER_ALGORITHM)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(secret)
            EncryptedData(
                ciphertextBase64 = base64Encode(ciphertext),
                ivBase64 = base64Encode(iv)
            )
        } catch (_: Throwable) {
            null
        }
    }

    fun decryptBiometricSecret(ciphertextBase64: String, ivBase64: String): ByteArray? {
        return try {
            val key = getOrCreateBiometricKeystoreKey() ?: return null
            val ciphertext = base64Decode(ciphertextBase64)
            val iv = base64Decode(ivBase64)
            val cipher = Cipher.getInstance(CryptoConstants.AES_CIPHER_ALGORITHM)
            val gcmSpec = GCMParameterSpec(CryptoConstants.GCM_TAG_LENGTH_BITS, iv)
            cipher.init(Cipher.DECRYPT_MODE, key, gcmSpec)
            cipher.doFinal(ciphertext)
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Ensures an export filename has a legitimate extension that matches its MIME type
     * and VaultItemType, preventing blank preview or thumbnail errors on the destination device.
     */
    fun resolveExportDetails(
        originalName: String,
        mimeType: String,
        itemType: com.example.data.VaultItemType
    ): Pair<String, String> {
        var cleanName = originalName.trim()
        if (cleanName.isBlank()) cleanName = "Exported_File_${System.currentTimeMillis()}"

        val resolvedMime: String
        val resolvedExtension: String

        when {
            itemType == com.example.data.VaultItemType.PHOTO || mimeType.startsWith("image/") -> {
                resolvedMime = if (mimeType.startsWith("image/")) mimeType else "image/jpeg"
                resolvedExtension = when {
                    resolvedMime.contains("png") -> ".png"
                    resolvedMime.contains("webp") -> ".webp"
                    resolvedMime.contains("gif") -> ".gif"
                    else -> ".jpg"
                }
            }
            itemType == com.example.data.VaultItemType.VIDEO || mimeType.startsWith("video/") -> {
                resolvedMime = if (mimeType.startsWith("video/")) mimeType else "video/mp4"
                resolvedExtension = when {
                    resolvedMime.contains("mkv") -> ".mkv"
                    resolvedMime.contains("webm") -> ".webm"
                    else -> ".mp4"
                }
            }
            itemType == com.example.data.VaultItemType.AUDIO || mimeType.startsWith("audio/") -> {
                resolvedMime = if (mimeType.startsWith("audio/")) mimeType else "audio/mp4"
                resolvedExtension = when {
                    resolvedMime.contains("mpeg") || resolvedMime.contains("mp3") -> ".mp3"
                    resolvedMime.contains("ogg") -> ".ogg"
                    resolvedMime.contains("wav") -> ".wav"
                    else -> ".m4a"
                }
            }
            itemType == com.example.data.VaultItemType.NOTE -> {
                resolvedMime = "text/plain"
                resolvedExtension = ".txt"
            }
            else -> {
                resolvedMime = if (mimeType.isNotBlank() && mimeType != "*/*") mimeType else "application/octet-stream"
                resolvedExtension = when {
                    resolvedMime.contains("pdf") -> ".pdf"
                    resolvedMime.contains("zip") -> ".zip"
                    resolvedMime.contains("json") -> ".json"
                    resolvedMime.contains("plain") -> ".txt"
                    cleanName.contains(".") -> ""
                    else -> ".bin"
                }
            }
        }

        val currentExt = if (cleanName.contains(".")) cleanName.substringAfterLast(".").lowercase() else ""

        val finalFileName = when {
            itemType == com.example.data.VaultItemType.PHOTO || mimeType.startsWith("image/") -> {
                val validImageExts = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif")
                if (currentExt in validImageExts) {
                    cleanName
                } else if (currentExt in setOf("bin", "tmp", "dat", "download", "part", "file") || !cleanName.contains(".")) {
                    val base = if (cleanName.contains(".")) cleanName.substringBeforeLast(".") else cleanName
                    base + resolvedExtension
                } else {
                    cleanName + resolvedExtension
                }
            }
            itemType == com.example.data.VaultItemType.VIDEO || mimeType.startsWith("video/") -> {
                val validVideoExts = setOf("mp4", "mkv", "webm", "mov", "3gp", "avi", "ts")
                if (currentExt in validVideoExts) {
                    cleanName
                } else if (currentExt in setOf("bin", "tmp", "dat", "download", "part", "file") || !cleanName.contains(".")) {
                    val base = if (cleanName.contains(".")) cleanName.substringBeforeLast(".") else cleanName
                    base + resolvedExtension
                } else {
                    cleanName + resolvedExtension
                }
            }
            itemType == com.example.data.VaultItemType.AUDIO || mimeType.startsWith("audio/") -> {
                val validAudioExts = setOf("mp3", "m4a", "wav", "ogg", "aac", "flac", "wma", "opus")
                if (currentExt in validAudioExts) {
                    cleanName
                } else if (currentExt in setOf("bin", "tmp", "dat", "download", "part", "file") || !cleanName.contains(".")) {
                    val base = if (cleanName.contains(".")) cleanName.substringBeforeLast(".") else cleanName
                    base + resolvedExtension
                } else {
                    cleanName + resolvedExtension
                }
            }
            itemType == com.example.data.VaultItemType.NOTE -> {
                if (currentExt == "txt") cleanName else "$cleanName.txt"
            }
            else -> {
                val hasValidExt = cleanName.contains(".") && currentExt.length in 2..5 && currentExt !in setOf("bin", "tmp", "dat")
                if (hasValidExt) {
                    cleanName
                } else {
                    cleanName + resolvedExtension
                }
            }
        }

        return Pair(finalFileName, resolvedMime)
    }
}
