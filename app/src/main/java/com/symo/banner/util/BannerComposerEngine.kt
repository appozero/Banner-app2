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
        val bottom: Int
    )

    data class BannerLayoutGeometry(
        val width: Int,
        val height: Int,
        val cells: List<CellBounds>
    )

    data class BannerRenderResult(
        val bitmap: Bitmap,
        val geometry: BannerLayoutGeometry
    )

    /**
     * Generate the assembled banner bitmap AND its exact cell geometry (used for preview-only
     * index badges and accurate tap hit-testing).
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

            val cellHeight = (cellWidth * aspectRatio).toInt().coerceAtLeast(80)
            val gridInnerWidth = (columns * cellWidth) + ((columns - 1) * config.spacingPx)
            val totalWidth = (2 * config.outerMarginPx) + gridInnerWidth
            val safeWidth = min(totalWidth, 8192)

            // 3. Measure unified banner header/footer bar if active
            val textConfig = config.textOverlayConfig
            val unifiedText = textConfig.unifiedText.trim()
            val hasUnifiedBarText = textConfig.mode == TextOverlayMode.UNIFIED_BANNER && unifiedText.isNotEmpty()
            val textScale = textConfig.fontScale.coerceIn(0.6f, 2.2f)
            val isBold = textConfig.isBold

            var topBarHeight = 0
            var bottomBarHeight = 0
            var unifiedLayout: StaticLayout? = null
            var unifiedBarPaint: TextPaint? = null

            if (hasUnifiedBarText &&
                (textConfig.bannerPosition == BannerTextPosition.TOP_HEADER ||
                    textConfig.bannerPosition == BannerTextPosition.BOTTOM_FOOTER)
            ) {
                val badgeColor = ImageProcessingUtils.parseColorSafe(textConfig.badgeColorHex, Color.parseColor("#18181B"))
                val txtColor = if (isColorLight(badgeColor)) Color.parseColor("#09090B") else Color.WHITE
                val textSizePx = (safeWidth * 0.042f * textScale).coerceIn(22f, 280f)
                val availTextWidth = (safeWidth - (2 * config.outerMarginPx).coerceAtLeast(48)).coerceAtLeast(120)

                val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = txtColor
                    textSize = textSizePx
                    typeface = resolveTypeface(isBold)
                    isFakeBoldText = isBold
                }
                val layout = StaticLayout.Builder
                    .obtain(unifiedText, 0, unifiedText.length, tp, availTextWidth)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setLineSpacing(0f, 1.15f)
                    .setMaxLines(3)
                    .build()

                val vPad = (textSizePx * 0.65f).toInt().coerceAtLeast(18)
                val barHeight = layout.height + (2 * vPad)
                if (textConfig.bannerPosition == BannerTextPosition.TOP_HEADER) {
                    topBarHeight = barHeight
                } else {
                    bottomBarHeight = barHeight
                }
                unifiedLayout = layout
                unifiedBarPaint = tp
            }

            val gridTotalHeight = (2 * config.outerMarginPx) + (rows * cellHeight) + ((rows - 1) * config.spacingPx)
            val totalHeight = topBarHeight + gridTotalHeight + bottomBarHeight
            val safeHeight = min(totalHeight, 16384)

            val bannerBitmap = Bitmap.createBitmap(safeWidth, safeHeight, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bannerBitmap)
            canvas.drawColor(config.backgroundColor)

            val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            val cells = ArrayList<CellBounds>(numImages)

            // 4. Render each cropped screenshot into its grid cell (with centered incomplete last row)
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
                val y = topBarHeight + config.outerMarginPx + row * (cellHeight + config.spacingPx)

                val destRect = Rect(x, y, x + cellWidth, y + cellHeight)
                cells.add(CellBounds(index = index, left = x, top = y, right = x + cellWidth, bottom = y + cellHeight))

                val tileBitmap = ImageProcessingUtils.decodeAndCrop(
                    path = path,
                    cropSettings = itemCrop,
                    maxDimension = if (config.isPreview) cellWidth * 2 else null
                )

                if (tileBitmap != null) {
                    val srcRect = Rect(0, 0, tileBitmap.width, tileBitmap.height)
                    canvas.drawBitmap(tileBitmap, srcRect, destRect, bitmapPaint)
                    tileBitmap.recycle()
                }

                // Draw per-image text overlay if configured
                if (textConfig.mode == TextOverlayMode.PER_IMAGE) {
                    val itemText = textConfig.perImageTexts[path]?.trim().orEmpty()
                    if (itemText.isNotEmpty()) {
                        drawPerImageTextOverlay(
                            canvas = canvas,
                            cellRect = destRect,
                            text = itemText,
                            position = textConfig.perImagePosition,
                            badgeColorHex = textConfig.badgeColorHex,
                            fontScale = textScale,
                            isBold = isBold
                        )
                    }
                }
            }

            // 5. Draw Unified Banner Text (Header / Footer / Corner Pill)
            if (hasUnifiedBarText) {
                val badgeColor = ImageProcessingUtils.parseColorSafe(textConfig.badgeColorHex, Color.parseColor("#18181B"))
                val txtColor = if (isColorLight(badgeColor)) Color.parseColor("#09090B") else Color.WHITE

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

                    BannerTextPosition.BOTTOM_FOOTER -> {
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

                    BannerTextPosition.TOP_CORNER -> {
                        drawFloatingPill(
                            canvas = canvas,
                            text = unifiedText,
                            anchorRight = safeWidth - max(config.outerMarginPx, 24),
                            anchorTop = max(config.outerMarginPx, 24),
                            maxPillWidth = (safeWidth * 0.80f),
                            baseTextSize = (safeWidth * 0.036f * textScale).coerceIn(20f, 240f),
                            badgeColor = badgeColor,
                            textColor = txtColor,
                            isBold = isBold,
                            alignRight = true
                        )
                    }
                }
            }

            BannerRenderResult(
                bitmap = bannerBitmap,
                geometry = BannerLayoutGeometry(
                    width = safeWidth,
                    height = safeHeight,
                    cells = cells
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
        cellRect: Rect,
        text: String,
        position: PerImageTextPosition,
        badgeColorHex: String,
        fontScale: Float,
        isBold: Boolean
    ) {
        val cellW = cellRect.width().toFloat()
        val cellH = cellRect.height().toFloat()
        if (cellW <= 0f || cellH <= 0f) return

        val badgeColor = ImageProcessingUtils.parseColorSafe(badgeColorHex, Color.parseColor("#18181B"))
        val txtColor = if (isColorLight(badgeColor)) Color.parseColor("#09090B") else Color.WHITE
        val baseTextSize = (cellW * 0.088f * fontScale).coerceIn(16f, 220f)

        when (position) {
            PerImageTextPosition.BOTTOM_STRIP -> {
                val hPad = (cellW * 0.06f).coerceAtLeast(10f)
                val maxTextW = (cellW - 2f * hPad).coerceAtLeast(40f)
                val paint = fittedTextPaint(text, baseTextSize, maxTextW, txtColor, isBold)
                val fm = paint.fontMetrics
                val textH = fm.descent - fm.ascent
                val vPad = (paint.textSize * 0.42f).coerceAtLeast(8f)
                val stripH = textH + 2f * vPad

                val stripTop = (cellRect.bottom - stripH).coerceAtLeast(cellRect.top.toFloat())
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = ColorUtils.setAlphaComponent(badgeColor, 236)
                }
                canvas.drawRect(
                    cellRect.left.toFloat(),
                    stripTop,
                    cellRect.right.toFloat(),
                    cellRect.bottom.toFloat(),
                    bgPaint
                )

                paint.textAlign = Paint.Align.CENTER
                val centerX = cellRect.left + cellW / 2f
                val baselineY = stripTop + (stripH / 2f) - ((fm.ascent + fm.descent) / 2f)
                canvas.drawText(text, centerX, baselineY, paint)
            }

            PerImageTextPosition.BOTTOM_BADGE -> {
                val margin = (cellW * 0.055f).coerceAtLeast(10f)
                val maxPillW = (cellW - 2f * margin).coerceAtLeast(50f)
                drawFloatingPill(
                    canvas = canvas,
                    text = text,
                    anchorCenterX = cellRect.left + cellW / 2f,
                    anchorBottom = cellRect.bottom - margin,
                    maxPillWidth = maxPillW,
                    baseTextSize = baseTextSize,
                    badgeColor = badgeColor,
                    textColor = txtColor,
                    isBold = isBold
                )
            }

            PerImageTextPosition.TOP_BADGE -> {
                val margin = (cellW * 0.055f).coerceAtLeast(10f)
                val maxPillW = (cellW - 2f * margin).coerceAtLeast(50f)
                drawFloatingPill(
                    canvas = canvas,
                    text = text,
                    anchorRight = (cellRect.right - margin).toInt(),
                    anchorTop = (cellRect.top + margin).toInt(),
                    maxPillWidth = maxPillW,
                    baseTextSize = baseTextSize,
                    badgeColor = badgeColor,
                    textColor = txtColor,
                    isBold = isBold,
                    alignRight = true
                )
            }
        }
    }

    private fun drawFloatingPill(
        canvas: Canvas,
        text: String,
        anchorRight: Int = 0,
        anchorTop: Int = 0,
        anchorCenterX: Float? = null,
        anchorBottom: Float? = null,
        maxPillWidth: Float,
        baseTextSize: Float,
        badgeColor: Int,
        textColor: Int,
        isBold: Boolean,
        alignRight: Boolean = false
    ) {
        val hPad = (baseTextSize * 0.78f).coerceAtLeast(14f)
        val availTextW = (maxPillWidth - 2f * hPad).coerceAtLeast(40f)
        val paint = fittedTextPaint(text, baseTextSize, availTextW, textColor, isBold)
        val measuredW = paint.measureText(text)
        val fm = paint.fontMetrics
        val textH = fm.descent - fm.ascent

        val actualHPad = (paint.textSize * 0.8f).coerceAtLeast(12f)
        val vPad = (paint.textSize * 0.42f).coerceAtLeast(8f)
        val pillW = min(maxPillWidth, measuredW + 2f * actualHPad)
        val pillH = textH + 2f * vPad

        val left = when {
            anchorCenterX != null -> anchorCenterX - pillW / 2f
            alignRight -> anchorRight - pillW
            else -> anchorRight.toFloat()
        }
        val top = when {
            anchorBottom != null -> anchorBottom - pillH
            else -> anchorTop.toFloat()
        }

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
        val minSize = max(12f, desiredSize * 0.4f)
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
