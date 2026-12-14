package com.example.disguise

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal enum class NoteLockDialogMode {
    SET_LOCK,
    UNLOCK_ACTION,
    REMOVE_LOCK
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NoteEditorDialog(
    existing: DecoyNote?,
    categories: List<String>,
    initialCategory: String,
    isLandscape: Boolean,
    cardBg: Color,
    borderColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    textMuted: Color,
    accentColor: Color,
    onAddCategory: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (title: String, content: String, colorHex: Long, category: String) -> Unit
) {
    var editTitle by remember(existing?.id) { mutableStateOf(existing?.title ?: "") }
    var editContent by remember(existing?.id) { mutableStateOf(existing?.content ?: "") }
    var selectedColor by remember(existing?.id) { mutableStateOf(existing?.colorHex ?: 0xFFF59E0B) }
    var selectedCategory by remember(existing?.id) {
        mutableStateOf(
            existing?.category?.ifBlank { DecoyNotesStorage.DEFAULT_CATEGORY }
                ?: initialCategory.ifBlank { DecoyNotesStorage.DEFAULT_CATEGORY }
        )
    }
    var showInlineNewCategory by remember { mutableStateOf(false) }
    var newCategoryInput by remember { mutableStateOf("") }

    val wordCount = remember(editContent) {
        editContent.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cardBg,
        title = {
            Text(
                text = if (existing == null) "New Note" else "Edit Note",
                color = textPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = editTitle,
                    onValueChange = { editTitle = it },
                    label = { Text("Title") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_editor_title_input"),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = textPrimary,
                        unfocusedTextColor = textPrimary,
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = borderColor
                    )
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = editContent,
                    onValueChange = { editContent = it },
                    label = { Text("Content") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isLandscape) 88.dp else 136.dp)
                        .testTag("note_editor_content_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = textPrimary,
                        unfocusedTextColor = textPrimary,
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = borderColor
                    )
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "$wordCount words • ${editContent.length} characters",
                    color = textMuted,
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Category Picker
                Text("Category", color = textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        val isSelected = selectedCategory == cat
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) accentColor.copy(alpha = 0.2f) else Color.Transparent,
                            border = BorderStroke(1.dp, if (isSelected) accentColor else borderColor),
                            modifier = Modifier.clickable { selectedCategory = cat }
                        ) {
                            Text(
                                text = cat,
                                color = if (isSelected) accentColor else textSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
                        modifier = Modifier.clickable { showInlineNewCategory = !showInlineNewCategory }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "New Category",
                                tint = accentColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "New",
                                color = accentColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (showInlineNewCategory) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newCategoryInput,
                            onValueChange = { if (it.length <= 24) newCategoryInput = it },
                            placeholder = { Text("Category name", fontSize = 13.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = textPrimary,
                                unfocusedTextColor = textPrimary,
                                focusedBorderColor = accentColor,
                                unfocusedBorderColor = borderColor
                            )
                        )
                        TextButton(
                            onClick = {
                                val trimmed = newCategoryInput.trim()
                                if (trimmed.isNotBlank()) {
                                    onAddCategory(trimmed)
                                    selectedCategory = trimmed
                                    newCategoryInput = ""
                                    showInlineNewCategory = false
                                }
                            }
                        ) {
                            Text("Add", color = accentColor, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Tag Color", color = textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(0xFFF59E0B, 0xFF10B981, 0xFF6366F1, 0xFFEC4899, 0xFF0EA5E9, 0xFF64748B).forEach { hex ->
                        val isChosen = selectedColor == hex
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .then(
                                    if (isChosen) Modifier.border(2.5.dp, textPrimary, CircleShape)
                                    else Modifier
                                )
                                .clickable { selectedColor = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isChosen) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected Color",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        editTitle.ifBlank { "Untitled" },
                        editContent,
                        selectedColor,
                        selectedCategory.ifBlank { DecoyNotesStorage.DEFAULT_CATEGORY }
                    )
                },
                modifier = Modifier.testTag("btn_save_decoy_note")
            ) {
                Text("Save", color = accentColor, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = textSecondary)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NoteCategoryDialog(
    note: DecoyNote?,
    categories: List<String>,
    cardBg: Color,
    borderColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    textMuted: Color,
    accentColor: Color,
    onDismiss: () -> Unit,
    onCreateCategory: (String) -> Unit,
    onAssignCategory: (String) -> Unit
) {
    var selectedCategory by remember(note?.id) {
        mutableStateOf(note?.category?.ifBlank { DecoyNotesStorage.DEFAULT_CATEGORY } ?: "")
    }
    var customCategoryName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cardBg,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Label,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (note != null) "Note Category" else "New Category",
                    color = textPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                if (note != null) {
                    Text(
                        text = "Assign a category to '${note.title}':",
                        color = textSecondary,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            val isSelected = selectedCategory == cat
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (isSelected) accentColor.copy(alpha = 0.2f) else Color.Transparent,
                                border = BorderStroke(1.dp, if (isSelected) accentColor else borderColor),
                                modifier = Modifier.clickable { selectedCategory = cat }
                            ) {
                                Text(
                                    text = cat,
                                    color = if (isSelected) accentColor else textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                Text(
                    text = if (note != null) "Or create a new category:" else "Create a custom category for organizing your notes:",
                    color = textMuted,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customCategoryName,
                        onValueChange = { if (it.length <= 24) customCategoryName = it },
                        placeholder = { Text("e.g. Travel, Recipes, Finance", fontSize = 13.sp) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("note_custom_category_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary,
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = borderColor
                        )
                    )
                    if (note != null) {
                        TextButton(
                            onClick = {
                                val trimmed = customCategoryName.trim()
                                if (trimmed.isNotBlank()) {
                                    onCreateCategory(trimmed)
                                    selectedCategory = trimmed
                                    customCategoryName = ""
                                }
                            }
                        ) {
                            Text("Add", color = accentColor, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = customCategoryName.trim()
                    if (note == null) {
                        if (trimmed.isNotBlank()) {
                            onCreateCategory(trimmed)
                            onDismiss()
                        }
                    } else {
                        val finalCat = if (trimmed.isNotBlank()) {
                            onCreateCategory(trimmed)
                            trimmed
                        } else {
                            selectedCategory.ifBlank { DecoyNotesStorage.DEFAULT_CATEGORY }
                        }
                        onAssignCategory(finalCat)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("btn_confirm_note_category")
            ) {
                Text(if (note != null) "Apply" else "Create", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = textSecondary)
            }
        }
    )
}

@Composable
internal fun NoteLockPinDialog(
    note: DecoyNote,
    mode: NoteLockDialogMode,
    actionLabel: String,
    cardBg: Color,
    borderColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    accentColor: Color,
    dangerColor: Color,
    onDismiss: () -> Unit,
    onSuccess: (newPin: String) -> Unit
) {
    var pinInput by remember(note.id, mode) { mutableStateOf("") }
    var confirmPinInput by remember(note.id, mode) { mutableStateOf("") }
    var errorMsg by remember(note.id, mode) { mutableStateOf<String?>(null) }

    val titleText = when (mode) {
        NoteLockDialogMode.SET_LOCK -> "Lock Note"
        NoteLockDialogMode.UNLOCK_ACTION -> "Locked Note"
        NoteLockDialogMode.REMOVE_LOCK -> "Remove Note Lock"
    }

    val subtitleText = when (mode) {
        NoteLockDialogMode.SET_LOCK ->
            "Set a 4–8 digit PIN to hide and protect '${note.title}'."
        NoteLockDialogMode.UNLOCK_ACTION ->
            "Enter the PIN for '${note.title}' to $actionLabel."
        NoteLockDialogMode.REMOVE_LOCK ->
            "Enter the current PIN for '${note.title}' to remove its lock."
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cardBg,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (mode == NoteLockDialogMode.REMOVE_LOCK) Icons.Default.LockOpen else Icons.Default.Lock,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = titleText, color = textPrimary, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(text = subtitleText, color = textSecondary, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = {
                        if (it.length <= 8 && it.all { c -> c.isDigit() }) {
                            pinInput = it
                            errorMsg = null
                        }
                    },
                    label = { Text(if (mode == NoteLockDialogMode.SET_LOCK) "Note PIN (4–8 digits)" else "Enter PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_lock_pin_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = textPrimary,
                        unfocusedTextColor = textPrimary,
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = borderColor
                    )
                )
                if (mode == NoteLockDialogMode.SET_LOCK) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = confirmPinInput,
                        onValueChange = {
                            if (it.length <= 8 && it.all { c -> c.isDigit() }) {
                                confirmPinInput = it
                                errorMsg = null
                            }
                        },
                        label = { Text("Confirm Note PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("note_lock_pin_confirm_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary,
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = borderColor
                        )
                    )
                }
                if (errorMsg != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMsg!!,
                        color = dangerColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when (mode) {
                        NoteLockDialogMode.SET_LOCK -> {
                            when {
                                pinInput.length < 4 -> errorMsg = "PIN must be at least 4 digits."
                                pinInput != confirmPinInput -> errorMsg = "PINs do not match."
                                else -> onSuccess(pinInput)
                            }
                        }
                        NoteLockDialogMode.UNLOCK_ACTION,
                        NoteLockDialogMode.REMOVE_LOCK -> {
                            if (DecoyNotesStorage.verifyNotePin(note, pinInput)) {
                                onSuccess(pinInput)
                            } else {
                                errorMsg = "Incorrect note PIN."
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("btn_confirm_note_lock")
            ) {
                Text(
                    text = when (mode) {
                        NoteLockDialogMode.SET_LOCK -> "Lock"
                        NoteLockDialogMode.UNLOCK_ACTION -> "Unlock"
                        NoteLockDialogMode.REMOVE_LOCK -> "Remove Lock"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = textSecondary)
            }
        }
    )
}

@Composable
internal fun NoteDetailsDialog(
    note: DecoyNote,
    cardBg: Color,
    textPrimary: Color,
    textSecondary: Color,
    textMuted: Color,
    accentColor: Color,
    onDismiss: () -> Unit
) {
    val words = remember(note.content) {
        if (note.isLocked) 0 else note.content.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
    }
    val lines = remember(note.content) {
        if (note.isLocked || note.content.isEmpty()) 0 else note.content.lines().size
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = cardBg,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Note Info", color = textPrimary, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NoteDetailRow("Title", note.title.ifBlank { "Untitled" }, textMuted, textPrimary)
                NoteDetailRow("Category", note.category.ifBlank { DecoyNotesStorage.DEFAULT_CATEGORY }, textMuted, textPrimary)
                NoteDetailRow("Updated", note.timestamp.ifBlank { "Just now" }, textMuted, textPrimary)
                NoteDetailRow("Favourite", if (note.isFavorite) "Yes" else "No", textMuted, textPrimary)
                NoteDetailRow("Pinned", if (note.isPinned) "Yes" else "No", textMuted, textPrimary)
                NoteDetailRow("Protection", if (note.isLocked) "PIN Locked" else "Unlocked", textMuted, textPrimary)
                if (!note.isLocked) {
                    NoteDetailRow("Words / Chars", "$words words • ${note.content.length} chars ($lines lines)", textMuted, textSecondary)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = accentColor, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun NoteDetailRow(
    label: String,
    value: String,
    labelColor: Color,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = labelColor, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = value, color = valueColor, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}
