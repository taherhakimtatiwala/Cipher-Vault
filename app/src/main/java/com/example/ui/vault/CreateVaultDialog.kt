package com.example.ui.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.crypto.CredentialType
import com.example.crypto.CredentialUtils
import com.example.ui.components.PatternLockView
import com.example.ui.theme.VaultTheme

@Composable
fun CreateVaultDialog(
    initialIsDuress: Boolean = false,
    onDismiss: () -> Unit,
    onCreate: (name: String, pin: String, colorCode: Long, isDuress: Boolean) -> Unit
) {
    val colors = VaultTheme.colors

    var isDuress by remember { mutableStateOf(initialIsDuress) }
    var name by remember { mutableStateOf(if (initialIsDuress) "Decoy Vault" else "") }
    var selectedColor by remember { mutableLongStateOf(if (initialIsDuress) 0xFFF43F5EL else 0xFF00E5FFL) }

    // Credential Type Selector (PIN, PASSWORD, PATTERN)
    var selectedCredType by remember { mutableStateOf(CredentialType.PIN) }

    // PIN fields - 1 initial + 2 confirmations ("confirm the credentials twice")
    var pin by remember { mutableStateOf("") }
    var confirmPin1 by remember { mutableStateOf("") }
    var confirmPin2 by remember { mutableStateOf("") }
    var showPinText by remember { mutableStateOf(false) }

    // Password fields - 1 initial + 2 confirmations ("confirm the credentials twice")
    var password by remember { mutableStateOf("") }
    var confirmPassword1 by remember { mutableStateOf("") }
    var confirmPassword2 by remember { mutableStateOf("") }
    var showPasswordText by remember { mutableStateOf(false) }

    // Pattern fields - 3 passes (Step 0 Draw, Step 1 Confirm 1/2, Step 2 Confirm 2/2, Step 3 Locked)
    var patternStep by remember { mutableIntStateOf(0) }
    var recordedPattern by remember { mutableStateOf<List<Int>>(emptyList()) }
    var currentPatternInput by remember { mutableStateOf<List<Int>>(emptyList()) }
    var patternError by remember { mutableStateOf(false) }
    var patternStatusText by remember { mutableStateOf("Connect at least 4 dots") }

    val colorOptions = listOf(
        0xFF00E5FFL, // Cyan
        0xFF10B981L, // Emerald
        0xFFF43F5EL, // Rose
        0xFFA855F7L, // Violet
        0xFFF59E0BL, // Amber
        0xFF3B82F6L  // Blue
    )

    // Validation requiring 2 confirmations
    val isPinValid = pin.length in 1..10 && pin == confirmPin1 && pin == confirmPin2
    val isPasswordValid = password.length >= 4 && password == confirmPassword1 && password == confirmPassword2
    val isPatternValid = patternStep == 3 && recordedPattern.size >= 4

    val isCredentialValid = when (selectedCredType) {
        CredentialType.PIN -> isPinValid
        CredentialType.PASSWORD -> isPasswordValid
        CredentialType.PATTERN -> isPatternValid
    }

    val effectiveCredential = when (selectedCredType) {
        CredentialType.PIN -> pin
        CredentialType.PASSWORD -> password
        CredentialType.PATTERN -> CredentialUtils.patternToString(recordedPattern)
    }

    val accentColor = Color(selectedColor)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isDuress) "CREATE DECOY VAULT" else "CREATE HIDDEN VAULT",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("btn_close_create_vault")) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = colors.textSecondary
                        )
                    }
                }
                Text(
                    text = if (isDuress)
                        "Plausible deniability decoy container with dedicated credentials for duress defense."
                    else
                        "Dedicated zero-knowledge partition mapped to unique credentials with multi-pass confirmation.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted
                )
                Spacer(modifier = Modifier.height(14.dp))

                // Vault Name
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Vault Name (e.g. Work, Financial, Personal)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = colors.outline,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_vault_name")
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Credential Type Selector Header
                Text(
                    text = "SECURITY CREDENTIAL TYPE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    ),
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))

                // Selector Tabs (PIN, Password, Pattern)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceElevated, RoundedCornerShape(10.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CredentialType.entries.forEach { credType ->
                        val isSelected = selectedCredType == credType
                        val icon = when (credType) {
                            CredentialType.PIN -> Icons.Default.Dialpad
                            CredentialType.PASSWORD -> Icons.Default.Password
                            CredentialType.PATTERN -> Icons.Default.Gesture
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) accentColor.copy(alpha = 0.15f) else Color.Transparent)
                                .border(
                                    1.dp,
                                    if (isSelected) accentColor else Color.Transparent,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { selectedCredType = credType }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = credType.label,
                                    tint = if (isSelected) accentColor else colors.textMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = credType.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (isSelected) colors.textPrimary else colors.textMuted
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Content for selected credential type with 2 confirmations
                when (selectedCredType) {
                    CredentialType.PIN -> {
                        OutlinedTextField(
                            value = pin,
                            onValueChange = { if (it.length <= 10 && it.all { c -> c.isDigit() }) pin = it },
                            label = { Text("Vault Secret PIN (1-10 digits)") },
                            singleLine = true,
                            visualTransformation = if (showPinText) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            trailingIcon = {
                                IconButton(onClick = { showPinText = !showPinText }) {
                                    Icon(
                                        imageVector = if (showPinText) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle PIN visibility",
                                        tint = colors.textMuted
                                    )
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accentColor,
                                unfocusedBorderColor = colors.outline,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_vault_pin")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Confirmation 1
                        OutlinedTextField(
                            value = confirmPin1,
                            onValueChange = { if (it.length <= 10 && it.all { c -> c.isDigit() }) confirmPin1 = it },
                            label = { Text("Confirm PIN (1st Confirmation)") },
                            singleLine = true,
                            visualTransformation = if (showPinText) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            isError = confirmPin1.isNotEmpty() && pin != confirmPin1,
                            supportingText = {
                                if (confirmPin1.isNotEmpty() && pin != confirmPin1) {
                                    Text("1st confirmation does not match", color = colors.rose)
                                } else if (confirmPin1.isNotEmpty() && pin == confirmPin1) {
                                    Text("1st confirmation matched", color = colors.emerald)
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accentColor,
                                unfocusedBorderColor = colors.outline,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_vault_confirm_pin")
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        // Confirmation 2
                        OutlinedTextField(
                            value = confirmPin2,
                            onValueChange = { if (it.length <= 10 && it.all { c -> c.isDigit() }) confirmPin2 = it },
                            label = { Text("Confirm PIN Again (2nd Confirmation)") },
                            singleLine = true,
                            visualTransformation = if (showPinText) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            isError = confirmPin2.isNotEmpty() && pin != confirmPin2,
                            supportingText = {
                                if (confirmPin2.isNotEmpty() && pin != confirmPin2) {
                                    Text("2nd confirmation does not match", color = colors.rose)
                                } else if (isPinValid) {
                                    Text("PIN verified & confirmed twice", color = colors.emerald, fontWeight = FontWeight.Bold)
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accentColor,
                                unfocusedBorderColor = colors.outline,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_vault_confirm_pin_2")
                        )
                    }
                    CredentialType.PASSWORD -> {
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Vault Password (min 4 characters)") },
                            singleLine = true,
                            visualTransformation = if (showPasswordText) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            trailingIcon = {
                                IconButton(onClick = { showPasswordText = !showPasswordText }) {
                                    Icon(
                                        imageVector = if (showPasswordText) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle Password visibility",
                                        tint = colors.textMuted
                                    )
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accentColor,
                                unfocusedBorderColor = colors.outline,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_vault_password")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Confirmation 1
                        OutlinedTextField(
                            value = confirmPassword1,
                            onValueChange = { confirmPassword1 = it },
                            label = { Text("Confirm Password (1st Confirmation)") },
                            singleLine = true,
                            visualTransformation = if (showPasswordText) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            isError = confirmPassword1.isNotEmpty() && password != confirmPassword1,
                            supportingText = {
                                if (confirmPassword1.isNotEmpty() && password != confirmPassword1) {
                                    Text("1st confirmation does not match", color = colors.rose)
                                } else if (confirmPassword1.isNotEmpty() && password == confirmPassword1) {
                                    Text("1st confirmation matched", color = colors.emerald)
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accentColor,
                                unfocusedBorderColor = colors.outline,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_vault_confirm_password")
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        // Confirmation 2
                        OutlinedTextField(
                            value = confirmPassword2,
                            onValueChange = { confirmPassword2 = it },
                            label = { Text("Confirm Password Again (2nd Confirmation)") },
                            singleLine = true,
                            visualTransformation = if (showPasswordText) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            isError = confirmPassword2.isNotEmpty() && password != confirmPassword2,
                            supportingText = {
                                if (confirmPassword2.isNotEmpty() && password != confirmPassword2) {
                                    Text("2nd confirmation does not match", color = colors.rose)
                                } else if (isPasswordValid) {
                                    Text("Password verified & confirmed twice", color = colors.emerald, fontWeight = FontWeight.Bold)
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accentColor,
                                unfocusedBorderColor = colors.outline,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_vault_confirm_password_2")
                        )
                    }
                    CredentialType.PATTERN -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.surfaceElevated, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when (patternStep) {
                                        0 -> "Step 1: Draw Secret Pattern"
                                        1 -> "Step 2: Confirm 1/2 (Redraw)"
                                        2 -> "Step 3: Confirm 2/2 (Redraw Again)"
                                        else -> "Pattern Verified & Confirmed"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (patternStep == 3) colors.emerald else accentColor
                                )
                                if (patternStep > 0) {
                                    OutlinedButton(
                                        onClick = {
                                            patternStep = 0
                                            recordedPattern = emptyList()
                                            currentPatternInput = emptyList()
                                            patternError = false
                                            patternStatusText = "Connect at least 4 dots"
                                        },
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = "Reset pattern",
                                            modifier = Modifier.size(14.dp),
                                            tint = accentColor
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Reset", style = MaterialTheme.typography.labelSmall, color = accentColor)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = patternStatusText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (patternError) colors.rose else colors.textMuted
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            if (patternStep < 3) {
                                PatternLockView(
                                    modifier = Modifier
                                        .size(220.dp)
                                        .padding(4.dp),
                                    selectedNodes = currentPatternInput,
                                    onPatternChange = {
                                        currentPatternInput = it
                                        patternError = false
                                    },
                                    onPatternComplete = { nodes ->
                                        when (patternStep) {
                                            0 -> {
                                                if (nodes.size < 4) {
                                                    patternError = true
                                                    patternStatusText = "Pattern too short! Connect ≥ 4 dots"
                                                    currentPatternInput = emptyList()
                                                } else {
                                                    recordedPattern = nodes
                                                    currentPatternInput = emptyList()
                                                    patternStep = 1
                                                    patternError = false
                                                    patternStatusText = "Recorded ${nodes.size} dots. 1st confirmation: redraw pattern."
                                                }
                                            }
                                            1 -> {
                                                if (nodes == recordedPattern) {
                                                    patternStep = 2
                                                    currentPatternInput = emptyList()
                                                    patternError = false
                                                    patternStatusText = "1st confirmation matched! 2nd confirmation: redraw once more."
                                                } else {
                                                    patternError = true
                                                    patternStatusText = "1st confirmation mismatch! Try again."
                                                    currentPatternInput = emptyList()
                                                }
                                            }
                                            2 -> {
                                                if (nodes == recordedPattern) {
                                                    patternStep = 3
                                                    currentPatternInput = recordedPattern
                                                    patternError = false
                                                    patternStatusText = "Pattern confirmed twice (${nodes.size} nodes locked)"
                                                } else {
                                                    patternError = true
                                                    patternStatusText = "2nd confirmation mismatch! Redraw once more."
                                                    currentPatternInput = emptyList()
                                                }
                                            }
                                        }
                                    },
                                    accentColor = accentColor,
                                    isError = patternError
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.emerald.copy(alpha = 0.15f),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.emerald),
                                    modifier = Modifier.padding(vertical = 12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = colors.emerald,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Pattern Confirmed Twice (${recordedPattern.size} nodes)",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = colors.emerald
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Color picker
                Text(
                    text = "THEME ACCENT",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    colorOptions.forEach { colorValue ->
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(colorValue))
                                .border(
                                    2.dp,
                                    if (selectedColor == colorValue) colors.textPrimary else Color.Transparent,
                                    CircleShape
                                )
                                .clickable { selectedColor = colorValue }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Duress Decoy Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceElevated, RoundedCornerShape(8.dp))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Duress / Decoy Vault",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isDuress) colors.rose else colors.textPrimary
                        )
                        Text(
                            text = if (isDuress)
                                "Decoy partition intended for coercion defense. Direct biometric unlock is strictly disabled for all hidden vaults."
                            else
                                "Dedicated isolated partition. Shows separate confidential items.",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted
                        )
                    }
                    Switch(
                        checked = isDuress,
                        onCheckedChange = { isDuress = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.rose,
                            checkedTrackColor = colors.rose.copy(alpha = 0.4f)
                        )
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Submit Button
                Button(
                    onClick = {
                        if (name.isNotBlank() && isCredentialValid) {
                            onCreate(name.trim(), effectiveCredential, selectedColor, isDuress)
                        }
                    },
                    enabled = name.isNotBlank() && isCredentialValid,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_submit_create_vault"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = if (accentColor.luminance() > 0.45f) Color.Black else Color.White
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "Create Hidden Vault",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
