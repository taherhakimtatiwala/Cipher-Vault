package com.example.crypto

/**
 * Cryptographic constants and parameters adhering to NIST SP 800-132,
 * NIST SP 800-38D (AES-GCM), and Android Keystore specifications.
 */
object CryptoConstants {
    const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    const val KEYSTORE_PEPPER_ALIAS = "CipherVaultMasterPepperKey_v2"

    // Cipher specifications
    const val AES_CIPHER_ALGORITHM = "AES/GCM/NoPadding"
    const val AES_KEY_SIZE_BITS = 256
    const val GCM_IV_LENGTH_BYTES = 12 // 96 bits recommended for GCM
    const val GCM_TAG_LENGTH_BITS = 128 // 16 bytes authentication tag

    // Key Derivation Function (PBKDF2-HMAC-SHA256)
    const val KDF_ALGORITHM = "PBKDF2WithHmacSHA256"
    const val KDF_SALT_LENGTH_BYTES = 32 // 256 bits of cryptographic salt
    const val KDF_ITERATIONS = 100_000 // Chosen for unlock speed; OWASP guidance is 600,000

    // Buffer size for chunked streaming encryption/decryption
    const val STREAM_BUFFER_SIZE = 64 * 1024 // 64 KB I/O buffer
    const val GCM_TAG_LENGTH_BYTES = 16 // 128-bit GCM authentication tag
    const val CHUNKED_STREAM_CHUNK_SIZE = 256 * 1024 // 256 KB per AEAD chunk (constant low RAM)
    const val CHUNKED_STREAM_MAX_CHUNK_SIZE = 4 * 1024 * 1024 // 4 MB safety upper bound on read
    const val CHUNKED_STREAM_BASE_NONCE_BYTES = 8 // 8-byte random prefix + 4-byte chunk index = 12-byte IV
    // Magic header "CVGCMS\0\1" identifying chunked AES-256-GCM blobs (backwards-compatible with legacy blobs)
    val CHUNKED_STREAM_MAGIC: ByteArray = byteArrayOf(0x43, 0x56, 0x47, 0x43, 0x4D, 0x53, 0x00, 0x01)

    // Canary identifier used in Key Verification Block
    const val CANARY_MAGIC = "CIPHER_VAULT_VERIFIED_SIGNATURE_V1"

    // Storage directory for encrypted blobs
    const val VAULT_STORAGE_DIR = "vault_blobs"
}
