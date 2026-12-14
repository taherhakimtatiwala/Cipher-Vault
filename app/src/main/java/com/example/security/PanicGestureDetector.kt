package com.example.security

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.disguise.DisguiseSkin
import kotlin.math.abs
import kotlin.math.sqrt

enum class PanicTriggerType(val label: String) {
    SHAKE("Device Shake"),
    FACE_DOWN_FLIP("Face-Down Flip"),
    MANUAL_TEST("Instant-Hide")
}

enum class PanicSensitivity(val label: String, val shakeDeltaThreshold: Float) {
    LOW("Low", 17.5f),
    MEDIUM("Balanced", 13.5f),
    HIGH("High", 10.2f);

    companion object {
        fun fromName(name: String?): PanicSensitivity {
            return entries.find { it.name.equals(name, ignoreCase = true) } ?: MEDIUM
        }
    }
}

/**
 * Pure, deterministic accelerometer signal analyzer for Instant-Hide panic gestures:
 * 1) Rapid double-peak shake detection (gravity-compensated magnitude delta).
 * 2) Intentional face-down flip detection (requires upright/face-up baseline before inversion).
 */
class PanicGestureDetector(
    @Volatile var shakeEnabled: Boolean = true,
    @Volatile var flipEnabled: Boolean = true,
    @Volatile var sensitivity: PanicSensitivity = PanicSensitivity.MEDIUM
) {
    private var lastShakePeakMs: Long = 0L
    private var shakePeakCount: Int = 0

    private var wasUprightOrFaceUp: Boolean = false
    private var faceDownStartMs: Long = 0L

    private var lastTriggerMs: Long = 0L

    fun reset() {
        lastShakePeakMs = 0L
        shakePeakCount = 0
        wasUprightOrFaceUp = false
        faceDownStartMs = 0L
    }

    /**
     * Evaluates a raw accelerometer sample (m/s^2) and returns a [PanicTriggerType] if triggered.
     */
    fun processSample(x: Float, y: Float, z: Float, timestampMs: Long): PanicTriggerType? {
        if (!shakeEnabled && !flipEnabled) return null

        // Enforce cooldown after any trigger so disguise mode does not re-trigger repeatedly
        if (lastTriggerMs != 0L && (timestampMs - lastTriggerMs) < TRIGGER_COOLDOWN_MS) {
            return null
        }

        // 1. Shake Detection: gravity-compensated linear acceleration magnitude
        if (shakeEnabled) {
            val magnitude = sqrt(x * x + y * y + z * z)
            val dynamicAccel = abs(magnitude - GRAVITY_EARTH)

            if (dynamicAccel >= sensitivity.shakeDeltaThreshold) {
                val sinceLastPeak = timestampMs - lastShakePeakMs
                if (lastShakePeakMs == 0L || sinceLastPeak > SHAKE_WINDOW_MS) {
                    shakePeakCount = 1
                    lastShakePeakMs = timestampMs
                } else if (sinceLastPeak >= MIN_PEAK_SPACING_MS) {
                    shakePeakCount += 1
                    lastShakePeakMs = timestampMs
                    if (shakePeakCount >= REQUIRED_SHAKE_PEAKS) {
                        lastTriggerMs = timestampMs
                        reset()
                        return PanicTriggerType.SHAKE
                    }
                }
            } else if (lastShakePeakMs != 0L && (timestampMs - lastShakePeakMs) > SHAKE_WINDOW_MS) {
                shakePeakCount = 0
                lastShakePeakMs = 0L
            }
        }

        // 2. Face-Down Flip Detection
        if (flipEnabled) {
            val isUprightOrFaceUp = z > 3.2f || (z > -2.0f && abs(y) > 5.0f)
            val isFaceDown = z < -7.5f && abs(x) < 4.8f && abs(y) < 4.8f

            if (isUprightOrFaceUp) {
                wasUprightOrFaceUp = true
                faceDownStartMs = 0L
            } else if (isFaceDown && wasUprightOrFaceUp) {
                if (faceDownStartMs == 0L) {
                    faceDownStartMs = timestampMs
                } else if ((timestampMs - faceDownStartMs) >= FACE_DOWN_HOLD_MS) {
                    lastTriggerMs = timestampMs
                    reset()
                    return PanicTriggerType.FACE_DOWN_FLIP
                }
            } else if (!isFaceDown) {
                faceDownStartMs = 0L
            }
        }

        return null
    }

    companion object {
        private const val GRAVITY_EARTH = SensorManager.GRAVITY_EARTH
        private const val MIN_PEAK_SPACING_MS = 110L
        private const val SHAKE_WINDOW_MS = 680L
        private const val REQUIRED_SHAKE_PEAKS = 2
        private const val FACE_DOWN_HOLD_MS = 160L
        private const val TRIGGER_COOLDOWN_MS = 1500L
    }
}

/**
 * Persists user preferences for Instant-Hide / Panic Gesture settings.
 */
object PanicGestureManager {
    private const val PREFS_NAME = "cipher_vault_prefs"
    private const val KEY_PANIC_SHAKE = "panic_shake_enabled"
    private const val KEY_PANIC_FLIP = "panic_flip_enabled"
    private const val KEY_PANIC_SKIN = "panic_target_skin"
    private const val KEY_PANIC_SENSITIVITY = "panic_shake_sensitivity"

    fun isShakeEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_PANIC_SHAKE, true)
    }

    fun setShakeEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PANIC_SHAKE, enabled)
            .apply()
    }

    fun isFlipEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_PANIC_FLIP, true)
    }

    fun setFlipEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PANIC_FLIP, enabled)
            .apply()
    }

    fun getTargetSkin(context: Context): DisguiseSkin {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PANIC_SKIN, DisguiseSkin.CALCULATOR.id)
        val parsed = DisguiseSkin.fromId(raw ?: DisguiseSkin.CALCULATOR.id)
        return if (parsed == DisguiseSkin.VAULT) DisguiseSkin.CALCULATOR else parsed
    }

    fun setTargetSkin(context: Context, skin: DisguiseSkin) {
        val safeSkin = if (skin == DisguiseSkin.VAULT) DisguiseSkin.CALCULATOR else skin
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PANIC_SKIN, safeSkin.id)
            .apply()
    }

    fun getSensitivity(context: Context): PanicSensitivity {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PANIC_SENSITIVITY, PanicSensitivity.MEDIUM.name)
        return PanicSensitivity.fromName(raw)
    }

    fun setSensitivity(context: Context, sensitivity: PanicSensitivity) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PANIC_SENSITIVITY, sensitivity.name)
            .apply()
    }

    fun hasAccelerometer(context: Context): Boolean {
        return try {
            val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null
        } catch (_: Throwable) {
            false
        }
    }

    fun vibrateSubtleConfirmation(context: Context) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(45L)
                }
            }
        } catch (_: Throwable) {
            // Gracefully ignore if device lacks vibrator hardware
        }
    }
}

/**
 * Hardware accelerometer listener controller bound to Activity lifecycle (onResume / onPause).
 */
class PanicSensorController(
    context: Context,
    private val onPanicTriggered: (PanicTriggerType) -> Unit
) : SensorEventListener {

    private val sensorManager = context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val detector = PanicGestureDetector()
    private var isRegistered = false

    fun updateConfig(shakeEnabled: Boolean, flipEnabled: Boolean, sensitivity: PanicSensitivity) {
        detector.shakeEnabled = shakeEnabled
        detector.flipEnabled = flipEnabled
        detector.sensitivity = sensitivity
    }

    fun start() {
        if (isRegistered) return
        val sensor = accelerometer ?: return
        val sm = sensorManager ?: return
        detector.reset()
        try {
            isRegistered = sm.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
        } catch (_: Throwable) {
            isRegistered = false
        }
    }

    fun stop() {
        if (!isRegistered) return
        try {
            sensorManager?.unregisterListener(this)
        } catch (_: Throwable) {
        } finally {
            isRegistered = false
            detector.reset()
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
        val values = event.values
        if (values.size < 3) return
        val trigger = detector.processSample(
            x = values[0],
            y = values[1],
            z = values[2],
            timestampMs = SystemClock.elapsedRealtime()
        )
        if (trigger != null) {
            onPanicTriggered(trigger)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No-op
    }
}
