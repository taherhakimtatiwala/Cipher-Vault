package com.example.disguise

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Vibrator
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.documentfile.provider.DocumentFile
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.VaultTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val FILTER_ALL = "__ALL__"
private const val FILTER_FAVORITES = "__FAVORITES__"
private const val FILTER_LOCKED = "__LOCKED__"

private enum class LockedNotePendingAction(val label: String) {
    OPEN("open and edit this note"),
    SHARE("share this note"),
    SAVE_FILE("save this note as a file"),
    DUPLICATE("duplicate this note"),
    COPY("copy this note's text"),
    DELETE("delete this note")
}

@Composable
fun NotesSkinScreen(
    onSecretUnlockTriggered: () -> Unit,
    onTestPinCheck: ((String) -> Boolean)? = null,
    previewMode: Boolean = false,
    onExitPreview: (() -> Unit)? = null,
    onSaveNoteAsFile: ((fileName: String, content: String) -> Unit)? = null,
    onSaveMultipleNotesToFolder: ((entries: List<Pair<String, String>>) -> Unit)? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val notes = remember { mutableStateListOf<DecoyNote>() }
    val categories = remember { mutableStateListOf<String>() }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var activeFilter by rememberSaveable { mutableStateOf(FILTER_ALL) }

    // Multi-select mode state
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedNoteIds by remember { mutableStateOf(setOf<String>()) }
    var showBulkDeleteConfirm by remember { mutableStateOf(false) }
    var showBulkSaveOptionsDialog by remember { mutableStateOf(false) }

    var noteToEdit by remember { mutableStateOf<DecoyNote?>(null) }
    var isCreatingNote by remember { mutableStateOf(false) }

    var noteForCategoryDialog by remember { mutableStateOf<DecoyNote?>(null) }
    var showCreateCategoryDialog by remember { mutableStateOf(false) }
    var noteForInfoDialog by remember { mutableStateOf<DecoyNote?>(null) }

    // Lock / Unlock PIN dialog state
    var lockDialogNote by remember { mutableStateOf<DecoyNote?>(null) }
    var lockDialogMode by remember { mutableStateOf(NoteLockDialogMode.SET_LOCK) }
    var pendingLockedAction by remember { mutableStateOf<LockedNotePendingAction?>(null) }

    BackHandler(enabled = isSelectionMode) {
        isSelectionMode = false
        selectedNoteIds = emptySet()
    }

    // Fallback local SAF exporters (used when callbacks are not hoisted, e.g. Preview dialog)
    var pendingLocalExportContent by remember { mutableStateOf<String?>(null) }
    val localCreateDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        val contentToWrite = pendingLocalExportContent
        pendingLocalExportContent = null
        if (uri != null && contentToWrite != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { os ->
                    os.write(contentToWrite.toByteArray(Charsets.UTF_8))
                    os.flush()
                }
                coroutineScope.launch { snackbarHostState.showSnackbar("Notes saved as file.") }
            } catch (_: Throwable) {
                coroutineScope.launch { snackbarHostState.showSnackbar("Could not save to selected location.") }
            }
        }
    }

    var pendingLocalFolderEntries by remember { mutableStateOf<List<Pair<String, String>>?>(null) }
    val localOpenFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        val entriesToWrite = pendingLocalFolderEntries
        pendingLocalFolderEntries = null
        if (treeUri != null && !entriesToWrite.isNullOrEmpty()) {
            try {
                val rootDoc = DocumentFile.fromTreeUri(context, treeUri)
                var savedCount = 0
                if (rootDoc != null) {
                    entriesToWrite.forEach { (fileName, content) ->
                        val doc = rootDoc.createFile("text/plain", fileName)
                        if (doc != null) {
                            context.contentResolver.openOutputStream(doc.uri)?.use { os ->
                                os.write(content.toByteArray(Charsets.UTF_8))
                                os.flush()
                                savedCount++
                            }
                        }
                    }
                }
                val msg = if (savedCount > 0) {
                    "Saved $savedCount ${if (savedCount == 1) "note" else "notes"} to folder."
                } else {
                    "Could not save notes to selected folder."
                }
                coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
            } catch (_: Throwable) {
                coroutineScope.launch { snackbarHostState.showSnackbar("Could not save notes to selected folder.") }
            }
        }
    }

    LaunchedEffect(Unit) {
        notes.clear()
        notes.addAll(DecoyNotesStorage.loadNotes(context))
        categories.clear()
        categories.addAll(DecoyNotesStorage.loadCategories(context))
    }

    fun showFeedback(message: String) {
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    fun vibrateUnlock() {
        try {
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            @Suppress("DEPRECATION")
            vibrator?.vibrate(80)
        } catch (_: Exception) {}
    }

    fun nowTimestamp(): String = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date())

    fun persistNotes() {
        DecoyNotesStorage.saveNotes(context, notes)
    }

    fun addCustomCategory(name: String) {
        val trimmed = name.trim()
        if (trimmed.isNotBlank() && categories.none { it.equals(trimmed, ignoreCase = true) }) {
            categories.add(trimmed)
            DecoyNotesStorage.saveCategories(context, categories)
        }
    }

    fun shareNoteDirectly(note: DecoyNote) {
        try {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, note.title.ifBlank { "Note" })
                putExtra(Intent.EXTRA_TEXT, DecoyNotesStorage.formatNoteForExport(note))
            }
            val chooser = Intent.createChooser(shareIntent, "Share Note").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Throwable) {
            showFeedback("No app available to share this note.")
        }
    }

    fun saveNoteAsFileDirectly(note: DecoyNote) {
        val fileName = DecoyNotesStorage.buildExportFileName(note)
        val formatted = DecoyNotesStorage.formatNoteForExport(note)
        if (onSaveNoteAsFile != null) {
            onSaveNoteAsFile(fileName, formatted)
        } else {
            pendingLocalExportContent = formatted
            localCreateDocumentLauncher.launch(fileName)
        }
    }

    fun duplicateNoteDirectly(note: DecoyNote) {
        val copy = DecoyNotesStorage.duplicateNote(note, nowTimestamp())
        val idx = notes.indexOfFirst { it.id == note.id }
        if (idx != -1) {
            notes.add(idx + 1, copy)
        } else {
            notes.add(0, copy)
        }
        persistNotes()
        showFeedback("Duplicated as '${copy.title}'.")
    }

    fun copyNoteTextDirectly(note: DecoyNote) {
        try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val clip = ClipData.newPlainText(note.title.ifBlank { "Note" }, DecoyNotesStorage.formatNoteForExport(note))
            clipboard?.setPrimaryClip(clip)
            showFeedback("Note copied to clipboard.")
        } catch (_: Throwable) {
            showFeedback("Unable to copy to clipboard.")
        }
    }

    fun deleteNoteDirectly(note: DecoyNote) {
        notes.removeAll { it.id == note.id }
        selectedNoteIds = selectedNoteIds - note.id
        persistNotes()
        showFeedback("Deleted '${note.title}'.")
    }

    fun runGuardedAction(note: DecoyNote, action: LockedNotePendingAction) {
        if (note.isLocked) {
            lockDialogNote = note
            lockDialogMode = NoteLockDialogMode.UNLOCK_ACTION
            pendingLockedAction = action
        } else {
            when (action) {
                LockedNotePendingAction.OPEN -> noteToEdit = note
                LockedNotePendingAction.SHARE -> shareNoteDirectly(note)
                LockedNotePendingAction.SAVE_FILE -> saveNoteAsFileDirectly(note)
                LockedNotePendingAction.DUPLICATE -> duplicateNoteDirectly(note)
                LockedNotePendingAction.COPY -> copyNoteTextDirectly(note)
                LockedNotePendingAction.DELETE -> deleteNoteDirectly(note)
            }
        }
    }

    fun exitSelectionMode() {
        isSelectionMode = false
        selectedNoteIds = emptySet()
    }

    fun enterSelectionMode(initialNoteId: String? = null) {
        isSelectionMode = true
        selectedNoteIds = if (initialNoteId != null) setOf(initialNoteId) else emptySet()
    }

    fun toggleNoteSelection(noteId: String) {
        selectedNoteIds = if (noteId in selectedNoteIds) {
            selectedNoteIds - noteId
        } else {
            selectedNoteIds + noteId
        }
    }

    fun getSelectedNotes(): List<DecoyNote> = notes.filter { it.id in selectedNoteIds }

    fun shareSelectedNotes() {
        val selected = getSelectedNotes()
        if (selected.isEmpty()) return
        if (selected.size == 1 && selected.first().isLocked) {
            exitSelectionMode()
            runGuardedAction(selected.first(), LockedNotePendingAction.SHARE)
            return
        }
        val unlocked = selected.filterNot { it.isLocked }
        val lockedSkipped = selected.size - unlocked.size
        if (unlocked.isEmpty()) {
            showFeedback("Selected notes are locked. Unlock them individually to share.")
            return
        }
        try {
            val subject = if (unlocked.size == 1) {
                unlocked.first().title.ifBlank { "Note" }
            } else {
                "${unlocked.size} Notes"
            }
            val payload = DecoyNotesStorage.formatMultipleNotesForExport(unlocked)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, payload)
            }
            val chooser = Intent.createChooser(
                shareIntent,
                if (unlocked.size == 1) "Share Note" else "Share ${unlocked.size} Notes"
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            exitSelectionMode()
            if (lockedSkipped > 0) {
                showFeedback("Shared ${unlocked.size} note(s) ($lockedSkipped locked skipped).")
            }
        } catch (_: Throwable) {
            showFeedback("No app available to share these notes.")
        }
    }

    fun saveMultipleNotesAsCombinedFile(unlockedNotes: List<DecoyNote>, skippedLockedCount: Int) {
        if (unlockedNotes.isEmpty()) return
        val fileName = DecoyNotesStorage.buildBulkExportFileName(unlockedNotes)
        val formatted = DecoyNotesStorage.formatMultipleNotesForExport(unlockedNotes)
        if (onSaveNoteAsFile != null) {
            onSaveNoteAsFile(fileName, formatted)
        } else {
            pendingLocalExportContent = formatted
            localCreateDocumentLauncher.launch(fileName)
        }
        exitSelectionMode()
        if (skippedLockedCount > 0) {
            showFeedback("Saving ${unlockedNotes.size} note(s) ($skippedLockedCount locked skipped).")
        }
    }

    fun saveMultipleNotesToFolderDirectly(unlockedNotes: List<DecoyNote>, skippedLockedCount: Int) {
        if (unlockedNotes.isEmpty()) return
        val entries = DecoyNotesStorage.buildUniqueExportEntries(unlockedNotes)
        if (onSaveMultipleNotesToFolder != null) {
            onSaveMultipleNotesToFolder(entries)
        } else {
            pendingLocalFolderEntries = entries
            localOpenFolderLauncher.launch(null)
        }
        exitSelectionMode()
        if (skippedLockedCount > 0) {
            showFeedback("Saving ${unlockedNotes.size} note(s) to folder ($skippedLockedCount locked skipped).")
        }
    }

    fun triggerBulkSave() {
        val selected = getSelectedNotes()
        if (selected.isEmpty()) return
        if (selected.size == 1 && selected.first().isLocked) {
            exitSelectionMode()
            runGuardedAction(selected.first(), LockedNotePendingAction.SAVE_FILE)
            return
        }
        val unlocked = selected.filterNot { it.isLocked }
        val lockedSkipped = selected.size - unlocked.size
        if (unlocked.isEmpty()) {
            showFeedback("Selected notes are locked. Unlock them individually to save.")
            return
        }
        if (unlocked.size == 1) {
            saveMultipleNotesAsCombinedFile(unlocked, lockedSkipped)
        } else {
            showBulkSaveOptionsDialog = true
        }
    }

    fun triggerBulkDelete() {
        val selected = getSelectedNotes()
        if (selected.isEmpty()) return
        if (selected.size == 1 && selected.first().isLocked) {
            exitSelectionMode()
            runGuardedAction(selected.first(), LockedNotePendingAction.DELETE)
            return
        }
        val unlocked = selected.filterNot { it.isLocked }
        if (unlocked.isEmpty()) {
            showFeedback("Selected notes are locked. Unlock them individually to delete.")
            return
        }
        showBulkDeleteConfirm = true
    }

    val filteredNotes = notes.filter { note ->
        val matchesCategory = when (activeFilter) {
            FILTER_ALL -> true
            FILTER_FAVORITES -> note.isFavorite
            FILTER_LOCKED -> note.isLocked
            else -> note.category.equals(activeFilter, ignoreCase = true)
        }
        val matchesSearch = searchQuery.isBlank() ||
            note.title.contains(searchQuery, ignoreCase = true) ||
            note.category.contains(searchQuery, ignoreCase = true) ||
            (!note.isLocked && note.content.contains(searchQuery, ignoreCase = true))
        matchesCategory && matchesSearch
    }.sortedWith(
        compareByDescending<DecoyNote> { it.isPinned }
            .thenByDescending { it.isFavorite }
    )

    val colors = VaultTheme.colors
    val notesBg = if (colors.isDark) Color(0xFF18181B) else Color(0xFFF8FAFC)
    val notesCardBg = if (colors.isDark) Color(0xFF27272A) else Color(0xFFFFFFFF)
    val notesBorder = if (colors.isDark) Color(0xFF3F3F46) else Color(0xFFE2E8F0)
    val notesTextPrimary = if (colors.isDark) Color.White else Color(0xFF0F172A)
    val notesTextSecondary = if (colors.isDark) Color(0xFFA1A1AA) else Color(0xFF475569)
    val notesTextMuted = if (colors.isDark) Color(0xFF71717A) else Color(0xFF64748B)
    val notesAccent = if (colors.isDark) Color(0xFFF59E0B) else Color(0xFFD97706)
    val favColor = Color(0xFFF59E0B)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(notesBg)
    ) {
        val isLandscape = maxWidth > maxHeight
        val gridColumns = when {
            maxWidth >= 840.dp -> 3
            maxWidth >= 540.dp -> 2
            else -> 1
        }

        val titleWithTrigger: @Composable () -> Unit = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 2.dp, horizontal = 2.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                val holdJob = coroutineScope.launch {
                                    delay(3000L)
                                    vibrateUnlock()
                                    onSecretUnlockTriggered()
                                }
                                try {
                                    waitForUpOrCancellation()
                                } finally {
                                    holdJob.cancel()
                                }
                            }
                        }
                        .padding(6.dp)
                        .testTag("notes_secret_icon_trigger")
                ) {
                    Icon(
                        imageVector = Icons.Default.NoteAlt,
                        contentDescription = "Notes",
                        tint = notesAccent,
                        modifier = Modifier.size(if (isLandscape) 22.dp else 26.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Notes",
                    color = notesTextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isLandscape) 19.sp else 22.sp
                )
            }
        }

        val searchField: @Composable (Modifier) -> Unit = { fieldMod ->
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { query ->
                    searchQuery = query
                },
                modifier = fieldMod.testTag("notes_search_input"),
                placeholder = { Text("Search notes...", color = notesTextMuted, fontSize = 14.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = notesTextMuted
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Clear", tint = notesTextMuted)
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = notesCardBg,
                    unfocusedContainerColor = notesCardBg,
                    focusedTextColor = notesTextPrimary,
                    unfocusedTextColor = notesTextPrimary,
                    focusedBorderColor = notesAccent,
                    unfocusedBorderColor = notesBorder
                ),
                singleLine = true
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = if (isLandscape) 8.dp else 12.dp)
        ) {
            if (previewMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(notesAccent.copy(alpha = 0.16f))
                        .padding(horizontal = 12.dp, vertical = if (isLandscape) 4.dp else 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PREVIEW MODE (Functional Notes)",
                        color = notesAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    if (onExitPreview != null) {
                        Text(
                            text = "EXIT",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(notesAccent)
                                .clickable { onExitPreview() }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            val visibleIds = filteredNotes.map { it.id }.toSet()
            val allVisibleSelected = visibleIds.isNotEmpty() && visibleIds.all { it in selectedNoteIds }

            if (isSelectionMode) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = notesCardBg,
                    border = BorderStroke(1.dp, notesAccent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notes_selection_top_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { exitSelectionMode() },
                                modifier = Modifier.testTag("btn_notes_exit_select")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Exit selection",
                                    tint = notesTextPrimary
                                )
                            }
                            Text(
                                text = "${selectedNoteIds.size} selected",
                                color = notesTextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                modifier = Modifier.testTag("notes_selected_count")
                            )
                        }
                        TextButton(
                            onClick = {
                                selectedNoteIds = if (allVisibleSelected) {
                                    selectedNoteIds - visibleIds
                                } else {
                                    selectedNoteIds + visibleIds
                                }
                            },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btn_notes_select_all")
                        ) {
                            Icon(
                                imageVector = Icons.Default.SelectAll,
                                contentDescription = null,
                                tint = notesAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (allVisibleSelected) "Deselect All" else "Select All",
                                color = notesAccent,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(if (isLandscape) 6.dp else 10.dp))
            } else if (isLandscape) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    titleWithTrigger()
                    searchField(Modifier.weight(1f))
                    Text(
                        text = "${notes.size} ${if (notes.size == 1) "note" else "notes"}",
                        color = notesTextMuted,
                        fontSize = 13.sp
                    )
                    if (notes.isNotEmpty()) {
                        IconButton(
                            onClick = { enterSelectionMode() },
                            modifier = Modifier.testTag("btn_notes_toggle_select")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Checklist,
                                contentDescription = "Select multiple notes",
                                tint = notesAccent
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    titleWithTrigger()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${notes.size} ${if (notes.size == 1) "note" else "notes"}",
                            color = notesTextMuted,
                            fontSize = 13.sp
                        )
                        if (notes.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(4.dp))
                            IconButton(
                                onClick = { enterSelectionMode() },
                                modifier = Modifier.testTag("btn_notes_toggle_select")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Checklist,
                                    contentDescription = "Select multiple notes",
                                    tint = notesAccent
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                searchField(Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Categories & Smart Filters Strip
            val favCount = notes.count { it.isFavorite }
            val lockedCount = notes.count { it.isLocked }
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("notes_category_bar"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = FILTER_ALL) {
                    CategoryFilterChip(
                        label = "All (${notes.size})",
                        isSelected = activeFilter == FILTER_ALL,
                        accentColor = notesAccent,
                        cardBg = notesCardBg,
                        borderColor = notesBorder,
                        textSecondary = notesTextSecondary,
                        onClick = { activeFilter = FILTER_ALL }
                    )
                }
                item(key = FILTER_FAVORITES) {
                    CategoryFilterChip(
                        label = if (favCount > 0) "Favourites ($favCount)" else "Favourites",
                        icon = Icons.Default.Star,
                        isSelected = activeFilter == FILTER_FAVORITES,
                        accentColor = notesAccent,
                        cardBg = notesCardBg,
                        borderColor = notesBorder,
                        textSecondary = notesTextSecondary,
                        onClick = { activeFilter = FILTER_FAVORITES }
                    )
                }
                item(key = FILTER_LOCKED) {
                    CategoryFilterChip(
                        label = if (lockedCount > 0) "Locked ($lockedCount)" else "Locked",
                        icon = Icons.Default.Lock,
                        isSelected = activeFilter == FILTER_LOCKED,
                        accentColor = notesAccent,
                        cardBg = notesCardBg,
                        borderColor = notesBorder,
                        textSecondary = notesTextSecondary,
                        onClick = { activeFilter = FILTER_LOCKED }
                    )
                }
                items(categories, key = { "cat_$it" }) { cat ->
                    val countInCat = notes.count { it.category.equals(cat, ignoreCase = true) }
                    CategoryFilterChip(
                        label = if (countInCat > 0) "$cat ($countInCat)" else cat,
                        isSelected = activeFilter == cat,
                        accentColor = notesAccent,
                        cardBg = notesCardBg,
                        borderColor = notesBorder,
                        textSecondary = notesTextSecondary,
                        onClick = { activeFilter = cat }
                    )
                }
                item(key = "__ADD_CATEGORY__") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, notesAccent.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { showCreateCategoryDialog = true }
                            .testTag("btn_add_note_category")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add Category",
                                tint = notesAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Category",
                                color = notesAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (isLandscape) 8.dp else 12.dp))

            // Responsive Notes Grid (1 column in portrait, 2–3 columns in landscape/tablet)
            if (filteredNotes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = notesAccent.copy(alpha = 0.12f),
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = when (activeFilter) {
                                        FILTER_FAVORITES -> Icons.Default.StarBorder
                                        FILTER_LOCKED -> Icons.Default.Lock
                                        else -> Icons.Default.NoteAlt
                                    },
                                    contentDescription = null,
                                    tint = notesAccent,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = when {
                                searchQuery.isNotBlank() -> "No notes match '$searchQuery'"
                                activeFilter == FILTER_FAVORITES -> "No favourite notes yet"
                                activeFilter == FILTER_LOCKED -> "No locked notes yet"
                                activeFilter != FILTER_ALL -> "No notes in '$activeFilter'"
                                else -> "No notes yet"
                            },
                            color = notesTextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when {
                                searchQuery.isNotBlank() -> "Try a different keyword or clear the search filter."
                                activeFilter == FILTER_FAVORITES -> "Tap the three dots on any note to add it to Favourites."
                                activeFilter == FILTER_LOCKED -> "Tap the three dots on any note to lock it with a PIN."
                                else -> "Tap + below to create your first note."
                            },
                            color = notesTextMuted,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridColumns),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = if (isSelectionMode) 96.dp else 84.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredNotes, key = { it.id }) { note ->
                        val isSelected = note.id in selectedNoteIds
                        NoteCardItem(
                            note = note,
                            isSelectionMode = isSelectionMode,
                            isSelected = isSelected,
                            cardBg = notesCardBg,
                            borderColor = notesBorder,
                            textPrimary = notesTextPrimary,
                            textSecondary = notesTextSecondary,
                            textMuted = notesTextMuted,
                            accentColor = notesAccent,
                            favColor = favColor,
                            dangerColor = colors.rose,
                            onClick = {
                                if (isSelectionMode) {
                                    toggleNoteSelection(note.id)
                                } else {
                                    runGuardedAction(note, LockedNotePendingAction.OPEN)
                                }
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (!isSelectionMode) {
                                    enterSelectionMode(note.id)
                                } else {
                                    toggleNoteSelection(note.id)
                                }
                            },
                            onSelectMultiple = {
                                enterSelectionMode(note.id)
                            },
                            onToggleFavorite = {
                                val idx = notes.indexOfFirst { it.id == note.id }
                                if (idx != -1) {
                                    val updated = note.copy(isFavorite = !note.isFavorite)
                                    notes[idx] = updated
                                    persistNotes()
                                    showFeedback(
                                        if (updated.isFavorite) "Added '${note.title}' to Favourites."
                                        else "Removed '${note.title}' from Favourites."
                                    )
                                }
                            },
                            onTogglePin = {
                                val idx = notes.indexOfFirst { it.id == note.id }
                                if (idx != -1) {
                                    val updated = note.copy(isPinned = !note.isPinned)
                                    notes[idx] = updated
                                    persistNotes()
                                    showFeedback(if (updated.isPinned) "Pinned '${note.title}'." else "Unpinned '${note.title}'.")
                                }
                            },
                            onChangeCategory = {
                                noteForCategoryDialog = note
                            },
                            onToggleLock = {
                                lockDialogNote = note
                                lockDialogMode = if (note.isLocked) NoteLockDialogMode.REMOVE_LOCK else NoteLockDialogMode.SET_LOCK
                                pendingLockedAction = null
                            },
                            onDuplicate = { runGuardedAction(note, LockedNotePendingAction.DUPLICATE) },
                            onShare = { runGuardedAction(note, LockedNotePendingAction.SHARE) },
                            onSaveAsFile = { runGuardedAction(note, LockedNotePendingAction.SAVE_FILE) },
                            onCopyText = { runGuardedAction(note, LockedNotePendingAction.COPY) },
                            onShowInfo = { noteForInfoDialog = note },
                            onDelete = { runGuardedAction(note, LockedNotePendingAction.DELETE) }
                        )
                    }
                }
            }
        }

        // Snackbar feedback host
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (isSelectionMode) 88.dp else 16.dp, start = 16.dp, end = if (isSelectionMode) 16.dp else 80.dp)
        )

        // Bottom Contextual Multi-Select Action Bar (Share, Save, Delete)
        AnimatedVisibility(
            visible = isSelectionMode,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            val hasSelection = selectedNoteIds.isNotEmpty()
            Surface(
                color = notesCardBg,
                border = BorderStroke(1.dp, notesBorder),
                shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .testTag("notes_selection_action_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SelectionActionButton(
                        label = "Share",
                        icon = Icons.Default.Share,
                        tint = notesAccent,
                        enabled = hasSelection,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_notes_bulk_share"),
                        onClick = { shareSelectedNotes() }
                    )
                    SelectionActionButton(
                        label = "Save",
                        icon = Icons.Default.SaveAlt,
                        tint = notesAccent,
                        enabled = hasSelection,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_notes_bulk_save"),
                        onClick = { triggerBulkSave() }
                    )
                    SelectionActionButton(
                        label = "Delete",
                        icon = Icons.Default.Delete,
                        tint = colors.rose,
                        enabled = hasSelection,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_notes_bulk_delete"),
                        onClick = { triggerBulkDelete() }
                    )
                }
            }
        }

        // Floating Action Button to Add Note (hidden while selecting multiple notes)
        if (!isSelectionMode) {
            FloatingActionButton(
                onClick = { isCreatingNote = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(if (isLandscape) 14.dp else 20.dp)
                    .testTag("fab_add_decoy_note"),
                containerColor = notesAccent,
                contentColor = if (colors.isDark) Color.Black else Color.White
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Add Note")
            }
        }

        // Create / Edit Note Dialog
        if (isCreatingNote || noteToEdit != null) {
            val existing = noteToEdit
            val defaultCat = when (activeFilter) {
                FILTER_ALL, FILTER_FAVORITES, FILTER_LOCKED -> DecoyNotesStorage.DEFAULT_CATEGORY
                else -> activeFilter
            }
            NoteEditorDialog(
                existing = existing,
                categories = categories,
                initialCategory = defaultCat,
                isLandscape = isLandscape,
                cardBg = notesCardBg,
                borderColor = notesBorder,
                textPrimary = notesTextPrimary,
                textSecondary = notesTextSecondary,
                textMuted = notesTextMuted,
                accentColor = notesAccent,
                onAddCategory = { addCustomCategory(it) },
                onDismiss = {
                    isCreatingNote = false
                    noteToEdit = null
                },
                onSave = { title, content, colorHex, category ->
                    val now = nowTimestamp()
                    if (existing != null) {
                        val idx = notes.indexOfFirst { it.id == existing.id }
                        if (idx != -1) {
                            notes[idx] = existing.copy(
                                title = title,
                                content = content,
                                colorHex = colorHex,
                                category = category,
                                timestamp = now
                            )
                        }
                    } else {
                        notes.add(
                            0,
                            DecoyNote(
                                title = title,
                                content = content,
                                colorHex = colorHex,
                                category = category,
                                timestamp = now
                            )
                        )
                    }
                    persistNotes()
                    isCreatingNote = false
                    noteToEdit = null
                }
            )
        }

        // Category Assignment / New Category Dialog
        if (noteForCategoryDialog != null || showCreateCategoryDialog) {
            val target = noteForCategoryDialog
            NoteCategoryDialog(
                note = target,
                categories = categories,
                cardBg = notesCardBg,
                borderColor = notesBorder,
                textPrimary = notesTextPrimary,
                textSecondary = notesTextSecondary,
                textMuted = notesTextMuted,
                accentColor = notesAccent,
                onDismiss = {
                    noteForCategoryDialog = null
                    showCreateCategoryDialog = false
                },
                onCreateCategory = { newCat ->
                    addCustomCategory(newCat)
                    if (target == null) {
                        activeFilter = newCat
                        showFeedback("Category '$newCat' created.")
                    }
                },
                onAssignCategory = { chosenCat ->
                    if (target != null) {
                        val idx = notes.indexOfFirst { it.id == target.id }
                        if (idx != -1) {
                            notes[idx] = target.copy(category = chosenCat)
                            persistNotes()
                            showFeedback("Moved '${target.title}' to $chosenCat.")
                        }
                    }
                    noteForCategoryDialog = null
                    showCreateCategoryDialog = false
                }
            )
        }

        // Note Lock / Unlock PIN Dialog
        lockDialogNote?.let { target ->
            NoteLockPinDialog(
                note = target,
                mode = lockDialogMode,
                actionLabel = pendingLockedAction?.label ?: "continue",
                cardBg = notesCardBg,
                borderColor = notesBorder,
                textPrimary = notesTextPrimary,
                textSecondary = notesTextSecondary,
                accentColor = notesAccent,
                dangerColor = colors.rose,
                onDismiss = {
                    lockDialogNote = null
                    pendingLockedAction = null
                },
                onSuccess = { enteredPin ->
                    val mode = lockDialogMode
                    val action = pendingLockedAction
                    lockDialogNote = null
                    pendingLockedAction = null

                    when (mode) {
                        NoteLockDialogMode.SET_LOCK -> {
                            val idx = notes.indexOfFirst { it.id == target.id }
                            if (idx != -1) {
                                notes[idx] = target.copy(
                                    isLocked = true,
                                    lockPinHash = DecoyNotesStorage.hashNotePin(enteredPin)
                                )
                                persistNotes()
                                showFeedback("Locked '${target.title}' with PIN.")
                            }
                        }
                        NoteLockDialogMode.REMOVE_LOCK -> {
                            val idx = notes.indexOfFirst { it.id == target.id }
                            if (idx != -1) {
                                notes[idx] = target.copy(isLocked = false, lockPinHash = "")
                                persistNotes()
                                showFeedback("Unlocked '${target.title}'.")
                            }
                        }
                        NoteLockDialogMode.UNLOCK_ACTION -> {
                            when (action) {
                                LockedNotePendingAction.OPEN -> noteToEdit = target
                                LockedNotePendingAction.SHARE -> shareNoteDirectly(target)
                                LockedNotePendingAction.SAVE_FILE -> saveNoteAsFileDirectly(target)
                                LockedNotePendingAction.DUPLICATE -> duplicateNoteDirectly(target)
                                LockedNotePendingAction.COPY -> copyNoteTextDirectly(target)
                                LockedNotePendingAction.DELETE -> deleteNoteDirectly(target)
                                null -> {}
                            }
                        }
                    }
                }
            )
        }

        // Note Info Dialog
        noteForInfoDialog?.let { target ->
            NoteDetailsDialog(
                note = target,
                cardBg = notesCardBg,
                textPrimary = notesTextPrimary,
                textSecondary = notesTextSecondary,
                textMuted = notesTextMuted,
                accentColor = notesAccent,
                onDismiss = { noteForInfoDialog = null }
            )
        }

        // Bulk Delete Confirmation Dialog
        if (showBulkDeleteConfirm) {
            val selected = getSelectedNotes()
            val unlocked = selected.filterNot { it.isLocked }
            val lockedCount = selected.size - unlocked.size
            AlertDialog(
                onDismissRequest = { showBulkDeleteConfirm = false },
                containerColor = notesCardBg,
                title = {
                    Text(
                        text = "Delete ${unlocked.size} ${if (unlocked.size == 1) "note" else "notes"}?",
                        color = notesTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Text(
                        text = if (lockedCount > 0) {
                            "${unlocked.size} unlocked note(s) will be permanently deleted. $lockedCount PIN-locked note(s) will be kept until unlocked."
                        } else {
                            "The selected ${unlocked.size} note(s) will be permanently deleted. This cannot be undone."
                        },
                        color = notesTextSecondary,
                        fontSize = 14.sp
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val idsToDelete = unlocked.map { it.id }.toSet()
                            notes.removeAll { it.id in idsToDelete }
                            persistNotes()
                            showBulkDeleteConfirm = false
                            exitSelectionMode()
                            val msg = if (lockedCount > 0) {
                                "Deleted ${unlocked.size} note(s); $lockedCount locked kept."
                            } else {
                                "Deleted ${unlocked.size} ${if (unlocked.size == 1) "note" else "notes"}."
                            }
                            showFeedback(msg)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.rose,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.testTag("btn_confirm_bulk_delete_notes")
                    ) {
                        Text("Delete", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showBulkDeleteConfirm = false }) {
                        Text("Cancel", color = notesTextSecondary)
                    }
                }
            )
        }

        // Bulk Save Mode Dialog (Combined .txt File vs Individual Files in Folder)
        if (showBulkSaveOptionsDialog) {
            val selected = getSelectedNotes()
            val unlocked = selected.filterNot { it.isLocked }
            val lockedSkipped = selected.size - unlocked.size
            AlertDialog(
                onDismissRequest = { showBulkSaveOptionsDialog = false },
                containerColor = notesCardBg,
                title = {
                    Text(
                        text = "Save ${unlocked.size} Notes",
                        color = notesTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (lockedSkipped > 0) {
                                "Choose how to save ${unlocked.size} unlocked notes ($lockedSkipped locked note(s) skipped):"
                            } else {
                                "Choose how you want to save the selected ${unlocked.size} notes:"
                            },
                            color = notesTextSecondary,
                            fontSize = 13.sp
                        )
                        Button(
                            onClick = {
                                showBulkSaveOptionsDialog = false
                                saveMultipleNotesAsCombinedFile(unlocked, lockedSkipped)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = notesAccent,
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btn_notes_save_combined")
                        ) {
                            Icon(imageVector = Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save as Combined File (.txt)", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                showBulkSaveOptionsDialog = false
                                saveMultipleNotesToFolderDirectly(unlocked, lockedSkipped)
                            },
                            border = BorderStroke(1.dp, notesAccent.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btn_notes_save_folder")
                        ) {
                            Icon(imageVector = Icons.Default.FolderOpen, contentDescription = null, tint = notesAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save Individual Files to Folder", color = notesAccent, fontWeight = FontWeight.SemiBold)
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { showBulkSaveOptionsDialog = false }) {
                        Text("Cancel", color = notesTextSecondary)
                    }
                }
            )
        }
    }
}

@Composable
private fun SelectionActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val activeTint = if (enabled) tint else tint.copy(alpha = 0.35f)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = activeTint.copy(alpha = if (enabled) 0.12f else 0.05f),
        border = BorderStroke(1.dp, activeTint.copy(alpha = if (enabled) 0.35f else 0.15f)),
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = activeTint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = activeTint,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CategoryFilterChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    isSelected: Boolean,
    accentColor: Color,
    cardBg: Color,
    borderColor: Color,
    textSecondary: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isSelected) accentColor else cardBg,
        border = BorderStroke(1.dp, if (isSelected) accentColor else borderColor),
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isSelected) Color.Black else accentColor,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = label,
                color = if (isSelected) Color.Black else textSecondary,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NoteCardItem(
    note: DecoyNote,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    cardBg: Color,
    borderColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    textMuted: Color,
    accentColor: Color,
    favColor: Color,
    dangerColor: Color,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onSelectMultiple: () -> Unit,
    onToggleFavorite: () -> Unit,
    onTogglePin: () -> Unit,
    onChangeCategory: () -> Unit,
    onToggleLock: () -> Unit,
    onDuplicate: () -> Unit,
    onShare: () -> Unit,
    onSaveAsFile: () -> Unit,
    onCopyText: () -> Unit,
    onShowInfo: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("note_card_${note.id}"),
        color = if (isSelected) accentColor.copy(alpha = 0.12f) else cardBg,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = when {
                isSelected -> accentColor
                note.isPinned -> accentColor.copy(alpha = 0.5f)
                else -> borderColor
            }
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(note.colorHex))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = note.title,
                        color = textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (note.isPinned) {
                        Spacer(modifier = Modifier.width(5.dp))
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = "Pinned",
                            tint = accentColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (note.isFavorite) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Favourite",
                            tint = favColor,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    if (note.isLocked) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Locked",
                            tint = textMuted,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                if (isSelectionMode) {
                    IconButton(
                        onClick = onClick,
                        modifier = Modifier.testTag("note_checkbox_${note.id}")
                    ) {
                        Icon(
                            imageVector = if (isSelected) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                            contentDescription = if (isSelected) "Selected" else "Not selected",
                            tint = if (isSelected) accentColor else textSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                } else {
                    // Vertical Three-Dots Overflow Menu for all note features
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.testTag("note_more_menu_${note.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Note options",
                                tint = textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            modifier = Modifier.background(cardBg)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Select Multiple", color = textPrimary) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Checklist,
                                        contentDescription = null,
                                        tint = accentColor
                                    )
                                },
                                modifier = Modifier.testTag("note_menu_select"),
                                onClick = {
                                    menuExpanded = false
                                    onSelectMultiple()
                                }
                            )
                            HorizontalDivider(color = borderColor.copy(alpha = 0.6f))
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (note.isFavorite) "Remove from Favourites" else "Add to Favourites",
                                        color = textPrimary
                                    )
                                },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (note.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = null,
                                    tint = favColor
                                )
                            },
                            modifier = Modifier.testTag("note_menu_favorite"),
                            onClick = {
                                menuExpanded = false
                                onToggleFavorite()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (note.isPinned) "Unpin Note" else "Pin to Top",
                                    color = textPrimary
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.PushPin,
                                    contentDescription = null,
                                    tint = accentColor
                                )
                            },
                            modifier = Modifier.testTag("note_menu_pin"),
                            onClick = {
                                menuExpanded = false
                                onTogglePin()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Category", color = textPrimary) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Label,
                                    contentDescription = null,
                                    tint = accentColor
                                )
                            },
                            modifier = Modifier.testTag("note_menu_category"),
                            onClick = {
                                menuExpanded = false
                                onChangeCategory()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (note.isLocked) "Unlock Note" else "Lock Note",
                                    color = textPrimary
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (note.isLocked) Icons.Default.LockOpen else Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = accentColor
                                )
                            },
                            modifier = Modifier.testTag("note_menu_lock"),
                            onClick = {
                                menuExpanded = false
                                onToggleLock()
                            }
                        )
                        HorizontalDivider(color = borderColor.copy(alpha = 0.6f))
                        DropdownMenuItem(
                            text = { Text("Duplicate Note", color = textPrimary) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = null,
                                    tint = textSecondary
                                )
                            },
                            modifier = Modifier.testTag("note_menu_duplicate"),
                            onClick = {
                                menuExpanded = false
                                onDuplicate()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Share", color = textPrimary) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = null,
                                    tint = textSecondary
                                )
                            },
                            modifier = Modifier.testTag("note_menu_share"),
                            onClick = {
                                menuExpanded = false
                                onShare()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Save as File", color = textPrimary) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.SaveAlt,
                                    contentDescription = null,
                                    tint = textSecondary
                                )
                            },
                            modifier = Modifier.testTag("note_menu_save_file"),
                            onClick = {
                                menuExpanded = false
                                onSaveAsFile()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Copy Text", color = textPrimary) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.ContentPaste,
                                    contentDescription = null,
                                    tint = textSecondary
                                )
                            },
                            modifier = Modifier.testTag("note_menu_copy"),
                            onClick = {
                                menuExpanded = false
                                onCopyText()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Note Info", color = textPrimary) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = textSecondary
                                )
                            },
                            modifier = Modifier.testTag("note_menu_info"),
                            onClick = {
                                menuExpanded = false
                                onShowInfo()
                            }
                        )
                        HorizontalDivider(color = borderColor.copy(alpha = 0.6f))
                        DropdownMenuItem(
                            text = { Text("Delete", color = dangerColor, fontWeight = FontWeight.SemiBold) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = null,
                                    tint = dangerColor
                                )
                            },
                            modifier = Modifier.testTag("note_menu_delete"),
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                        }
                    }
                }
            }

            if (note.isLocked) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(end = 8.dp, top = 2.dp, bottom = 6.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(borderColor.copy(alpha = 0.35f))
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = textMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Locked note — tap to enter PIN",
                        color = textMuted,
                        fontSize = 12.sp
                    )
                }
            } else if (note.content.isNotBlank()) {
                Text(
                    text = note.content,
                    color = textSecondary,
                    fontSize = 13.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(end = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(note.colorHex).copy(alpha = 0.14f)
                ) {
                    Text(
                        text = note.category.ifBlank { DecoyNotesStorage.DEFAULT_CATEGORY },
                        color = Color(note.colorHex),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = note.timestamp,
                    color = textMuted,
                    fontSize = 11.sp
                )
            }
        }
    }
}
