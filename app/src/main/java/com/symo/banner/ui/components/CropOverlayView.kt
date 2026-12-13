package com.symo.banner.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.symo.banner.data.model.CropSettings

@Composable
fun CropOverlayView(
    bitmap: Bitmap?,
    cropSettings: CropSettings,
    modifier: Modifier = Modifier
) {
    if (bitmap == null) return

    val aspect = bitmap.width.toFloat() / bitmap.height.toFloat()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "لقطة الشاشة الأصلية",
            modifier = Modifier.fillMaxSize()
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val leftPx = w * (cropSettings.leftPercent / 100f)
            val topPx = h * (cropSettings.topPercent / 100f)
            val rightPx = w * (1f - cropSettings.rightPercent / 100f)
            val bottomPx = h * (1f - cropSettings.bottomPercent / 100f)

            val cropW = (rightPx - leftPx).coerceAtLeast(0f)
            val cropH = (bottomPx - topPx).coerceAtLeast(0f)

            // Semi-transparent mask over excluded regions
            val dimColor = Color(0x800F172A)

            // 1. Top mask (Header)
            drawRect(
                color = dimColor,
                topLeft = Offset(0f, 0f),
                size = Size(w, topPx)
            )

            // 2. Bottom mask (Footer / Navigation)
            drawRect(
                color = dimColor,
                topLeft = Offset(0f, bottomPx),
                size = Size(w, h - bottomPx)
            )

            // 3. Left mask
            drawRect(
                color = dimColor,
                topLeft = Offset(0f, topPx),
                size = Size(leftPx, cropH)
            )

            // 4. Right mask
            drawRect(
                color = dimColor,
                topLeft = Offset(rightPx, topPx),
                size = Size(w - rightPx, cropH)
            )

            // Crop boundary frame with crisp high-contrast white & charcoal
            drawRect(
                color = Color(0xFFFFFFFF),
                topLeft = Offset(leftPx, topPx),
                size = Size(cropW, cropH),
                style = Stroke(width = 2.5.dp.toPx())
            )

            // Corner decorative brackets (Amber Accent)
            val cornerLen = 22.dp.toPx()
            val strokeW = 4.dp.toPx()
            val cornerColor = Color(0xFFF59E0B)

            // Top-Left
            drawLine(cornerColor, Offset(leftPx, topPx), Offset(leftPx + cornerLen, topPx), strokeW)
            drawLine(cornerColor, Offset(leftPx, topPx), Offset(leftPx, topPx + cornerLen), strokeW)

            // Top-Right
            drawLine(cornerColor, Offset(rightPx, topPx), Offset(rightPx - cornerLen, topPx), strokeW)
            drawLine(cornerColor, Offset(rightPx, topPx), Offset(rightPx, topPx + cornerLen), strokeW)

            // Bottom-Left
            drawLine(cornerColor, Offset(leftPx, bottomPx), Offset(leftPx + cornerLen, bottomPx), strokeW)
            drawLine(cornerColor, Offset(leftPx, bottomPx), Offset(leftPx, bottomPx - cornerLen), strokeW)

            // Bottom-Right
            drawLine(cornerColor, Offset(rightPx, bottomPx), Offset(rightPx - cornerLen, bottomPx), strokeW)
            drawLine(cornerColor, Offset(rightPx, bottomPx), Offset(rightPx, bottomPx - cornerLen), strokeW)
        }
    }
}
