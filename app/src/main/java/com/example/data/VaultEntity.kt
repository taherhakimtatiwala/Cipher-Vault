package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Represents an isolated cryptographic vault.
 * To preserve Plausible Deniability, all identifying information (such as name)
 * is encrypted under the vault's derived key. An attacker browsing the database
 * cannot determine the name, contents, or PIN of any vault.
 */
@Entity(tableName = "vaults")
data class VaultEntity(
    @PrimaryKey
    val vaultId: String,
    // Encrypted Vault Name (e.g. "Personal Vault", "Couple Vault") under Vault Key
    val encryptedName: String,
    val encryptedNameIv: String,
    // UI Accent Color (ARGB hex integer)
    val colorCode: Long,
    // Unique 256-bit cryptographically secure salt for PBKDF2
    val saltBase64: String,
    // Key Verification Block (Canary ciphertext + IV)
    val verifierCipherBase64: String,
    val verifierIvBase64: String,
    // Whether this vault allows Biometric authentication binding
    val isBiometricAllowed: Boolean = false,
    // Flag indicating if this vault is designated as a Duress / Decoy Vault
    val isDuressDecoy: Boolean = false,
    // Credential type used to unlock this vault (PIN, PASSWORD, PATTERN)
    val credentialType: String = "PIN",
    // Timestamp of creation
    val createdAt: Long = System.currentTimeMillis()
)
