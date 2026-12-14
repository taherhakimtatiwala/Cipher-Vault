package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class VaultItemType {
    PHOTO,
    VIDEO,
    AUDIO,
    NOTE,
    DOCUMENT
}

/**
 * Represents a stored item inside a vault.
 * All sensitive metadata (original filename, mime type, note content) is encrypted
 * using the owning vault's AES-256-GCM master key.
 * The file on disk is stored under [storageBlobFileName], which is a random UUID
 * with no identifiable extension in the app's private internal storage directory.
 */
@Entity(
    tableName = "vault_items",
    foreignKeys = [
        ForeignKey(
            entity = VaultEntity::class,
            parentColumns = ["vaultId"],
            childColumns = ["vaultId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["vaultId"]), Index(value = ["createdAt"])]
)
data class VaultItemEntity(
    @PrimaryKey
    val id: String,
    val vaultId: String,
    val itemType: VaultItemType,
    // Encrypted original filename (e.g. "Passport_scan.png")
    val encryptedOriginalName: String,
    val encryptedNameIv: String,
    // Encrypted MIME type (e.g. "image/png", "application/pdf")
    val encryptedMimeType: String,
    val encryptedMimeIv: String,
    // Randomized UUID filename on disk in private storage (e.g. "a5f82b71...blob")
    // Contains no file extension to prevent media scanners and file managers from deducing type
    val storageBlobFileName: String,
    // Optional encrypted plaintext content for text notes
    val encryptedContent: String? = null,
    val contentIv: String? = null,
    // File size in bytes
    val sizeBytes: Long = 0L,
    // Whether this item is moved to trash
    val isTrashed: Boolean = false,
    // Timestamp when moved to trash (0 if active)
    val trashedAt: Long = 0L,
    // Creation timestamp
    val createdAt: Long = System.currentTimeMillis()
)
