package com.example.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import java.io.File
import java.io.FileOutputStream

/**
 * EXIF-aware bitmap decoding and orientation normalization utility.
 * Ensures gallery photos, thumbnails, and Camera2 intruder captures always render upright.
 */
object ImageOrientationUtils {

    /**
     * Reads the EXIF orientation tag from an image file.
     * Returns [ExifInterface.ORIENTATION_UNDEFINED] if unavailable or unreadable.
     */
    fun readExifOrientation(file: File): Int {
        return try {
            val exif = ExifInterface(file.absolutePath)
            exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_UNDEFINED
            )
        } catch (_: Throwable) {
            ExifInterface.ORIENTATION_UNDEFINED
        }
    }

    /**
     * Builds the [Matrix] needed to transform raw decoded pixels into upright display orientation
     * for a given EXIF orientation constant. Returns null if no transformation is required.
     */
    fun matrixForExifOrientation(orientation: Int): Matrix? {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return null
        }
        return matrix
    }

    /**
     * Decodes a [Bitmap] from [file], optionally downsampling to fit within [maxDimension],
     * and applies any EXIF orientation transform so the returned bitmap is physically upright.
     */
    fun decodeBitmapWithCorrectOrientation(
        file: File,
        maxDimension: Int? = null
    ): Bitmap? {
        if (!file.exists() || file.length() <= 0L) return null
        return try {
            val orientation = readExifOrientation(file)

            val rawBitmap = if (maxDimension != null && maxDimension > 0) {
                val boundsOpts = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
                BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
                val maxSide = maxOf(boundsOpts.outWidth, boundsOpts.outHeight).coerceAtLeast(1)
                var sampleSize = 1
                while (maxSide / sampleSize > maxDimension) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                }
                BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
            } else {
                BitmapFactory.decodeFile(file.absolutePath)
            } ?: return null

            val matrix = matrixForExifOrientation(orientation) ?: return rawBitmap
            val oriented = Bitmap.createBitmap(
                rawBitmap,
                0,
                0,
                rawBitmap.width,
                rawBitmap.height,
                matrix,
                true
            )
            if (oriented !== rawBitmap) {
                rawBitmap.recycle()
            }
            oriented
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Bakes EXIF orientation (or a fallback sensor rotation when a Camera2 HAL neither rotates
     * pixels nor writes EXIF orientation) directly into the JPEG pixels of [file] so every viewer
     * renders the image upright regardless of EXIF support.
     */
    fun normalizeJpegFileOrientation(
        file: File,
        fallbackRotationDegrees: Int = 0,
        quality: Int = 90
    ) {
        if (!file.exists() || file.length() <= 0L) return
        try {
            val orientation = readExifOrientation(file)
            val rawBitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return

            val exifMatrix = matrixForExifOrientation(orientation)
            val transformMatrix: Matrix? = when {
                exifMatrix != null -> exifMatrix
                // Some Camera2 HALs ignore JPEG_ORIENTATION and omit the EXIF tag,
                // delivering a landscape sensor frame even when portrait (90/270) was requested.
                (orientation == ExifInterface.ORIENTATION_UNDEFINED ||
                    orientation == ExifInterface.ORIENTATION_NORMAL) &&
                    fallbackRotationDegrees % 180 != 0 &&
                    rawBitmap.width > rawBitmap.height -> {
                    Matrix().apply { postRotate(fallbackRotationDegrees.toFloat()) }
                }
                else -> null
            }

            if (transformMatrix == null) {
                rawBitmap.recycle()
                return
            }

            val upright = Bitmap.createBitmap(
                rawBitmap,
                0,
                0,
                rawBitmap.width,
                rawBitmap.height,
                transformMatrix,
                true
            )
            if (upright !== rawBitmap) {
                rawBitmap.recycle()
            }

            val tempFile = File(file.parentFile, "${file.name}.rot_tmp")
            try {
                FileOutputStream(tempFile).use { fos ->
                    upright.compress(Bitmap.CompressFormat.JPEG, quality, fos)
                }
                if (tempFile.exists() && tempFile.length() > 0L) {
                    if (file.exists()) file.delete()
                    tempFile.renameTo(file)
                }
            } finally {
                if (tempFile.exists()) tempFile.delete()
                upright.recycle()
            }
        } catch (_: Throwable) {
            // Keep original captured file if normalization fails
        }
    }
}
