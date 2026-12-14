package com.example.ui.vault

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.crypto.CredentialType
import com.example.crypto.CredentialUtils
import com.example.data.ActiveVaultSession
import com.example.ui.components.PatternLockView
import com.example.ui.theme.VaultTheme
import kotlinx.coroutines.launch

private enum class ResetStep {
    VERIFY_CURRENT,
    CHOOSE_NEW_METHOD
}

@Composable
fun ResetCredentialsDialog(
    session: ActiveVaultSession,
    onDismiss: () -> Unit,
    onVerifyCurrent: suspend (String) -> Boolean,
    onSubmitNewCredentials: suspend (newCredential: String, newType: CredentialType) -> Boolean
) {
    val coroutineScope = rememberCoroutineScope()
    var currentStep by remember { mutableStateOf(ResetStep.VERIFY_CURRENT) }
    var isProcessing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Step 1: Verification State
    var verifyInput by remember { mutableStateOf("") }
    var verifyPatternNodes by remember { mutableStateOf<List<Int>>(emptyList()) }
    var showVerifyPasswordText by remember { mutableStateOf(false) }

    // Step 2: Choosing New Method State
    var selectedNewType by remember { mutableStateOf(CredentialType.PIN) }
    var newPrimaryInput by remember { mutableStateOf("") }
    var newConfirmInput by remember { mutableStateOf("") }
    var newPatternFirstNodes by remember { mutableStateOf<List<Int>>(emptyList()) }
    var newPatternConfirmNodes by remember { mutableStateOf<List<Int>>(emptyList()) }
    var patternSetupSubStep by remember { mutableStateOf(0) } // 0: Draw, 1: Confirm
    var showNewPasswordText by remember { mutableStateOf(false) }

    val colors = VaultTheme.colors

    Dialog(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .padding(vertical = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(colors.primaryAccent.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LockReset,
                                contentDescription = null,
                                tint = colors.primaryAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Reset Credentials",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (currentStep == ResetStep.VERIFY_CURRENT) "Step 1 of 2 • Authentication" else "Step 2 of 2 • New Security Method",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        enabled = !isProcessing
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = colors.textSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "reset_flow_step"
                ) { step ->
                    when (step) {
                        ResetStep.VERIFY_CURRENT -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // EXACT Required Prompts
                                val promptText = when (session.credentialType) {
                                    CredentialType.PATTERN -> "Please draw your current pattern to continue."
                                    CredentialType.PIN -> "Please enter your current PIN to continue."
                                    CredentialType.PASSWORD -> "Please enter your current password to continue."
                                }

                                Text(
                                    text = promptText,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                when (session.credentialType) {
                                    CredentialType.PATTERN -> {
                                        PatternLockView(
                                            modifier = Modifier
                                                .size(260.dp)
                                                .padding(6.dp),
                                            selectedNodes = verifyPatternNodes,
                                            onPatternChange = {
                                                verifyPatternNodes = it
                                                errorMessage = null
                                            },
                                            onPatternComplete = { nodes ->
                                                verifyPatternNodes = nodes
                                                if (nodes.size < 4) {
                                                    errorMessage = "Pattern must connect at least 4 dots."
                                                } else {
                                                    val patternString = CredentialUtils.patternToString(nodes)
                                                    isProcessing = true
                                                    coroutineScope.launch {
                                                        val ok = onVerifyCurrent(patternString)
                                                        isProcessing = false
                                                        if (ok) {
                                                            errorMessage = null
                                                            currentStep = ResetStep.CHOOSE_NEW_METHOD
                                                        } else {
                                                            errorMessage = "Incorrect pattern. Please try again."
                                                            verifyPatternNodes = emptyList()
                                                        }
                                                    }
                                                }
                                            },
                                            accentColor = colors.primaryAccent,
                                            isError = errorMessage != null
                                        )

                                        Spacer(modifier = Modifier.height(8.dp))
                                        OutlinedButton(
                                            onClick = {
                                                verifyPatternNodes = emptyList()
                                                errorMessage = null
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.textSecondary),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline)
                                        ) {
                                            Icon(imageVector = Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Clear Pattern")
                                        }
                                    }
                                    CredentialType.PIN -> {
                                        OutlinedTextField(
                                            value = verifyInput,
                                            onValueChange = {
                                                if (it.length <= 10 && it.all { c -> c.isDigit() }) {
                                                    verifyInput = it
                                                    errorMessage = null
                                                }
                                            },
                                            label = { Text("Current PIN") },
                                            visualTransformation = PasswordVisualTransformation(),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                            singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = colors.primaryAccent,
                                                unfocusedBorderColor = colors.outline,
                                                focusedTextColor = colors.textPrimary,
                                                unfocusedTextColor = colors.textPrimary
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("input_verify_current_pin")
                                        )

                                        Spacer(modifier = Modifier.height(14.dp))

                                        Button(
                                            onClick = {
                                                isProcessing = true
                                                coroutineScope.launch {
                                                    val ok = onVerifyCurrent(verifyInput)
                                                    isProcessing = false
                                                    if (ok) {
                                                        errorMessage = null
                                                        currentStep = ResetStep.CHOOSE_NEW_METHOD
                                                    } else {
                                                        errorMessage = "Incorrect PIN. Please try again."
                                                    }
                                                }
                                            },
                                            enabled = verifyInput.isNotEmpty() && !isProcessing,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colors.primaryAccent,
                                                contentColor = colors.onPrimaryAccent
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            if (isProcessing) {
                                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = colors.onPrimaryAccent)
                                            } else {
                                                Text("Verify & Continue", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                    CredentialType.PASSWORD -> {
                                        OutlinedTextField(
                                            value = verifyInput,
                                            onValueChange = {
                                                verifyInput = it
                                                errorMessage = null
                                            },
                                            label = { Text("Current Password") },
                                            visualTransformation = if (showVerifyPasswordText) VisualTransformation.None else PasswordVisualTransformation(),
                                            trailingIcon = {
                                                IconButton(onClick = { showVerifyPasswordText = !showVerifyPasswordText }) {
                                                    Icon(
                                                        imageVector = if (showVerifyPasswordText) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                        contentDescription = null,
                                                        tint = colors.textMuted
                                                    )
                                                }
                                            },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                            singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = colors.primaryAccent,
                                                unfocusedBorderColor = colors.outline,
                                                focusedTextColor = colors.textPrimary,
                                                unfocusedTextColor = colors.textPrimary
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("input_verify_current_password")
                                        )

                                        Spacer(modifier = Modifier.height(14.dp))

                                        Button(
                                            onClick = {
                                                isProcessing = true
                                                coroutineScope.launch {
                                                    val ok = onVerifyCurrent(verifyInput)
                                                    isProcessing = false
                                                    if (ok) {
                                                        errorMessage = null
                                                        currentStep = ResetStep.CHOOSE_NEW_METHOD
                                                    } else {
                                                        errorMessage = "Incorrect password. Please try again."
                                                    }
                                                }
                                            },
                                            enabled = verifyInput.isNotEmpty() && !isProcessing,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colors.primaryAccent,
                                                contentColor = colors.onPrimaryAccent
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            if (isProcessing) {
                                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = colors.onPrimaryAccent)
                                            } else {
                                                Text("Verify & Continue", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }

                                if (errorMessage != null) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = errorMessage!!,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.rose,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                        ResetStep.CHOOSE_NEW_METHOD -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Select a new security lock method:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                // The Three Fresh Options: Pattern, PIN, Password
                                val options = listOf(
                                    Triple(CredentialType.PIN, "PIN", Icons.Default.Pin),
                                    Triple(CredentialType.PATTERN, "Pattern", Icons.Default.Gesture),
                                    Triple(CredentialType.PASSWORD, "Password", Icons.Default.Key)
                                )

                                TabRow(
                                    selectedTabIndex = options.indexOfFirst { it.first == selectedNewType },
                                    containerColor = colors.surfaceElevated,
                                    contentColor = colors.primaryAccent,
                                    indicator = { tabPositions ->
                                        TabRowDefaults.SecondaryIndicator(
                                            Modifier.tabIndicatorOffset(tabPositions[options.indexOfFirst { it.first == selectedNewType }]),
                                            color = colors.primaryAccent
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                ) {
                                    options.forEach { (type, label, icon) ->
                                        Tab(
                                            selected = selectedNewType == type,
                                            onClick = {
                                                selectedNewType = type
                                                newPrimaryInput = ""
                                                newConfirmInput = ""
                                                newPatternFirstNodes = emptyList()
                                                newPatternConfirmNodes = emptyList()
                                                patternSetupSubStep = 0
                                                errorMessage = null
                                            },
                                            text = {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(label, fontWeight = FontWeight.SemiBold)
                                                }
                                            }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                when (selectedNewType) {
                                    CredentialType.PIN -> {
                                        OutlinedTextField(
                                            value = newPrimaryInput,
                                            onValueChange = {
                                                if (it.length <= 10 && it.all { c -> c.isDigit() }) {
                                                    newPrimaryInput = it
                                                    errorMessage = null
                                                }
                                            },
                                            label = { Text("New PIN (1-10 digits)") },
                                            visualTransformation = PasswordVisualTransformation(),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                            singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = colors.primaryAccent,
                                                unfocusedBorderColor = colors.outline,
                                                focusedTextColor = colors.textPrimary,
                                                unfocusedTextColor = colors.textPrimary
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        )

                                        Spacer(modifier = Modifier.height(10.dp))

                                        OutlinedTextField(
                                            value = newConfirmInput,
                                            onValueChange = {
                                                if (it.length <= 10 && it.all { c -> c.isDigit() }) {
                                                    newConfirmInput = it
                                                    errorMessage = null
                                                }
                                            },
                                            label = { Text("Confirm New PIN") },
                                            visualTransformation = PasswordVisualTransformation(),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                            singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = colors.primaryAccent,
                                                unfocusedBorderColor = colors.outline,
                                                focusedTextColor = colors.textPrimary,
                                                unfocusedTextColor = colors.textPrimary
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    CredentialType.PATTERN -> {
                                        Text(
                                            text = if (patternSetupSubStep == 0) "Draw your new pattern (min 4 dots)" else "Redraw to confirm pattern",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = colors.primaryAccent
                                        )

                                        Spacer(modifier = Modifier.height(8.dp))

                                        val currentNodes = if (patternSetupSubStep == 0) newPatternFirstNodes else newPatternConfirmNodes

                                        PatternLockView(
                                            modifier = Modifier
                                                .size(240.dp)
                                                .padding(4.dp),
                                            selectedNodes = currentNodes,
                                            onPatternChange = {
                                                if (patternSetupSubStep == 0) newPatternFirstNodes = it else newPatternConfirmNodes = it
                                                errorMessage = null
                                            },
                                            onPatternComplete = { nodes ->
                                                if (nodes.size < 4) {
                                                    errorMessage = "Pattern must connect at least 4 dots."
                                                } else if (patternSetupSubStep == 0) {
                                                    newPatternFirstNodes = nodes
                                                    patternSetupSubStep = 1
                                                    errorMessage = null
                                                } else {
                                                    newPatternConfirmNodes = nodes
                                                    if (nodes == newPatternFirstNodes) {
                                                        errorMessage = null
                                                    } else {
                                                        errorMessage = "Patterns do not match. Please redraw."
                                                        newPatternConfirmNodes = emptyList()
                                                    }
                                                }
                                            },
                                            accentColor = colors.primaryAccent,
                                            isError = errorMessage != null
                                        )

                                        Spacer(modifier = Modifier.height(8.dp))

                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    patternSetupSubStep = 0
                                                    newPatternFirstNodes = emptyList()
                                                    newPatternConfirmNodes = emptyList()
                                                    errorMessage = null
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.textSecondary),
                                                border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline)
                                            ) {
                                                Text("Reset Drawing")
                                            }
                                        }
                                    }
                                    CredentialType.PASSWORD -> {
                                        OutlinedTextField(
                                            value = newPrimaryInput,
                                            onValueChange = {
                                                newPrimaryInput = it
                                                errorMessage = null
                                            },
                                            label = { Text("New Password (min 4 characters)") },
                                            visualTransformation = if (showNewPasswordText) VisualTransformation.None else PasswordVisualTransformation(),
                                            trailingIcon = {
                                                IconButton(onClick = { showNewPasswordText = !showNewPasswordText }) {
                                                    Icon(
                                                        imageVector = if (showNewPasswordText) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                        contentDescription = null,
                                                        tint = colors.textMuted
                                                    )
                                                }
                                            },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                            singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = colors.primaryAccent,
                                                unfocusedBorderColor = colors.outline,
                                                focusedTextColor = colors.textPrimary,
                                                unfocusedTextColor = colors.textPrimary
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        )

                                        Spacer(modifier = Modifier.height(10.dp))

                                        OutlinedTextField(
                                            value = newConfirmInput,
                                            onValueChange = {
                                                newConfirmInput = it
                                                errorMessage = null
                                            },
                                            label = { Text("Confirm New Password") },
                                            visualTransformation = if (showNewPasswordText) VisualTransformation.None else PasswordVisualTransformation(),
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                            singleLine = true,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = colors.primaryAccent,
                                                unfocusedBorderColor = colors.outline,
                                                focusedTextColor = colors.textPrimary,
                                                unfocusedTextColor = colors.textPrimary
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }

                                if (errorMessage != null) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = errorMessage!!,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.rose,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                Spacer(modifier = Modifier.height(18.dp))

                                // Save Button - Updates smoothly in the background
                                val canSave = when (selectedNewType) {
                                    CredentialType.PIN -> newPrimaryInput.isNotEmpty() && newPrimaryInput == newConfirmInput
                                    CredentialType.PATTERN -> newPatternFirstNodes.size >= 4 && newPatternFirstNodes == newPatternConfirmNodes
                                    CredentialType.PASSWORD -> newPrimaryInput.length >= 4 && newPrimaryInput == newConfirmInput
                                }

                                Button(
                                    onClick = {
                                        val newCred = when (selectedNewType) {
                                            CredentialType.PIN -> newPrimaryInput
                                            CredentialType.PATTERN -> CredentialUtils.patternToString(newPatternFirstNodes)
                                            CredentialType.PASSWORD -> newPrimaryInput
                                        }
                                        isProcessing = true
                                        coroutineScope.launch {
                                            val success = onSubmitNewCredentials(newCred, selectedNewType)
                                            isProcessing = false
                                            if (success) {
                                                onDismiss()
                                            } else {
                                                errorMessage = "Failed to re-encrypt vault credentials. Please try again."
                                            }
                                        }
                                    },
                                    enabled = canSave && !isProcessing,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.primaryAccent,
                                        contentColor = colors.onPrimaryAccent
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("btn_save_new_credentials")
                                ) {
                                    if (isProcessing) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = colors.onPrimaryAccent)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Re-encrypting Vault...")
                                    } else {
                                        Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Save", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
