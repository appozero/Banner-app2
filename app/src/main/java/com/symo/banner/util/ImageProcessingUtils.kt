package com.symo.banner.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Color as AndroidColor
import android.graphics.Rect
import android.net.Uri
import android.util.Log
import com.symo.banner.data.model.CropSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.min

object ImageProcessingUtils {

    private const val TAG = "ImageProcessingUtils"

    /**
     * Parse hex color string safely with a fallback default.
     */
    fun parseColorSafe(hex: String, fallback: Int = AndroidColor.WHITE): Int =
        try {
            AndroidColor.parseColor(hex)
        } catch (e: Exception) {
            fallback
        }

    /**
     * Pure function to compute pixel crop rectangle from percentage-based crop settings.
     */
    private fun computeCropRect(width: Int, height: Int, cropSettings: CropSettings): Rect {
        val left = (width * (cropSettings.leftPercent / 100f)).toInt().coerceIn(0, width - 1)
        val top = (height * (cropSettings.topPercent / 100f)).toInt().coerceIn(0, height - 1)
        val right = (width * (1f - cropSettings.rightPercent / 100f)).toInt().coerceIn(left + 1, width)
        val bottom = (height * (1f - cropSettings.bottomPercent / 100f)).toInt().coerceIn(top + 1, height)
        return Rect(left, top, right, bottom)
    }

    /**
     * Copy an image from a Content URI to persistent internal app storage.
     * Returns the absolute path of the saved file.
     */
    suspend fun persistImageUri(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        val projectsDir = File(context.filesDir, "project_images").apply {
            if (!exists()) mkdirs()
        }
        val outputFile = File(projectsDir, "img_${UUID.randomUUID()}.jpg")
        
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(outputFile).use { output ->
                input.copyTo(output)
            }
        }
        outputFile.absolutePath
    }

    /**
     * Read image dimensions without allocating memory for the full bitmap pixels.
     */
    fun getImageDimensions(path: String): Pair<Int, Int> {
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeFile(path, options)
        return Pair(options.outWidth, options.outHeight)
    }

    /**
     * Decode a downsampled Bitmap suitable for fast UI preview.
     */
    suspend fun decodeSampledBitmap(path: String, maxDimension: Int = 1024): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeFile(path, options)
            
            val (width, height) = Pair(options.outWidth, options.outHeight)
            if (width <= 0 || height <= 0) return@withContext null

            var sampleSize = 1
            val maxSide = max(width, height)
            while (maxSide / (sampleSize * 2) >= maxDimension) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(path, decodeOptions)
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to decode sampled bitmap from path: $path", e)
            null
        }
    }

    /**
     * Efficiently crop an image file by percentages using BitmapRegionDecoder.
     * This avoids decoding full uncropped pixels if not needed.
     */
    suspend fun decodeAndCrop(
        path: String,
        cropSettings: CropSettings,
        maxDimension: Int? = null
    ): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val dimensions = getImageDimensions(path)
            val origWidth = dimensions.first
            val origHeight = dimensions.second
            if (origWidth <= 0 || origHeight <= 0) return@withContext null

            val cropRect = computeCropRect(origWidth, origHeight, cropSettings)
            val rectWidth = cropRect.width()
            val rectHeight = cropRect.height()

            var sampleSize = 1
            if (maxDimension != null) {
                val maxSide = max(rectWidth, rectHeight)
                while (maxSide / (sampleSize * 2) >= maxDimension) {
                    sampleSize *= 2
                }
            }

            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }

            val decoder = BitmapRegionDecoder.newInstance(path, false)
            val cropped = decoder.decodeRegion(cropRect, options)
            decoder.recycle()
            cropped
        } catch (e: Throwable) {
            Log.e(TAG, "BitmapRegionDecoder failed for path: $path, trying fallback", e)
            // Fallback: decode sampled and crop in-memory
            val sampled = decodeSampledBitmap(path, maxDimension ?: 1024) ?: return@withContext null
            cropBitmapInPlace(sampled, cropSettings)
        }
    }

    /**
     * In-memory crop helper on an already loaded Bitmap.
     */
    fun cropBitmapInPlace(source: Bitmap, cropSettings: CropSettings): Bitmap {
        val cropRect = computeCropRect(source.width, source.height, cropSettings)
        val width = max(1, cropRect.width())
        val height = max(1, cropRect.height())
        return Bitmap.createBitmap(source, cropRect.left, cropRect.top, width, height)
    }

    /**
     * Delete files no longer used
     */
    suspend fun deleteFile(path: String) = withContext(Dispatchers.IO) {
        try {
            val file = File(path)
            if (file.exists()) file.delete()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to delete file at path: $path", e)
        }
    }
}
