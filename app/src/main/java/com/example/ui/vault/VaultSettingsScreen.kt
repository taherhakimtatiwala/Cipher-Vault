package com.example.ui.vault

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Masks
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.biometric.BiometricStatus
import com.example.data.ActiveVaultSession
import com.example.disguise.DisguiseSkin
import com.example.security.PanicSensitivity
import com.example.ui.components.AdvancedIconBadge
import com.example.ui.components.VaultIcons
import com.example.ui.theme.AppAppearanceMode
import com.example.ui.theme.VaultTheme
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultSettingsScreen(
    session: ActiveVaultSession,
    vaultTimeoutSeconds: Int,
    isIntruderSelfieEnabled: Boolean,
    intruderCapturesCount: Int,
    appearanceMode: AppAppearanceMode,
    trashedItemsCount: Int,
    trashRetentionDays: Int,
    biometricStatus: BiometricStatus = BiometricStatus.BIOMETRIC_READY,
    snackbarMessage: String? = null,
    onDismissSnackbar: () -> Unit = {},
    onOpenBiometricEnroll: () -> Unit = {},
    onBack: () -> Unit,
    onResetCredentialsClick: () -> Unit,
    onTimeoutChanged: (Int) -> Unit,
    onToggleIntruderSelfie: (Boolean) -> Unit,
    onViewIntruderCaptures: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    isScreenProtectionEnabled: Boolean = false,
    onToggleScreenProtection: (Boolean) -> Unit = {},
    onOpenDisguiseMode: () -> Unit,
    isPanicShakeEnabled: Boolean = true,
    isPanicFlipEnabled: Boolean = true,
    panicTargetSkin: DisguiseSkin = DisguiseSkin.CALCULATOR,
    panicSensitivity: PanicSensitivity = PanicSensitivity.MEDIUM,
    hasAccelerometerSensor: Boolean = true,
    onTogglePanicShake: (Boolean) -> Unit = {},
    onTogglePanicFlip: (Boolean) -> Unit = {},
    onPanicTargetSkinChanged: (DisguiseSkin) -> Unit = {},
    onPanicSensitivityChanged: (PanicSensitivity) -> Unit = {},
    onTestPanicHide: () -> Unit = {},
    onAppearanceModeChanged: (AppAppearanceMode) -> Unit,
    onOpenTrashFolder: () -> Unit,
    onCreateHiddenVault: () -> Unit,
    onDeleteVault: () -> Unit,
    onLockVault: () -> Unit
) {
    BackHandler { onBack() }

    val colors = VaultTheme.colors
    var showDeleteVaultConfirm by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            onDismissSnackbar()
        }
    }

    Scaffold(
        containerColor = colors.background,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = colors.surfaceElevated,
                    contentColor = colors.textPrimary,
                    actionColor = colors.primaryAccent
                )
            }
        },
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
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Vault",
                                tint = colors.textPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "Vault Settings",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Security & System Preferences",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted
                            )
                        }
                    }

                    IconButton(
                        onClick = onLockVault,
                        modifier = Modifier.testTag("btn_settings_lock_vault")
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
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section 1: Reset Default Credentials
            SettingsGroup(title = "1. SECURITY CREDENTIALS") {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surfaceElevated),
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onResetCredentialsClick() }
                        .testTag("btn_reset_credentials")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            AdvancedIconBadge(
                                icon = VaultIcons.KeyRotate,
                                tint = colors.primaryAccent,
                                containerSize = 40.dp,
                                iconSize = 21.dp,
                                cornerRadius = 12.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Reset Default Credentials",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "Active method: ${session.credentialType.name} • Re-encrypts container",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = colors.textSecondary
                        )
                    }
                }
            }

            // Section 2: Vault Timeout (40 seconds to 120 seconds)
            SettingsGroup(title = "2. VAULT TIMEOUT") {
                val haptic = LocalHapticFeedback.current
                val sliderInteractionSource = remember { MutableInteractionSource() }
                val isDraggingSlider by sliderInteractionSource.collectIsDraggedAsState()
                var targetSliderValue by remember { mutableFloatStateOf(vaultTimeoutSeconds.coerceIn(40, 120).toFloat()) }
                var lastHapticStep by remember { mutableIntStateOf(vaultTimeoutSeconds.coerceIn(40, 120) / 5) }

                LaunchedEffect(vaultTimeoutSeconds, isDraggingSlider) {
                    if (!isDraggingSlider) {
                        targetSliderValue = vaultTimeoutSeconds.coerceIn(40, 120).toFloat()
                    }
                }

                // Spring-glide smoothly between presets while tracking finger 1:1 with zero latency during drag
                val animatedPresetValue by animateFloatAsState(
                    targetValue = targetSliderValue,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "timeout_slider_glide"
                )
                val renderedSliderValue = if (isDraggingSlider) targetSliderValue else animatedPresetValue
                val displaySeconds = renderedSliderValue.roundToInt().coerceIn(40, 120)

                val badgeScale by animateFloatAsState(
                    targetValue = if (isDraggingSlider) 1.08f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "timeout_badge_scale"
                )
                val badgeBgColor by animateColorAsState(
                    targetValue = if (isDraggingSlider) colors.primaryAccent else colors.primaryAccent.copy(alpha = 0.15f),
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "timeout_badge_bg"
                )
                val badgeTextColor by animateColorAsState(
                    targetValue = if (isDraggingSlider) colors.onPrimaryAccent else colors.primaryAccent,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "timeout_badge_text"
                )

                val presets = remember {
                    listOf(
                        40 to "40s (Default)",
                        60 to "60s",
                        90 to "90s",
                        120 to "120s"
                    )
                }

                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surfaceElevated),
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                AdvancedIconBadge(
                                    icon = VaultIcons.ChronoLock,
                                    tint = colors.primaryAccent,
                                    containerSize = 40.dp,
                                    iconSize = 21.dp,
                                    cornerRadius = 12.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Auto-Lock Inactivity Timeout",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "Locks vault automatically without activity (40s – 120s)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textMuted
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = badgeBgColor,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = badgeScale
                                    scaleY = badgeScale
                                }
                            ) {
                                Text(
                                    text = "$displaySeconds sec",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = badgeTextColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Slider(
                            value = renderedSliderValue,
                            onValueChange = { raw ->
                                val clamped = raw.coerceIn(40f, 120f)
                                targetSliderValue = clamped
                                val currentStep = clamped.roundToInt() / 5
                                if (currentStep != lastHapticStep) {
                                    lastHapticStep = currentStep
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                            onValueChangeFinished = {
                                val finalSeconds = targetSliderValue.roundToInt().coerceIn(40, 120)
                                targetSliderValue = finalSeconds.toFloat()
                                onTimeoutChanged(finalSeconds)
                            },
                            valueRange = 40f..120f,
                            steps = 0,
                            interactionSource = sliderInteractionSource,
                            colors = SliderDefaults.colors(
                                thumbColor = colors.primaryAccent,
                                activeTrackColor = colors.primaryAccent,
                                inactiveTrackColor = colors.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("slider_vault_timeout")
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            presets.forEach { (presetSeconds, presetLabel) ->
                                val isSelected = displaySeconds == presetSeconds
                                val chipBg by animateColorAsState(
                                    targetValue = if (isSelected) colors.primaryAccent.copy(alpha = 0.16f) else colors.surfaceVariant.copy(alpha = 0.7f),
                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                    label = "preset_chip_bg_$presetSeconds"
                                )
                                val chipBorder by animateColorAsState(
                                    targetValue = if (isSelected) colors.primaryAccent else colors.outline.copy(alpha = 0.6f),
                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                    label = "preset_chip_border_$presetSeconds"
                                )
                                val chipText by animateColorAsState(
                                    targetValue = if (isSelected) colors.primaryAccent else colors.textSecondary,
                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                    label = "preset_chip_text_$presetSeconds"
                                )

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = chipBg,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, chipBorder),
                                    modifier = Modifier
                                        .weight(if (presetSeconds == 40) 1.55f else 1f)
                                        .defaultMinSize(minHeight = 36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            targetSliderValue = presetSeconds.toFloat()
                                            lastHapticStep = presetSeconds / 5
                                            onTimeoutChanged(presetSeconds)
                                        }
                                        .testTag("chip_timeout_${presetSeconds}s")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = presetLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = chipText,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section 3: Intruder Selfie
            SettingsGroup(title = "3. INTRUDER SELFIE") {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surfaceElevated),
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                AdvancedIconBadge(
                                    icon = VaultIcons.IntruderLens,
                                    tint = colors.rose,
                                    containerSize = 40.dp,
                                    iconSize = 21.dp,
                                    cornerRadius = 12.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Intruder Selfie Capture",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "Captures photo after 3 incorrect attempts",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textMuted
                                    )
                                }
                            }
                            Switch(
                                checked = isIntruderSelfieEnabled,
                                onCheckedChange = onToggleIntruderSelfie,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colors.rose,
                                    checkedTrackColor = colors.rose.copy(alpha = 0.4f)
                                )
                            )
                        }

                        if (isIntruderSelfieEnabled) {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = onViewIntruderCaptures,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.rose),
                                border = androidx.compose.foundation.BorderStroke(1.dp, colors.rose.copy(alpha = 0.4f))
                            ) {
                                Icon(imageVector = Icons.Default.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("View Intruder Captures ($intruderCapturesCount)")
                            }
                        }
                    }
                }
            }

            // Section 4: Biometric Direct Link
            val canUseBiometricForVault = session.isDefaultVault && !session.isDuressDecoy
            val isBiometricChecked = session.isBiometricAllowed && canUseBiometricForVault
            SettingsGroup(title = "4. BIOMETRIC DIRECT LINK") {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surfaceElevated),
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                AdvancedIconBadge(
                                    icon = VaultIcons.BiometricScan,
                                    tint = colors.emerald,
                                    containerSize = 40.dp,
                                    iconSize = 21.dp,
                                    cornerRadius = 12.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Biometric Direct Link",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = when {
                                            !canUseBiometricForVault ->
                                                "Restricted: Biometrics strictly unlocks Default Vault only"
                                            biometricStatus == BiometricStatus.UNAVAILABLE ->
                                                "Biometric sensor unavailable on this device"
                                            isBiometricChecked && biometricStatus == BiometricStatus.NONE_ENROLLED ->
                                                "Enabled • Add a fingerprint or screen lock in Android Settings"
                                            isBiometricChecked ->
                                                "Enabled: Unlocks Default Vault directly"
                                            else ->
                                                "Disabled: Unlock Default Vault with credentials only"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textMuted
                                    )
                                }
                            }
                            Switch(
                                checked = isBiometricChecked,
                                enabled = canUseBiometricForVault && biometricStatus != BiometricStatus.UNAVAILABLE,
                                onCheckedChange = { onToggleBiometric(it) },
                                modifier = Modifier.testTag("switch_biometric_direct_link"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colors.emerald,
                                    checkedTrackColor = colors.emerald.copy(alpha = 0.4f)
                                )
                            )
                        }

                        if (canUseBiometricForVault && biometricStatus == BiometricStatus.NONE_ENROLLED) {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = onOpenBiometricEnroll,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("btn_enroll_biometrics"),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.emerald),
                                border = androidx.compose.foundation.BorderStroke(1.dp, colors.emerald.copy(alpha = 0.4f))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Fingerprint,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Set Up Device Biometrics")
                            }
                        }
                    }
                }
            }

            // Section 5: Screen Protection (Block Screenshots, Recordings & Blank Virtual Displays)
            SettingsGroup(title = "5. SCREEN PROTECTION") {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surfaceElevated),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (isScreenProtectionEnabled) colors.emerald.copy(alpha = 0.5f) else colors.outline
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f).padding(end = 12.dp)
                            ) {
                                AdvancedIconBadge(
                                    icon = VaultIcons.ScreenShield,
                                    tint = if (isScreenProtectionEnabled) colors.emerald else colors.textMuted,
                                    containerSize = 40.dp,
                                    iconSize = 21.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Screen Protection",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = colors.textPrimary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (isScreenProtectionEnabled) {
                                                colors.emerald.copy(alpha = 0.16f)
                                            } else {
                                                colors.surface
                                            }
                                        ) {
                                            Text(
                                                text = if (isScreenProtectionEnabled) "ACTIVE" else "OFF",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp
                                                ),
                                                color = if (isScreenProtectionEnabled) colors.emerald else colors.textMuted,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Blocks screenshots, screen recordings, and screen streaming by blanking virtual displays (including remote previews while enabled).",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textMuted
                                    )
                                }
                            }
                            Switch(
                                checked = isScreenProtectionEnabled,
                                onCheckedChange = onToggleScreenProtection,
                                modifier = Modifier.testTag("switch_screen_protection"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colors.background,
                                    checkedTrackColor = colors.emerald,
                                    uncheckedThumbColor = colors.textMuted,
                                    uncheckedTrackColor = colors.surface
                                )
                            )
                        }

                        if (isScreenProtectionEnabled) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("No Screenshots", "No Recording", "Blank Virtual Display").forEach { badgeLabel ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = colors.emerald.copy(alpha = 0.10f),
                                        border = androidx.compose.foundation.BorderStroke(
                                            1.dp,
                                            colors.emerald.copy(alpha = 0.30f)
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = badgeLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = colors.emerald,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section 6: Decoy Skins Named as Disguise Mode
            SettingsGroup(title = "6. DISGUISE MODE") {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surfaceElevated),
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenDisguiseMode() }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            AdvancedIconBadge(
                                icon = VaultIcons.StealthMask,
                                tint = colors.amber,
                                containerSize = 40.dp,
                                iconSize = 21.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Disguise Mode (Decoy Skins)",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "Camouflage as Calculator, Notes, or Flashlight",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted
                                )
                            }
                        }
                        Icon(imageVector = Icons.Default.ChevronRight, contentDescription = null, tint = colors.textSecondary)
                    }
                }
            }

            // Section 7: Panic Gesture (Instant-Hide)
            SettingsGroup(title = "7. PANIC GESTURE (INSTANT-HIDE)") {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surfaceElevated),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (isPanicShakeEnabled || isPanicFlipEnabled) colors.primaryAccent.copy(alpha = 0.45f) else colors.outline
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AdvancedIconBadge(
                                icon = VaultIcons.PanicGesture,
                                tint = colors.primaryAccent,
                                containerSize = 40.dp,
                                iconSize = 21.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Instant-Hide Panic Gestures",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = if (hasAccelerometerSensor) {
                                        "Immediately locks vault, wipes keys from RAM, and switches to Disguise Mode."
                                    } else {
                                        "No accelerometer detected on this device; manual Instant-Hide remains available."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Shake Device to Hide toggle
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.surface.copy(alpha = 0.7f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text(
                                        text = "Shake Device to Hide",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "Firm double shake instantly drops into disguise",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textMuted
                                    )
                                }
                                Switch(
                                    checked = isPanicShakeEnabled,
                                    onCheckedChange = onTogglePanicShake,
                                    enabled = hasAccelerometerSensor,
                                    modifier = Modifier.testTag("switch_panic_shake"),
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = colors.background,
                                        checkedTrackColor = colors.primaryAccent,
                                        uncheckedThumbColor = colors.textMuted,
                                        uncheckedTrackColor = colors.surface
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Face-Down Flip to Hide toggle
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.surface.copy(alpha = 0.7f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text(
                                        text = "Face-Down Flip to Hide",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.textPrimary
                                    )
                                    Text(
                                        text = "Turn phone screen-down onto a surface to hide",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textMuted
                                    )
                                }
                                Switch(
                                    checked = isPanicFlipEnabled,
                                    onCheckedChange = onTogglePanicFlip,
                                    enabled = hasAccelerometerSensor,
                                    modifier = Modifier.testTag("switch_panic_flip"),
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = colors.background,
                                        checkedTrackColor = colors.primaryAccent,
                                        uncheckedThumbColor = colors.textMuted,
                                        uncheckedTrackColor = colors.surface
                                    )
                                )
                            }
                        }

                        if (isPanicShakeEnabled && hasAccelerometerSensor) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "SHAKE SENSITIVITY",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = colors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PanicSensitivity.entries.forEach { level ->
                                    val selected = panicSensitivity == level
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (selected) colors.primaryAccent.copy(alpha = 0.16f) else colors.surface,
                                        border = androidx.compose.foundation.BorderStroke(
                                            1.dp,
                                            if (selected) colors.primaryAccent else colors.outline
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 40.dp)
                                            .clickable { onPanicSensitivityChanged(level) }
                                            .testTag("chip_panic_sensitivity_${level.name.lowercase()}")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = level.label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (selected) colors.primaryAccent else colors.textSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "INSTANT-HIDE INTERFACE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            ),
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val decoyTargets = listOf(
                                DisguiseSkin.CALCULATOR,
                                DisguiseSkin.NOTES,
                                DisguiseSkin.FLASHLIGHT
                            )
                            decoyTargets.forEach { skin ->
                                val selected = panicTargetSkin == skin
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) colors.primaryAccent.copy(alpha = 0.16f) else colors.surface,
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        if (selected) colors.primaryAccent else colors.outline
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 40.dp)
                                        .clickable { onPanicTargetSkinChanged(skin) }
                                        .testTag("chip_panic_skin_${skin.id}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = skin.appLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (selected) colors.primaryAccent else colors.textSecondary
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = onTestPanicHide,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btn_test_panic_hide"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.primaryAccent),
                            border = androidx.compose.foundation.BorderStroke(1.dp, colors.primaryAccent.copy(alpha = 0.55f))
                        ) {
                            Icon(
                                imageVector = VaultIcons.PanicGesture,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Test Instant-Hide Now (${panicTargetSkin.appLabel})",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Section 8: Appearance (Navy Blue Default, Light Theme, Use Device Theme)
            SettingsGroup(title = "8. APPEARANCE") {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surfaceElevated),
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        val modes = listOf(
                            Triple(AppAppearanceMode.DARK, "Navy Blue Theme (Default)", VaultIcons.ThemePrism),
                            Triple(AppAppearanceMode.LIGHT, "Light Theme", Icons.Default.LightMode),
                            Triple(AppAppearanceMode.SYSTEM, "Use Device Theme", Icons.Default.Smartphone)
                        )

                        modes.forEach { (mode, label, icon) ->
                            val isSelected = appearanceMode == mode
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) colors.primaryAccent.copy(alpha = 0.12f) else Color.Transparent,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isSelected) colors.primaryAccent else Color.Transparent
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .clickable { onAppearanceModeChanged(mode) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (isSelected) colors.primaryAccent else colors.textMuted,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                            ),
                                            color = if (isSelected) colors.primaryAccent else colors.textPrimary
                                        )
                                    }
                                    if (isSelected) {
                                        Surface(
                                            shape = CircleShape,
                                            color = colors.primaryAccent,
                                            modifier = Modifier.size(10.dp)
                                        ) {}
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section 9: Trashed Items
            SettingsGroup(title = "9. TRASHED ITEMS") {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surfaceElevated),
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenTrashFolder() }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            AdvancedIconBadge(
                                icon = VaultIcons.ShredVault,
                                tint = colors.primaryAccent,
                                containerSize = 40.dp,
                                iconSize = 21.dp,
                                cornerRadius = 12.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Trash Folder ($trashedItemsCount)",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "Auto-purge validity: $trashRetentionDays days • Multi-restore",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted
                                )
                            }
                        }
                        Icon(imageVector = Icons.Default.ChevronRight, contentDescription = null, tint = colors.textSecondary)
                    }
                }
            }

            // Advanced Options: Create Hidden Vault
            SettingsGroup(title = "ADVANCED OPTIONS") {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surfaceElevated),
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onCreateHiddenVault() }
                        .testTag("btn_create_hidden_vault_settings")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            AdvancedIconBadge(
                                icon = VaultIcons.HiddenPartition,
                                tint = colors.primaryAccent,
                                containerSize = 40.dp,
                                iconSize = 21.dp,
                                cornerRadius = 12.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Create Hidden Vault",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = "Dedicated partition mapped to unique credentials",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted
                                )
                            }
                        }
                        Icon(imageVector = Icons.Default.ChevronRight, contentDescription = null, tint = colors.textSecondary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Danger Zone: Destroy Current Vault
            OutlinedButton(
                onClick = { showDeleteVaultConfirm = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.rose),
                border = androidx.compose.foundation.BorderStroke(1.dp, colors.rose.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(imageVector = Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Destroy & Shred Current Vault", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showDeleteVaultConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteVaultConfirm = false },
            containerColor = colors.surface,
            title = {
                Text("Destroy Vault '${session.name}'?", fontWeight = FontWeight.Bold, color = colors.rose)
            },
            text = {
                Text(
                    "All encrypted items and keys in this vault partition will be immediately overwritten using 3-pass DoD shredding. This action cannot be reversed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteVaultConfirm = false
                        onDeleteVault()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.rose, contentColor = Color.White)
                ) {
                    Text("Shred Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteVaultConfirm = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable () -> Unit
) {
    val colors = VaultTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
            color = colors.primaryAccent,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
        )
        content()
    }
}
