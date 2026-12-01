package com.coupleworld.app.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Draws a soft, warm multi-layered ambient shadow behind a rounded rectangle
 * using native Paint blur mask for genuine 3D clay elevation.
 */
fun Modifier.clayShadow(
    color: Color = Color(0xFF7D745F),
    cornerRadius: Dp = 24.dp,
    blurRadius: Dp = 18.dp,
    offsetY: Dp = 8.dp,
    offsetX: Dp = 0.dp,
    alpha: Float = 0.16f,
): Modifier = this.drawBehind {
    val radiusPx = cornerRadius.toPx()
    val blurPx = blurRadius.toPx()
    val dx = offsetX.toPx()
    val dy = offsetY.toPx()
    drawIntoCanvas { canvas ->
        val paint = Paint()
        val frameworkPaint = paint.asFrameworkPaint().apply {
            isAntiAlias = true
            this.color = color.copy(alpha = alpha).toArgb()
            if (blurPx > 0f) {
                maskFilter = android.graphics.BlurMaskFilter(blurPx, android.graphics.BlurMaskFilter.Blur.NORMAL)
            }
        }
        canvas.nativeCanvas.drawRoundRect(
            dx,
            dy,
            size.width + dx,
            size.height + dy,
            radiusPx,
            radiusPx,
            frameworkPaint,
        )
    }
}

/**
 * Adds subtle 3D clay specular top-left highlight and bottom-right sculpted bevel rim
 * over any rounded surface so cards feel softly puffed rather than flat 2D boxes.
 */
fun Modifier.clayBevelOverlay(
    cornerRadius: Dp = 24.dp,
    highlightAlpha: Float = 0.85f,
    rimShadowColor: Color = Color(0xFFD8CEB8),
): Modifier = this.drawWithContent {
    drawContent()
    val r = cornerRadius.toPx()
    val strokeW = 1.6.dp.toPx()
    // Top-left bright specular rim fading to bottom-right warm rim shadow
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = highlightAlpha),
                Color.White.copy(alpha = 0.18f),
                rimShadowColor.copy(alpha = 0.55f),
            ),
            start = Offset(0f, 0f),
            end = Offset(size.width * 0.45f, size.height),
        ),
        topLeft = Offset(strokeW / 2f, strokeW / 2f),
        size = Size(size.width - strokeW, size.height - strokeW),
        cornerRadius = CornerRadius(r, r),
        style = Stroke(width = strokeW),
    )
}

/**
 * Soft warm multi-layered atmospheric backdrop with gentle radial sunlight
 * and pastel sage/rose ambient orbs so floating 3D clay cards have real depth.
 */
@Composable
fun WorldBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFF6F2E7),
                        Color(0xFFF0EDE2),
                        Color(0xFFE7EDE0),
                    ),
                ),
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Warm sunlit glow top-right
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFF7DC).copy(alpha = 0.85f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.08f),
                    radius = size.width * 0.72f,
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width * 0.88f, size.height * 0.08f),
            )
            // Soft sage mist mid-left
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFD7E8C9).copy(alpha = 0.55f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.08f, size.height * 0.42f),
                    radius = size.width * 0.68f,
                ),
                radius = size.width * 0.68f,
                center = Offset(size.width * 0.08f, size.height * 0.42f),
            )
            // Gentle blush warmth lower-right
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFCE3DF).copy(alpha = 0.50f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.92f, size.height * 0.78f),
                    radius = size.width * 0.65f,
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.92f, size.height * 0.78f),
            )
        }
        content()
    }
}
