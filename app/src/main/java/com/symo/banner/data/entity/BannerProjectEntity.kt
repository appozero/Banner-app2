package com.symo.banner.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "banner_projects")
data class BannerProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    val imagePathsJson: String, // Comma or newline separated image local file paths
    val cropTop: Float,
    val cropBottom: Float,
    val cropLeft: Float,
    val cropRight: Float,
    val columns: Int = 2,
    val spacingDp: Int = 10,
    val outerMarginDp: Int = 14,
    val backgroundColorHex: String = "#FFFFFF",
    val exportFormat: String = "PNG",
    val jpgQuality: Int = 92,
    val thumbnailPath: String? = null,
    val imageCount: Int = 0,
    val centerLastRow: Boolean = true,
    val textOverlayMode: String = "NONE",
    val unifiedText: String = "",
    val bannerTextPosition: String = "BOTTOM_FOOTER",
    val perImageTextPosition: String = "BOTTOM_STRIP",
    val textBadgeColorHex: String = "#18181B",
    val textScale: Float = 1.0f,
    val isTextBold: Boolean = true,
    val badgePosX: Float = 0.5f,
    val badgePosY: Float = 0.90f,
    val perImageTextsJson: String = ""
)
