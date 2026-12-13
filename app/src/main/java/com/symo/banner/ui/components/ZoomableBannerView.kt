package com.symo.banner.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.symo.banner.ui.theme.BorderIndigoLight
import com.symo.banner.ui.theme.PrimaryIndigoSelected
import com.symo.banner.util.BannerComposerEngine
import kotlin.math.min
import kotlin.math.roundToInt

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
    onImageClick: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    val currentBitmap by rememberUpdatedState(bannerBitmap)
    val currentGeometry by rememberUpdatedState(layoutGeometry)
    val currentImageCount by rememberUpdatedState(imageCount)
    val currentColumns by rememberUpdatedState(columns)
    val currentSpacingPx by rememberUpdatedState(spacingPx)
    val currentOuterMarginPx by rememberUpdatedState(outerMarginPx)
    val currentCenterLastRow by rememberUpdatedState(centerLastRow)
    val currentOnImageClick by rememberUpdatedState(onImageClick)

    val density = LocalDensity.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(MaterialTheme.colorScheme.background)
            .onSizeChanged { containerSize = it }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(0.5f, 6f)
                    offset = Offset(
                        x = offset.x + pan.x,
                        y = offset.y + pan.y
                    )
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1.2f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.2f
                        }
                    },
                    onTap = { tapOffset ->
                        val bmp = currentBitmap
                        val callback = currentOnImageClick
                        val w = containerSize.width.toFloat()
                        val h = containerSize.height.toFloat()

                        if (bmp != null && callback != null && w > 0f && h > 0f && currentImageCount > 0) {
                            val cx = w / 2f
                            val cy = h / 2f

                            val unscaledX = (tapOffset.x - cx - offset.x) / scale + cx
                            val unscaledY = (tapOffset.y - cy - offset.y) / scale + cy

                            val bmpW = bmp.width.toFloat()
                            val bmpH = bmp.height.toFloat()
                            val fitScale = min(w / bmpW, h / bmpH)
                            val drawnW = bmpW * fitScale
                            val drawnH = bmpH * fitScale
                            val bmpLeft = (w - drawnW) / 2f
                            val bmpTop = (h - drawnH) / 2f

                            val bx = (unscaledX - bmpLeft) / fitScale
                            val by = (unscaledY - bmpTop) / fitScale

                            if (bx in 0f..bmpW && by in 0f..bmpH) {
                                val geom = currentGeometry
                                val hitIndex = if (geom != null) {
                                    BannerComposerEngine.findImageIndexAtGeometryCoord(
                                        bx = bx,
                                        by = by,
                                        geometry = geom
                                    )
                                } else {
                                    BannerComposerEngine.findImageIndexAtBitmapCoord(
                                        bx = bx,
                                        by = by,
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
                    }
                )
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

        // Interactive Hint Pill at Bottom Center
        if (bannerBitmap != null && !isProcessing && onImageClick != null) {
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
                        text = "اضغط على أي صورة لتعديل القص أو كتابة النص",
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
