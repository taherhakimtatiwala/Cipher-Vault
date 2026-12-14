package com.example.ui.vault

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import com.example.data.DecryptedVaultItem
import com.example.data.VaultItemType
import com.example.ui.DeletionProgressState
import com.example.ui.theme.VaultTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrashScreen(
    trashedItems: List<DecryptedVaultItem>,
    retentionDays: Int,
    vaultId: String = "",
    deletionProgressState: DeletionProgressState = DeletionProgressState(),
    onRetentionDaysChanged: (Int) -> Unit,
    onBack: () -> Unit,
    onRestoreItem: (DecryptedVaultItem) -> Unit,
    onPermanentlyDeleteItem: (DecryptedVaultItem) -> Unit,
    onRestoreMultiple: (List<DecryptedVaultItem>) -> Unit,
    onPermanentlyDeleteMultiple: (List<DecryptedVaultItem>) -> Unit
) {
    BackHandler { onBack() }

    val colors = VaultTheme.colors
    val selectedItemIds = remember { mutableStateListOf<String>() }
    var itemForLongPressMenu by remember { mutableStateOf<DecryptedVaultItem?>(null) }
    var itemToPermanentShredConfirm by remember { mutableStateOf<DecryptedVaultItem?>(null) }
    var showBatchShredConfirm by remember { mutableStateOf(false) }
    var showRetentionDialog by remember { mutableStateOf(false) }

    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            Surface(
                color = colors.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
                shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = colors.textPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column {
                            Text(
                                text = "Trash Folder",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = "${trashedItems.size} items • Retained for $retentionDays days",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { showRetentionDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = "Set Retention Days",
                                tint = colors.primaryAccent
                            )
                        }
                        if (trashedItems.isNotEmpty()) {
                            IconButton(onClick = {
                                if (selectedItemIds.size == trashedItems.size) {
                                    selectedItemIds.clear()
                                } else {
                                    selectedItemIds.clear()
                                    selectedItemIds.addAll(trashedItems.map { it.entity.id })
                                }
                            }) {
                                Icon(
                                    imageVector = Icons.Default.SelectAll,
                                    contentDescription = "Select All",
                                    tint = if (selectedItemIds.size == trashedItems.size && trashedItems.isNotEmpty()) colors.primaryAccent else colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (selectedItemIds.isNotEmpty()) {
                Surface(
                    color = colors.surfaceElevated,
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${selectedItemIds.size} selected",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.primaryAccent
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val selected = trashedItems.filter { it.entity.id in selectedItemIds }
                                    onRestoreMultiple(selected)
                                    selectedItemIds.clear()
                                },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.emerald),
                                border = androidx.compose.foundation.BorderStroke(1.dp, colors.emerald.copy(alpha = 0.5f))
                            ) {
                                Icon(imageVector = Icons.Default.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Restore")
                            }

                            Button(
                                onClick = { showBatchShredConfirm = true },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.rose, contentColor = Color.White)
                            ) {
                                Icon(imageVector = Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Shred")
                            }
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Retention info banner
            Surface(
                color = colors.primaryAccent.copy(alpha = 0.08f),
                border = androidx.compose.foundation.BorderStroke(1.dp, colors.primaryAccent.copy(alpha = 0.2f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = colors.primaryAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-Purge Retention: $retentionDays Days",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Items are automatically permanently shredded after $retentionDays days in trash. Long press an item to restore or shred immediately.",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            // Live Shredding Progress Pop-Up Bar inside Trash
            val showTrashDeletionBar = deletionProgressState.isActive &&
                (vaultId.isBlank() || deletionProgressState.vaultId == vaultId)
            AnimatedVisibility(
                visible = showTrashDeletionBar,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                VaultDeletionProgressBar(
                    state = deletionProgressState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                )
            }

            if (trashedItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceElevated)
                                .border(1.dp, colors.outline, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteForever,
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Trash is Empty",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Deleted files from this vault will be kept here safely for $retentionDays days before permanent shredding.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(trashedItems, key = { it.entity.id }) { item ->
                        val isSelected = item.entity.id in selectedItemIds
                        val icon = when (item.entity.itemType) {
                            VaultItemType.PHOTO -> Icons.Default.Image
                            VaultItemType.VIDEO -> Icons.Default.VideoFile
                            VaultItemType.AUDIO -> Icons.Default.AudioFile
                            VaultItemType.DOCUMENT -> Icons.Default.Description
                            VaultItemType.NOTE -> Icons.Default.Description
                        }

                        // Calculate remaining days
                        val trashedTime = item.entity.trashedAt
                        val elapsedMillis = System.currentTimeMillis() - trashedTime
                        val elapsedDays = (elapsedMillis / (1000L * 60 * 60 * 24)).toInt()
                        val remainingDays = (retentionDays - elapsedDays).coerceAtLeast(1)

                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) colors.primaryAccent.copy(alpha = 0.12f) else colors.surfaceElevated
                            ),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSelected) colors.primaryAccent else colors.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = {
                                        if (selectedItemIds.isNotEmpty()) {
                                            if (isSelected) selectedItemIds.remove(item.entity.id)
                                            else selectedItemIds.add(item.entity.id)
                                        } else {
                                            itemForLongPressMenu = item
                                        }
                                    },
                                    onLongClick = {
                                        itemForLongPressMenu = item
                                    }
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { checked ->
                                        if (checked) selectedItemIds.add(item.entity.id)
                                        else selectedItemIds.remove(item.entity.id)
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = colors.primaryAccent,
                                        uncheckedColor = colors.textMuted,
                                        checkmarkColor = colors.onPrimaryAccent
                                    )
                                )

                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.surface)
                                        .border(1.dp, colors.outline, RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = colors.primaryAccent,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.plainName,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "Trashed ${dateFormat.format(Date(trashedTime))} • $remainingDays days left",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (remainingDays <= 3) colors.rose else colors.textMuted
                                    )
                                }

                                IconButton(onClick = { itemForLongPressMenu = item }) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "Options",
                                        tint = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Long press action bottom sheet / dialog
    itemForLongPressMenu?.let { item ->
        AlertDialog(
            onDismissRequest = { itemForLongPressMenu = null },
            containerColor = colors.surface,
            title = {
                Text(
                    text = item.plainName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    maxLines = 1
                )
            },
            text = {
                Text(
                    text = "Choose an action for this trashed item. You can restore it back to your vault or permanently destroy it now.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        itemForLongPressMenu = null
                        onRestoreItem(item)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.emerald,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Restore to Vault")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        itemForLongPressMenu = null
                        itemToPermanentShredConfirm = item
                    }
                ) {
                    Text("Permanently Shred", color = colors.rose, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Single item permanent shred confirmation dialog
    itemToPermanentShredConfirm?.let { item ->
        AlertDialog(
            onDismissRequest = { itemToPermanentShredConfirm = null },
            containerColor = colors.surface,
            title = {
                Text("Permanent DoD Shred", fontWeight = FontWeight.Bold, color = colors.rose)
            },
            text = {
                Text(
                    "Are you sure you want to permanently shred '${item.plainName}'? This utilizes 3-pass DoD overwriting and cannot be undone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val itm = itemToPermanentShredConfirm
                        itemToPermanentShredConfirm = null
                        itm?.let { onPermanentlyDeleteItem(it) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.rose, contentColor = Color.White)
                ) {
                    Text("Shred Forever")
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToPermanentShredConfirm = null }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    // Batch shred confirmation dialog
    if (showBatchShredConfirm) {
        AlertDialog(
            onDismissRequest = { showBatchShredConfirm = false },
            containerColor = colors.surface,
            title = {
                Text("Permanently Shred ${selectedItemIds.size} Items?", fontWeight = FontWeight.Bold, color = colors.rose)
            },
            text = {
                Text(
                    "These items will be permanently erased and cannot be recovered from the vault.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBatchShredConfirm = false
                        val selected = trashedItems.filter { it.entity.id in selectedItemIds }
                        onPermanentlyDeleteMultiple(selected)
                        selectedItemIds.clear()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.rose, contentColor = Color.White)
                ) {
                    Text("Permanently Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchShredConfirm = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    // Retention Days Configuration Dialog
    if (showRetentionDialog) {
        var tempDays by remember { mutableStateOf(retentionDays.toFloat()) }
        AlertDialog(
            onDismissRequest = { showRetentionDialog = false },
            containerColor = colors.surface,
            title = {
                Text("Trash Validity Retention", fontWeight = FontWeight.Bold, color = colors.textPrimary)
            },
            text = {
                Column {
                    Text(
                        text = "Select validity period for deleted items before permanent shredding:",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "${tempDays.toInt()} Days (Default: 25 Days)",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.primaryAccent
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Slider(
                        value = tempDays,
                        onValueChange = { tempDays = it },
                        valueRange = 1f..90f,
                        steps = 89,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.primaryAccent,
                            activeTrackColor = colors.primaryAccent
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRetentionDialog = false
                        onRetentionDaysChanged(tempDays.toInt())
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryAccent,
                        contentColor = colors.onPrimaryAccent
                    )
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRetentionDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}
