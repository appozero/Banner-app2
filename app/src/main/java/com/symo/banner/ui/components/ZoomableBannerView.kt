package com.symo.banner.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.symo.banner.ui.theme.BorderIndigoLight
import com.symo.banner.ui.theme.PrimaryIndigo
import com.symo.banner.ui.theme.PrimaryIndigoSelected
import com.symo.banner.util.BannerComposerEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.math.roundToInt

private data class BadgeDragPreview(
    val activeCellIndex: Int,
    val badgeWidthPx: Float,
    val badgeHeightPx: Float,
    val normX: Float,
    val normY: Float
)

@Composable
fun ZoomableBannerView(
    bannerBitmap: Bitmap?,
    layoutGeometry: BannerComposerEngine.BannerLayoutGeometry? = null,
    showPreviewIndices: Boolean = true,
    isProcessing: Boolean,
    imageCount: Int = 0,
    columns: Int = 2,
    spacingPx: Int = 24,
    outerMarginPx: Int = 32,
    centerLastRow: Boolean = true,
    badgeDragEnabled: Boolean = false,
    showHintPill: Boolean = true,
    onBadgePositionChanged: ((Float, Float) -> Unit)? = null,
    onImageClick: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var activeBadgeDrag by remember { mutableStateOf<BadgeDragPreview?>(null) }

    var lastTapTime by remember { mutableLongStateOf(0L) }
    var lastTapPos by remember { mutableStateOf(Offset.Zero) }
    var pendingSingleTapJob by remember { mutableStateOf<Job?>(null) }

    val currentBitmap by rememberUpdatedState(bannerBitmap)
    val currentGeometry by rememberUpdatedState(layoutGeometry)
    val currentImageCount by rememberUpdatedState(imageCount)
    val currentColumns by rememberUpdatedState(columns)
    val currentSpacingPx by rememberUpdatedState(spacingPx)
    val currentOuterMarginPx by rememberUpdatedState(outerMarginPx)
    val currentCenterLastRow by rememberUpdatedState(centerLastRow)
    val currentBadgeDragEnabled by rememberUpdatedState(badgeDragEnabled)
    val currentOnBadgePositionChanged by rememberUpdatedState(onBadgePositionChanged)
    val currentOnImageClick by rememberUpdatedState(onImageClick)

    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    fun screenToBitmapCoord(
        screenPt: Offset,
        w: Float,
        h: Float,
        bmpW: Float,
        bmpH: Float,
        curScale: Float,
        curOffset: Offset
    ): Offset {
        val cx = w / 2f
        val cy = h / 2f
        val unscaledX = (screenPt.x - cx - curOffset.x) / curScale + cx
        val unscaledY = (screenPt.y - cy - curOffset.y) / curScale + cy
        val fitScale = min(w / bmpW, h / bmpH)
        val drawnW = bmpW * fitScale
        val drawnH = bmpH * fitScale
        val bmpLeft = (w - drawnW) / 2f
        val bmpTop = (h - drawnH) / 2f
        return Offset(
            x = (unscaledX - bmpLeft) / fitScale,
            y = (unscaledY - bmpTop) / fitScale
        )
    }

    fun triggerTapAt(screenPt: Offset) {
        val bmp = currentBitmap ?: return
        val callback = currentOnImageClick ?: return
        val w = containerSize.width.toFloat()
        val h = containerSize.height.toFloat()
        if (w <= 0f || h <= 0f || currentImageCount <= 0) return

        val bmpW = bmp.width.toFloat()
        val bmpH = bmp.height.toFloat()
        val pt = screenToBitmapCoord(screenPt, w, h, bmpW, bmpH, scale, offset)

        if (pt.x in 0f..bmpW && pt.y in 0f..bmpH) {
            val geom = currentGeometry
            val hitIndex = if (geom != null) {
                BannerComposerEngine.findImageIndexAtGeometryCoord(
                    bx = pt.x,
                    by = pt.y,
                    geometry = geom
                )
            } else {
                BannerComposerEngine.findImageIndexAtBitmapCoord(
                    bx = pt.x,
                    by = pt.y,
                    bitmapWidth = bmp.width,
                    bitmapHeight = bmp.height,
                    numImages = currentImageCount,
                    columns = currentColumns,
                    spacingPx = currentSpacingPx,
                    outerMarginPx = currentOuterMarginPx,
                    centerLastRow = currentCenterLastRow
                )
            }
            if (hitIndex != null) {
                callback(hitIndex)
            }
        }
    }

    fun computeNormalizedBadgePos(
        bx: Float,
        by: Float,
        cell: BannerComposerEngine.CellBounds,
        pillW: Float,
        pillH: Float
    ): Pair<Float, Float> {
        val cellW = (cell.right - cell.left).toFloat()
        val margin = (cellW * 0.045f).coerceAtLeast(8f)
        val minCx = cell.left + margin + pillW / 2f
        val maxCx = (cell.right - margin - pillW / 2f).coerceAtLeast(minCx)
        val minCy = cell.top + margin + pillH / 2f
        val maxCy = (cell.imageBottom - margin - pillH / 2f).coerceAtLeast(minCy)

        val nx = if (maxCx > minCx) ((bx - minCx) / (maxCx - minCx)).coerceIn(0f, 1f) else 0.5f
        val ny = if (maxCy > minCy) ((by - minCy) / (maxCy - minCy)).coerceIn(0f, 1f) else 0.5f
        return nx to ny
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(MaterialTheme.colorScheme.background)
            .onSizeChanged { containerSize = it }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val firstDown = awaitFirstDown(requireUnconsumed = false)
                    val downId = firstDown.id
                    val downPos = firstDown.position

                    val w = containerSize.width.toFloat()
                    val h = containerSize.height.toFloat()
                    val bmp = currentBitmap
                    val geom = currentGeometry

                    val hitBadge = if (currentBadgeDragEnabled && bmp != null && geom != null && w > 0f && h > 0f) {
                        val pt = screenToBitmapCoord(
                            screenPt = downPos,
                            w = w,
                            h = h,
                            bmpW = bmp.width.toFloat(),
                            bmpH = bmp.height.toFloat(),
                            curScale = scale,
                            curOffset = offset
                        )
                        BannerComposerEngine.findBadgeAtGeometryCoord(
                            bx = pt.x,
                            by = pt.y,
                            geometry = geom,
                            slopPx = (36f / scale).coerceIn(18f, 60f)
                        )
                    } else null

                    val hitCell = if (hitBadge != null && geom != null) {
                        geom.cells.firstOrNull { it.index == hitBadge.index }
                    } else null

                    var isDraggingBadge = false
                    var isTransforming = false
                    var movedPastSlop = false
                    var alreadyHandledUp = false
                    var lastSinglePos = downPos
                    var prevMultiCentroid: Offset? = null
                    var prevMultiSpan: Float? = null

                    // Phase A: Detect long-press on badge before committing to transform
                    if (hitBadge != null && hitCell != null && currentBadgeDragEnabled) {
                        val outcome = withTimeoutOrNull(360L) {
                            while (true) {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.size >= 2) {
                                    isTransforming = true
                                    return@withTimeoutOrNull "multi"
                                }
                                val primary = event.changes.firstOrNull { it.id == downId } ?: event.changes.firstOrNull()
                                if (primary == null || !primary.pressed) {
                                    return@withTimeoutOrNull "up"
                                }
                                lastSinglePos = primary.position
                                if ((primary.position - downPos).getDistance() > viewConfiguration.touchSlop) {
                                    movedPastSlop = true
                                    isTransforming = true
                                    return@withTimeoutOrNull "slop"
                                }
                            }
                        }

                        when (outcome) {
                            null -> {
                                // Long press threshold reached cleanly without moving!
                                isDraggingBadge = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                val pillW = (hitBadge.right - hitBadge.left).coerceAtLeast(24f)
                                val pillH = (hitBadge.bottom - hitBadge.top).coerceAtLeast(16f)
                                val (initNx, initNy) = computeNormalizedBadgePos(
                                    bx = (hitBadge.left + hitBadge.right) / 2f,
                                    by = (hitBadge.top + hitBadge.bottom) / 2f,
                                    cell = hitCell,
                                    pillW = pillW,
                                    pillH = pillH
                                )
                                activeBadgeDrag = BadgeDragPreview(
                                    activeCellIndex = hitCell.index,
                                    badgeWidthPx = pillW,
                                    badgeHeightPx = pillH,
                                    normX = initNx,
                                    normY = initNy
                                )
                            }
                            "up" -> {
                                alreadyHandledUp = true
                            }
                        }
                    }

                    // Phase B: Either live badge dragging OR normal pan/zoom/tap handling
                    if (isDraggingBadge && hitBadge != null && hitCell != null && bmp != null) {
                        val bmpW = bmp.width.toFloat()
                        val bmpH = bmp.height.toFloat()
                        val pillW = (hitBadge.right - hitBadge.left).coerceAtLeast(24f)
                        val pillH = (hitBadge.bottom - hitBadge.top).coerceAtLeast(16f)

                        while (true) {
                            val event = awaitPointerEvent()
                            val primary = event.changes.firstOrNull { it.id == downId }
                            if (primary == null || !primary.pressed) {
                                val finalDrag = activeBadgeDrag
                                activeBadgeDrag = null
                                if (finalDrag != null) {
                                    currentOnBadgePositionChanged?.invoke(finalDrag.normX, finalDrag.normY)
                                }
                                break
                            }
                            primary.consume()
                            val pt = screenToBitmapCoord(
                                screenPt = primary.position,
                                w = w,
                                h = h,
                                bmpW = bmpW,
                                bmpH = bmpH,
                                curScale = scale,
                                curOffset = offset
                            )
                            val (nx, ny) = computeNormalizedBadgePos(
                                bx = pt.x,
                                by = pt.y,
                                cell = hitCell,
                                pillW = pillW,
                                pillH = pillH
                            )
                            activeBadgeDrag = BadgeDragPreview(
                                activeCellIndex = hitCell.index,
                                badgeWidthPx = pillW,
                                badgeHeightPx = pillH,
                                normX = nx,
                                normY = ny
                            )
                        }
                    } else if (!alreadyHandledUp) {
                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.isEmpty()) {
                                alreadyHandledUp = true
                                break
                            }

                            if (pressed.size >= 2) {
                                isTransforming = true
                                movedPastSlop = true
                                val centroid = Offset(
                                    x = pressed.map { it.position.x }.average().toFloat(),
                                    y = pressed.map { it.position.y }.average().toFloat()
                                )
                                val span = pressed.map { (it.position - centroid).getDistance() }.average().toFloat()

                                val prevC = prevMultiCentroid
                                val prevS = prevMultiSpan
                                if (prevC != null && prevS != null && prevS > 1f) {
                                    val zoomChange = (span / prevS).coerceIn(0.8f, 1.25f)
                                    val panChange = centroid - prevC
                                    scale = (scale * zoomChange).coerceIn(0.5f, 6f)
                                    offset = Offset(offset.x + panChange.x, offset.y + panChange.y)
                                }
                                prevMultiCentroid = centroid
                                prevMultiSpan = span
                                pressed.forEach { it.consume() }
                            } else {
                                prevMultiCentroid = null
                                prevMultiSpan = null
                                val change = pressed.first()
                                val delta = change.position - lastSinglePos
                                lastSinglePos = change.position

                                if (!movedPastSlop && (change.position - downPos).getDistance() > viewConfiguration.touchSlop) {
                                    movedPastSlop = true
                                    isTransforming = true
                                }

                                if (isTransforming) {
                                    offset = Offset(offset.x + delta.x, offset.y + delta.y)
                                    change.consume()
                                }
                            }
                        }
                    }

                    // Handle clean single tap vs double tap
                    if (alreadyHandledUp && !isDraggingBadge && !movedPastSlop && !isTransforming) {
                        val now = System.currentTimeMillis()
                        if (now - lastTapTime <= 280L && (downPos - lastTapPos).getDistance() < viewConfiguration.touchSlop * 4f) {
                            pendingSingleTapJob?.cancel()
                            lastTapTime = 0L
                            if (scale > 1.2f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                scale = 2.2f
                            }
                        } else {
                            lastTapTime = now
                            lastTapPos = downPos
                            pendingSingleTapJob?.cancel()
                            pendingSingleTapJob = coroutineScope.launch {
                                delay(230L)
                                triggerTapAt(downPos)
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (bannerBitmap != null) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                val maxW = constraints.maxWidth.toFloat()
                val maxH = constraints.maxHeight.toFloat()
                val bmpW = bannerBitmap.width.toFloat().coerceAtLeast(1f)
                val bmpH = bannerBitmap.height.toFloat().coerceAtLeast(1f)
                val fitScale = min(maxW / bmpW, maxH / bmpH)
                val drawnWPx = bmpW * fitScale
                val drawnHPx = bmpH * fitScale
                val drawnWDp = with(density) { drawnWPx.toDp() }
                val drawnHDp = with(density) { drawnHPx.toDp() }

                Box(
                    modifier = Modifier
                        .size(width = drawnWDp, height = drawnHDp)
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offset.x,
                            translationY = offset.y
                        )
                ) {
                    Image(
                        bitmap = bannerBitmap.asImageBitmap(),
                        contentDescription = "معاينة البنر النهائي",
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Preview-only unobtrusive index badges (never included in exported bitmap)
                    if (showPreviewIndices && layoutGeometry != null && layoutGeometry.width > 0 && layoutGeometry.height > 0) {
                        val badgePadPx = with(density) { 4.dp.roundToPx() }
                        val geomW = layoutGeometry.width.toFloat()
                        val geomH = layoutGeometry.height.toFloat()

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                layoutGeometry.cells.forEach { cell ->
                                    val cellX = ((cell.left / geomW) * drawnWPx).roundToInt() + badgePadPx
                                    val cellY = ((cell.top / geomH) * drawnHPx).roundToInt() + badgePadPx

                                    Box(
                                        modifier = Modifier
                                            .absoluteOffset { IntOffset(cellX, cellY) }
                                            .size(20.dp)
                                            .background(Color(0xAD18181B), CircleShape)
                                            .border(0.75.dp, Color.White.copy(alpha = 0.65f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${cell.index + 1}",
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            lineHeight = 10.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Live Ghost Pill Overlay across all badge cells while long-press dragging
                    val dragPreview = activeBadgeDrag
                    if (dragPreview != null && layoutGeometry != null && layoutGeometry.width > 0 && layoutGeometry.height > 0) {
                        val geomW = layoutGeometry.width.toFloat()
                        val geomH = layoutGeometry.height.toFloat()

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                layoutGeometry.badges.forEach { b ->
                                    val cell = layoutGeometry.cells.firstOrNull { it.index == b.index } ?: return@forEach
                                    val cellW = (cell.right - cell.left).toFloat()
                                    val margin = (cellW * 0.045f).coerceAtLeast(8f)
                                    val bw = (b.right - b.left).coerceAtLeast(20f)
                                    val bh = (b.bottom - b.top).coerceAtLeast(16f)

                                    val minLeft = cell.left + margin
                                    val maxLeft = (cell.right - margin - bw).coerceAtLeast(minLeft)
                                    val minTop = cell.top + margin
                                    val maxTop = (cell.imageBottom - margin - bh).coerceAtLeast(minTop)

                                    val previewLeft = minLeft + dragPreview.normX * (maxLeft - minLeft)
                                    val previewTop = minTop + dragPreview.normY * (maxTop - minTop)

                                    val pxLeft = ((previewLeft / geomW) * drawnWPx).roundToInt()
                                    val pxTop = ((previewTop / geomH) * drawnHPx).roundToInt()
                                    val wDp = with(density) { ((bw / geomW) * drawnWPx).toDp() }
                                    val hDp = with(density) { ((bh / geomH) * drawnHPx).toDp() }
                                    val isPrimary = cell.index == dragPreview.activeCellIndex

                                    Box(
                                        modifier = Modifier
                                            .absoluteOffset { IntOffset(pxLeft, pxTop) }
                                            .size(width = wDp, height = hDp)
                                            .background(
                                                color = if (isPrimary) PrimaryIndigo.copy(alpha = 0.45f) else PrimaryIndigo.copy(alpha = 0.25f),
                                                shape = CircleShape
                                            )
                                            .border(
                                                width = if (isPrimary) 2.dp else 1.dp,
                                                color = if (isPrimary) Color.White else Color.White.copy(alpha = 0.8f),
                                                shape = CircleShape
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isProcessing) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                shadowElevation = 6.dp,
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.5.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "جاري تجميع البنر...",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Active Badge Dragging Status Pill at Top Center
        AnimatedVisibility(
            visible = activeBadgeDrag != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = PrimaryIndigo,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.OpenWith,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "اسحب لتحديد مكان الشارة لجميع الصور",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }
        }

        // Interactive Hint Pill at Bottom Center (hidden while split panel is open)
        if (bannerBitmap != null && !isProcessing && showHintPill && activeBadgeDrag == null && onImageClick != null) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, BorderIndigoLight),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (badgeDragEnabled) {
                            "اضغط للصورة • ضغطة مطولة على الشارة لتحريكها"
                        } else {
                            "اضغط على أي صورة لتعديل القص أو كتابة النص"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = PrimaryIndigoSelected
                    )
                }
            }
        }

        // Floating Zoom Indicator & Reset
        AnimatedVisibility(
            visible = scale != 1f || offset != Offset.Zero,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
        ) {
            AssistChip(
                onClick = {
                    scale = 1f
                    offset = Offset.Zero
                },
                label = {
                    Text(
                        text = "إعادة ضبط (${(scale * 100).toInt()}%)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.FitScreen,
                        contentDescription = "إعادة ضبط العرض",
                        modifier = Modifier.size(14.dp)
                    )
                },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    labelColor = MaterialTheme.colorScheme.primary,
                    leadingIconContentColor = MaterialTheme.colorScheme.primary
                ),
                border = AssistChipDefaults.assistChipBorder(
                    enabled = true,
                    borderColor = MaterialTheme.colorScheme.outline
                )
            )
        }
    }
}
