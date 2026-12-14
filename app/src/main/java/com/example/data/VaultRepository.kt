package com.example.data

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.webkit.MimeTypeMap
import com.example.crypto.CryptoConstants
import com.example.crypto.CryptoManager
import com.example.crypto.FileShredder
import com.example.crypto.ShredResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.UUID

/**
 * Memory-safe representation of an active, unlocked vault session.
 * The masterKey is kept in RAM during the session and zeroized upon lock.
 */
data class ActiveVaultSession(
    val vaultId: String,
    val name: String,
    val colorCode: Long,
    var masterKey: ByteArray,
    val isDuressDecoy: Boolean,
    val isBiometricAllowed: Boolean,
    val credentialType: com.example.crypto.CredentialType = com.example.crypto.CredentialType.PIN,
    val isDefaultVault: Boolean = !isDuressDecoy
) {
    fun lock() {
        CryptoManager.zeroize(masterKey)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as ActiveVaultSession
        return vaultId == other.vaultId &&
            name == other.name &&
            colorCode == other.colorCode &&
            isDuressDecoy == other.isDuressDecoy &&
            isBiometricAllowed == other.isBiometricAllowed &&
            credentialType == other.credentialType &&
            isDefaultVault == other.isDefaultVault
    }

    override fun hashCode(): Int {
        var result = vaultId.hashCode()
        result = 31 * result + name.hashCode()
        result = 31 * result + colorCode.hashCode()
        result = 31 * result + isDuressDecoy.hashCode()
        result = 31 * result + isBiometricAllowed.hashCode()
        result = 31 * result + credentialType.hashCode()
        result = 31 * result + isDefaultVault.hashCode()
        return result
    }
}

/**
 * Decrypted in-memory representation of a vault item for UI presentation.
 */
data class DecryptedVaultItem(
    val entity: VaultItemEntity,
    val plainName: String,
    val plainMimeType: String,
    val plainContent: String?,
    val sizeBytes: Long,
    val formattedSize: String,
    val thumbnailFile: File? = null
)

class VaultRepository(
    private val context: Context,
    private val database: AppDatabase
) {
    private val vaultDao = database.vaultDao()
    private val itemDao = database.vaultItemDao()

    private val blobStorageDir: File by lazy {
        val dir = File(context.filesDir, CryptoConstants.VAULT_STORAGE_DIR)
        if (!dir.exists()) dir.mkdirs()
        dir
    }

    private val prefs = context.getSharedPreferences("cipher_vault_biometrics", Context.MODE_PRIVATE)

    private fun getOrCreateFallbackBiometricKey(): ByteArray {
        val keyFile = File(context.filesDir, "cipher_vault_bio_fallback.key")
        return if (keyFile.exists() && keyFile.length() == 32L) {
            keyFile.readBytes()
        } else {
            val keyBytes = ByteArray(32)
            java.security.SecureRandom().nextBytes(keyBytes)
            keyFile.writeBytes(keyBytes)
            keyBytes
        }
    }

    suspend fun saveBiometricBinding(vaultId: String, masterKey: ByteArray): Boolean = withContext(Dispatchers.IO) {
        val keyCopy = masterKey.copyOf()
        try {
            // Attempt Keystore-backed encryption first and immediately verify round-trip decryption
            try {
                val encData = CryptoManager.encryptBiometricSecret(keyCopy)
                if (encData != null) {
                    val verify = CryptoManager.decryptBiometricSecret(encData.ciphertextBase64, encData.ivBase64)
                    if (verify != null && verify.contentEquals(keyCopy)) {
                        CryptoManager.zeroize(verify)
                        val committed = prefs.edit()
                            .putString("bio_vault_id", vaultId)
                            .putString("bio_cipher", encData.ciphertextBase64)
                            .putString("bio_iv", encData.ivBase64)
                            .putBoolean("bio_use_fallback", false)
                            .commit()
                        if (committed) return@withContext true
                    } else if (verify != null) {
                        CryptoManager.zeroize(verify)
                    }
                }
            } catch (e: Throwable) {
                android.util.Log.w("VaultRepository", "Keystore biometric encryption skipped: ${e.message}")
            }

            // Resilient fallback: app-private AES-256 key
            try {
                val fallbackKey = getOrCreateFallbackBiometricKey()
                val encData = CryptoManager.encryptBytes(keyCopy, fallbackKey)
                val committed = prefs.edit()
                    .putString("bio_vault_id", vaultId)
                    .putString("bio_cipher", encData.ciphertextBase64)
                    .putString("bio_iv", encData.ivBase64)
                    .putBoolean("bio_use_fallback", true)
                    .commit()
                committed
            } catch (e: Throwable) {
                android.util.Log.e("VaultRepository", "Fallback biometric encryption error: ${e.message}", e)
                false
            }
        } finally {
            CryptoManager.zeroize(keyCopy)
        }
    }

    suspend fun clearBiometricBinding() = withContext(Dispatchers.IO) {
        prefs.edit().clear().commit()
    }

    suspend fun hasValidBiometricBinding(): Boolean = withContext(Dispatchers.IO) {
        val defaultVault = getDefaultVault() ?: return@withContext false
        if (!defaultVault.isBiometricAllowed) return@withContext false
        val savedVaultId = prefs.getString("bio_vault_id", null)
        if (savedVaultId != null && savedVaultId != defaultVault.vaultId) return@withContext false
        val cipher = prefs.getString("bio_cipher", null) ?: return@withContext false
        val iv = prefs.getString("bio_iv", null) ?: return@withContext false
        cipher.isNotBlank() && iv.isNotBlank()
    }

    /**
     * Unlocks the designated Default Vault strictly and directly using stored encrypted master key
     * upon successful biometric authentication. Decoy/hidden vaults can never be unlocked via biometrics.
     */
    suspend fun unlockBiometricDefaultVaultDirectly(): ActiveVaultSession? = withContext(Dispatchers.IO) {
        val allVaults = vaultDao.getAllVaults()
        // Strictly target ONLY the default (primary) non-decoy vault (earliest created)
        val defaultVault = allVaults.firstOrNull { !it.isDuressDecoy } ?: allVaults.firstOrNull() ?: return@withContext null

        if (!defaultVault.isBiometricAllowed) {
            return@withContext null
        }

        val cipher = prefs.getString("bio_cipher", null) ?: return@withContext null
        val iv = prefs.getString("bio_iv", null) ?: return@withContext null
        val useFallback = prefs.getBoolean("bio_use_fallback", false)

        val masterKey: ByteArray? = if (useFallback) {
            try {
                val fallbackKey = getOrCreateFallbackBiometricKey()
                CryptoManager.decryptBytes(cipher, iv, fallbackKey)
            } catch (_: Throwable) {
                null
            }
        } else {
            val fromKeystore = try {
                CryptoManager.decryptBiometricSecret(cipher, iv)
            } catch (_: Throwable) {
                null
            }
            fromKeystore ?: run {
                try {
                    val fallbackKey = getOrCreateFallbackBiometricKey()
                    CryptoManager.decryptBytes(cipher, iv, fallbackKey)
                } catch (_: Throwable) {
                    null
                }
            }
        }

        if (masterKey == null) return@withContext null

        val isValid = CryptoManager.testVerifierBlock(
            cipherBase64 = defaultVault.verifierCipherBase64,
            ivBase64 = defaultVault.verifierIvBase64,
            vaultId = defaultVault.vaultId,
            derivedKey = masterKey
        )

        if (isValid) {
            val decryptedName = CryptoManager.decryptString(defaultVault.encryptedName, defaultVault.encryptedNameIv, masterKey)
            val parsedType = try {
                com.example.crypto.CredentialType.valueOf(defaultVault.credentialType)
            } catch (_: Throwable) {
                com.example.crypto.CredentialType.PIN
            }
            ActiveVaultSession(
                vaultId = defaultVault.vaultId,
                name = decryptedName,
                colorCode = defaultVault.colorCode,
                masterKey = masterKey,
                isDuressDecoy = false,
                isBiometricAllowed = true,
                credentialType = parsedType,
                isDefaultVault = true
            )
        } else {
            CryptoManager.zeroize(masterKey)
            null
        }
    }

    suspend fun getDefaultVault(): VaultEntity? = withContext(Dispatchers.IO) {
        val allVaults = vaultDao.getAllVaults()
        allVaults.firstOrNull { !it.isDuressDecoy } ?: allVaults.firstOrNull()
    }

    /**
     * Checks if any vault currently exists in the database.
     */
    suspend fun hasAnyVaults(): Boolean = withContext(Dispatchers.IO) {
        vaultDao.getAllVaults().isNotEmpty()
    }

    suspend fun getVaultCount(): Int = withContext(Dispatchers.IO) {
        vaultDao.getAllVaults().size
    }

    /**
     * Attempts to unlock any vault matching the provided PIN.
     * Evaluates all stored vaults in uniform order to preserve Plausible Deniability.
     */
    suspend fun unlockWithPin(pin: CharArray): ActiveVaultSession? = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        val allVaults = vaultDao.getAllVaults()
        var matchedSession: ActiveVaultSession? = null

        val defaultVaultId = (allVaults.firstOrNull { !it.isDuressDecoy } ?: allVaults.firstOrNull())?.vaultId

        for (vault in allVaults) {
            val salt = Base64.decode(vault.saltBase64, Base64.NO_WRAP)
            val candidateKey = CryptoManager.deriveVaultMasterKey(pin, salt)

            val isValid = CryptoManager.testVerifierBlock(
                cipherBase64 = vault.verifierCipherBase64,
                ivBase64 = vault.verifierIvBase64,
                vaultId = vault.vaultId,
                derivedKey = candidateKey
            )

            if (isValid) {
                val decryptedName = CryptoManager.decryptString(
                    vault.encryptedName,
                    vault.encryptedNameIv,
                    candidateKey
                )
                val parsedType = try {
                    com.example.crypto.CredentialType.valueOf(vault.credentialType)
                } catch (_: Throwable) {
                    val str = String(pin)
                    if (str.startsWith(com.example.crypto.CredentialUtils.PATTERN_PREFIX)) com.example.crypto.CredentialType.PATTERN
                    else if (str.all { it.isDigit() }) com.example.crypto.CredentialType.PIN
                    else com.example.crypto.CredentialType.PASSWORD
                }
                val isDefault = !vault.isDuressDecoy && vault.vaultId == defaultVaultId
                matchedSession = ActiveVaultSession(
                    vaultId = vault.vaultId,
                    name = decryptedName,
                    colorCode = vault.colorCode,
                    masterKey = candidateKey,
                    isDuressDecoy = vault.isDuressDecoy,
                    isBiometricAllowed = isDefault && vault.isBiometricAllowed,
                    credentialType = parsedType,
                    isDefaultVault = isDefault
                )
                if (isDefault && vault.isBiometricAllowed) {
                    saveBiometricBinding(vault.vaultId, candidateKey)
                }
                break
            } else {
                CryptoManager.zeroize(candidateKey)
            }
        }

        // Timing-attack mitigation: ensure minimum latency of 250ms
        val elapsed = System.currentTimeMillis() - startTime
        if (elapsed < 250) {
            kotlinx.coroutines.delay(250 - elapsed)
        }
        matchedSession
    }

    suspend fun getBiometricEnabledVault(): VaultEntity? = withContext(Dispatchers.IO) {
        vaultDao.getBiometricEnabledVault()
    }

    /**
     * Checks if a candidate PIN matches any already existing vault verifier.
     * Used to prevent multi-PIN collisions between primary and decoy vaults.
     */
    suspend fun isPinInUse(pin: CharArray): Boolean = withContext(Dispatchers.IO) {
        val allVaults = try {
            vaultDao.getAllVaults()
        } catch (_: Throwable) {
            emptyList()
        }
        for (vault in allVaults) {
            try {
                val salt = Base64.decode(vault.saltBase64, Base64.NO_WRAP)
                val candidateKey = CryptoManager.deriveVaultMasterKey(pin, salt)
                val isValid = CryptoManager.testVerifierBlock(
                    cipherBase64 = vault.verifierCipherBase64,
                    ivBase64 = vault.verifierIvBase64,
                    vaultId = vault.vaultId,
                    derivedKey = candidateKey
                )
                CryptoManager.zeroize(candidateKey)
                if (isValid) return@withContext true
            } catch (_: Throwable) {
                // Continue checking remaining vaults
            }
        }
        false
    }

    /**
     * Creates a new isolated cryptographic vault with its own unique PIN.
     * Validates that the PIN does not collide with existing vaults to guarantee
     * unambiguous multi-PIN routing.
     */
    suspend fun createVault(
        name: String,
        pin: CharArray,
        colorCode: Long,
        isDuressDecoy: Boolean = false,
        isBiometricAllowed: Boolean = false,
        credentialType: com.example.crypto.CredentialType = com.example.crypto.CredentialType.PIN
    ): ActiveVaultSession = withContext(Dispatchers.IO) {
        if (pin.isEmpty()) {
            throw IllegalArgumentException("Security credential cannot be empty.")
        }

        if (isPinInUse(pin)) {
            throw IllegalArgumentException("A vault with this security credential already exists. Each vault must have a unique credential for multi-PIN routing.")
        }

        val vaultId = UUID.randomUUID().toString()
        val salt = CryptoManager.generateRandomSalt()
        val masterKey = CryptoManager.deriveVaultMasterKey(pin, salt)

        val pinString = String(pin)
        val resolvedCredType = when {
            credentialType != com.example.crypto.CredentialType.PIN -> credentialType
            pinString.startsWith(com.example.crypto.CredentialUtils.PATTERN_PREFIX) -> com.example.crypto.CredentialType.PATTERN
            pinString.all { it.isDigit() } -> com.example.crypto.CredentialType.PIN
            else -> com.example.crypto.CredentialType.PASSWORD
        }

        try {
            // Generate verifier canary
            val verifier = CryptoManager.createVerifierBlock(vaultId, masterKey)

            // Encrypt vault name under master key
            val encName = CryptoManager.encryptString(name.ifBlank { if (isDuressDecoy) "Decoy Vault" else "Primary Vault" }, masterKey)

            val hadPrimaryBefore = vaultDao.getAllVaults().any { !it.isDuressDecoy }
            val isDefault = !isDuressDecoy && !hadPrimaryBefore
            val effectiveBiometricAllowed = isDefault && isBiometricAllowed

            val entity = VaultEntity(
                vaultId = vaultId,
                encryptedName = encName.ciphertextBase64,
                encryptedNameIv = encName.ivBase64,
                colorCode = colorCode,
                saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP),
                verifierCipherBase64 = verifier.cipherBase64,
                verifierIvBase64 = verifier.ivBase64,
                isBiometricAllowed = effectiveBiometricAllowed,
                isDuressDecoy = isDuressDecoy,
                credentialType = resolvedCredType.name
            )

            vaultDao.insertVault(entity)

            if (effectiveBiometricAllowed) {
                try {
                    saveBiometricBinding(vaultId, masterKey)
                } catch (e: Throwable) {
                    android.util.Log.w("VaultRepository", "Biometric binding skipped: ${e.message}")
                }
            }

            val session = ActiveVaultSession(
                vaultId = vaultId,
                name = name.ifBlank { if (isDuressDecoy) "Decoy Vault" else "Primary Vault" },
                colorCode = colorCode,
                masterKey = masterKey,
                isDuressDecoy = isDuressDecoy,
                isBiometricAllowed = effectiveBiometricAllowed,
                credentialType = resolvedCredType,
                isDefaultVault = isDefault
            )

            // If creating a decoy vault, populate with a starter everyday note so it appears authentic under duress
            if (isDuressDecoy) {
                try {
                    saveSecureNote(
                        session = session,
                        title = "Personal Notes & Reminders",
                        content = "Grocery List:\n- Milk, eggs, whole grain bread\n- Fresh apples and oranges\n\nDaily Reminders:\n- Pick up dry cleaning by 5 PM\n- Schedule routine dentist appointment"
                    )
                } catch (e: Throwable) {
                    android.util.Log.w("VaultRepository", "Could not populate starter decoy note: ${e.message}")
                }
            }

            session
        } catch (e: Throwable) {
            CryptoManager.zeroize(masterKey)
            android.util.Log.e("VaultRepository", "Fatal error during vault creation: ${e.message}", e)
            throw e
        }
    }

    /**
     * Imports an arbitrary file stream, encrypts it with AES-256-GCM, and saves
     * it as a randomized UUID blob in internal app storage.
     */
    suspend fun importFileFromStream(
        session: ActiveVaultSession,
        originalName: String,
        mimeType: String,
        itemType: VaultItemType,
        inputStream: InputStream,
        fileSize: Long,
        onBytesProcessed: ((Long) -> Unit)? = null
    ): VaultItemEntity = withContext(Dispatchers.IO) {
        val itemId = UUID.randomUUID().toString()
        val blobFileName = "${UUID.randomUUID()}.blob"
        val blobFile = File(blobStorageDir, blobFileName)
        val keyCopy = session.masterKey.copyOf()

        try {
            // Encrypt file stream directly to disk in constant-memory 256 KB AES-GCM chunks
            val writtenPlainBytes = BufferedOutputStream(FileOutputStream(blobFile), CryptoConstants.STREAM_BUFFER_SIZE).use { bos ->
                val bufferedIn = if (inputStream is BufferedInputStream) {
                    inputStream
                } else {
                    BufferedInputStream(inputStream, CryptoConstants.STREAM_BUFFER_SIZE)
                }
                CryptoManager.encryptStream(bufferedIn, bos, keyCopy, onBytesProcessed)
            }

            // Encrypt metadata
            val encName = CryptoManager.encryptString(originalName, keyCopy)
            val encMime = CryptoManager.encryptString(mimeType, keyCopy)

            val resolvedSize = when {
                writtenPlainBytes > 0L -> writtenPlainBytes
                fileSize > 0L -> fileSize
                else -> 0L
            }

            val item = VaultItemEntity(
                id = itemId,
                vaultId = session.vaultId,
                itemType = itemType,
                encryptedOriginalName = encName.ciphertextBase64,
                encryptedNameIv = encName.ivBase64,
                encryptedMimeType = encMime.ciphertextBase64,
                encryptedMimeIv = encMime.ivBase64,
                storageBlobFileName = blobFileName,
                encryptedContent = null,
                contentIv = null,
                sizeBytes = resolvedSize
            )

            itemDao.insertItem(item)
            item
        } catch (t: Throwable) {
            if (blobFile.exists()) {
                blobFile.delete()
            }
            throw t
        } finally {
            CryptoManager.zeroize(keyCopy)
        }
    }

    /**
     * Saves an encrypted text note into the vault.
     */
    suspend fun saveSecureNote(
        session: ActiveVaultSession,
        title: String,
        content: String
    ): VaultItemEntity = withContext(Dispatchers.IO) {
        val itemId = UUID.randomUUID().toString()
        val encName = CryptoManager.encryptString(title, session.masterKey)
        val encContent = CryptoManager.encryptString(content, session.masterKey)
        val encMime = CryptoManager.encryptString("text/plain", session.masterKey)

        val item = VaultItemEntity(
            id = itemId,
            vaultId = session.vaultId,
            itemType = VaultItemType.NOTE,
            encryptedOriginalName = encName.ciphertextBase64,
            encryptedNameIv = encName.ivBase64,
            encryptedMimeType = encMime.ciphertextBase64,
            encryptedMimeIv = encMime.ivBase64,
            storageBlobFileName = "",
            encryptedContent = encContent.ciphertextBase64,
            contentIv = encContent.ivBase64,
            sizeBytes = content.toByteArray(StandardCharsets.UTF_8).size.toLong()
        )

        itemDao.insertItem(item)
        item
    }

    /**
     * Decrypts an item's metadata and content into memory.
     */
    fun decryptItem(
        session: ActiveVaultSession,
        entity: VaultItemEntity
    ): DecryptedVaultItem {
        val name = try {
            CryptoManager.decryptString(entity.encryptedOriginalName, entity.encryptedNameIv, session.masterKey)
        } catch (_: Throwable) {
            "Encrypted Item (${entity.id.take(6)})"
        }

        val mime = try {
            CryptoManager.decryptString(entity.encryptedMimeType, entity.encryptedMimeIv, session.masterKey)
        } catch (_: Throwable) {
            "application/octet-stream"
        }

        val content = if (!entity.encryptedContent.isNullOrBlank() && !entity.contentIv.isNullOrBlank()) {
            try {
                CryptoManager.decryptString(entity.encryptedContent, entity.contentIv, session.masterKey)
            } catch (_: Throwable) {
                null
            }
        } else null

        val formattedSize = formatFileSize(entity.sizeBytes)
        val thumb = getThumbnailFile(session, entity)

        return DecryptedVaultItem(
            entity = entity,
            plainName = name,
            plainMimeType = mime,
            plainContent = content,
            sizeBytes = entity.sizeBytes,
            formattedSize = formattedSize,
            thumbnailFile = thumb
        )
    }

    /**
     * Resolves and decrypts a cached, downsampled thumbnail for photos and videos safely.
     */
    fun getThumbnailFile(session: ActiveVaultSession, item: VaultItemEntity): File? {
        if (item.itemType != VaultItemType.PHOTO && item.itemType != VaultItemType.VIDEO) return null
        if (item.storageBlobFileName.isBlank()) return null

        val thumbDir = File(context.cacheDir, "vault_thumbs")
        if (!thumbDir.exists()) thumbDir.mkdirs()

        val thumbFile = File(thumbDir, "${item.id}_v2.thumb")
        if (thumbFile.exists() && thumbFile.length() > 0) return thumbFile

        // Clean up any legacy non-EXIF-corrected thumbnail file
        val legacyThumbFile = File(thumbDir, "${item.id}.thumb")
        if (legacyThumbFile.exists()) legacyThumbFile.delete()

        val blobFile = File(blobStorageDir, item.storageBlobFileName)
        if (!blobFile.exists() || blobFile.length() < 28) return null

        val keyCopy = session.masterKey.copyOf()
        return try {
            if (item.itemType == VaultItemType.PHOTO) {
                val tempDecrypted = File(thumbDir, "${item.id}_raw_tmp")
                try {
                    BufferedInputStream(FileInputStream(blobFile), CryptoConstants.STREAM_BUFFER_SIZE).use { bis ->
                        BufferedOutputStream(FileOutputStream(tempDecrypted), CryptoConstants.STREAM_BUFFER_SIZE).use { bos ->
                            CryptoManager.decryptStream(bis, bos, keyCopy)
                        }
                    }

                    if (tempDecrypted.exists() && tempDecrypted.length() > 0) {
                        val bitmap = com.example.util.ImageOrientationUtils.decodeBitmapWithCorrectOrientation(
                            file = tempDecrypted,
                            maxDimension = 256
                        )
                        if (bitmap != null) {
                            FileOutputStream(thumbFile).use { fos ->
                                bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, fos)
                            }
                            bitmap.recycle()
                        }
                    }
                } finally {
                    tempDecrypted.delete()
                }
                if (thumbFile.exists() && thumbFile.length() > 0) thumbFile else null
            } else if (item.itemType == VaultItemType.VIDEO) {
                val tempVideo = File(thumbDir, "${item.id}_temp.mp4")
                try {
                    BufferedInputStream(FileInputStream(blobFile), CryptoConstants.STREAM_BUFFER_SIZE).use { bis ->
                        BufferedOutputStream(FileOutputStream(tempVideo), CryptoConstants.STREAM_BUFFER_SIZE).use { bos ->
                            CryptoManager.decryptStream(bis, bos, keyCopy)
                        }
                    }
                    val retriever = android.media.MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(tempVideo.absolutePath)
                        val frame = retriever.getFrameAtTime(1000000) ?: retriever.frameAtTime
                        if (frame != null) {
                            val maxDim = 256
                            val width = frame.width
                            val height = frame.height
                            val scale = (maxDim.toFloat() / maxOf(width, height).coerceAtLeast(1)).coerceAtMost(1f)
                            val scaled = if (scale < 1f) {
                                android.graphics.Bitmap.createScaledBitmap(frame, (width * scale).toInt().coerceAtLeast(1), (height * scale).toInt().coerceAtLeast(1), true)
                            } else frame
                            FileOutputStream(thumbFile).use { fos ->
                                scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, fos)
                            }
                            if (scaled != frame) scaled.recycle()
                            frame.recycle()
                        }
                    } finally {
                        try { retriever.release() } catch (_: Throwable) {}
                    }
                } finally {
                    tempVideo.delete()
                }
                if (thumbFile.exists() && thumbFile.length() > 0) thumbFile else null
            } else {
                null
            }
        } catch (_: Throwable) {
            thumbFile.delete()
            null
        } finally {
            CryptoManager.zeroize(keyCopy)
        }
    }

    /**
     * Re-encrypts an edited photo bitmap directly back to the vault or saves as a new copy.
     */
    suspend fun saveEditedPhoto(
        session: ActiveVaultSession,
        originalItem: VaultItemEntity,
        editedBitmap: android.graphics.Bitmap,
        saveAsCopy: Boolean
    ): VaultItemEntity = withContext(Dispatchers.IO) {
        val byteArrayOutputStream = java.io.ByteArrayOutputStream()
        editedBitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, byteArrayOutputStream)
        val photoBytes = byteArrayOutputStream.toByteArray()

        if (saveAsCopy) {
            val originalName = try {
                CryptoManager.decryptString(originalItem.encryptedOriginalName, originalItem.encryptedNameIv, session.masterKey)
            } catch (_: Exception) { "photo.jpg" }
            val newName = if (originalName.contains(".")) {
                "${originalName.substringBeforeLast(".")}_edited.${originalName.substringAfterLast(".")}"
            } else {
                "${originalName}_edited.jpg"
            }
            importFileFromStream(
                session = session,
                originalName = newName,
                mimeType = "image/jpeg",
                itemType = VaultItemType.PHOTO,
                inputStream = ByteArrayInputStream(photoBytes),
                fileSize = photoBytes.size.toLong()
            )
        } else {
            val blobFile = File(blobStorageDir, originalItem.storageBlobFileName)
            FileOutputStream(blobFile).use { fos ->
                CryptoManager.encryptStream(ByteArrayInputStream(photoBytes), fos, session.masterKey)
            }
            val updatedItem = originalItem.copy(
                sizeBytes = photoBytes.size.toLong()
            )
            itemDao.updateItem(updatedItem)
            val thumbDir = File(context.cacheDir, "vault_thumbs")
            File(thumbDir, "${originalItem.id}.thumb").delete()
            File(thumbDir, "${originalItem.id}_v2.thumb").delete()
            updatedItem
        }
    }

    /**
     * Securely renames any vault item by re-encrypting its display name with a fresh IV.
     * Automatically preserves the original file extension for non-note items if omitted.
     */
    suspend fun renameItem(
        session: ActiveVaultSession,
        item: VaultItemEntity,
        newNameInput: String
    ): Pair<VaultItemEntity, String> = withContext(Dispatchers.IO) {
        val cleaned = newNameInput
            .trim()
            .replace('/', '_')
            .replace('\\', '_')
        if (cleaned.isBlank()) {
            throw IllegalArgumentException("Item name cannot be empty.")
        }

        val keyCopy = session.masterKey.copyOf()
        try {
            val currentName = try {
                CryptoManager.decryptString(item.encryptedOriginalName, item.encryptedNameIv, keyCopy)
            } catch (_: Throwable) {
                ""
            }

            val finalName = if (item.itemType != VaultItemType.NOTE &&
                currentName.contains(".") &&
                !cleaned.contains(".")
            ) {
                val origExt = currentName.substringAfterLast(".")
                if (origExt.length in 1..10 && origExt.all { it.isLetterOrDigit() }) {
                    "$cleaned.$origExt"
                } else {
                    cleaned
                }
            } else {
                cleaned
            }

            val encName = CryptoManager.encryptString(finalName, keyCopy)
            val updated = item.copy(
                encryptedOriginalName = encName.ciphertextBase64,
                encryptedNameIv = encName.ivBase64
            )
            itemDao.updateItem(updated)
            Pair(updated, finalName)
        } finally {
            CryptoManager.zeroize(keyCopy)
        }
    }

    /**
     * Re-encrypts a valid audio file directly into the storage blob of an existing audio item.
     */
    suspend fun repairCorruptedAudio(
        session: ActiveVaultSession,
        originalItem: VaultItemEntity,
        validAudioFile: File
    ): VaultItemEntity = withContext(Dispatchers.IO) {
        val blobFile = File(blobStorageDir, originalItem.storageBlobFileName)
        FileInputStream(validAudioFile).use { fis ->
            FileOutputStream(blobFile).use { fos ->
                CryptoManager.encryptStream(fis, fos, session.masterKey)
            }
        }
        val updatedItem = originalItem.copy(
            sizeBytes = validAudioFile.length()
        )
        itemDao.updateItem(updatedItem)
        updatedItem
    }

    /**
     * Saves an edited document or note, re-encrypting with AES-256-GCM.
     * Can either overwrite the existing vault item or save as a new copy.
     */
    suspend fun saveEditedDocument(
        session: ActiveVaultSession,
        originalItem: VaultItemEntity,
        newContent: String,
        saveAsCopy: Boolean
    ): VaultItemEntity = withContext(Dispatchers.IO) {
        val contentBytes = newContent.toByteArray(StandardCharsets.UTF_8)
        if (originalItem.itemType == VaultItemType.NOTE) {
            val originalName = try {
                CryptoManager.decryptString(originalItem.encryptedOriginalName, originalItem.encryptedNameIv, session.masterKey)
            } catch (_: Exception) { "Note" }
            if (saveAsCopy) {
                saveSecureNote(
                    session = session,
                    title = "${originalName} (Copy)",
                    content = newContent
                )
            } else {
                val encContent = CryptoManager.encryptString(newContent, session.masterKey)
                val updated = originalItem.copy(
                    encryptedContent = encContent.ciphertextBase64,
                    contentIv = encContent.ivBase64,
                    sizeBytes = contentBytes.size.toLong()
                )
                itemDao.updateItem(updated)
                updated
            }
        } else {
            val originalName = try {
                CryptoManager.decryptString(originalItem.encryptedOriginalName, originalItem.encryptedNameIv, session.masterKey)
            } catch (_: Exception) { "Document.txt" }
            val originalMime = try {
                CryptoManager.decryptString(originalItem.encryptedMimeType, originalItem.encryptedMimeIv, session.masterKey)
            } catch (_: Exception) { "text/plain" }

            if (saveAsCopy) {
                val newName = if (originalName.contains(".")) {
                    "${originalName.substringBeforeLast(".")}_edited.${originalName.substringAfterLast(".")}"
                } else {
                    "${originalName}_edited.txt"
                }
                importFileFromStream(
                    session = session,
                    originalName = newName,
                    mimeType = originalMime,
                    itemType = originalItem.itemType,
                    inputStream = ByteArrayInputStream(contentBytes),
                    fileSize = contentBytes.size.toLong()
                )
            } else {
                val blobFile = File(blobStorageDir, originalItem.storageBlobFileName)
                FileOutputStream(blobFile).use { fos ->
                    CryptoManager.encryptStream(ByteArrayInputStream(contentBytes), fos, session.masterKey)
                }
                val updated = originalItem.copy(
                    sizeBytes = contentBytes.size.toLong()
                )
                itemDao.updateItem(updated)
                updated
            }
        }
    }

    /**
     * Exports a decrypted copy of an item directly to a user-selected destination URI (file).
     */
    suspend fun exportItemToUri(
        session: ActiveVaultSession,
        item: VaultItemEntity,
        destinationUri: android.net.Uri
    ): Boolean = withContext(Dispatchers.IO) {
        if (item.itemType == VaultItemType.NOTE) {
            val content = try {
                if (item.encryptedContent != null && item.contentIv != null) {
                    CryptoManager.decryptString(item.encryptedContent, item.contentIv, session.masterKey)
                } else ""
            } catch (_: Exception) { "" }

            return@withContext try {
                val outputStream = try {
                    context.contentResolver.openOutputStream(destinationUri, "wt")
                } catch (_: Exception) {
                    try {
                        context.contentResolver.openOutputStream(destinationUri, "w")
                    } catch (_: Exception) {
                        context.contentResolver.openOutputStream(destinationUri)
                    }
                }
                outputStream?.use { os ->
                    os.write(content.toByteArray(StandardCharsets.UTF_8))
                    os.flush()
                }
                true
            } catch (_: Exception) { false }
        }

        val blobFile = File(blobStorageDir, item.storageBlobFileName)
        if (!blobFile.exists()) return@withContext false

        return@withContext try {
            val outputStream = try {
                context.contentResolver.openOutputStream(destinationUri, "wt")
            } catch (_: Exception) {
                try {
                    context.contentResolver.openOutputStream(destinationUri, "w")
                } catch (_: Exception) {
                    context.contentResolver.openOutputStream(destinationUri)
                }
            } ?: return@withContext false

            val keyCopy = session.masterKey.copyOf()
            try {
                BufferedOutputStream(outputStream, CryptoConstants.STREAM_BUFFER_SIZE).use { bos ->
                    BufferedInputStream(FileInputStream(blobFile), CryptoConstants.STREAM_BUFFER_SIZE).use { bis ->
                        CryptoManager.decryptStream(bis, bos, keyCopy)
                    }
                    bos.flush()
                }
            } finally {
                CryptoManager.zeroize(keyCopy)
            }

            try {
                destinationUri.path?.let { p ->
                    if (File(p).exists()) {
                        android.media.MediaScannerConnection.scanFile(context, arrayOf(p), null, null)
                    }
                }
            } catch (_: Exception) {}
            true
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Exports an item directly to public device storage with MediaStore indexing.
     */
    suspend fun exportItemToPublicStorage(
        session: ActiveVaultSession,
        item: VaultItemEntity
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        try {
            val decryptedItem = decryptItem(session, item)
            val (sanitizedName, resolvedMime) = CryptoManager.resolveExportDetails(
                decryptedItem.plainName,
                decryptedItem.plainMimeType,
                item.itemType
            )

            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, sanitizedName)
                put(MediaStore.MediaColumns.MIME_TYPE, resolvedMime)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val relPath = when (item.itemType) {
                        VaultItemType.PHOTO -> Environment.DIRECTORY_PICTURES + "/CipherVault"
                        VaultItemType.VIDEO -> Environment.DIRECTORY_MOVIES + "/CipherVault"
                        VaultItemType.AUDIO -> Environment.DIRECTORY_MUSIC + "/CipherVault"
                        else -> Environment.DIRECTORY_DOWNLOADS + "/CipherVault"
                    }
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }

            val collectionUri = when (item.itemType) {
                VaultItemType.PHOTO -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                VaultItemType.VIDEO -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                VaultItemType.AUDIO -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                else -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI
                } else {
                    MediaStore.Files.getContentUri("external")
                }
            }

            val targetUri = context.contentResolver.insert(collectionUri, contentValues)
                ?: return@withContext Pair(false, "Could not initialize public storage record")

            val ok = exportItemToUri(session, item, targetUri)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentValues.clear()
                contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                context.contentResolver.update(targetUri, contentValues, null, null)
            }

            if (!ok) {
                try { context.contentResolver.delete(targetUri, null, null) } catch (_: Exception) {}
                return@withContext Pair(false, "Failed to decrypt and write file")
            }

            val folderName = when (item.itemType) {
                VaultItemType.PHOTO -> "Pictures/CipherVault"
                VaultItemType.VIDEO -> "Movies/CipherVault"
                VaultItemType.AUDIO -> "Music/CipherVault"
                else -> "Downloads/CipherVault"
            }
            Pair(true, "$folderName/$sanitizedName")
        } catch (e: Exception) {
            Pair(false, e.localizedMessage ?: "Export failed")
        }
    }

    /**
     * Exports an item directly to a user-selected internal storage location without requiring SAF folder permissions.
     * Decrypts the raw item into its exact original form and triggers MediaScanner for instant viewing.
     */
    suspend fun exportItemToInternalStorageLocation(
        session: ActiveVaultSession,
        item: VaultItemEntity,
        targetDirectory: String
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        try {
            val decryptedItem = decryptItem(session, item)
            val (sanitizedName, resolvedMime) = CryptoManager.resolveExportDetails(
                decryptedItem.plainName,
                decryptedItem.plainMimeType,
                item.itemType
            )

            // Try direct file creation in public internal storage first
            var exportedFile: File? = null
            try {
                val baseDir = Environment.getExternalStoragePublicDirectory(targetDirectory)
                if (!baseDir.exists()) {
                    baseDir.mkdirs()
                }
                if (baseDir.exists() && baseDir.canWrite()) {
                    var destFile = File(baseDir, sanitizedName)
                    if (destFile.exists()) {
                        val nameWithoutExt = if (sanitizedName.contains(".")) sanitizedName.substringBeforeLast(".") else sanitizedName
                        val ext = if (sanitizedName.contains(".")) ".${sanitizedName.substringAfterLast(".")}" else ""
                        destFile = File(baseDir, "${nameWithoutExt}_${System.currentTimeMillis() % 10000}$ext")
                    }
                    BufferedOutputStream(FileOutputStream(destFile), CryptoConstants.STREAM_BUFFER_SIZE).use { bos ->
                        if (item.itemType == VaultItemType.NOTE) {
                            val content = decryptedItem.plainContent ?: ""
                            bos.write(content.toByteArray(StandardCharsets.UTF_8))
                            bos.flush()
                        } else {
                            val blobFile = File(blobStorageDir, item.storageBlobFileName)
                            if (blobFile.exists()) {
                                val keyCopy = session.masterKey.copyOf()
                                try {
                                    BufferedInputStream(FileInputStream(blobFile), CryptoConstants.STREAM_BUFFER_SIZE).use { bis ->
                                        CryptoManager.decryptStream(bis, bos, keyCopy)
                                    }
                                    bos.flush()
                                } finally {
                                    CryptoManager.zeroize(keyCopy)
                                }
                            } else {
                                return@withContext Pair(false, "Original blob not found in vault")
                            }
                        }
                    }
                    exportedFile = destFile
                }
            } catch (_: Throwable) {
                // Fall back to MediaStore
            }

            if (exportedFile != null && exportedFile.exists() && exportedFile.length() > 0) {
                try {
                    android.media.MediaScannerConnection.scanFile(
                        context,
                        arrayOf(exportedFile.absolutePath),
                        arrayOf(resolvedMime),
                        null
                    )
                } catch (_: Throwable) {}
                return@withContext Pair(true, exportedFile.absolutePath)
            }

            // MediaStore insert (No runtime permission required on Android 10+)
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, sanitizedName)
                put(MediaStore.MediaColumns.MIME_TYPE, resolvedMime)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, targetDirectory)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }

            val collectionUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                when (targetDirectory) {
                    Environment.DIRECTORY_PICTURES, Environment.DIRECTORY_DCIM -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                    Environment.DIRECTORY_MOVIES -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                    Environment.DIRECTORY_MUSIC -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                    else -> MediaStore.Downloads.EXTERNAL_CONTENT_URI
                }
            } else {
                when (item.itemType) {
                    VaultItemType.PHOTO -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                    VaultItemType.VIDEO -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                    VaultItemType.AUDIO -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                    else -> MediaStore.Files.getContentUri("external")
                }
            }

            val targetUri = context.contentResolver.insert(collectionUri, contentValues)
                ?: return@withContext Pair(false, "Could not initialize destination in $targetDirectory")

            val ok = exportItemToUri(session, item, targetUri)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentValues.clear()
                contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                context.contentResolver.update(targetUri, contentValues, null, null)
            }

            if (!ok) {
                try { context.contentResolver.delete(targetUri, null, null) } catch (_: Exception) {}
                return@withContext Pair(false, "Decryption or write error during export")
            }

            return@withContext Pair(true, "Internal Storage > $targetDirectory/$sanitizedName")
        } catch (e: Throwable) {
            Pair(false, e.localizedMessage ?: "Export failed")
        }
    }

    /**
     * Exports a decrypted copy of an item directly into a user-selected folder directory (tree Uri).
     */
    suspend fun exportItemToFolderTree(
        session: ActiveVaultSession,
        item: VaultItemEntity,
        treeUri: android.net.Uri
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val decryptedItem = decryptItem(session, item)
            val (sanitizedName, resolvedMime) = CryptoManager.resolveExportDetails(
                decryptedItem.plainName,
                decryptedItem.plainMimeType,
                item.itemType
            )

            val rootDoc = androidx.documentfile.provider.DocumentFile.fromTreeUri(context, treeUri)
                ?: return@withContext false

            val extFromMime = MimeTypeMap.getSingleton().getExtensionFromMimeType(resolvedMime)
            val displayName = if (extFromMime != null) {
                if (sanitizedName.endsWith(".$extFromMime", ignoreCase = true)) {
                    sanitizedName
                } else if (sanitizedName.contains(".")) {
                    sanitizedName.substringBeforeLast(".")
                } else {
                    sanitizedName
                }
            } else {
                sanitizedName
            }

            val newFile = rootDoc.createFile(resolvedMime, displayName)
                ?: return@withContext false

            val ok = exportItemToUri(session, item, newFile.uri)
            if (!ok) {
                try { newFile.delete() } catch (_: Exception) {}
            }
            ok
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Batch imports multiple files, properly resolving MIME types and extensions.
     */
    suspend fun importMultipleUris(
        session: ActiveVaultSession,
        uris: List<android.net.Uri>,
        defaultItemType: VaultItemType? = null
    ): Int = withContext(Dispatchers.IO) {
        var successCount = 0
        for (uri in uris) {
            try {
                var displayName = "Imported_${System.currentTimeMillis()}"
                var size = 0L
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIdx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(android.provider.OpenableColumns.SIZE)
                    if (cursor.moveToFirst()) {
                        if (nameIdx != -1) displayName = cursor.getString(nameIdx) ?: displayName
                        if (sizeIdx != -1) size = cursor.getLong(sizeIdx)
                    }
                }

                val rawMime = context.contentResolver.getType(uri) ?: "application/octet-stream"
                val lowerName = displayName.lowercase()
                val resolvedType = when {
                    rawMime.startsWith("video/") || lowerName.matches(Regex(".*\\.(mp4|mkv|webm|mov|3gp|avi|ts|flv)$")) -> VaultItemType.VIDEO
                    rawMime.startsWith("image/") || lowerName.matches(Regex(".*\\.(jpg|jpeg|png|webp|gif|bmp|heic|heif)$")) -> VaultItemType.PHOTO
                    rawMime.startsWith("audio/") || lowerName.matches(Regex(".*\\.(mp3|wav|m4a|aac|flac|ogg|wma|opus)$")) -> VaultItemType.AUDIO
                    rawMime == "application/pdf" || lowerName.endsWith(".pdf") -> VaultItemType.DOCUMENT
                    rawMime.startsWith("text/") || lowerName.matches(Regex(".*\\.(txt|json|md|csv|xml|log|html|doc|docx|xls|xlsx|ppt|pptx)$")) -> VaultItemType.DOCUMENT
                    defaultItemType != null -> defaultItemType
                    else -> VaultItemType.DOCUMENT
                }

                val (cleanName, cleanMime) = CryptoManager.resolveExportDetails(displayName, rawMime, resolvedType)
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    importFileFromStream(
                        session = session,
                        originalName = cleanName,
                        mimeType = cleanMime,
                        itemType = resolvedType,
                        inputStream = inputStream,
                        fileSize = size
                    )
                    successCount++
                }
            } catch (e: Exception) {
                android.util.Log.e("VaultRepository", "Failed to import URI $uri: ${e.message}", e)
            }
        }
        successCount
    }

    fun clearThumbnailCache() {
        val thumbDir = File(context.cacheDir, "vault_thumbs")
        if (thumbDir.exists()) {
            thumbDir.listFiles()?.forEach { it.delete() }
        }
    }

    /**
     * Decrypts an encrypted storage blob to a temporary file for viewing or playback.
     */
    suspend fun decryptBlobToTempFile(
        session: ActiveVaultSession,
        item: VaultItemEntity,
        destTempFile: File
    ): Boolean = withContext(Dispatchers.IO) {
        val blobFile = File(blobStorageDir, item.storageBlobFileName)
        if (!blobFile.exists()) return@withContext false
        val keyCopy = session.masterKey.copyOf()
        try {
            BufferedInputStream(FileInputStream(blobFile), CryptoConstants.STREAM_BUFFER_SIZE).use { bis ->
                BufferedOutputStream(FileOutputStream(destTempFile), CryptoConstants.STREAM_BUFFER_SIZE).use { bos ->
                    CryptoManager.decryptStream(bis, bos, keyCopy)
                }
            }
            true
        } catch (_: Throwable) {
            destTempFile.delete()
            false
        } finally {
            CryptoManager.zeroize(keyCopy)
        }
    }

    /**
     * Securely shreds the file on disk and removes the database record.
     */
    suspend fun shredAndDeleteItem(
        item: VaultItemEntity
    ): ShredResult = withContext(Dispatchers.IO) {
        val shredResult = if (item.storageBlobFileName.isNotBlank()) {
            val blobFile = File(blobStorageDir, item.storageBlobFileName)
            if (blobFile.exists() && blobFile.isFile) {
                FileShredder.shredFile(blobFile, passes = 3)
            } else {
                ShredResult(true, 0, 0, "No disk blob associated with item.")
            }
        } else {
            ShredResult(true, 0, 0, "No disk blob associated with note/text item.")
        }
        itemDao.deleteItem(item)
        shredResult
    }

    fun getItemsForVaultFlow(vaultId: String): Flow<List<VaultItemEntity>> {
        return itemDao.getItemsForVaultFlow(vaultId)
    }

    fun getItemCountFlow(vaultId: String): Flow<Int> {
        return itemDao.getItemCountForVaultFlow(vaultId)
    }

    fun getTotalStorageFlow(vaultId: String): Flow<Long> {
        return itemDao.getTotalStorageForVaultFlow(vaultId)
    }

    suspend fun setBiometricAllowed(vaultId: String, allowed: Boolean) = withContext(Dispatchers.IO) {
        val vault = vaultDao.getVaultById(vaultId) ?: return@withContext
        vaultDao.updateVault(vault.copy(isBiometricAllowed = allowed))
    }

    suspend fun deleteCurrentVault(session: ActiveVaultSession) = withContext(Dispatchers.IO) {
        val items = itemDao.getItemsForVault(session.vaultId)
        for (item in items) {
            val blob = File(blobStorageDir, item.storageBlobFileName)
            if (blob.exists()) FileShredder.shredFile(blob, passes = 1)
        }
        itemDao.deleteAllItemsInVault(session.vaultId)
        val vault = vaultDao.getVaultById(session.vaultId)
        if (vault != null) {
            vaultDao.deleteVault(vault)
        }
    }

    suspend fun resetVaultCredentials(
        session: ActiveVaultSession,
        newCredential: CharArray,
        newCredentialType: com.example.crypto.CredentialType
    ): ActiveVaultSession = withContext(Dispatchers.IO) {
        if (newCredential.isEmpty()) {
            throw IllegalArgumentException("New credential cannot be empty.")
        }
        if (isPinInUse(newCredential)) {
            throw IllegalArgumentException("This security credential is already in use by another vault.")
        }
        val vault = vaultDao.getVaultById(session.vaultId) ?: throw IllegalStateException("Vault not found.")
        val oldKey = session.masterKey.copyOf()
        val newSalt = CryptoManager.generateRandomSalt()
        val newMasterKey = CryptoManager.deriveVaultMasterKey(newCredential, newSalt)

        try {
            // Create new verifier block
            val newVerifier = CryptoManager.createVerifierBlock(session.vaultId, newMasterKey)
            // Re-encrypt vault name
            val encName = CryptoManager.encryptString(session.name, newMasterKey)

            // Re-encrypt all items belonging to this vault (including trashed items)
            val allItems = itemDao.getAllItemsForVault(session.vaultId)
            for (item in allItems) {
                val decryptedName = try {
                    CryptoManager.decryptString(item.encryptedOriginalName, item.encryptedNameIv, oldKey)
                } catch (_: Throwable) { "Item" }
                val decryptedMime = try {
                    CryptoManager.decryptString(item.encryptedMimeType, item.encryptedMimeIv, oldKey)
                } catch (_: Throwable) { "application/octet-stream" }
                val decryptedContent = if (!item.encryptedContent.isNullOrBlank() && !item.contentIv.isNullOrBlank()) {
                    try {
                        CryptoManager.decryptString(item.encryptedContent, item.contentIv, oldKey)
                    } catch (_: Throwable) { null }
                } else null

                val reEncName = CryptoManager.encryptString(decryptedName, newMasterKey)
                val reEncMime = CryptoManager.encryptString(decryptedMime, newMasterKey)
                val reEncContent = if (decryptedContent != null) {
                    CryptoManager.encryptString(decryptedContent, newMasterKey)
                } else null

                // If item has a disk blob, stream-re-encrypt chunk by chunk in constant RAM
                if (item.storageBlobFileName.isNotBlank()) {
                    val blobFile = File(blobStorageDir, item.storageBlobFileName)
                    if (blobFile.exists()) {
                        val tempReEnc = File(blobStorageDir, "${UUID.randomUUID()}.reenc")
                        try {
                            BufferedInputStream(FileInputStream(blobFile), CryptoConstants.STREAM_BUFFER_SIZE).use { bis ->
                                BufferedOutputStream(FileOutputStream(tempReEnc), CryptoConstants.STREAM_BUFFER_SIZE).use { bos ->
                                    CryptoManager.reEncryptStream(bis, bos, oldKey, newMasterKey)
                                }
                            }
                            blobFile.delete()
                            tempReEnc.renameTo(blobFile)
                        } catch (e: Throwable) {
                            tempReEnc.delete()
                            throw e
                        }
                    }
                }

                itemDao.updateItem(
                    item.copy(
                        encryptedOriginalName = reEncName.ciphertextBase64,
                        encryptedNameIv = reEncName.ivBase64,
                        encryptedMimeType = reEncMime.ciphertextBase64,
                        encryptedMimeIv = reEncMime.ivBase64,
                        encryptedContent = reEncContent?.ciphertextBase64,
                        contentIv = reEncContent?.ivBase64
                    )
                )
            }

            // Update vault entity
            val updatedVault = vault.copy(
                encryptedName = encName.ciphertextBase64,
                encryptedNameIv = encName.ivBase64,
                saltBase64 = Base64.encodeToString(newSalt, Base64.NO_WRAP),
                verifierCipherBase64 = newVerifier.cipherBase64,
                verifierIvBase64 = newVerifier.ivBase64,
                credentialType = newCredentialType.name
            )
            vaultDao.updateVault(updatedVault)

            // If biometric was enabled on Default Vault, re-bind with the new key
            if (session.isDefaultVault && session.isBiometricAllowed) {
                saveBiometricBinding(session.vaultId, newMasterKey)
            }

            // Clear thumbnail cache
            clearThumbnailCache()

            // Zeroize old key
            CryptoManager.zeroize(oldKey)
            session.masterKey = newMasterKey
            val newSession = ActiveVaultSession(
                vaultId = session.vaultId,
                name = session.name,
                colorCode = session.colorCode,
                masterKey = newMasterKey,
                isDuressDecoy = session.isDuressDecoy,
                isBiometricAllowed = session.isBiometricAllowed,
                credentialType = newCredentialType,
                isDefaultVault = session.isDefaultVault
            )
            newSession
        } catch (e: Throwable) {
            CryptoManager.zeroize(oldKey)
            CryptoManager.zeroize(newMasterKey)
            throw e
        }
    }

    suspend fun moveItemToTrash(item: VaultItemEntity) = withContext(Dispatchers.IO) {
        itemDao.moveToTrash(item.id, System.currentTimeMillis())
    }

    suspend fun restoreItemFromTrash(item: VaultItemEntity) = withContext(Dispatchers.IO) {
        itemDao.restoreFromTrash(item.id)
    }

    suspend fun purgeExpiredTrash(retentionDays: Int = 25) = withContext(Dispatchers.IO) {
        val cutoff = System.currentTimeMillis() - (retentionDays.toLong() * 24 * 60 * 60 * 1000L)
        val expired = itemDao.getExpiredTrashedItems(cutoff)
        for (item in expired) {
            shredAndDeleteItem(item)
        }
    }

    fun getTrashedItemsForVaultFlow(vaultId: String): Flow<List<VaultItemEntity>> =
        itemDao.getTrashedItemsForVaultFlow(vaultId)

    fun getTrashedCountForVaultFlow(vaultId: String): Flow<Int> =
        itemDao.getTrashedCountForVaultFlow(vaultId)

    fun getAllTrashedItemsFlow(): Flow<List<VaultItemEntity>> = itemDao.getAllTrashedItemsFlow()

    fun getTrashedCountFlow(): Flow<Int> = itemDao.getTrashedCountFlow()

    fun formatFileSize(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format(java.util.Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024) return String.format(java.util.Locale.US, "%.2f MB", mb)
        val gb = mb / 1024.0
        return String.format(java.util.Locale.US, "%.2f GB", gb)
    }
}
