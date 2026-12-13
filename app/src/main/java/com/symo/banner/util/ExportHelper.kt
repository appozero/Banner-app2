package com.symo.banner.util

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.symo.banner.data.model.ExportFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object ExportHelper {

    private const val TAG = "ExportHelper"

    fun needsWriteExternalStoragePermission(sdkInt: Int = Build.VERSION.SDK_INT): Boolean {
        return sdkInt < Build.VERSION_CODES.Q
    }

    fun hasWriteExternalStoragePermission(
        context: Context,
        sdkInt: Int = Build.VERSION.SDK_INT
    ): Boolean {
        if (!needsWriteExternalStoragePermission(sdkInt)) {
            return true
        }
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun saveBitmapToGallery(
        context: Context,
        bitmap: Bitmap,
        format: ExportFormat,
        quality: Int = 92,
        baseName: String = "Banner",
        sdkInt: Int = Build.VERSION.SDK_INT
    ): Uri? = withContext(Dispatchers.IO) {
        val fileName = "${baseName}_${System.currentTimeMillis()}.${format.extension}"
        val compressFormat = if (format == ExportFormat.PNG) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG

        try {
            if (sdkInt >= Build.VERSION_CODES.Q) {
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, format.mimeType)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/StoreBanners")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }

                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                if (uri != null) {
                    val written = context.contentResolver.openOutputStream(uri)?.use { stream ->
                        bitmap.compress(compressFormat, quality, stream)
                    } ?: false
                    if (written) {
                        contentValues.clear()
                        contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                        context.contentResolver.update(uri, contentValues, null, null)
                        return@withContext uri
                    } else {
                        context.contentResolver.delete(uri, null, null)
                    }
                }
            } else {
                if (!hasWriteExternalStoragePermission(context, sdkInt)) {
                    Log.w(TAG, "WRITE_EXTERNAL_STORAGE permission not granted on API $sdkInt")
                    return@withContext null
                }
                @Suppress("DEPRECATION")
                val picturesRoot = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                val imagesDir = File(picturesRoot, "StoreBanners").apply {
                    if (!exists()) mkdirs()
                }
                val imageFile = File(imagesDir, fileName)
                FileOutputStream(imageFile).use { stream ->
                    bitmap.compress(compressFormat, quality, stream)
                }
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(imageFile.absolutePath),
                    arrayOf(format.mimeType),
                    null
                )
                return@withContext Uri.fromFile(imageFile)
            }
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to save bitmap to gallery", e)
        }
        null
    }

    suspend fun prepareShareIntent(
        context: Context,
        bitmap: Bitmap,
        format: ExportFormat,
        quality: Int = 92
    ): Intent? = withContext(Dispatchers.IO) {
        try {
            val cachePath = File(context.cacheDir, "shared_banners").apply {
                if (!exists()) mkdirs()
            }
            val file = File(cachePath, "shared_banner_${System.currentTimeMillis()}.${format.extension}")
            val compressFormat = if (format == ExportFormat.PNG) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG

            FileOutputStream(file).use { stream ->
                bitmap.compress(compressFormat, quality, stream)
            }

            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = format.mimeType
                putExtra(Intent.EXTRA_STREAM, contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            Intent.createChooser(shareIntent, "مشاركة البنر")
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to prepare share intent", e)
            null
        }
    }
}
