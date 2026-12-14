package com.symo.banner.data.repository

import android.content.Context
import android.graphics.Bitmap
import com.symo.banner.data.AppDatabase
import com.symo.banner.data.entity.BannerProjectEntity
import com.symo.banner.data.entity.CropPresetEntity
import com.symo.banner.data.model.CropSettings
import com.symo.banner.data.model.TextOverlayConfig
import com.symo.banner.util.ImageProcessingUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class BannerRepository(private val db: AppDatabase, private val context: Context) {

    val allProjects: Flow<List<BannerProjectEntity>> = db.projectDao().getAllProjects()
    val allPresets: Flow<List<CropPresetEntity>> = db.cropPresetDao().getAllPresets()

    suspend fun isImagePathInUse(path: String, excludeProjectId: Long? = null): Boolean = withContext(Dispatchers.IO) {
        val projects = db.projectDao().getAllProjects().first()
        projects.any { project ->
            if (excludeProjectId != null && project.id == excludeProjectId) {
                false
            } else {
                val paths = project.imagePathsJson
                    .split(",")
                    .map { it.substringBefore("|").trim() }
                    .filter { it.isNotBlank() }
                paths.contains(path)
            }
        }
    }

    suspend fun getDefaultCropSettings(): CropSettings = withContext(Dispatchers.IO) {
        val preset = db.cropPresetDao().getDefaultPreset()
        if (preset != null) {
            CropSettings(
                topPercent = preset.cropTop,
                bottomPercent = preset.cropBottom,
                leftPercent = preset.cropLeft,
                rightPercent = preset.cropRight
            )
        } else {
            CropSettings.DEFAULT
        }
    }

    suspend fun saveNamedCropPreset(
        name: String,
        cropSettings: CropSettings,
        setAsDefault: Boolean = false
    ): Long = withContext(Dispatchers.IO) {
        if (setAsDefault) {
            db.cropPresetDao().clearDefaultFlags()
        }
        db.cropPresetDao().insertPreset(
            CropPresetEntity(
                name = name,
                isDefault = setAsDefault,
                cropTop = cropSettings.topPercent,
                cropBottom = cropSettings.bottomPercent,
                cropLeft = cropSettings.leftPercent,
                cropRight = cropSettings.rightPercent
            )
        )
    }

    suspend fun deletePreset(preset: CropPresetEntity) = withContext(Dispatchers.IO) {
        db.cropPresetDao().deletePreset(preset)
    }

    suspend fun saveDefaultCropSettings(cropSettings: CropSettings, name: String = "الإعداد الافتراضي") = withContext(Dispatchers.IO) {
        db.cropPresetDao().clearDefaultFlags()
        db.cropPresetDao().insertPreset(
            CropPresetEntity(
                name = name,
                isDefault = true,
                cropTop = cropSettings.topPercent,
                cropBottom = cropSettings.bottomPercent,
                cropLeft = cropSettings.leftPercent,
                cropRight = cropSettings.rightPercent
            )
        )
    }

    suspend fun saveProject(
        name: String,
        imagePaths: List<String>,
        cropSettings: CropSettings,
        perImageCropSettings: Map<String, CropSettings> = emptyMap(),
        columns: Int,
        spacingDp: Int,
        outerMarginDp: Int,
        backgroundColorHex: String,
        exportFormat: String,
        jpgQuality: Int,
        centerLastRow: Boolean = true,
        textOverlayConfig: TextOverlayConfig = TextOverlayConfig(),
        thumbnailBitmap: Bitmap?
    ): Long = withContext(Dispatchers.IO) {
        var thumbPath: String? = null
        if (thumbnailBitmap != null) {
            val thumbDir = File(context.filesDir, "thumbnails").apply { if (!exists()) mkdirs() }
            val thumbFile = File(thumbDir, "thumb_${UUID.randomUUID()}.jpg")
            FileOutputStream(thumbFile).use { out ->
                thumbnailBitmap.compress(Bitmap.CompressFormat.JPEG, 80, out)
            }
            thumbPath = thumbFile.absolutePath
        }

        val serializedPaths = imagePaths.joinToString(",") { path ->
            val customCrop = perImageCropSettings[path]
            if (customCrop != null) {
                "$path|${customCrop.toNormalizedString()}"
            } else {
                path
            }
        }

        val textsJsonObj = JSONObject().apply {
            textOverlayConfig.perImageTexts.forEach { (path, text) ->
                if (text.isNotBlank()) {
                    put(path, text)
                }
            }
        }

        val entity = BannerProjectEntity(
            name = name,
            createdAt = System.currentTimeMillis(),
            imagePathsJson = serializedPaths,
            cropTop = cropSettings.topPercent,
            cropBottom = cropSettings.bottomPercent,
            cropLeft = cropSettings.leftPercent,
            cropRight = cropSettings.rightPercent,
            columns = columns,
            spacingDp = spacingDp,
            outerMarginDp = outerMarginDp,
            backgroundColorHex = backgroundColorHex,
            exportFormat = exportFormat,
            jpgQuality = jpgQuality,
            thumbnailPath = thumbPath,
            imageCount = imagePaths.size,
            centerLastRow = centerLastRow,
            textOverlayMode = textOverlayConfig.mode.name,
            unifiedText = textOverlayConfig.unifiedText,
            bannerTextPosition = textOverlayConfig.bannerPosition.name,
            perImageTextPosition = textOverlayConfig.perImagePosition.name,
            textBadgeColorHex = textOverlayConfig.badgeColorHex,
            textScale = textOverlayConfig.fontScale,
            isTextBold = textOverlayConfig.isBold,
            badgePosX = textOverlayConfig.badgePosX,
            badgePosY = textOverlayConfig.badgePosY,
            perImageTextsJson = textsJsonObj.toString()
        )
        db.projectDao().insertProject(entity)
    }

    suspend fun deleteProject(project: BannerProjectEntity) = withContext(Dispatchers.IO) {
        project.thumbnailPath?.let { File(it).delete() }
        db.projectDao().deleteProject(project)

        val deletedPaths = project.imagePathsJson
            .split(",")
            .map { it.substringBefore("|").trim() }
            .filter { it.isNotBlank() }
        val remainingProjects = db.projectDao().getAllProjects().first()
        val allRemainingPaths = remainingProjects
            .flatMap {
                it.imagePathsJson
                    .split(",")
                    .map { p -> p.substringBefore("|").trim() }
                    .filter { p -> p.isNotBlank() }
            }
            .toSet()

        for (path in deletedPaths) {
            if (!allRemainingPaths.contains(path)) {
                ImageProcessingUtils.deleteFile(path)
            }
        }
    }
}
