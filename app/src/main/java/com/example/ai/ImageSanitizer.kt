package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Log
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max

private const val TAG = "ImageSanitizer"
private const val MAX_DIMENSION_PX = 1600
private const val MAX_PAYLOAD_BYTES = 18 * 1024 * 1024

/**
 * Decodes an image into a clean Bitmap stripped of ALL EXIF/GPS/device metadata,
 * applies display orientation, downscales safely below 20 MB, and deletes any
 * temporary capture files immediately after use.
 */
object ImageSanitizer {

    fun decodeAndStripMetadata(context: Context, uri: Uri): Bitmap {
        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, boundsOpts)
        }

        val maxSide = max(boundsOpts.outWidth, boundsOpts.outHeight).coerceAtLeast(1)
        var sampleSize = 1
        while (maxSide / sampleSize > MAX_DIMENSION_PX * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val rawBitmap = context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, decodeOpts)
        } ?: throw IllegalStateException("Impossible de lire l’image sélectionnée.")

        val rotated = rotateIfNeeded(rawBitmap, orientation)
        val scaled = scaleDownIfNeeded(rotated, MAX_DIMENSION_PX)

        // Re-encode into a fresh JPEG stream to guarantee zero embedded EXIF/XMP/IPTC metadata.
        val out = ByteArrayOutputStream()
        var quality = 86
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        while (out.size() > MAX_PAYLOAD_BYTES && quality > 45) {
            out.reset()
            quality -= 15
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        }
        val cleanBytes = out.toByteArray()
        val cleanBitmap = BitmapFactory.decodeByteArray(cleanBytes, 0, cleanBytes.size)
            ?: throw IllegalStateException("Échec du nettoyage de l’image.")

        if (rawBitmap !== rotated && rawBitmap !== cleanBitmap) rawBitmap.recycle()
        if (rotated !== scaled && rotated !== cleanBitmap) rotated.recycle()
        if (scaled !== cleanBitmap) scaled.recycle()

        return cleanBitmap
    }

    private fun rotateIfNeeded(bitmap: Bitmap, orientation: Int): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bitmap
        }
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val maxSide = max(bitmap.width, bitmap.height)
        if (maxSide <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / maxSide.toFloat()
        val newW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val newH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    fun createTempCaptureFile(context: Context): File {
        val dir = File(context.cacheDir, "scan_tmp").apply { if (!exists()) mkdirs() }
        return File(dir, "capture_${System.currentTimeMillis()}.jpg")
    }

    fun deleteTempFileSafely(file: File?) {
        if (file == null) return
        try {
            if (file.exists()) {
                val deleted = file.delete()
                Log.d(TAG, "Temporary scan photo deleted=$deleted")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not delete temp scan file", e)
        }
    }

    fun purgeAllTempScans(context: Context) {
        runCatching {
            val dir = File(context.cacheDir, "scan_tmp")
            if (dir.exists()) {
                dir.listFiles()?.forEach { it.delete() }
            }
        }
    }
}
