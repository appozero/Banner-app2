package com.symo.banner.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Log
import androidx.core.graphics.ColorUtils
import com.symo.banner.data.model.BannerTextPosition
import com.symo.banner.data.model.CropSettings
import com.symo.banner.data.model.PerImageTextPosition
import com.symo.banner.data.model.TextOverlayConfig
import com.symo.banner.data.model.TextOverlayMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object BannerComposerEngine {

    private const val TAG = "BannerComposerEngine"

    data class CompositionConfig(
        val columns: Int = 2,
        val spacingPx: Int = 24,
        val outerMarginPx: Int = 32,
        val backgroundColor: Int = Color.WHITE,
        val isPreview: Boolean = false,
        val maxCanvasWidth: Int = 1800,
        val centerLastRow: Boolean = true,
        val textOverlayConfig: TextOverlayConfig = TextOverlayConfig()
    )

    data class CellBounds(
        val index: Int,
        val left: Int,
        val top: Int,
        val right: Int,
        val bottom: Int,
        val imageBottom: Int = bottom
    )

    data class BadgeBounds(
        val index: Int,
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float
    )

    data class BannerLayoutGeometry(
        val width: Int,
        val height: Int,
        val cells: List<CellBounds>,
        val badges: List<BadgeBounds> = emptyList()
    )

    data class BannerRenderResult(
        val bitmap: Bitmap,
        val geometry: BannerLayoutGeometry
    )

    /**
     * Generate the assembled banner bitmap AND its exact cell & badge geometry
     * (used for preview-only index badges, tap hit-testing, and long-press badge dragging).
     */
    suspend fun createBannerWithGeometry(
        imagePaths: List<String>,
        cropSettings: CropSettings,
        config: CompositionConfig,
        perImageCropSettings: Map<String, CropSettings> = emptyMap()
    ): BannerRenderResult? = withContext(Dispatchers.Default) {
        if (imagePaths.isEmpty()) return@withContext null

        try {
            val numImages = imagePaths.size
            val columns = config.columns.coerceIn(1, 5)
            val rows = ceil(numImages.toDouble() / columns).toInt()

            // 1. Determine base aspect ratio of cropped screenshots from the first image
            val firstPath = imagePaths.first()
            val firstCrop = perImageCropSettings[firstPath] ?: cropSettings
            val firstDimensions = ImageProcessingUtils.getImageDimensions(firstPath)
            val origW = if (firstDimensions.first > 0) firstDimensions.first else 1080
            val origH = if (firstDimensions.second > 0) firstDimensions.second else 1920

            val croppedOrigW = (origW * (1f - (firstCrop.leftPercent + firstCrop.rightPercent) / 100f)).coerceAtLeast(100f)
            val croppedOrigH = (origH * (1f - (firstCrop.topPercent + firstCrop.bottomPercent) / 100f)).coerceAtLeast(100f)
            val aspectRatio = croppedOrigH / croppedOrigW // height / width

            // 2. Determine cell width based on preview or full export mode
            val cellWidth: Int = if (config.isPreview) {
                val availableW = config.maxCanvasWidth - (2 * config.outerMarginPx) - ((columns - 1) * config.spacingPx)
                (availableW / columns).coerceAtLeast(120)
            } else {
                min(croppedOrigW.toInt(), 1440)
            }

            val cellImageHeight = (cellWidth * aspectRatio).toInt().coerceAtLeast(80)
            val gridInnerWidth = (columns * cellWidth) + ((columns - 1) * config.spacingPx)
            val totalWidth = (2 * config.outerMarginPx) + gridInnerWidth
            val safeWidth = min(totalWidth, 8192)

            // 3. Measure unified banner header/footer bar if active (sleek fixed padding & controlled height)
            val textConfig = config.textOverlayConfig
            val unifiedText = textConfig.unifiedText.trim()
            val hasUnifiedBarText = textConfig.mode == TextOverlayMode.UNIFIED_BANNER && unifiedText.isNotEmpty()
            val textScale = textConfig.fontScale.coerceIn(0.6f, 2.2f)
            val isBold = textConfig.isBold

            var topBarHeight = 0
            var bottomBarHeight = 0
            var unifiedLayout: StaticLayout? = null

            if (hasUnifiedBarText &&
                (textConfig.bannerPosition == BannerTextPosition.TOP_HEADER ||
                    textConfig.bannerPosition == BannerTextPosition.BOTTOM_FOOTER ||
                    textConfig.bannerPosition == BannerTextPosition.TOP_CORNER)
            ) {
                val badgeColor = ImageProcessingUtils.parseColorSafe(textConfig.badgeColorHex, Color.parseColor("#18181B"))
                val txtColor = if (isColorLight(badgeColor)) Color.parseColor("#09090B") else Color.WHITE

                // Controlled padding & height so enlarging text doesn't balloon the entire banner strip
                val vPad = (safeWidth * 0.018f).toInt().coerceIn(12, 34)
                val maxBarHeight = (safeWidth * 0.145f).toInt().coerceAtLeast(72)
                val availTextWidth = (safeWidth - (2 * config.outerMarginPx).coerceAtLeast(48)).coerceAtLeast(120)

                var textSizePx = (safeWidth * (0.030f + textScale * 0.020f)).coerceIn(20f, safeWidth * 0.088f)
                val minTextSizePx = 20f

                var layout: StaticLayout
                while (true) {
                    val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = txtColor
                        textSize = textSizePx
                        typeface = resolveTypeface(isBold)
                        isFakeBoldText = isBold
                    }
                    layout = StaticLayout.Builder
                        .obtain(unifiedText, 0, unifiedText.length, tp, availTextWidth)
                        .setAlignment(Layout.Alignment.ALIGN_CENTER)
                        .setLineSpacing(0f, 1.08f)
                        .setMaxLines(2)
                        .build()

                    if (layout.height + (2 * vPad) <= maxBarHeight || textSizePx <= minTextSizePx) {
                        break
                    }
                    textSizePx = max(minTextSizePx, textSizePx * 0.9f)
                }

                val barHeight = (layout.height + (2 * vPad)).coerceAtMost(maxBarHeight)
                if (textConfig.bannerPosition == BannerTextPosition.TOP_HEADER) {
                    topBarHeight = barHeight
                } else {
                    bottomBarHeight = barHeight
                }
                unifiedLayout = layout
            }

            // 4. Reserve dedicated space below each image when PER_IMAGE + BOTTOM_STRIP is active
            val isPerImageBottomStrip =
                textConfig.mode == TextOverlayMode.PER_IMAGE &&
                    textConfig.perImagePosition == PerImageTextPosition.BOTTOM_STRIP
            val hasAnyPerImageText = imagePaths.any { !textConfig.perImageTexts[it].isNullOrBlank() }

            val perImageBottomStripH = if (isPerImageBottomStrip && hasAnyPerImageText) {
                val perImageBaseTextSize = (cellWidth * 0.088f * textScale).coerceIn(16f, 220f)
                val probePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = perImageBaseTextSize
                    typeface = resolveTypeface(isBold)
                    isFakeBoldText = isBold
                }
                val fm = probePaint.fontMetrics
                val textH = (fm.descent - fm.ascent).coerceAtLeast(perImageBaseTextSize)
                val stripVPad = (cellWidth * 0.028f).coerceAtLeast(8f)
                (textH + 2f * stripVPad).roundToInt().coerceAtLeast(36)
            } else {
                0
            }

            val cellTotalHeight = cellImageHeight + perImageBottomStripH
            val gridTotalHeight = (2 * config.outerMarginPx) + (rows * cellTotalHeight) + ((rows - 1) * config.spacingPx)
            val totalHeight = topBarHeight + gridTotalHeight + bottomBarHeight
            val safeHeight = min(totalHeight, 16384)

            val bannerBitmap = Bitmap.createBitmap(safeWidth, safeHeight, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bannerBitmap)
            canvas.drawColor(config.backgroundColor)

            val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val cells = ArrayList<CellBounds>(numImages)
            val badges = ArrayList<BadgeBounds>(numImages)

            // 5. Render each cropped screenshot into its grid cell (with centered incomplete last row)
            for (index in 0 until numImages) {
                val path = imagePaths[index]
                val itemCrop = perImageCropSettings[path] ?: cropSettings
                val row = index / columns
                val col = index % columns

                val itemsInThisRow = if (row == rows - 1) {
                    numImages - (row * columns)
                } else {
                    columns
                }

                val rowInnerWidth = (itemsInThisRow * cellWidth) + ((itemsInThisRow - 1) * config.spacingPx)
                val rowCenterOffsetX = if (config.centerLastRow && itemsInThisRow < columns) {
                    (gridInnerWidth - rowInnerWidth) / 2
                } else {
                    0
                }

                val x = config.outerMarginPx + rowCenterOffsetX + col * (cellWidth + config.spacingPx)
                val y = topBarHeight + config.outerMarginPx + row * (cellTotalHeight + config.spacingPx)

                val imageDestRect = Rect(x, y, x + cellWidth, y + cellImageHeight)
                val totalCellRect = Rect(x, y, x + cellWidth, y + cellTotalHeight)
                cells.add(
                    CellBounds(
                        index = index,
                        left = x,
                        top = y,
                        right = x + cellWidth,
                        bottom = y + cellTotalHeight,
                        imageBottom = y + cellImageHeight
                    )
                )

                val tileBitmap = ImageProcessingUtils.decodeAndCrop(
                    path = path,
                    cropSettings = itemCrop,
                    maxDimension = if (config.isPreview) cellWidth * 2 else null
                )

                if (tileBitmap != null) {
                    val srcRect = Rect(0, 0, tileBitmap.width, tileBitmap.height)
                    canvas.drawBitmap(tileBitmap, srcRect, imageDestRect, bitmapPaint)
                    tileBitmap.recycle()
                }

                // Draw per-image text overlay if configured
                if (textConfig.mode == TextOverlayMode.PER_IMAGE) {
                    val itemText = textConfig.perImageTexts[path]?.trim().orEmpty()
                    if (itemText.isNotEmpty()) {
                        val badgeRect = drawPerImageTextOverlay(
                            canvas = canvas,
                            imageRect = imageDestRect,
                            stripRect = Rect(x, y + cellImageHeight, x + cellWidth, y + cellTotalHeight),
                            text = itemText,
                            position = textConfig.perImagePosition,
                            badgeColorHex = textConfig.badgeColorHex,
                            fontScale = textScale,
                            isBold = isBold,
                            badgePosX = textConfig.badgePosX,
                            badgePosY = textConfig.badgePosY
                        )
                        if (badgeRect != null) {
                            badges.add(
                                BadgeBounds(
                                    index = index,
                                    left = badgeRect.left,
                                    top = badgeRect.top,
                                    right = badgeRect.right,
                                    bottom = badgeRect.bottom
                                )
                            )
                        }
                    }
                }
            }

            // 6. Draw Unified Banner Text (Header / Footer strip)
            if (hasUnifiedBarText) {
                val badgeColor = ImageProcessingUtils.parseColorSafe(textConfig.badgeColorHex, Color.parseColor("#18181B"))
                when (textConfig.bannerPosition) {
                    BannerTextPosition.TOP_HEADER -> {
                        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeColor }
                        canvas.drawRect(0f, 0f, safeWidth.toFloat(), topBarHeight.toFloat(), barPaint)
                        unifiedLayout?.let { layout ->
                            val textX = (safeWidth - layout.width) / 2f
                            val textY = (topBarHeight - layout.height) / 2f
                            canvas.save()
                            canvas.translate(textX, textY)
                            layout.draw(canvas)
                            canvas.restore()
                        }
                    }

                    BannerTextPosition.BOTTOM_FOOTER,
                    BannerTextPosition.TOP_CORNER -> {
                        val barTop = (safeHeight - bottomBarHeight).toFloat()
                        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeColor }
                        canvas.drawRect(0f, barTop, safeWidth.toFloat(), safeHeight.toFloat(), barPaint)
                        unifiedLayout?.let { layout ->
                            val textX = (safeWidth - layout.width) / 2f
                            val textY = barTop + (bottomBarHeight - layout.height) / 2f
                            canvas.save()
                            canvas.translate(textX, textY)
                            layout.draw(canvas)
                            canvas.restore()
                        }
                    }
                }
            }

            BannerRenderResult(
                bitmap = bannerBitmap,
                geometry = BannerLayoutGeometry(
                    width = safeWidth,
                    height = safeHeight,
                    cells = cells,
                    badges = badges
                )
            )
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to compose banner bitmap", e)
            null
        }
    }

    /**
     * Convenience wrapper returning just the Bitmap (used for full-res export & sharing).
     */
    suspend fun createBanner(
        imagePaths: List<String>,
        cropSettings: CropSettings,
        config: CompositionConfig,
        perImageCropSettings: Map<String, CropSettings> = emptyMap()
    ): Bitmap? {
        return createBannerWithGeometry(imagePaths, cropSettings, config, perImageCropSettings)?.bitmap
    }

    private fun drawPerImageTextOverlay(
        canvas: Canvas,
        imageRect: Rect,
        stripRect: Rect,
        text: String,
        position: PerImageTextPosition,
        badgeColorHex: String,
        fontScale: Float,
        isBold: Boolean,
        badgePosX: Float,
        badgePosY: Float
    ): RectF? {
        val cellW = imageRect.width().toFloat()
        val cellH = imageRect.height().toFloat()
        if (cellW <= 0f || cellH <= 0f) return null

        val badgeColor = ImageProcessingUtils.parseColorSafe(badgeColorHex, Color.parseColor("#18181B"))
        val txtColor = if (isColorLight(badgeColor)) Color.parseColor("#09090B") else Color.WHITE
        val baseTextSize = (cellW * 0.088f * fontScale).coerceIn(16f, 220f)

        return when (position) {
            PerImageTextPosition.BOTTOM_STRIP -> {
                val stripH = stripRect.height().toFloat()
                if (stripH <= 0f) return null

                val hPad = (cellW * 0.05f).coerceAtLeast(10f)
                val maxTextW = (cellW - 2f * hPad).coerceAtLeast(40f)
                val paint = fittedTextPaint(text, baseTextSize, maxTextW, txtColor, isBold)
                val fm = paint.fontMetrics

                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = badgeColor
                }
                canvas.drawRect(
                    stripRect.left.toFloat(),
                    stripRect.top.toFloat(),
                    stripRect.right.toFloat(),
                    stripRect.bottom.toFloat(),
                    bgPaint
                )

                paint.textAlign = Paint.Align.CENTER
                val centerX = stripRect.left + cellW / 2f
                val baselineY = stripRect.top + (stripH / 2f) - ((fm.ascent + fm.descent) / 2f)
                canvas.drawText(text, centerX, baselineY, paint)
                null
            }

            PerImageTextPosition.BOTTOM_BADGE,
            PerImageTextPosition.TOP_BADGE -> {
                val margin = (cellW * 0.045f).coerceAtLeast(8f)
                val maxPillW = (cellW - 2f * margin).coerceAtLeast(48f)
                drawDraggableFloatingPill(
                    canvas = canvas,
                    boundsRect = imageRect,
                    text = text,
                    posX = badgePosX.coerceIn(0f, 1f),
                    posY = badgePosY.coerceIn(0f, 1f),
                    margin = margin,
                    maxPillWidth = maxPillW,
                    baseTextSize = baseTextSize,
                    badgeColor = badgeColor,
                    textColor = txtColor,
                    isBold = isBold
                )
            }
        }
    }

    private fun drawDraggableFloatingPill(
        canvas: Canvas,
        boundsRect: Rect,
        text: String,
        posX: Float,
        posY: Float,
        margin: Float,
        maxPillWidth: Float,
        baseTextSize: Float,
        badgeColor: Int,
        textColor: Int,
        isBold: Boolean
    ): RectF {
        val hPad = (baseTextSize * 0.78f).coerceAtLeast(14f)
        val availTextW = (maxPillWidth - 2f * hPad).coerceAtLeast(40f)
        val paint = fittedTextPaint(text, baseTextSize, availTextW, textColor, isBold)
        val measuredW = paint.measureText(text)
        val fm = paint.fontMetrics
        val textH = fm.descent - fm.ascent

        val actualHPad = (paint.textSize * 0.78f).coerceAtLeast(12f)
        val vPad = (paint.textSize * 0.40f).coerceAtLeast(8f)
        val pillW = min(maxPillWidth, measuredW + 2f * actualHPad)
        val pillH = min((boundsRect.height() - 2f * margin).coerceAtLeast(24f), textH + 2f * vPad)

        val minLeft = boundsRect.left + margin
        val maxLeft = (boundsRect.right - margin - pillW).coerceAtLeast(minLeft)
        val minTop = boundsRect.top + margin
        val maxTop = (boundsRect.bottom - margin - pillH).coerceAtLeast(minTop)

        val left = minLeft + posX.coerceIn(0f, 1f) * (maxLeft - minLeft)
        val top = minTop + posY.coerceIn(0f, 1f) * (maxTop - minTop)

        val rect = RectF(left, top, left + pillW, top + pillH)
        val radius = pillH / 2f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = badgeColor
            setShadowLayer(
                (pillH * 0.18f).coerceIn(4f, 18f),
                0f,
                (pillH * 0.08f).coerceIn(2f, 8f),
                Color.argb(75, 0, 0, 0)
            )
        }
        canvas.drawRoundRect(rect, radius, radius, bgPaint)

        // Subtle crisp border if pill is light-colored
        if (isColorLight(badgeColor)) {
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (pillH * 0.04f).coerceIn(1.5f, 4f)
                color = Color.argb(45, 0, 0, 0)
            }
            canvas.drawRoundRect(rect, radius, radius, borderPaint)
        }

        paint.textAlign = Paint.Align.CENTER
        val textCenterX = rect.centerX()
        val baselineY = rect.centerY() - ((fm.ascent + fm.descent) / 2f)
        canvas.drawText(text, textCenterX, baselineY, paint)

        return rect
    }

    private fun resolveTypeface(isBold: Boolean): Typeface {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Typeface.create(Typeface.DEFAULT, if (isBold) 800 else 400, false)
        } else {
            Typeface.create(Typeface.DEFAULT, if (isBold) Typeface.BOLD else Typeface.NORMAL)
        }
    }

    private fun fittedTextPaint(
        text: String,
        desiredSize: Float,
        maxWidth: Float,
        textColor: Int,
        isBold: Boolean
    ): Paint {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = desiredSize
            typeface = resolveTypeface(isBold)
            isFakeBoldText = isBold
        }
        var currentSize = desiredSize
        val minSize = max(12f, desiredSize * 0.35f)
        while (paint.measureText(text) > maxWidth && currentSize > minSize) {
            currentSize *= 0.9f
            paint.textSize = currentSize
        }
        return paint
    }

    private fun isColorLight(color: Int): Boolean {
        return ColorUtils.calculateLuminance(color) > 0.55
    }

    /**
     * Maps a bitmap pixel coordinate (bx, by) on the preview banner to the tapped image index using exact geometry.
     */
    fun findImageIndexAtGeometryCoord(
        bx: Float,
        by: Float,
        geometry: BannerLayoutGeometry
    ): Int? {
        for (cell in geometry.cells) {
            if (bx in cell.left.toFloat()..cell.right.toFloat() &&
                by in cell.top.toFloat()..cell.bottom.toFloat()
            ) {
                return cell.index
            }
        }
        return null
    }

    /**
     * Finds if (bx, by) hits a rendered per-image badge (with generous touch slop in bitmap px).
     */
    fun findBadgeAtGeometryCoord(
        bx: Float,
        by: Float,
        geometry: BannerLayoutGeometry,
        slopPx: Float = 24f
    ): BadgeBounds? {
        for (badge in geometry.badges) {
            if (bx in (badge.left - slopPx)..(badge.right + slopPx) &&
                by in (badge.top - slopPx)..(badge.bottom + slopPx)
            ) {
                return badge
            }
        }
        return null
    }

    /**
     * Legacy fallback hit-testing when layout geometry is not directly supplied.
     */
    fun findImageIndexAtBitmapCoord(
        bx: Float,
        by: Float,
        bitmapWidth: Int,
        bitmapHeight: Int,
        numImages: Int,
        columns: Int,
        spacingPx: Int,
        outerMarginPx: Int,
        centerLastRow: Boolean = true
    ): Int? {
        if (numImages <= 0 || bitmapWidth <= 0 || bitmapHeight <= 0) return null
        val safeCols = columns.coerceIn(1, 5)
        val rows = ceil(numImages.toDouble() / safeCols).toInt()
        if (rows <= 0) return null

        val gridInnerWidth = bitmapWidth - (2f * outerMarginPx)
        val cellWidth = (gridInnerWidth - ((safeCols - 1) * spacingPx)) / safeCols
        val cellHeight = (bitmapHeight - (2f * outerMarginPx) - ((rows - 1) * spacingPx)) / rows
        if (cellWidth <= 0f || cellHeight <= 0f) return null

        for (index in 0 until numImages) {
            val row = index / safeCols
            val col = index % safeCols

            val itemsInRow = if (row == rows - 1) numImages - (row * safeCols) else safeCols
            val rowInnerW = (itemsInRow * cellWidth) + ((itemsInRow - 1) * spacingPx)
            val rowOffsetX = if (centerLastRow && itemsInRow < safeCols) (gridInnerWidth - rowInnerW) / 2f else 0f

            val left = outerMarginPx + rowOffsetX + col * (cellWidth + spacingPx)
            val top = outerMarginPx + row * (cellHeight + spacingPx)
            val right = left + cellWidth
            val bottom = top + cellHeight

            if (bx in left..right && by in top..bottom) {
                return index
            }
        }
        return null
    }
}
