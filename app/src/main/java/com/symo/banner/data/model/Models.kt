package com.symo.banner.data.model

data class CropSettings(
    val topPercent: Float = 12f,
    val bottomPercent: Float = 8f,
    val leftPercent: Float = 3f,
    val rightPercent: Float = 3f
) {
    fun toNormalizedString(): String {
        return "${topPercent}_${bottomPercent}_${leftPercent}_${rightPercent}"
    }

    companion object {
        fun fromString(str: String): CropSettings {
            return try {
                val parts = str.split("_")
                CropSettings(
                    topPercent = parts[0].toFloat(),
                    bottomPercent = parts[1].toFloat(),
                    leftPercent = parts[2].toFloat(),
                    rightPercent = parts[3].toFloat()
                )
            } catch (e: Exception) {
                CropSettings()
            }
        }

        // Standard presets
        val DEFAULT = CropSettings(topPercent = 12f, bottomPercent = 8f, leftPercent = 3f, rightPercent = 3f)
        val COMPACT = CropSettings(topPercent = 8f, bottomPercent = 5f, leftPercent = 2f, rightPercent = 2f)
        val DEEP_HEADER = CropSettings(topPercent = 16f, bottomPercent = 10f, leftPercent = 4f, rightPercent = 4f)
    }
}

enum class ExportFormat(val extension: String, val mimeType: String) {
    PNG("png", "image/png"),
    JPG("jpg", "image/jpeg")
}

data class BannerConfig(
    val columns: Int = 2,
    val spacingDp: Int = 10,
    val outerMarginDp: Int = 14,
    val backgroundColorHex: String = "#FFFFFF",
    val exportFormat: ExportFormat = ExportFormat.PNG,
    val jpgQuality: Int = 92,
    val centerLastRow: Boolean = true
)

enum class TextOverlayMode(val label: String) {
    NONE("بدون نص"),
    UNIFIED_BANNER("نص موحد للبنر"),
    PER_IMAGE("نص لكل صورة")
}

enum class BannerTextPosition(val label: String) {
    BOTTOM_FOOTER("شريط سفلي"),
    TOP_HEADER("شريط علوي"),
    TOP_CORNER("شارة بالزاوية")
}

enum class PerImageTextPosition(val label: String) {
    BOTTOM_STRIP("شريط سفلي"),
    BOTTOM_BADGE("شارة سفلية"),
    TOP_BADGE("شارة علوية")
}

data class TextOverlayConfig(
    val mode: TextOverlayMode = TextOverlayMode.NONE,
    val unifiedText: String = "",
    val bannerPosition: BannerTextPosition = BannerTextPosition.BOTTOM_FOOTER,
    val perImagePosition: PerImageTextPosition = PerImageTextPosition.BOTTOM_STRIP,
    val badgeColorHex: String = "#18181B",
    val fontScale: Float = 1.0f,
    val isBold: Boolean = true,
    val badgePosX: Float = 0.5f,
    val badgePosY: Float = 0.90f,
    val perImageTexts: Map<String, String> = emptyMap()
)
