package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.example.crypto.CryptoManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Live state of an in-progress vault import transfer.
 * Scoped to [vaultId] so the progress UI is strictly rendered only inside the matching unlocked vault
 * and never leaks on the lock screen, disguise screens, or decoy vaults.
 */
data class ImportTransferState(
    val isActive: Boolean = false,
    val vaultId: String = "",
    val totalFiles: Int = 0,
    val completedFiles: Int = 0,
    val currentFileName: String = "",
    val progressFraction: Float = 0f,
    val failedFiles: Int = 0
)

data class ImportCompletionNotice(
    val vaultId: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)

private data class QueuedImportBatch(
    val appContext: Context,
    val repository: VaultRepository,
    val detachedSession: ActiveVaultSession,
    val uris: List<Uri>,
    val defaultType: VaultItemType,
    val deleteOriginals: Boolean
)

/**
 * Application-scoped background import coordinator.
 *
 * Uses an isolated key snapshot per batch so that if the user locks or closes the vault mid-transfer,
 * all queued files finish encrypting safely in the background and the isolated key copy is zeroized
 * immediately upon completion.
 */
object VaultImportManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val batchChannel = Channel<QueuedImportBatch>(Channel.UNLIMITED)

    private val _transferState = MutableStateFlow(ImportTransferState())
    val transferState: StateFlow<ImportTransferState> = _transferState.asStateFlow()

    private val _completionNotice = MutableStateFlow<ImportCompletionNotice?>(null)
    val completionNotice: StateFlow<ImportCompletionNotice?> = _completionNotice.asStateFlow()

    init {
        scope.launch {
            for (batch in batchChannel) {
                processBatch(batch)
            }
        }
    }

    fun isTransferActive(): Boolean = _transferState.value.isActive

    fun enqueueImport(
        appContext: Context,
        repository: VaultRepository,
        session: ActiveVaultSession,
        uris: List<Uri>,
        defaultType: VaultItemType,
        deleteOriginals: Boolean
    ) {
        if (uris.isEmpty()) return
        // Snapshot an independent copy of the vault key so locking the UI cannot zeroize it mid-transfer
        val detachedSession = session.copy(masterKey = session.masterKey.copyOf())

        // Immediately reflect active transfer state if no batch is running yet
        if (!_transferState.value.isActive) {
            _transferState.value = ImportTransferState(
                isActive = true,
                vaultId = detachedSession.vaultId,
                totalFiles = uris.size,
                completedFiles = 0,
                currentFileName = "Preparing ${uris.size} file(s)...",
                progressFraction = 0f,
                failedFiles = 0
            )
        }

        batchChannel.trySend(
            QueuedImportBatch(
                appContext = appContext.applicationContext,
                repository = repository,
                detachedSession = detachedSession,
                uris = uris.toList(),
                defaultType = defaultType,
                deleteOriginals = deleteOriginals
            )
        )
    }

    fun consumeCompletionNotice(vaultId: String): String? {
        val current = _completionNotice.value ?: return null
        if (current.vaultId != vaultId) return null
        _completionNotice.value = null
        return current.message
    }

    private suspend fun processBatch(batch: QueuedImportBatch) {
        val context = batch.appContext
        val session = batch.detachedSession
        val uris = batch.uris
        val totalFiles = uris.size

        var importedCount = 0
        var failedCount = 0
        var lastError: String? = null

        try {
            // Pre-scan metadata so byte-level progress works smoothly for large files and batches
            data class ResolvedImportItem(
                val uri: Uri,
                val cleanName: String,
                val cleanMime: String,
                val resolvedType: VaultItemType,
                val size: Long
            )

            val resolvedItems = uris.mapIndexed { idx, uri ->
                var displayName = "Imported_${System.currentTimeMillis()}_$idx"
                var size = 0L
                try {
                    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (cursor.moveToFirst()) {
                            if (nameIdx != -1) displayName = cursor.getString(nameIdx) ?: displayName
                            if (sizeIdx != -1) size = cursor.getLong(sizeIdx).coerceAtLeast(0L)
                        }
                    }
                } catch (_: Throwable) {}

                val rawMime = try {
                    context.contentResolver.getType(uri) ?: "application/octet-stream"
                } catch (_: Throwable) {
                    "application/octet-stream"
                }
                val lowerName = displayName.lowercase()
                val resolvedType = when {
                    rawMime.startsWith("video/") || lowerName.matches(Regex(".*\\.(mp4|mkv|webm|mov|3gp|avi|ts|flv)$")) -> VaultItemType.VIDEO
                    rawMime.startsWith("image/") || lowerName.matches(Regex(".*\\.(jpg|jpeg|png|webp|gif|bmp|heic|heif)$")) -> VaultItemType.PHOTO
                    rawMime.startsWith("audio/") || lowerName.matches(Regex(".*\\.(mp3|wav|m4a|aac|flac|ogg|wma|opus)$")) -> VaultItemType.AUDIO
                    else -> batch.defaultType
                }
                val (cleanName, cleanMime) = CryptoManager.resolveExportDetails(displayName, rawMime, resolvedType)
                ResolvedImportItem(uri, cleanName, cleanMime, resolvedType, size)
            }

            val totalKnownBytes = resolvedItems.sumOf { it.size }
            var completedBytes = 0L

            for ((index, item) in resolvedItems.withIndex()) {
                val baseFraction = if (totalKnownBytes > 0L) {
                    (completedBytes.toFloat() / totalKnownBytes.toFloat()).coerceIn(0f, 1f)
                } else {
                    (index.toFloat() / totalFiles.toFloat()).coerceIn(0f, 1f)
                }

                _transferState.value = ImportTransferState(
                    isActive = true,
                    vaultId = session.vaultId,
                    totalFiles = totalFiles,
                    completedFiles = index,
                    currentFileName = item.cleanName,
                    progressFraction = baseFraction,
                    failedFiles = failedCount
                )

                try {
                    val stream = context.contentResolver.openInputStream(item.uri)
                        ?: throw java.io.IOException("Unable to read '${item.cleanName}'")
                    stream.use { inputStream ->
                        batch.repository.importFileFromStream(
                            session = session,
                            originalName = item.cleanName,
                            mimeType = item.cleanMime,
                            itemType = item.resolvedType,
                            inputStream = inputStream,
                            fileSize = item.size,
                            onBytesProcessed = { fileBytesProcessed ->
                                val liveFraction = if (totalKnownBytes > 0L) {
                                    ((completedBytes + fileBytesProcessed.coerceAtMost(item.size.coerceAtLeast(fileBytesProcessed))).toFloat() /
                                        totalKnownBytes.toFloat()).coerceIn(0f, 0.99f)
                                } else {
                                    ((index + 0.5f) / totalFiles.toFloat()).coerceIn(0f, 0.99f)
                                }
                                _transferState.value = ImportTransferState(
                                    isActive = true,
                                    vaultId = session.vaultId,
                                    totalFiles = totalFiles,
                                    completedFiles = index,
                                    currentFileName = item.cleanName,
                                    progressFraction = liveFraction,
                                    failedFiles = failedCount
                                )
                            }
                        )
                    }
                    importedCount++

                    if (batch.deleteOriginals) {
                        try {
                            DocumentsContract.deleteDocument(context.contentResolver, item.uri)
                        } catch (_: Throwable) {
                            try {
                                context.contentResolver.delete(item.uri, null, null)
                            } catch (_: Throwable) {}
                        }
                    }
                } catch (e: Throwable) {
                    failedCount++
                    lastError = e.localizedMessage ?: "Storage or I/O error"
                    android.util.Log.e("VaultImportManager", "Failed to import '${item.cleanName}': ${e.message}", e)
                }

                completedBytes += item.size
                val doneFraction = if (totalKnownBytes > 0L) {
                    (completedBytes.toFloat() / totalKnownBytes.toFloat()).coerceIn(0f, 1f)
                } else {
                    ((index + 1).toFloat() / totalFiles.toFloat()).coerceIn(0f, 1f)
                }

                _transferState.value = ImportTransferState(
                    isActive = true,
                    vaultId = session.vaultId,
                    totalFiles = totalFiles,
                    completedFiles = index + 1,
                    currentFileName = item.cleanName,
                    progressFraction = doneFraction,
                    failedFiles = failedCount
                )
            }

            val noticeMessage = when {
                failedCount == 0 && batch.deleteOriginals ->
                    "Imported $importedCount file(s) and deleted original(s) from storage."
                failedCount == 0 ->
                    "Imported $importedCount file(s) to vault (originals kept)."
                importedCount > 0 ->
                    "Imported $importedCount of $totalFiles file(s) ($failedCount failed: ${lastError ?: "I/O error"})."
                else ->
                    "Import finished with notice: ${lastError ?: "Storage or I/O error"}"
            }

            _completionNotice.value = ImportCompletionNotice(
                vaultId = session.vaultId,
                message = noticeMessage
            )
        } finally {
            // Always zeroize the isolated background session key immediately when done
            session.lock()
            _transferState.value = ImportTransferState(isActive = false)
        }
    }
}
