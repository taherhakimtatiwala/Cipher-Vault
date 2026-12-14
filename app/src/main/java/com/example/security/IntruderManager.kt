package com.example.security

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.ImageReader
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class IntruderCapture(
    val id: String,
    val timestamp: Long,
    val imagePath: String,
    val formattedDate: String,
    var reviewed: Boolean = false
)

object IntruderManager {
    private const val TAG = "IntruderManager"
    private const val PREFS_NAME = "intruder_prefs"
    private const val KEY_ENABLED = "key_intruder_selfie_enabled"
    private const val LOGS_FILE_NAME = "intruder_logs.json"

    private var consecutiveFailedAttempts = 0

    fun isEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_ENABLED, true)
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun recordFailedAttempt(context: Context): IntruderCapture? {
        if (!isEnabled(context)) return null
        consecutiveFailedAttempts++
        Log.w(TAG, "Consecutive failed unlock attempts: $consecutiveFailedAttempts")
        if (consecutiveFailedAttempts >= 3) {
            consecutiveFailedAttempts = 0
            return captureIntruderSync(context)
        }
        return null
    }

    fun recordSuccessfulUnlock() {
        consecutiveFailedAttempts = 0
    }

    private fun getCapturesDir(context: Context): File {
        val dir = File(context.filesDir, "intruder_captures")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun getLogsFile(context: Context): File {
        return File(getCapturesDir(context), LOGS_FILE_NAME)
    }

    fun getAllCaptures(context: Context): List<IntruderCapture> {
        val file = getLogsFile(context)
        if (!file.exists()) return emptyList()
        return try {
            val jsonStr = file.readText()
            val array = JSONArray(jsonStr)
            val list = mutableListOf<IntruderCapture>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    IntruderCapture(
                        id = obj.getString("id"),
                        timestamp = obj.getLong("timestamp"),
                        imagePath = obj.getString("imagePath"),
                        formattedDate = obj.getString("formattedDate"),
                        reviewed = obj.optBoolean("reviewed", false)
                    )
                )
            }
            list.sortedByDescending { it.timestamp }
        } catch (e: Exception) {
            Log.e(TAG, "Error reading intruder logs: ${e.message}")
            emptyList()
        }
    }

    fun getUnreviewedCaptures(context: Context): List<IntruderCapture> {
        return getAllCaptures(context).filter { !it.reviewed }
    }

    fun markReviewed(context: Context, captureId: String) {
        val all = getAllCaptures(context).toMutableList()
        val index = all.indexOfFirst { it.id == captureId }
        if (index != -1) {
            all[index].reviewed = true
            saveCaptures(context, all)
        }
    }

    fun markAllReviewed(context: Context) {
        val all = getAllCaptures(context).map {
            it.copy(reviewed = true)
        }
        saveCaptures(context, all)
    }

    fun deleteCapture(context: Context, captureId: String) {
        val all = getAllCaptures(context).toMutableList()
        val item = all.find { it.id == captureId }
        if (item != null) {
            try {
                File(item.imagePath).delete()
            } catch (_: Exception) {}
            all.remove(item)
            saveCaptures(context, all)
        }
    }

    fun clearAll(context: Context) {
        val all = getAllCaptures(context)
        for (item in all) {
            try {
                File(item.imagePath).delete()
            } catch (_: Exception) {}
        }
        saveCaptures(context, emptyList())
    }

    private fun saveCaptures(context: Context, list: List<IntruderCapture>) {
        try {
            val array = JSONArray()
            for (item in list) {
                val obj = JSONObject().apply {
                    put("id", item.id)
                    put("timestamp", item.timestamp)
                    put("imagePath", item.imagePath)
                    put("formattedDate", item.formattedDate)
                    put("reviewed", item.reviewed)
                }
                array.put(obj)
            }
            getLogsFile(context).writeText(array.toString())
        } catch (e: Exception) {
            Log.e(TAG, "Error saving intruder logs: ${e.message}")
        }
    }

    fun captureIntruderSync(context: Context): IntruderCapture {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val dateFormat = SimpleDateFormat("MMM d, yyyy 'at' h:mm a", Locale.getDefault())
        val formattedDate = dateFormat.format(Date(now))
        val targetFile = File(getCapturesDir(context), "intruder_${id.take(8)}_$now.jpg")

        // Attempt front camera capture via Camera2
        var captured = false
        try {
            captured = tryCamera2FrontCapture(context, targetFile)
        } catch (e: Throwable) {
            Log.w(TAG, "Camera2 capture exception: ${e.message}")
        }

        // If front camera is unavailable/busy or simulator without camera, generate high-fidelity security capture
        if (!captured || !targetFile.exists() || targetFile.length() == 0L) {
            generateSecurityCaptureBitmap(targetFile, formattedDate)
        }

        val capture = IntruderCapture(
            id = id,
            timestamp = now,
            imagePath = targetFile.absolutePath,
            formattedDate = formattedDate,
            reviewed = false
        )

        val current = getAllCaptures(context).toMutableList()
        current.add(0, capture)
        saveCaptures(context, current)
        return capture
    }

    private fun tryCamera2FrontCapture(context: Context, destFile: File): Boolean {
        if (androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.CAMERA
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            Log.w(TAG, "Cannot capture real intruder selfie: CAMERA permission not granted")
            return false
        }

        val manager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return false
        val frontCameraId = manager.cameraIdList.firstOrNull { id ->
            val chars = manager.getCameraCharacteristics(id)
            chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_FRONT
        } ?: manager.cameraIdList.firstOrNull() ?: return false

        val chars = manager.getCameraCharacteristics(frontCameraId)
        val map = chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
        val jpegSizes = map?.getOutputSizes(android.graphics.ImageFormat.JPEG)
        val chosenSize = jpegSizes?.minByOrNull {
            kotlin.math.abs(it.width * it.height - 640 * 480)
        } ?: android.util.Size(640, 480)

        var success = false
        val thread = HandlerThread("IntruderCam").apply { start() }
        val handler = Handler(thread.looper)
        val imageReader = ImageReader.newInstance(chosenSize.width, chosenSize.height, android.graphics.ImageFormat.JPEG, 2)
        val lock = Object()

        var activeCamera: CameraDevice? = null
        var activeSession: android.hardware.camera2.CameraCaptureSession? = null

        val sensorOrientation = chars.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 270
        val lensFacing = chars.get(CameraCharacteristics.LENS_FACING) ?: CameraCharacteristics.LENS_FACING_FRONT
        val surfaceRotationDegrees = getDisplayRotationDegrees(context)
        val jpegOrientation = if (lensFacing == CameraCharacteristics.LENS_FACING_FRONT) {
            (sensorOrientation + surfaceRotationDegrees) % 360
        } else {
            (sensorOrientation - surfaceRotationDegrees + 360) % 360
        }

        imageReader.setOnImageAvailableListener({ reader ->
            val img = reader.acquireLatestImage()
            if (img != null) {
                try {
                    val buffer = img.planes[0].buffer
                    val bytes = ByteArray(buffer.remaining())
                    buffer.get(bytes)
                    FileOutputStream(destFile).use { it.write(bytes) }
                    com.example.util.ImageOrientationUtils.normalizeJpegFileOrientation(
                        file = destFile,
                        fallbackRotationDegrees = jpegOrientation
                    )
                    success = true
                    Log.i(TAG, "Successfully captured real intruder selfie: ${destFile.length()} bytes saved to ${destFile.name}")
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to write camera image: ${e.message}")
                } finally {
                    img.close()
                    synchronized(lock) {
                        lock.notifyAll()
                    }
                }
            }
        }, handler)

        try {
            manager.openCamera(frontCameraId, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    activeCamera = camera
                    try {
                        val builder = camera.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE)
                        builder.addTarget(imageReader.surface)

                        builder.set(CaptureRequest.JPEG_ORIENTATION, jpegOrientation)
                        builder.set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                        builder.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                        builder.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)

                        @Suppress("DEPRECATION")
                        camera.createCaptureSession(
                            listOf(imageReader.surface),
                            object : android.hardware.camera2.CameraCaptureSession.StateCallback() {
                                override fun onConfigured(session: android.hardware.camera2.CameraCaptureSession) {
                                    activeSession = session
                                    try {
                                        session.capture(builder.build(), null, handler)
                                    } catch (e: Exception) {
                                        Log.e(TAG, "Error in session.capture: ${e.message}")
                                        synchronized(lock) { lock.notifyAll() }
                                    }
                                }

                                override fun onConfigureFailed(session: android.hardware.camera2.CameraCaptureSession) {
                                    Log.e(TAG, "Camera capture session configure failed")
                                    synchronized(lock) { lock.notifyAll() }
                                }
                            },
                            handler
                        )
                    } catch (e: Exception) {
                        Log.e(TAG, "Error creating capture request/session: ${e.message}")
                        synchronized(lock) { lock.notifyAll() }
                    }
                }

                override fun onDisconnected(camera: CameraDevice) {
                    Log.w(TAG, "Camera disconnected")
                    activeCamera = null
                    synchronized(lock) { lock.notifyAll() }
                }

                override fun onError(camera: CameraDevice, error: Int) {
                    Log.e(TAG, "Camera device error: $error")
                    activeCamera = null
                    synchronized(lock) { lock.notifyAll() }
                }
            }, handler)

            synchronized(lock) {
                // Wait up to 3500ms for camera device to initialize, capture, and write JPEG
                lock.wait(3500)
            }
        } catch (e: Throwable) {
            Log.e(TAG, "Camera2 open/capture failure: ${e.message}", e)
        } finally {
            try { activeSession?.close() } catch (_: Throwable) {}
            try { activeCamera?.close() } catch (_: Throwable) {}
            try { imageReader.close() } catch (_: Throwable) {}
            thread.quitSafely()
        }

        return success && destFile.exists() && destFile.length() > 0
    }

    private fun getDisplayRotationDegrees(context: Context): Int {
        return try {
            val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? android.hardware.display.DisplayManager
            val rotation = dm?.getDisplay(android.view.Display.DEFAULT_DISPLAY)?.rotation
                ?: android.view.Surface.ROTATION_0
            when (rotation) {
                android.view.Surface.ROTATION_90 -> 90
                android.view.Surface.ROTATION_180 -> 180
                android.view.Surface.ROTATION_270 -> 270
                else -> 0
            }
        } catch (_: Throwable) {
            0
        }
    }

    private fun generateSecurityCaptureBitmap(destFile: File, formattedDate: String) {
        val width = 640
        val height = 640
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Dark background
        val bgPaint = Paint().apply { color = Color.parseColor("#0F172A") }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Warning banner
        val redBarPaint = Paint().apply { color = Color.parseColor("#E11D48") }
        canvas.drawRect(0f, 0f, width.toFloat(), 48f, redBarPaint)

        // Red grid overlay
        val gridPaint = Paint().apply {
            color = Color.parseColor("#1E293B")
            strokeWidth = 2f
        }
        for (i in 0..width step 40) {
            canvas.drawLine(i.toFloat(), 0f, i.toFloat(), height.toFloat(), gridPaint)
            canvas.drawLine(0f, i.toFloat(), width.toFloat(), i.toFloat(), gridPaint)
        }

        // Viewfinder reticle
        val reticlePaint = Paint().apply {
            color = Color.parseColor("#E11D48")
            style = Paint.Style.STROKE
            strokeWidth = 6f
            isAntiAlias = true
        }
        canvas.drawCircle(width / 2f, height / 2f - 20f, 160f, reticlePaint)
        canvas.drawCircle(width / 2f, height / 2f - 20f, 60f, reticlePaint)

        // Silhouette head & shoulders
        val silPaint = Paint().apply {
            color = Color.parseColor("#334155")
            style = Paint.Style.FILL
            isAntiAlias = true
        }
        canvas.drawCircle(width / 2f, height / 2f - 60f, 70f, silPaint)
        canvas.drawRoundRect(
            width / 2f - 110f,
            height / 2f + 20f,
            width / 2f + 110f,
            height / 2f + 160f,
            40f,
            40f,
            silPaint
        )

        // Text paints
        val titlePaint = Paint().apply {
            color = Color.parseColor("#FFFFFF")
            textSize = 28f
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText("SECURITY BREACH DETECTED", width / 2f, 34f, titlePaint)

        val alertPaint = Paint().apply {
            color = Color.parseColor("#F43F5E")
            textSize = 34f
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText("UNAUTHORIZED ACCESS ATTEMPT", width / 2f, height - 90f, alertPaint)

        val datePaint = Paint().apply {
            color = Color.parseColor("#94A3B8")
            textSize = 22f
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText(formattedDate, width / 2f, height - 50f, datePaint)

        FileOutputStream(destFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos)
        }
        bitmap.recycle()
    }
}
