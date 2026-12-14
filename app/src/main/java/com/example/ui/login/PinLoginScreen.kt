package com.example.ui.login

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.crypto.CredentialType
import com.example.ui.SetupStep
import com.example.ui.components.PatternLockView
import com.example.ui.components.VaultIcons
import com.example.ui.theme.VaultTheme
import kotlin.math.roundToInt

@Composable
fun PinLoginScreen(
    currentPin: String,
    isFirstLaunchSetup: Boolean,
    setupStep: SetupStep,
    credentialType: CredentialType = CredentialType.PIN,
    onCredentialTypeChanged: (CredentialType) -> Unit = {},
    onPasswordChanged: (String) -> Unit = {},
    onPatternEntered: (List<Int>) -> Unit = {},
    onPinDigitEntered: (Char) -> Unit,
    onPinBackspace: () -> Unit,
    onPinClear: () -> Unit,
    onSubmitPin: () -> Unit,
    onBiometricClick: () -> Unit,
    isBiometricAvailable: Boolean,
    isVerifying: Boolean = false,
    errorMessage: String?,
    onShowWhitepaper: () -> Unit,
    onOpenCarousel: () -> Unit
) {
    val colors = VaultTheme.colors
    var isPinVisible by remember { mutableStateOf(false) }
    var isScrambled by remember { mutableStateOf(false) }
    var showPasswordText by remember { mutableStateOf(false) }
    var currentPatternNodes by remember { mutableStateOf<List<Int>>(emptyList()) }
    val focusRequester = remember { FocusRequester() }

    // Smooth Shake Animation on Error
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(errorMessage) {
        if (errorMessage != null) {
            shakeOffset.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 380
                    0f at 0
                    -20f at 50
                    20f at 120
                    -14f at 200
                    14f at 280
                    -6f at 340
                    0f at 380
                }
            )
        }
    }

    // Breathing glow animation for shield
    val infiniteTransition = rememberInfiniteTransition(label = "shield_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )

    // Standard keypad digits or scrambled order
    val defaultDigits = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    val scrambledDigits = remember(isScrambled) {
        if (isScrambled) defaultDigits.shuffled() else defaultDigits
    }

    LaunchedEffect(Unit) {
        try {
            focusRequester.requestFocus()
        } catch (_: Exception) {}
    }

    // Header Titles & Subtitles based on state
    val screenTitle = when {
        isFirstLaunchSetup && setupStep == SetupStep.SET_PIN -> when (credentialType) {
            CredentialType.PIN -> "set primary vault pin"
            CredentialType.PASSWORD -> "create primary vault password"
            CredentialType.PATTERN -> "draw primary vault pattern"
        }
        isFirstLaunchSetup && setupStep == SetupStep.CONFIRM_PIN -> when (credentialType) {
            CredentialType.PIN -> "confirm primary vault pin"
            CredentialType.PASSWORD -> "confirm primary vault password"
            CredentialType.PATTERN -> "redraw pattern to confirm"
        }
        else -> when (credentialType) {
            CredentialType.PIN -> "enter vault pin"
            CredentialType.PASSWORD -> "enter vault password"
            CredentialType.PATTERN -> "draw secret pattern"
        }
    }

    val screenSubtitle = when {
        isFirstLaunchSetup && setupStep == SetupStep.SET_PIN -> when (credentialType) {
            CredentialType.PIN -> "Choose a secure PIN (1 to 10 digits) for your primary vault"
            CredentialType.PASSWORD -> "Enter a secure password (min 4 characters) for your primary vault"
            CredentialType.PATTERN -> "Connect at least 4 dots to secure your primary vault"
        }
        isFirstLaunchSetup && setupStep == SetupStep.CONFIRM_PIN -> "Re-enter the exact same credential to verify"
        else -> "Plausible Deniability Multi-Vault Routing"
    }

    val buttonLabel = when {
        isFirstLaunchSetup && setupStep == SetupStep.SET_PIN -> "CONTINUE"
        isFirstLaunchSetup && setupStep == SetupStep.CONFIRM_PIN -> "INITIALIZE PRIMARY VAULT"
        else -> "UNLOCK VAULT"
    }

    val bgColors = if (colors.isDark) {
        listOf(colors.surface, colors.background, Color(0xFF030712))
    } else {
        listOf(colors.background, colors.surfaceVariant, colors.background)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors = bgColors))
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown && credentialType == CredentialType.PIN) {
                    when (keyEvent.key) {
                        Key.Zero -> { onPinDigitEntered('0'); true }
                        Key.One -> { onPinDigitEntered('1'); true }
                        Key.Two -> { onPinDigitEntered('2'); true }
                        Key.Three -> { onPinDigitEntered('3'); true }
                        Key.Four -> { onPinDigitEntered('4'); true }
                        Key.Five -> { onPinDigitEntered('5'); true }
                        Key.Six -> { onPinDigitEntered('6'); true }
                        Key.Seven -> { onPinDigitEntered('7'); true }
                        Key.Eight -> { onPinDigitEntered('8'); true }
                        Key.Nine -> { onPinDigitEntered('9'); true }
                        Key.Backspace -> { onPinBackspace(); true }
                        Key.Escape -> { onPinClear(); true }
                        Key.Enter, Key.NumPadEnter -> { onSubmitPin(); true }
                        else -> false
                    }
                } else false
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            // Top Toolbar: Spec info & Scramble toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isFirstLaunchSetup) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenCarousel,
                            modifier = Modifier.testTag("btn_open_carousel")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                contentDescription = "Vault Setup Carousel Guide",
                                tint = colors.primaryAccent
                            )
                        }
                        IconButton(
                            onClick = onShowWhitepaper,
                            modifier = Modifier.testTag("btn_security_architecture")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Security Architecture",
                                tint = colors.primaryGlow
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }

                if (credentialType == CredentialType.PIN) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { isScrambled = !isScrambled },
                            modifier = Modifier.testTag("btn_toggle_scramble")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shuffle,
                                contentDescription = "Scramble Keypad",
                                tint = if (isScrambled) colors.primaryAccent else colors.textMuted
                            )
                        }
                        IconButton(
                            onClick = { isPinVisible = !isPinVisible },
                            modifier = Modifier.testTag("btn_toggle_visibility")
                        ) {
                            Icon(
                                imageVector = if (isPinVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle PIN Visibility",
                                tint = if (isPinVisible) colors.emerald else colors.textMuted
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Pulsing Armored Shield Emblem
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .scale(pulseScale)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                colors.primaryAccent.copy(alpha = if (colors.isDark) 0.24f else 0.16f),
                                colors.surfaceElevated,
                                colors.primaryGlow.copy(alpha = if (colors.isDark) 0.12f else 0.06f)
                            )
                        )
                    )
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                colors.primaryAccent.copy(alpha = glowAlpha),
                                colors.primaryGlow.copy(alpha = glowAlpha * 0.35f)
                            )
                        ),
                        shape = RoundedCornerShape(22.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isFirstLaunchSetup) VaultIcons.LockNode else VaultIcons.ShieldCore,
                    contentDescription = "CipherVault Shield",
                    modifier = Modifier.size(34.dp),
                    tint = colors.primaryAccent
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Screen Title
            Text(
                text = screenTitle.uppercase(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                ),
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Screen Subtitle
            Text(
                text = screenSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.primaryGlow,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Credential Mode Selector Tabs (PIN, Password, Pattern)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceElevated, RoundedCornerShape(12.dp))
                    .border(1.dp, colors.outline, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CredentialType.entries.forEach { credType ->
                    val isSelected = credentialType == credType
                    val icon = when (credType) {
                        CredentialType.PIN -> Icons.Default.Dialpad
                        CredentialType.PASSWORD -> Icons.Default.Password
                        CredentialType.PATTERN -> Icons.Default.Gesture
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) colors.primaryAccent.copy(alpha = 0.16f) else Color.Transparent)
                            .border(
                                1.dp,
                                if (isSelected) colors.primaryAccent else Color.Transparent,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { onCredentialTypeChanged(credType) }
                            .padding(vertical = 8.dp)
                            .testTag("tab_credential_${credType.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = credType.label,
                                tint = if (isSelected) colors.primaryAccent else colors.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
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

            Spacer(modifier = Modifier.height(16.dp))

            // Dynamic Content based on selected CredentialType
            when (credentialType) {
                CredentialType.PIN -> {
                    // Animated PIN Output Display
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                            .height(44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isPinVisible) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.surfaceElevated,
                                border = androidx.compose.foundation.BorderStroke(1.dp, colors.primaryAccent)
                            ) {
                                Text(
                                    text = if (currentPin.isEmpty()) " " else currentPin.toCharArray().joinToString("  "),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 2.sp
                                    ),
                                    color = colors.primaryAccent,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                            }
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val displayDotCount = maxOf(4, minOf(10, currentPin.length))
                                for (i in 0 until displayDotCount) {
                                    val isFilled = i < currentPin.length
                                    val dotSize by animateDpAsState(
                                        targetValue = if (isFilled) 16.dp else 11.dp,
                                        animationSpec = spring(dampingRatio = 0.6f),
                                        label = "dot_size_$i"
                                    )
                                    val dotColor by animateColorAsState(
                                        targetValue = when {
                                            errorMessage != null -> colors.rose
                                            !isFilled -> colors.surfaceElevated
                                            else -> colors.primaryAccent
                                        },
                                        animationSpec = tween(180),
                                        label = "dot_color_$i"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(dotSize)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                            .border(
                                                1.dp,
                                                if (isFilled) colors.primaryGlow else colors.outline,
                                                CircleShape
                                            )
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "${currentPin.length} / 10 digits entered",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = if (currentPin.isNotEmpty()) colors.primaryAccent else colors.textMuted,
                        fontSize = 11.sp
                    )

                    // Progress / Error message banner
                    Box(
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isVerifying) {
                            LinearProgressIndicator(
                                color = colors.primaryAccent,
                                trackColor = colors.surfaceElevated,
                                modifier = Modifier
                                    .width(130.dp)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                            )
                        } else if (errorMessage != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.rose.copy(alpha = 0.14f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, colors.rose.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = "Alert",
                                        tint = colors.rose,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = errorMessage,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.rose,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Keypad Grid (3 Columns)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        for (row in 0..2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                for (col in 0..2) {
                                    val digit = scrambledDigits[row * 3 + col]
                                    KeypadNumberButton(
                                        label = digit,
                                        onClick = { onPinDigitEntered(digit[0]) }
                                    )
                                }
                            }
                        }
                        // Row 4: Biometric/Clear, 0, Backspace
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            if (!isFirstLaunchSetup && isBiometricAvailable) {
                                KeypadIconButton(
                                    icon = VaultIcons.BiometricScan,
                                    contentDescription = "Unlock Default Vault with Biometric",
                                    tint = colors.emerald,
                                    onClick = onBiometricClick
                                )
                            } else {
                                KeypadActionButton(
                                    label = "CLEAR",
                                    onClick = onPinClear
                                )
                            }
                            val zeroDigit = scrambledDigits[9]
                            KeypadNumberButton(
                                label = zeroDigit,
                                onClick = { onPinDigitEntered(zeroDigit[0]) }
                            )
                            KeypadIconButton(
                                icon = Icons.AutoMirrored.Filled.Backspace,
                                contentDescription = "Backspace",
                                tint = colors.textSecondary,
                                onClick = onPinBackspace
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = onSubmitPin,
                        enabled = currentPin.isNotEmpty() && !isVerifying,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryAccent,
                            contentColor = colors.onPrimaryAccent,
                            disabledContainerColor = colors.surfaceElevated,
                            disabledContentColor = colors.textMuted
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("btn_submit_pin")
                    ) {
                        Icon(
                            imageVector = if (isFirstLaunchSetup) Icons.Default.Check else Icons.Default.LockOpen,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = buttonLabel,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            letterSpacing = 1.sp
                        )
                    }
                }
                CredentialType.PASSWORD -> {
                    // Password Text Field Input
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        OutlinedTextField(
                            value = currentPin,
                            onValueChange = onPasswordChanged,
                            label = { Text("Vault Password (min 4 characters)") },
                            singleLine = true,
                            visualTransformation = if (showPasswordText) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(onDone = { onSubmitPin() }),
                            trailingIcon = {
                                IconButton(onClick = { showPasswordText = !showPasswordText }) {
                                    Icon(
                                        imageVector = if (showPasswordText) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle Password visibility",
                                        tint = if (showPasswordText) colors.primaryAccent else colors.textMuted
                                    )
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.primaryAccent,
                                unfocusedBorderColor = colors.outline,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary,
                                focusedLabelColor = colors.primaryAccent,
                                unfocusedLabelColor = colors.textSecondary,
                                cursorColor = colors.primaryAccent,
                                focusedContainerColor = colors.surface,
                                unfocusedContainerColor = colors.surface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_login_password")
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Progress / Error message banner
                        Box(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isVerifying) {
                                LinearProgressIndicator(
                                    color = colors.primaryAccent,
                                    trackColor = colors.surfaceElevated,
                                    modifier = Modifier
                                        .width(130.dp)
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                )
                            } else if (errorMessage != null) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.rose.copy(alpha = 0.14f),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.rose.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = "Alert",
                                            tint = colors.rose,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = errorMessage,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.rose,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = onSubmitPin,
                            enabled = currentPin.isNotEmpty() && !isVerifying,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primaryAccent,
                                contentColor = colors.onPrimaryAccent,
                                disabledContainerColor = colors.surfaceElevated,
                                disabledContentColor = colors.textMuted
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("btn_submit_password")
                        ) {
                            Icon(
                                imageVector = if (isFirstLaunchSetup) Icons.Default.Check else Icons.Default.LockOpen,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = buttonLabel,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                letterSpacing = 1.sp
                            )
                        }

                        if (!isFirstLaunchSetup && isBiometricAvailable) {
                            Spacer(modifier = Modifier.height(14.dp))
                            OutlinedButton(
                                onClick = onBiometricClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("btn_biometric_password_mode"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.emerald),
                                border = androidx.compose.foundation.BorderStroke(1.dp, colors.emerald.copy(alpha = 0.6f))
                            ) {
                                Icon(
                                    imageVector = VaultIcons.BiometricScan,
                                    contentDescription = "Biometric Unlock",
                                    tint = colors.emerald,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Unlock Default Vault with Biometric",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
                CredentialType.PATTERN -> {
                    // Pattern Lock Grid Canvas
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PatternLockView(
                            modifier = Modifier
                                .size(280.dp)
                                .padding(4.dp),
                            selectedNodes = currentPatternNodes,
                            onPatternChange = {
                                currentPatternNodes = it
                            },
                            onPatternComplete = { nodes ->
                                currentPatternNodes = emptyList()
                                onPatternEntered(nodes)
                            },
                            accentColor = colors.primaryAccent,
                            isError = errorMessage != null
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Status or progress banner
                        Box(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isVerifying) {
                                LinearProgressIndicator(
                                    color = colors.primaryAccent,
                                    trackColor = colors.surfaceElevated,
                                    modifier = Modifier
                                        .width(130.dp)
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                )
                            } else if (errorMessage != null) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.rose.copy(alpha = 0.14f),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.rose.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = "Alert",
                                            tint = colors.rose,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = errorMessage,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.rose,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = if (isFirstLaunchSetup && setupStep == SetupStep.CONFIRM_PIN) {
                                        "Redraw pattern to verify"
                                    } else {
                                        "Connect at least 4 dots to unlock"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { currentPatternNodes = emptyList() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .testTag("btn_clear_pattern"),
                                shape = RoundedCornerShape(10.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Clear",
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Clear Grid", color = colors.textSecondary)
                            }

                            if (!isFirstLaunchSetup && isBiometricAvailable) {
                                OutlinedButton(
                                    onClick = onBiometricClick,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                        .testTag("btn_biometric_pattern_mode"),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.emerald),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.emerald.copy(alpha = 0.6f))
                                ) {
                                    Icon(
                                        imageVector = VaultIcons.BiometricScan,
                                        contentDescription = "Biometric",
                                        tint = colors.emerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Biometric (Default Vault)", color = colors.emerald)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun KeypadNumberButton(
    label: String,
    onClick: () -> Unit
) {
    val colors = VaultTheme.colors
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale = if (isPressed) 0.90f else 1f

    Surface(
        onClick = {
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
            onClick()
        },
        shape = CircleShape,
        color = colors.surfaceElevated,
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline.copy(alpha = 0.8f)),
        interactionSource = interactionSource,
        modifier = Modifier
            .size(68.dp)
            .scale(scale)
            .testTag("keypad_digit_$label")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace
                ),
                color = colors.textPrimary
            )
        }
    }
}

@Composable
private fun KeypadIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit
) {
    val colors = VaultTheme.colors
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale = if (isPressed) 0.90f else 1f

    Surface(
        onClick = {
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
            onClick()
        },
        shape = CircleShape,
        color = colors.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline.copy(alpha = 0.6f)),
        interactionSource = interactionSource,
        modifier = Modifier
            .size(68.dp)
            .scale(scale)
            .testTag("keypad_icon_${contentDescription.take(8)}")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun KeypadActionButton(
    label: String,
    onClick: () -> Unit
) {
    val colors = VaultTheme.colors
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale = if (isPressed) 0.90f else 1f

    Surface(
        onClick = {
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
            onClick()
        },
        shape = CircleShape,
        color = colors.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline.copy(alpha = 0.6f)),
        interactionSource = interactionSource,
        modifier = Modifier
            .size(68.dp)
            .scale(scale)
            .testTag("keypad_action_$label")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                ),
                color = colors.textMuted
            )
        }
    }
}
