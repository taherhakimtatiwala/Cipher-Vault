package com.example.ui.vault

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Note
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.UploadFile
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import coil.compose.AsyncImage
import com.example.data.ActiveVaultSession
import com.example.data.DecryptedVaultItem
import com.example.data.ImportTransferState
import com.example.data.VaultItemType
import com.example.ui.DeletionProgressState
import com.example.ui.components.AdvancedIconBadge
import com.example.ui.components.VaultIcons
import com.example.ui.theme.VaultTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultDashboardScreen(
    session: ActiveVaultSession,
    items: List<DecryptedVaultItem>,
    totalStorageBytes: Long,
    selectedItemForMenu: DecryptedVaultItem?,
    snackbarMessage: String?,
    importTransferState: ImportTransferState = ImportTransferState(),
    deletionProgressState: DeletionProgressState = DeletionProgressState(),
    onLockVault: () -> Unit,
    onItemClick: (DecryptedVaultItem) -> Unit,
    onItemLongClick: (DecryptedVaultItem) -> Unit,
    onClearMenuSelection: () -> Unit,
    onShowItemDetails: (DecryptedVaultItem) -> Unit,
    onRenameItem: (DecryptedVaultItem, String) -> Unit = { _, _ -> },
    onExportItem: (DecryptedVaultItem) -> Unit,
    onBatchExport: (List<DecryptedVaultItem>) -> Unit = {},
    onMoveToTrash: (DecryptedVaultItem) -> Unit = {},
    onBatchMoveToTrash: (List<DecryptedVaultItem>) -> Unit = {},
    onShredItem: (DecryptedVaultItem) -> Unit,
    onBatchShred: (List<DecryptedVaultItem>) -> Unit = {},
    onAddNoteClick: () -> Unit,
    onRecordVoiceClick: () -> Unit,
    onImportUri: (Uri, VaultItemType) -> Unit,
    onImportMultipleUris: (List<Uri>, VaultItemType) -> Unit,
    onFilesSelectedForImport: (List<Uri>, VaultItemType) -> Unit = { uris, type -> onImportMultipleUris(uris, type) },
    onLaunchPhotoPicker: () -> Unit = {},
    onLaunchAudioPicker: () -> Unit = {},
    onLaunchDocumentPicker: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onShowWhitepaper: () -> Unit = {},
    onSetAwaitingExternalResult: (Boolean) -> Unit = {},
    onSwitchVault: (String) -> Unit = {},
    onClearSnackbar: () -> Unit
) {
    val colors = VaultTheme.colors
    val selectedItemIds = remember { mutableStateListOf<String>() }

    BackHandler {
        if (selectedItemIds.isNotEmpty()) {
            selectedItemIds.clear()
        } else if (selectedItemForMenu != null) {
            onClearMenuSelection()
        } else {
            onLockVault()
        }
    }

    var selectedTab by remember(session.vaultId) { mutableStateOf("ALL") }
    var searchQuery by remember(session.vaultId) { mutableStateOf("") }
    var showAddMenuSheet by remember { mutableStateOf(false) }
    var showTopMenuDropdown by remember { mutableStateOf(false) }

    // Deletion & Rename Prompts State
    var itemToDeletePrompt by remember { mutableStateOf<DecryptedVaultItem?>(null) }
    var itemToRenamePrompt by remember { mutableStateOf<DecryptedVaultItem?>(null) }
    var showBatchDeletePrompt by remember { mutableStateOf(false) }

    val sheetState = rememberModalBottomSheetState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        if (snackbarMessage != null) {
            snackbarHostState.showSnackbar(snackbarMessage)
            onClearSnackbar()
        }
    }

    LaunchedEffect(importTransferState.isActive, importTransferState.vaultId) {
        if (importTransferState.isActive && importTransferState.vaultId == session.vaultId) {
            selectedTab = "ALL"
        }
    }

    val filteredItems = items.filter { item ->
        val matchesTab = when (selectedTab) {
            "ALL" -> true
            "MEDIA" -> item.entity.itemType == VaultItemType.PHOTO || item.entity.itemType == VaultItemType.VIDEO
            "NOTES" -> item.entity.itemType == VaultItemType.NOTE
            "AUDIO" -> item.entity.itemType == VaultItemType.AUDIO
            "DOCS" -> item.entity.itemType == VaultItemType.DOCUMENT
            else -> true
        }
        val matchesQuery = searchQuery.isBlank() ||
                item.plainName.contains(searchQuery, ignoreCase = true) ||
                (item.plainContent?.contains(searchQuery, ignoreCase = true) == true)
        matchesTab && matchesQuery
    }

    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

    // Vault title calculation: " Vault " for default primary vault
    val vaultHeaderTitle = if (session.isDuressDecoy) {
        session.name
    } else if (session.name.equals("Primary Vault", ignoreCase = true) || session.name.trim().isEmpty() || session.name == " Vault ") {
        " Vault "
    } else {
        session.name
    }

    Scaffold(
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (selectedItemIds.isNotEmpty()) {
                // Multi-Selection Top Action Bar
                Surface(
                    color = colors.surfaceElevated,
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.primaryAccent),
                    shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { selectedItemIds.clear() }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Cancel Selection",
                                    tint = colors.textSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${selectedItemIds.size} selected",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.primaryAccent
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                if (selectedItemIds.size == filteredItems.size) {
                                    selectedItemIds.clear()
                                } else {
                                    selectedItemIds.clear()
                                    selectedItemIds.addAll(filteredItems.map { it.entity.id })
                                }
                            }) {
                                Icon(
                                    imageVector = Icons.Default.SelectAll,
                                    contentDescription = "Select All",
                                    tint = if (selectedItemIds.size == filteredItems.size) colors.primaryAccent else colors.textSecondary
                                )
                            }

                            IconButton(
                                onClick = {
                                    val selected = items.filter { it.entity.id in selectedItemIds }
                                    onBatchExport(selected)
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = "Export Selected",
                                    tint = colors.primaryAccent
                                )
                            }

                            IconButton(onClick = { showBatchDeletePrompt = true }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete Selected",
                                    tint = colors.rose
                                )
                            }
                        }
                    }
                }
            } else if (selectedItemForMenu != null) {
                // Single Item Long-Tap Menu Top Bar
                Surface(
                    color = colors.surfaceElevated,
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.primaryAccent),
                    shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(onClick = onClearMenuSelection) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Cancel Selection",
                                    tint = colors.textSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Column {
                                Text(
                                    text = selectedItemForMenu.plainName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.primaryAccent,
                                    maxLines = 1
                                )
                                Text(
                                    text = "1 item selected • Menu",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted
                                )
                            }
                        }

                        Box {
                            IconButton(
                                onClick = { showTopMenuDropdown = true },
                                modifier = Modifier.testTag("btn_top_right_menu")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "Item Options",
                                    tint = colors.primaryAccent
                                )
                            }
                            DropdownMenu(
                                expanded = showTopMenuDropdown,
                                onDismissRequest = { showTopMenuDropdown = false },
                                modifier = Modifier.background(colors.surfaceElevated)
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Rename", color = colors.textPrimary) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = null,
                                            tint = colors.primaryAccent
                                        )
                                    },
                                    modifier = Modifier.testTag("menu_rename_item"),
                                    onClick = {
                                        showTopMenuDropdown = false
                                        itemToRenamePrompt = selectedItemForMenu
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Details", color = colors.textPrimary) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = null,
                                            tint = colors.primaryAccent
                                        )
                                    },
                                    onClick = {
                                        showTopMenuDropdown = false
                                        onShowItemDetails(selectedItemForMenu)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Export to Storage", color = colors.textPrimary) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Download,
                                            contentDescription = null,
                                            tint = colors.primaryAccent
                                        )
                                    },
                                    onClick = {
                                        showTopMenuDropdown = false
                                        onExportItem(selectedItemForMenu)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete / Move to Trash", color = colors.rose) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = null,
                                            tint = colors.rose
                                        )
                                    },
                                    onClick = {
                                        showTopMenuDropdown = false
                                        itemToDeletePrompt = selectedItemForMenu
                                    }
                                )
                            }
                        }
                    }
                }
            } else {
                // Default Vault Top Bar
                Surface(
                    color = colors.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
                    shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AdvancedIconBadge(
                                icon = VaultIcons.ShieldCore,
                                tint = Color(session.colorCode),
                                containerSize = 40.dp,
                                iconSize = 22.dp,
                                cornerRadius = 12.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = vaultHeaderTitle,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary
                                    )
                                    if (session.isDuressDecoy) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = colors.rose.copy(alpha = 0.2f)
                                        ) {
                                            Text(
                                                text = "DECOY",
                                                color = colors.rose,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "AES-256-GCM Zero-Knowledge",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.primaryAccent
                                )
                            }
                        }

                        // Settings and Lock icons (Switch vault icon beside settings has been removed)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("btn_vault_settings")
                            ) {
                                AdvancedIconBadge(
                                    icon = VaultIcons.SettingsHex,
                                    tint = colors.primaryAccent,
                                    containerSize = 36.dp,
                                    iconSize = 19.dp,
                                    cornerRadius = 10.dp,
                                    contentDescription = "Vault Settings"
                                )
                            }
                            IconButton(
                                onClick = onLockVault,
                                modifier = Modifier.testTag("btn_lock_vault")
                            ) {
                                AdvancedIconBadge(
                                    icon = VaultIcons.LockNode,
                                    tint = colors.rose,
                                    containerSize = 36.dp,
                                    iconSize = 19.dp,
                                    cornerRadius = 10.dp,
                                    contentDescription = "Lock Vault"
                                )
                            }
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddMenuSheet = true },
                containerColor = colors.primaryAccent,
                contentColor = colors.onPrimaryAccent,
                shape = CircleShape,
                modifier = Modifier.testTag("fab_add_item")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add Content",
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Search Bar & Filter Tabs (fixed-size header so adding/removing items never resizes it)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                val searchInteractionSource = remember { MutableInteractionSource() }
                val isSearchFocused by searchInteractionSource.collectIsFocusedAsState()

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surface,
                    border = androidx.compose.foundation.BorderStroke(
                        width = if (isSearchFocused) 1.5.dp else 1.dp,
                        color = if (isSearchFocused) colors.primaryAccent else colors.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .requiredHeight(52.dp)
                        .testTag("vault_search_bar_container")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 14.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = if (isSearchFocused) colors.primaryAccent else colors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search encrypted items...",
                                    color = colors.textMuted,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                interactionSource = searchInteractionSource,
                                textStyle = TextStyle(
                                    color = colors.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Normal
                                ),
                                cursorBrush = SolidColor(colors.primaryAccent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("vault_search_bar")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear Search",
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Category Filter Tabs
                val tabs = listOf(
                    "ALL" to "All Items (${items.size})",
                    "MEDIA" to "Photos & Videos",
                    "NOTES" to "Notes",
                    "AUDIO" to "Audio",
                    "DOCS" to "Documents"
                )

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    items(tabs) { (tabKey, tabLabel) ->
                        val isSelected = selectedTab == tabKey
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isSelected) colors.primaryAccent else colors.surfaceElevated,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSelected) colors.primaryAccent else colors.outline
                            ),
                            modifier = Modifier.clickable { selectedTab = tabKey }
                        ) {
                            Text(
                                text = tabLabel,
                                color = if (isSelected) colors.onPrimaryAccent else colors.textSecondary,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                ),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // In-Vault Live Import Progress Banner (shown strictly inside the target unlocked vault)
            val showVaultImportBanner = importTransferState.isActive && importTransferState.vaultId == session.vaultId
            AnimatedVisibility(
                visible = showVaultImportBanner,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                VaultImportProgressCard(
                    state = importTransferState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                )
            }

            // In-Vault Live Deletion / Shredding Progress Pop-Up Bar
            val showVaultDeletionBar = deletionProgressState.isActive && deletionProgressState.vaultId == session.vaultId
            AnimatedVisibility(
                visible = showVaultDeletionBar,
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

            // Items List (explicitly weighted so it strictly occupies remaining height below search bar)
            if (filteredItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AdvancedIconBadge(
                            icon = VaultIcons.ShieldCore,
                            tint = colors.primaryAccent,
                            containerSize = 76.dp,
                            iconSize = 38.dp,
                            cornerRadius = 22.dp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (searchQuery.isNotBlank()) "No Matching Items Found" else "Vault is Empty",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (searchQuery.isNotBlank()) "Try different search keywords." else "Tap + to securely encrypt and store photos, documents, notes, or audio.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 80.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredItems, key = { it.entity.id }) { item ->
                        val isSelected = item.entity.id in selectedItemIds
                        VaultItemCard(
                            item = item,
                            isSelected = isSelected,
                            isMultiSelecting = selectedItemIds.isNotEmpty(),
                            dateFormat = dateFormat,
                            onToggleSelect = {
                                if (isSelected) selectedItemIds.remove(item.entity.id)
                                else selectedItemIds.add(item.entity.id)
                            },
                            onClick = {
                                if (selectedItemIds.isNotEmpty()) {
                                    if (isSelected) selectedItemIds.remove(item.entity.id)
                                    else selectedItemIds.add(item.entity.id)
                                } else {
                                    onItemClick(item)
                                }
                            },
                            onLongClick = {
                                if (selectedItemIds.isEmpty()) {
                                    selectedItemIds.add(item.entity.id)
                                } else {
                                    if (isSelected) selectedItemIds.remove(item.entity.id)
                                    else selectedItemIds.add(item.entity.id)
                                }
                            },
                            onOpenOptions = {
                                onItemLongClick(item)
                            },
                            onRenameClick = {
                                itemToRenamePrompt = item
                            },
                            onDetailsClick = {
                                onShowItemDetails(item)
                            },
                            onExportClick = {
                                onExportItem(item)
                            },
                            onDeleteClick = {
                                itemToDeletePrompt = item
                            }
                        )
                    }
                }
            }
        }
    }

    // Add Menu Bottom Sheet
    if (showAddMenuSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddMenuSheet = false },
            sheetState = sheetState,
            containerColor = colors.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "STORE CONFIDENTIAL DATA",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = colors.primaryAccent
                )
                Text(
                    text = "Files encrypted with AES-256-GCM using isolated vault key.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
                Spacer(modifier = Modifier.height(16.dp))

                AddActionRow(
                    icon = VaultIcons.MediaFrame,
                    title = "Import Photos & Videos (Multi-Select)",
                    subtitle = "Select photos and videos to encrypt into vault",
                    tint = colors.primaryAccent,
                    onClick = {
                        showAddMenuSheet = false
                        selectedTab = "ALL"
                        onLaunchPhotoPicker()
                    }
                )

                AddActionRow(
                    icon = VaultIcons.AudioSpectrum,
                    title = "Import Audio from Storage (Multi-Select)",
                    subtitle = "Select songs, recordings, audio files (MP3, WAV, M4A, FLAC)",
                    tint = colors.amber,
                    onClick = {
                        showAddMenuSheet = false
                        selectedTab = "ALL"
                        onLaunchAudioPicker()
                    }
                )

                AddActionRow(
                    icon = VaultIcons.VoiceCapsule,
                    title = "Record Encrypted Voice Memo",
                    subtitle = "Audio streamed directly into encrypted storage",
                    tint = colors.rose,
                    onClick = {
                        showAddMenuSheet = false
                        onRecordVoiceClick()
                    }
                )

                AddActionRow(
                    icon = VaultIcons.CipherNote,
                    title = "New Secure Note",
                    subtitle = "Passwords, recovery keys, confidential memos",
                    tint = colors.emerald,
                    onClick = {
                        showAddMenuSheet = false
                        onAddNoteClick()
                    }
                )

                AddActionRow(
                    icon = VaultIcons.EncryptedFile,
                    title = "Import Documents & Files (Multi-Select)",
                    subtitle = "Select documents, PDF, or custom files to encrypt",
                    tint = colors.violet,
                    onClick = {
                        showAddMenuSheet = false
                        selectedTab = "ALL"
                        onLaunchDocumentPicker()
                    }
                )

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Single item deletion prompt (Move to Trash vs Permanent Shred)
    itemToDeletePrompt?.let { item ->
        AlertDialog(
            onDismissRequest = { itemToDeletePrompt = null },
            containerColor = colors.surface,
            title = {
                Text(
                    text = "Delete '${item.plainName}'?",
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            },
            text = {
                Column {
                    Text(
                        text = "Choose how you want to remove this item from your active vault:",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.primaryAccent.copy(alpha = 0.1f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.primaryAccent.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val target = item
                                itemToDeletePrompt = null
                                onMoveToTrash(target)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = Icons.Default.Delete, contentDescription = null, tint = colors.primaryAccent)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Move to Trash Folder", fontWeight = FontWeight.Bold, color = colors.textPrimary)
                                Text("Safely recoverable for 25 days before auto-purge", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.rose.copy(alpha = 0.1f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.rose.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val target = item
                                itemToDeletePrompt = null
                                onShredItem(target)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = Icons.Default.DeleteForever, contentDescription = null, tint = colors.rose)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Permanent DoD 3-Pass Shred", fontWeight = FontWeight.Bold, color = colors.rose)
                                Text("Immediate irreversible sector overwrite", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { itemToDeletePrompt = null }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    // Batch deletion prompt (Move selected to Trash vs Permanent Shred)
    if (showBatchDeletePrompt) {
        AlertDialog(
            onDismissRequest = { showBatchDeletePrompt = false },
            containerColor = colors.surface,
            title = {
                Text(
                    text = "Delete ${selectedItemIds.size} Selected Items?",
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            },
            text = {
                Column {
                    Text(
                        text = "Choose deletion method for the ${selectedItemIds.size} selected items:",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.primaryAccent.copy(alpha = 0.1f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.primaryAccent.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showBatchDeletePrompt = false
                                val selected = items.filter { it.entity.id in selectedItemIds }
                                onBatchMoveToTrash(selected)
                                selectedItemIds.clear()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = Icons.Default.Delete, contentDescription = null, tint = colors.primaryAccent)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Move Selected to Trash", fontWeight = FontWeight.Bold, color = colors.textPrimary)
                                Text("Retained for 25 days before auto-purge", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = colors.rose.copy(alpha = 0.1f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.rose.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showBatchDeletePrompt = false
                                val selected = items.filter { it.entity.id in selectedItemIds }
                                onBatchShred(selected)
                                selectedItemIds.clear()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = Icons.Default.DeleteForever, contentDescription = null, tint = colors.rose)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Permanent DoD Shred All", fontWeight = FontWeight.Bold, color = colors.rose)
                                Text("Immediate irreversible sector overwrite", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showBatchDeletePrompt = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    // Rename Item Dialog
    itemToRenamePrompt?.let { targetItem ->
        var newNameText by remember(targetItem.entity.id) { mutableStateOf(targetItem.plainName) }
        var renameError by remember(targetItem.entity.id) { mutableStateOf<String?>(null) }
        val originalExtension = remember(targetItem.plainName, targetItem.entity.itemType) {
            if (targetItem.entity.itemType != VaultItemType.NOTE && targetItem.plainName.contains(".")) {
                val ext = targetItem.plainName.substringAfterLast(".")
                if (ext.length in 1..10 && ext.all { it.isLetterOrDigit() }) ".$ext" else null
            } else null
        }

        AlertDialog(
            onDismissRequest = { itemToRenamePrompt = null },
            containerColor = colors.surface,
            modifier = Modifier.testTag("dialog_rename_item"),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = colors.primaryAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Rename Item",
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                }
            },
            text = {
                Column {
                    Text(
                        text = "Enter a new name for this encrypted vault item:",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = newNameText,
                        onValueChange = {
                            newNameText = it
                            renameError = null
                        },
                        singleLine = true,
                        label = { Text("Item Name") },
                        isError = renameError != null,
                        supportingText = {
                            if (renameError != null) {
                                Text(renameError ?: "", color = colors.rose)
                            } else if (originalExtension != null) {
                                Text(
                                    "Extension ($originalExtension) is preserved automatically if omitted.",
                                    color = colors.textMuted
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.primaryAccent,
                            unfocusedBorderColor = colors.outline,
                            focusedLabelColor = colors.primaryAccent,
                            unfocusedLabelColor = colors.textMuted,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                            cursorColor = colors.primaryAccent
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_rename_item")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newNameText.trim()
                        if (trimmed.isEmpty()) {
                            renameError = "Name cannot be empty"
                        } else {
                            val itemRef = targetItem
                            itemToRenamePrompt = null
                            onRenameItem(itemRef, trimmed)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryAccent,
                        contentColor = colors.onPrimaryAccent
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("btn_confirm_rename")
                ) {
                    Text("Rename", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToRenamePrompt = null }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun VaultImportProgressCard(
    state: ImportTransferState,
    modifier: Modifier = Modifier
) {
    val colors = VaultTheme.colors
    val percent = (state.progressFraction.coerceIn(0f, 1f) * 100).toInt()
    val currentFileNumber = (state.completedFiles + 1).coerceAtMost(state.totalFiles.coerceAtLeast(1))
    val headerLabel = if (state.totalFiles > 1) {
        "Importing $currentFileNumber of ${state.totalFiles} items..."
    } else {
        "Encrypting & Importing..."
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceElevated,
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.primaryAccent.copy(alpha = 0.55f)),
        modifier = modifier.testTag("vault_import_progress_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    CircularProgressIndicator(
                        color = colors.primaryAccent,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = headerLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (state.currentFileName.isNotBlank()) {
                            Text(
                                text = state.currentFileName,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.primaryGlow,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.primaryAccent.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "$percent%",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.primaryAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (state.progressFraction > 0f) {
                LinearProgressIndicator(
                    progress = { state.progressFraction.coerceIn(0f, 1f) },
                    color = colors.primaryAccent,
                    trackColor = colors.outline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            } else {
                LinearProgressIndicator(
                    color = colors.primaryAccent,
                    trackColor = colors.outline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Safe to lock or close vault — transfer continues in background",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
internal fun VaultDeletionProgressBar(
    state: DeletionProgressState,
    modifier: Modifier = Modifier
) {
    val colors = VaultTheme.colors
    val percent = (state.progressFraction.coerceIn(0f, 1f) * 100).toInt()
    val currentNumber = (state.completedItems + 1).coerceAtMost(state.totalItems.coerceAtLeast(1))
    val headerLabel = if (state.isPermanentShred) {
        if (state.totalItems > 1) "Shredding $currentNumber of ${state.totalItems} items..."
        else "Shredding Item (DoD 3-Pass)..."
    } else {
        if (state.totalItems > 1) "Deleting $currentNumber of ${state.totalItems} items..."
        else "Deleting Item..."
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceElevated,
        border = androidx.compose.foundation.BorderStroke(1.2.dp, colors.rose.copy(alpha = 0.7f)),
        shadowElevation = 6.dp,
        modifier = modifier.testTag("vault_deletion_progress_popup")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(28.dp)) {
                        CircularProgressIndicator(
                            color = colors.rose,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(28.dp)
                        )
                        Icon(
                            imageVector = if (state.isPermanentShred) Icons.Default.DeleteForever else Icons.Default.Delete,
                            contentDescription = "Deleting",
                            tint = colors.rose,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = headerLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (state.currentItemName.isNotBlank()) {
                            Text(
                                text = state.currentItemName,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.rose,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.rose.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "$percent%",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.rose,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { state.progressFraction.coerceIn(0f, 1f) },
                color = colors.rose,
                trackColor = colors.outline,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VaultItemCard(
    item: DecryptedVaultItem,
    isSelected: Boolean,
    isMultiSelecting: Boolean,
    dateFormat: SimpleDateFormat,
    onToggleSelect: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onOpenOptions: () -> Unit,
    onRenameClick: () -> Unit = {},
    onDetailsClick: () -> Unit = {},
    onExportClick: () -> Unit = {},
    onDeleteClick: () -> Unit = {}
) {
    val colors = VaultTheme.colors
    var showCardOptionsMenu by remember(item.entity.id) { mutableStateOf(false) }
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) colors.primaryAccent.copy(alpha = 0.12f) else colors.surfaceElevated
        ),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(
            if (isSelected) 1.5.dp else 1.dp,
            if (isSelected) colors.primaryAccent else colors.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("vault_item_${item.entity.id.take(6)}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isMultiSelecting) {
                Checkbox(
                    checked = isSelected,
                    onCheckedChange = { onToggleSelect() },
                    colors = CheckboxDefaults.colors(
                        checkedColor = colors.primaryAccent,
                        uncheckedColor = colors.textMuted,
                        checkmarkColor = colors.onPrimaryAccent
                    )
                )
                Spacer(modifier = Modifier.width(6.dp))
            }

            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.surface)
                    .clickable { onClick() },
                contentAlignment = Alignment.Center
            ) {
                when (item.entity.itemType) {
                    VaultItemType.PHOTO -> {
                        if (item.thumbnailFile != null && item.thumbnailFile.exists()) {
                            AsyncImage(
                                model = item.thumbnailFile,
                                contentDescription = "Photo Thumbnail",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(
                                imageVector = VaultIcons.MediaFrame,
                                contentDescription = null,
                                tint = colors.primaryAccent,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    VaultItemType.VIDEO -> {
                        if (item.thumbnailFile != null && item.thumbnailFile.exists()) {
                            AsyncImage(
                                model = item.thumbnailFile,
                                contentDescription = "Video Thumbnail",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.6f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = colors.primaryAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Default.VideoFile,
                                contentDescription = null,
                                tint = colors.primaryAccent,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    VaultItemType.AUDIO -> {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = VaultIcons.AudioSpectrum,
                                contentDescription = null,
                                tint = colors.amber,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    VaultItemType.NOTE -> {
                        Icon(
                            imageVector = VaultIcons.CipherNote,
                            contentDescription = null,
                            tint = colors.emerald,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    VaultItemType.DOCUMENT -> {
                        Icon(
                            imageVector = VaultIcons.EncryptedFile,
                            contentDescription = null,
                            tint = colors.violet,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.plainName,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.entity.itemType.name,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = when (item.entity.itemType) {
                            VaultItemType.PHOTO -> colors.primaryAccent
                            VaultItemType.VIDEO -> colors.primaryAccent
                            VaultItemType.NOTE -> colors.emerald
                            VaultItemType.AUDIO -> colors.amber
                            VaultItemType.DOCUMENT -> colors.violet
                        }
                    )
                    Text(
                        text = " • ${dateFormat.format(Date(item.entity.createdAt))}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted
                    )
                    if (item.entity.sizeBytes > 0) {
                        Text(
                            text = " • ${formatSize(item.entity.sizeBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                    }
                }
            }

            if (!isMultiSelecting) {
                Box {
                    IconButton(
                        onClick = { showCardOptionsMenu = true },
                        modifier = Modifier.testTag("btn_item_options_${item.entity.id.take(6)}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Options",
                            tint = colors.textSecondary
                        )
                    }
                    DropdownMenu(
                        expanded = showCardOptionsMenu,
                        onDismissRequest = { showCardOptionsMenu = false },
                        modifier = Modifier.background(colors.surfaceElevated)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Rename", color = colors.textPrimary) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = null,
                                    tint = colors.primaryAccent
                                )
                            },
                            modifier = Modifier.testTag("card_menu_rename_${item.entity.id.take(6)}"),
                            onClick = {
                                showCardOptionsMenu = false
                                onRenameClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Details", color = colors.textPrimary) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = colors.primaryAccent
                                )
                            },
                            onClick = {
                                showCardOptionsMenu = false
                                onDetailsClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Export to Storage", color = colors.textPrimary) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Download,
                                    contentDescription = null,
                                    tint = colors.primaryAccent
                                )
                            },
                            onClick = {
                                showCardOptionsMenu = false
                                onExportClick()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete / Move to Trash", color = colors.rose) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = null,
                                    tint = colors.rose
                                )
                            },
                            onClick = {
                                showCardOptionsMenu = false
                                onDeleteClick()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    onClick: () -> Unit
) {
    val colors = VaultTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceElevated,
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AdvancedIconBadge(
                icon = icon,
                tint = tint,
                containerSize = 42.dp,
                iconSize = 22.dp,
                cornerRadius = 12.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    fontSize = 11.sp
                )
            }
        }
    }
}

private fun formatSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(Locale.US, "%.2f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.2f GB", gb)
}
