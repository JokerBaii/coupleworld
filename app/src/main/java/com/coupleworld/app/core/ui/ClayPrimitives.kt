package com.coupleworld.app.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Refined dual-layer architectural shadow (subtle contact + soft ambient lift)
 * for warm porcelain surfaces without muddy or plastic-looking drop shadows.
 */
fun Modifier.clayShadow(
    color: Color = Color(0xFF2B2D24),
    cornerRadius: Dp = 22.dp,
    blurRadius: Dp = 14.dp,
    offsetY: Dp = 6.dp,
    offsetX: Dp = 0.dp,
    alpha: Float = 0.08f,
): Modifier = this.drawBehind {
    val radiusPx = cornerRadius.toPx()
    val effectiveAlpha = (alpha * 0.48f).coerceIn(0.02f, 0.11f)
    val ambientBlur = (blurRadius.toPx() * 0.85f).coerceAtLeast(2f)
    val contactBlur = (blurRadius.toPx() * 0.25f).coerceAtLeast(1f)
    val dx = offsetX.toPx()
    val dy = (offsetY.toPx() * 0.65f)

    drawIntoCanvas { canvas ->
        val ambientPaint = Paint().asFrameworkPaint().apply {
            isAntiAlias = true
            this.color = color.copy(alpha = effectiveAlpha).toArgb()
            maskFilter = android.graphics.BlurMaskFilter(ambientBlur, android.graphics.BlurMaskFilter.Blur.NORMAL)
        }
        canvas.nativeCanvas.drawRoundRect(
            dx,
            dy,
            size.width + dx,
            size.height + dy,
            radiusPx,
            radiusPx,
            ambientPaint,
        )

        val contactPaint = Paint().asFrameworkPaint().apply {
            isAntiAlias = true
            this.color = color.copy(alpha = effectiveAlpha * 0.55f).toArgb()
            maskFilter = android.graphics.BlurMaskFilter(contactBlur, android.graphics.BlurMaskFilter.Blur.NORMAL)
        }
        canvas.nativeCanvas.drawRoundRect(
            dx,
            dy * 0.3f,
            size.width + dx,
            size.height + dy * 0.3f,
            radiusPx,
            radiusPx,
            contactPaint,
        )
    }
}

/**
 * Crisp architectural hairline rim around elevated surfaces — replaces glossy
 * plastic bevels with a subtle, tactile ceramic edge.
 */
fun Modifier.clayBevelOverlay(
    cornerRadius: Dp = 22.dp,
    highlightAlpha: Float = 0.6f,
    rimShadowColor: Color = WorldColors.CardBorder,
): Modifier = this.drawWithContent {
    drawContent()
    val r = cornerRadius.toPx()
    val strokeW = 0.85.dp.toPx()
    drawRoundRect(
        color = rimShadowColor.copy(alpha = (0.65f).coerceAtMost(highlightAlpha.coerceAtLeast(0.45f))),
        topLeft = Offset(strokeW / 2f, strokeW / 2f),
        size = Size(size.width - strokeW, size.height - strokeW),
        cornerRadius = CornerRadius(r, r),
        style = Stroke(width = strokeW),
    )
}

/**
 * Kept for compatibility — renders an understated hairline inset border.
 */
fun Modifier.stitchedInsetBorder(
    color: Color = WorldColors.CardBorder,
    cornerRadius: Dp = 18.dp,
    inset: Dp = 4.dp,
    strokeWidth: Dp = 0.75.dp,
): Modifier = this.drawWithContent {
    drawContent()
    val insetPx = inset.toPx()
    val r = (cornerRadius.toPx() - insetPx).coerceAtLeast(4f)
    drawRoundRect(
        color = color.copy(alpha = 0.45f),
        topLeft = Offset(insetPx, insetPx),
        size = Size(
            (size.width - insetPx * 2f).coerceAtLeast(0f),
            (size.height - insetPx * 2f).coerceAtLeast(0f),
        ),
        cornerRadius = CornerRadius(r, r),
        style = Stroke(width = strokeWidth.toPx()),
    )
}

/**
 * Clean editorial hairline divider for device & diary cards.
 */
@Composable
fun DashedDivider(
    modifier: Modifier = Modifier,
    color: Color = WorldColors.CardBorder.copy(alpha = 0.72f),
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp),
    ) {
        drawLine(
            color = color,
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = 0.8.dp.toPx(),
        )
    }
}

/**
 * Handcrafted warm-cream storybook ticket badge with delicate stitched inner accent.
 */
@Composable
fun StitchedNoteBadge(
    modifier: Modifier = Modifier,
    containerColor: Color = WorldColors.Cream,
    stitchColor: Color = WorldColors.Stitch,
    @Suppress("UNUSED_PARAMETER") pinColor: Color = WorldColors.Pink,
    cornerRadius: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .clayShadow(
                color = Color(0xFF3E3A2D),
                cornerRadius = cornerRadius,
                blurRadius = 12.dp,
                offsetY = 4.dp,
                alpha = 0.14f,
            )
            .clip(shape)
            .background(containerColor.copy(alpha = 0.96f))
            .border(1.2.dp, WorldColors.CardBorder, shape)
            .stitchedInsetBorder(color = stitchColor.copy(alpha = 0.85f), cornerRadius = cornerRadius, inset = 3.5.dp, strokeWidth = 0.9.dp)
            .padding(horizontal = 13.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        content = content,
    )
}

/**
 * Precision matte battery gauge inspired by Apple Watch & Oura Ring:
 * clean recessed linen track, matte botanical/coral fill, delicate quarter-tick notches,
 * and crisp terminal cap — zero glossy plastic specular streaks.
 */
@Composable
fun ClayBatteryCapsule(
    percent: Int,
    charging: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 14.dp,
) {
    val clamped = (percent.coerceIn(0, 100)) / 100f
    val fillColor = when {
        percent <= 20 && !charging -> WorldColors.Pink
        else -> accentColor
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(height),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.height / 2f
                val pad = 1.5.dp.toPx()
                // Clean matte linen track
                drawRoundRect(
                    color = WorldColors.SurfaceSoft,
                    cornerRadius = CornerRadius(r, r),
                )
                drawRoundRect(
                    color = WorldColors.CardBorder.copy(alpha = 0.8f),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = 0.75.dp.toPx()),
                )

                // Matte tonal fill
                val innerW = (size.width - pad * 2f).coerceAtLeast(0f)
                val innerH = (size.height - pad * 2f).coerceAtLeast(0f)
                val fillW = (innerW * clamped).coerceAtLeast(if (clamped > 0f) innerH else 0f)
                val innerR = innerH / 2f
                if (fillW > 0f) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                lerp(fillColor, Color.White, 0.14f),
                                fillColor,
                            ),
                            startX = pad,
                            endX = pad + fillW,
                        ),
                        topLeft = Offset(pad, pad),
                        size = Size(fillW, innerH),
                        cornerRadius = CornerRadius(innerR, innerR),
                    )
                }

                // Subtle precision quarter ticks
                for (i in 1..3) {
                    val tx = size.width * (i / 4f)
                    val isInsideFill = tx < pad + fillW - 2f
                    drawLine(
                        color = if (isInsideFill) Color.White.copy(alpha = 0.28f) else WorldColors.CardBorder.copy(alpha = 0.7f),
                        start = Offset(tx, size.height * 0.26f),
                        end = Offset(tx, size.height * 0.74f),
                        strokeWidth = 0.8.dp.toPx(),
                    )
                }
            }
        }
        // Minimalist matte terminal cap
        Box(
            modifier = Modifier
                .size(width = 3.dp, height = height * 0.48f)
                .clip(RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp))
                .background(if (charging) fillColor.copy(alpha = 0.75f) else WorldColors.Stitch),
        )
    }
}

/**
 * Calm, editorial warm-alabaster canvas with an ultra-subtle sunlit top wash
 * so photography, gouache artwork, and porcelain cards breathe cleanly.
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
                        Color(0xFFF7F4ED),
                        WorldColors.Canvas,
                        Color(0xFFF1EDE4),
                    ),
                ),
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Barely perceptible warm daylight lift at top
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFFBF0).copy(alpha = 0.55f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.5f, -size.height * 0.08f),
                    radius = size.width * 0.95f,
                ),
                radius = size.width * 0.95f,
                center = Offset(size.width * 0.5f, -size.height * 0.08f),
            )
        }
        content()
    }
}
