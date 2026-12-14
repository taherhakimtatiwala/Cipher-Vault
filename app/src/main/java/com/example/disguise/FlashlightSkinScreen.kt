package com.example.disguise

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraManager
import android.os.BatteryManager
import android.os.Vibrator
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.ui.theme.VaultTheme

@Composable
fun FlashlightSkinScreen(
    onSecretUnlockTriggered: () -> Unit,
    previewMode: Boolean = false,
    onExitPreview: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var isTorchOn by rememberSaveable { mutableStateOf(false) }
    var brightnessLevel by rememberSaveable { mutableFloatStateOf(1.0f) } // 0.1f to 1.0f
    var isScreenLightMode by rememberSaveable { mutableStateOf(false) }
    var isStrobeMode by rememberSaveable { mutableStateOf(false) }
    var strobeFreqHz by rememberSaveable { mutableFloatStateOf(4f) }
    var isSosMode by rememberSaveable { mutableStateOf(false) }
    var batteryLevel by remember { mutableIntStateOf(85) }
    val coroutineScope = rememberCoroutineScope()

    fun vibrateShort() {
        try {
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            @Suppress("DEPRECATION")
            vibrator?.vibrate(30)
        } catch (_: Exception) {}
    }

    fun vibrateUnlock() {
        try {
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            @Suppress("DEPRECATION")
            vibrator?.vibrate(80)
        } catch (_: Exception) {}
    }

    // Camera Torch Hardware Controller with multi-level brightness support
    fun setHardwareTorch(on: Boolean, brightnessFraction: Float = brightnessLevel) {
        try {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
            val cameraId = cm.cameraIdList.firstOrNull() ?: return
            if (on) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    val chars = cm.getCameraCharacteristics(cameraId)
                    val maxLevel = chars.get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
                    if (maxLevel > 1) {
                        val targetLevel = (maxLevel * brightnessFraction).toInt().coerceIn(1, maxLevel)
                        cm.turnOnTorchWithStrengthLevel(cameraId, targetLevel)
                        return
                    }
                }
                cm.setTorchMode(cameraId, true)
            } else {
                cm.setTorchMode(cameraId, false)
            }
        } catch (_: Exception) {
            // Devices without flash or in container fall back gracefully
        }
    }

    // Battery Monitor Receiver
    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
                if (level >= 0 && scale > 0) {
                    batteryLevel = (level * 100) / scale
                }
            }
        }
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        try {
            context.registerReceiver(receiver, filter)
        } catch (_: Exception) {}

        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {}
            setHardwareTorch(false)
        }
    }

    // Restore hardware torch seamlessly after orientation change
    LaunchedEffect(Unit) {
        if (isTorchOn && !isStrobeMode && !isSosMode) {
            setHardwareTorch(true, brightnessLevel)
        }
    }

    // Strobe Blinker Loop
    LaunchedEffect(isTorchOn, isStrobeMode, strobeFreqHz) {
        if (isTorchOn && isStrobeMode) {
            val intervalMs = (1000f / (strobeFreqHz * 2)).toLong().coerceAtLeast(30L)
            var flashState = true
            while (isTorchOn && isStrobeMode) {
                setHardwareTorch(flashState)
                flashState = !flashState
                delay(intervalMs)
            }
            setHardwareTorch(false)
        }
    }

    // SOS Mode Loop (... --- ...)
    LaunchedEffect(isTorchOn, isSosMode) {
        if (isTorchOn && isSosMode) {
            while (isTorchOn && isSosMode) {
                // S: 3 dots
                repeat(3) {
                    setHardwareTorch(true); delay(150)
                    setHardwareTorch(false); delay(150)
                }
                delay(250)
                // O: 3 dashes
                repeat(3) {
                    setHardwareTorch(true); delay(400)
                    setHardwareTorch(false); delay(150)
                }
                delay(250)
                // S: 3 dots
                repeat(3) {
                    setHardwareTorch(true); delay(150)
                    setHardwareTorch(false); delay(150)
                }
                delay(1200)
            }
            setHardwareTorch(false)
        }
    }

    // Fullscreen Screen Light Mode
    if (isScreenLightMode && isTorchOn) {
        val screenColor = Color.White.copy(alpha = brightnessLevel.coerceIn(0.15f, 1.0f))
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(screenColor)
                    .clickable { isScreenLightMode = false },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Tap to Exit Screen Torch (${(brightnessLevel * 100).toInt()}% Brightness)",
                    color = Color.Black.copy(alpha = 0.6f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        return
    }

    val colors = VaultTheme.colors
    val torchBg = if (colors.isDark) Color(0xFF090D16) else Color(0xFFF8FAFC)
    val torchCardBg = if (colors.isDark) Color(0xFF131D2E) else Color(0xFFFFFFFF)
    val torchButtonBg = if (colors.isDark) Color(0xFF1E293B) else Color(0xFFFFFFFF)
    val torchOutline = if (colors.isDark) Color(0xFF334155) else Color(0xFFCBD5E1)
    val torchAccent = if (colors.isDark) Color(0xFFFACC15) else Color(0xFFD97706)
    val torchTextPrimary = if (colors.isDark) Color.White else Color(0xFF0F172A)
    val torchTextMuted = if (colors.isDark) Color(0xFF94A3B8) else Color(0xFF64748B)

    val glowColor by animateColorAsState(
        targetValue = if (isTorchOn) torchAccent else torchOutline,
        label = "glow_color"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(torchBg)
    ) {
        val isLandscape = maxWidth > maxHeight
        val outerPad = if (isLandscape) 14.dp else 20.dp
        val powerButtonSize = if (isLandscape) {
            (maxHeight * 0.50f).coerceIn(112.dp, 170.dp)
        } else {
            (minOf(maxWidth, maxHeight) * 0.44f).coerceIn(124.dp, 190.dp)
        }
        val powerIconSize = powerButtonSize * 0.42f

        val powerControlContent: @Composable () -> Unit = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(powerButtonSize)
                        .shadow(elevation = if (isTorchOn) 24.dp else 4.dp, shape = CircleShape, spotColor = glowColor)
                        .clip(CircleShape)
                        .background(torchButtonBg)
                        .border(width = 4.dp, color = glowColor, shape = CircleShape)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = {
                                    isTorchOn = !isTorchOn
                                    if (!isStrobeMode && !isSosMode) {
                                        setHardwareTorch(isTorchOn)
                                    }
                                    vibrateShort()
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PowerSettingsNew,
                        contentDescription = "Toggle Power",
                        tint = glowColor,
                        modifier = Modifier.size(powerIconSize)
                    )
                }

                Spacer(modifier = Modifier.height(if (isLandscape) 10.dp else 16.dp))

                Text(
                    text = if (isTorchOn) "TORCH ACTIVE" else "TORCH OFF",
                    color = if (isTorchOn) torchAccent else torchTextMuted,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    fontSize = 14.sp
                )
            }
        }

        val controlPanelsContent: @Composable () -> Unit = {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Brightness Slider Control
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = torchCardBg,
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = if (isLandscape) 10.dp else 12.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = if (isLandscape) 8.dp else 12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.BrightnessMedium,
                                    contentDescription = "Flashlight Brightness",
                                    tint = torchAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Flashlight Brightness",
                                    color = torchTextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = "${(brightnessLevel * 100).toInt()}%",
                                color = torchAccent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = brightnessLevel,
                            onValueChange = { newBrightness ->
                                brightnessLevel = newBrightness
                                if (isTorchOn && !isStrobeMode && !isSosMode) {
                                    setHardwareTorch(true, newBrightness)
                                }
                            },
                            valueRange = 0.1f..1.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = torchAccent,
                                activeTrackColor = torchAccent,
                                inactiveTrackColor = torchOutline
                            )
                        )
                    }
                }

                // Bottom Controls Panel
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = torchCardBg,
                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(if (isLandscape) 12.dp else 16.dp)) {
                        // Screen Light Mode Toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.WbSunny, contentDescription = null, tint = torchAccent, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = "Full Screen Light", color = torchTextPrimary, fontSize = 14.sp)
                            }
                            Switch(
                                checked = isScreenLightMode,
                                onCheckedChange = { isScreenLightMode = it; vibrateShort() },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = torchAccent,
                                    checkedTrackColor = torchAccent.copy(alpha = 0.4f)
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(if (isLandscape) 6.dp else 10.dp))

                        // Strobe Mode Toggle & Slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Strobe Mode", color = torchTextPrimary, fontSize = 14.sp)
                            Switch(
                                checked = isStrobeMode,
                                onCheckedChange = {
                                    isStrobeMode = it
                                    if (it) isSosMode = false
                                    vibrateShort()
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = torchAccent,
                                    checkedTrackColor = torchAccent.copy(alpha = 0.4f)
                                )
                            )
                        }

                        if (isStrobeMode) {
                            Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = "Frequency", color = torchTextMuted, fontSize = 12.sp)
                                    Text(text = "${strobeFreqHz.toInt()} Hz", color = torchAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Slider(
                                    value = strobeFreqHz,
                                    onValueChange = { strobeFreqHz = it },
                                    valueRange = 1f..10f,
                                    steps = 9,
                                    colors = SliderDefaults.colors(
                                        thumbColor = torchAccent,
                                        activeTrackColor = torchAccent,
                                        inactiveTrackColor = torchOutline
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(if (isLandscape) 6.dp else 10.dp))

                        // SOS Mode Switch
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = colors.rose, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Emergency SOS Mode",
                                    color = torchTextPrimary,
                                    fontSize = 14.sp
                                )
                            }
                            Switch(
                                checked = isSosMode,
                                onCheckedChange = {
                                    isSosMode = it
                                    if (it) isStrobeMode = false
                                    vibrateShort()
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colors.rose,
                                    checkedTrackColor = colors.rose.copy(alpha = 0.4f)
                                )
                            )
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(outerPad),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Preview Banner
            if (previewMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(torchAccent.copy(alpha = 0.16f))
                        .padding(horizontal = 12.dp, vertical = if (isLandscape) 4.dp else 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PREVIEW MODE (Flashlight)",
                        color = torchAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    if (onExitPreview != null) {
                        Text(
                            text = "EXIT",
                            color = if (colors.isDark) Color.Black else Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(torchAccent)
                                .clickable { onExitPreview() }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            // Top Status Bar (Battery + Title with Secret Trigger)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 4.dp, horizontal = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FlashlightOn,
                        contentDescription = "Flashlight",
                        tint = torchAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Flashlight",
                        color = torchTextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isLandscape) 18.sp else 20.sp,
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
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                            .testTag("flashlight_secret_text_trigger")
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.BatteryChargingFull,
                        contentDescription = "Battery",
                        tint = colors.emerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "$batteryLevel%", color = torchTextMuted, fontSize = 13.sp)
                }
            }

            if (isLandscape) {
                // Landscape Two-Pane Balanced Layout
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(0.42f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        powerControlContent()
                    }
                    Box(
                        modifier = Modifier
                            .weight(0.58f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        contentAlignment = Alignment.Center
                    ) {
                        controlPanelsContent()
                    }
                }
            } else {
                // Portrait Vertically-Proportioned Layout (with safe scroll fallback for compact screens)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Spacer(modifier = Modifier.height(12.dp))
                    powerControlContent()
                    Spacer(modifier = Modifier.height(16.dp))
                    controlPanelsContent()
                }
            }
        }
    }
}
