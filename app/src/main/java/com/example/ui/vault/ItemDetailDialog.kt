package com.example.ui.vault

import android.media.MediaPlayer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Note
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.data.DecryptedVaultItem
import com.example.data.VaultItemType
import com.example.ui.theme.VaultTheme
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ItemDetailDialog(
    item: DecryptedVaultItem,
    tempPreviewFile: File?,
    onDismiss: () -> Unit,
    onShredItem: () -> Unit,
    onExportItem: () -> Unit
) {
    val colors = VaultTheme.colors
    var showShredConfirm by remember { mutableStateOf(false) }
    var isPlayingAudio by remember { mutableStateOf(false) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(tempPreviewFile) {
        onDispose {
            try {
                mediaPlayer?.stop()
                mediaPlayer?.release()
            } catch (_: Exception) {}
        }
    }

    fun playAudio() {
        if (tempPreviewFile == null || !tempPreviewFile.exists()) return
        try {
            val player = MediaPlayer()
            player.setDataSource(tempPreviewFile.absolutePath)
            player.prepare()
            player.setOnCompletionListener {
                isPlayingAudio = false
            }
            player.start()
            mediaPlayer = player
            isPlayingAudio = true
        } catch (_: Exception) {
            isPlayingAudio = false
        }
    }

    fun stopAudio() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
        } catch (_: Exception) {}
        isPlayingAudio = false
    }

    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        val icon = when (item.entity.itemType) {
                            VaultItemType.PHOTO -> Icons.Default.Image
                            VaultItemType.VIDEO -> Icons.Default.VideoFile
                            VaultItemType.AUDIO -> Icons.Default.AudioFile
                            VaultItemType.NOTE -> Icons.AutoMirrored.Filled.Note
                            VaultItemType.DOCUMENT -> Icons.Default.Description
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = colors.primaryAccent,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = item.plainName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                            maxLines = 1
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = colors.textSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Media Preview / Content Display
                when {
                    item.entity.itemType == VaultItemType.PHOTO && tempPreviewFile != null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surfaceElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = tempPreviewFile,
                                contentDescription = "Decrypted photo preview",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    item.entity.itemType == VaultItemType.AUDIO -> {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = colors.surfaceElevated),
                            border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Audio Stream In-Memory",
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = if (isPlayingAudio) "Playing decrypted memo..." else "Ready to play",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isPlayingAudio) colors.emerald else colors.textMuted
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (isPlayingAudio) stopAudio() else playAudio()
                                    },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .background(colors.primaryAccent, CircleShape)
                                ) {
                                    Icon(
                                        imageVector = if (isPlayingAudio) Icons.Default.Stop else Icons.Default.PlayArrow,
                                        contentDescription = "Play/Stop",
                                        tint = colors.onPrimaryAccent
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    item.plainContent != null -> {
                        var copied by remember { mutableStateOf(false) }
                        val clipboardManager = LocalClipboardManager.current
                        Card(
                            colors = CardDefaults.cardColors(containerColor = colors.surfaceElevated),
                            border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "DECRYPTED CONTENT",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.primaryAccent
                                    )
                                    TextButton(
                                        onClick = {
                                            clipboardManager.setText(AnnotatedString(item.plainContent))
                                            copied = true
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Copy text",
                                            tint = if (copied) colors.emerald else colors.primaryAccent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (copied) "Copied!" else "Copy",
                                            color = if (copied) colors.emerald else colors.primaryAccent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = item.plainContent,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }

                // Security Metadata Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "CRYPTOGRAPHIC METADATA",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.primaryAccent
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        MetadataRow(label = "Type", value = item.entity.itemType.name)
                        MetadataRow(label = "Encrypted MIME", value = item.plainMimeType)
                        MetadataRow(label = "Size", value = item.formattedSize)
                        MetadataRow(label = "Created", value = dateFormat.format(Date(item.entity.createdAt)))
                        MetadataRow(
                            label = "Physical Disk Blob",
                            value = if (item.entity.storageBlobFileName.isNotBlank()) {
                                item.entity.storageBlobFileName.take(16) + "... (Random UUID, No Ext)"
                            } else {
                                "Encrypted In Database Row"
                            }
                        )
                        MetadataRow(label = "Cipher Mode", value = "AES-256-GCM (128-bit Tag)")
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Actions: Shred & Export
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onExportItem,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline)
                    ) {
                        Text("Export Copy", color = colors.textPrimary, fontSize = 12.sp)
                    }
                    Button(
                        onClick = { showShredConfirm = true },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.rose,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteForever,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Secure Shred", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showShredConfirm) {
        AlertDialog(
            onDismissRequest = { showShredConfirm = false },
            title = {
                Text(
                    text = "DoD 3-Pass Overwrite & Shred?",
                    fontWeight = FontWeight.Bold,
                    color = colors.rose
                )
            },
            text = {
                Text(
                    text = "This will overwrite the storage blob with random bytes, inverted complement bit patterns (0x55), and zeros before calling OS delete and clearing the directory entry.\n\n" +
                            "Due to wear-leveling in modern UFS/eMMC flash controllers, blocks may linger until TRIM garbage collection.",
                    fontSize = 13.sp,
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showShredConfirm = false
                        onShredItem()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.rose,
                        contentColor = Color.White
                    )
                ) {
                    Text("Execute Shredder")
                }
            },
            dismissButton = {
                TextButton(onClick = { showShredConfirm = false }) {
                    Text("Cancel", color = colors.textPrimary)
                }
            },
            containerColor = colors.surface
        )
    }
}

@Composable
private fun MetadataRow(label: String, value: String) {
    val colors = VaultTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
            color = colors.textSecondary
        )
    }
}
