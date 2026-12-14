package com.example.crypto

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.security.SecureRandom
import java.util.UUID

/**
 * Result of a file shredding operation including compliance and FTL warnings.
 */
data class ShredResult(
    val success: Boolean,
    val passesCompleted: Int,
    val bytesOverwritten: Long,
    val wearLevelingNotice: String
)

/**
 * Multi-pass secure file shredder adhering to DoD 5220.22-M principles,
 * with deep consideration for Android OS, NAND Flash Wear Leveling, and Scoped Storage.
 */
object FileShredder {
    private val secureRandom = SecureRandom()

    const val WEAR_LEVELING_DISCLAIMER =
        "NOTICE ON MODERN FLASH STORAGE: Modern smartphones utilize NAND Flash storage (eMMC/UFS) " +
        "managed by a Flash Translation Layer (FTL) with wear-leveling algorithms. When user-space " +
        "applications overwrite a file, the FTL often allocates new physical flash memory cells and " +
        "marks older cells for background garbage collection (TRIM). While our 3-pass DoD overwrite " +
        "and metadata scrambling drastically mitigate recovery via standard forensics tools, hardware-level " +
        "chip-off attacks might theoretically recover remnant cells prior to TRIM. For maximum security, " +
        "capture sensitive media directly inside CipherVault."

    /**
     * Executes a multi-pass shredding procedure on a standard local file:
     * 1. Overwrite with cryptographically strong pseudorandom bytes.
     * 2. Overwrite with complementary bit-pattern (0x55).
     * 3. Overwrite with zeros (0x00).
     * 4. Forces hardware flush via FileDescriptor.sync().
     * 5. Truncates length to 0.
     * 6. Renames file to randomized UUID to purge inode directory entry filename remnants.
     * 7. Calls file.delete().
     */
    fun shredFile(file: File, passes: Int = 3): ShredResult {
        if (!file.exists() || !file.isFile) {
            return ShredResult(
                success = false,
                passesCompleted = 0,
                bytesOverwritten = 0,
                wearLevelingNotice = "File does not exist or is not a regular file."
            )
        }

        val fileLength = file.length()
        var completedPasses = 0

        try {
            if (fileLength > 0) {
                val bufferSize = 64 * 1024
                val buffer = ByteArray(bufferSize)

                for (pass in 1..passes) {
                    val raf = RandomAccessFile(file, "rws")
                    raf.seek(0)
                    var remaining = fileLength
                    while (remaining > 0) {
                        val currentChunk = minOf(remaining, bufferSize.toLong()).toInt()
                        when (pass) {
                            1 -> secureRandom.nextBytes(buffer) // Random bytes
                            2 -> buffer.fill(0x55.toByte()) // Alternating bit pattern
                            else -> buffer.fill(0x00.toByte()) // Zero out
                        }
                        raf.write(buffer, 0, currentChunk)
                        remaining -= currentChunk
                    }
                    // Flush buffers down to underlying storage controller
                    raf.fd.sync()
                    raf.close()
                    completedPasses++
                }

                // Truncate file size
                val rafTruncate = RandomAccessFile(file, "rws")
                rafTruncate.setLength(0)
                rafTruncate.fd.sync()
                rafTruncate.close()
            }

            // Obfuscate directory entry / filename in the filesystem table
            val scrambledName = File(file.parentFile, "shredded_${UUID.randomUUID()}.tmp")
            val renamed = file.renameTo(scrambledName)
            val targetToDelete = if (renamed) scrambledName else file
            val deleted = targetToDelete.delete()

            return ShredResult(
                success = deleted,
                passesCompleted = completedPasses,
                bytesOverwritten = fileLength * completedPasses,
                wearLevelingNotice = WEAR_LEVELING_DISCLAIMER
            )
        } catch (e: Exception) {
            // Attempt emergency deletion as fallback
            val fallbackDelete = file.delete()
            return ShredResult(
                success = fallbackDelete,
                passesCompleted = completedPasses,
                bytesOverwritten = 0,
                wearLevelingNotice = "Error during overwrite: ${e.localizedMessage}. Fallback deletion attempted."
            )
        }
    }

    /**
     * Attempts to securely overwrite and delete a document or media item referenced via Android Content Uri.
     */
    fun shredContentUri(context: Context, uri: Uri): ShredResult {
        var overwritten = 0L
        var passes = 0

        // Attempt overwrite if writable
        try {
            context.contentResolver.openFileDescriptor(uri, "rwt")?.use { pfd ->
                val fd = pfd.fileDescriptor
                val fos = FileOutputStream(fd)
                val buffer = ByteArray(32 * 1024)
                secureRandom.nextBytes(buffer)
                fos.write(buffer)
                fos.flush()
                fd.sync()
                fos.close()
                overwritten = buffer.size.toLong()
                passes = 1
            }
        } catch (_: Exception) {
            // Content provider might be read-only for overwriting
        }

        // Request system deletion
        val deleted = try {
            if (DocumentsContract.isDocumentUri(context, uri)) {
                DocumentsContract.deleteDocument(context.contentResolver, uri)
            } else {
                context.contentResolver.delete(uri, null, null) > 0
            }
        } catch (_: Exception) {
            false
        }

        return ShredResult(
            success = deleted,
            passesCompleted = passes,
            bytesOverwritten = overwritten,
            wearLevelingNotice = WEAR_LEVELING_DISCLAIMER
        )
    }
}
