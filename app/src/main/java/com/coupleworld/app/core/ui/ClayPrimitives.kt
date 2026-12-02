package com.coupleworld.app.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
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
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = highlightAlpha),
                Color.White.copy(alpha = 0.18f),
                rimShadowColor.copy(alpha = 0.58f),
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
 * Draws an inset handcrafted stitched dashed border inside a rounded container.
 */
fun Modifier.stitchedInsetBorder(
    color: Color = WorldColors.Stitch,
    cornerRadius: Dp = 18.dp,
    inset: Dp = 5.dp,
    strokeWidth: Dp = 1.3.dp,
): Modifier = this.drawWithContent {
    drawContent()
    val insetPx = inset.toPx()
    val r = (cornerRadius.toPx() - insetPx).coerceAtLeast(4f)
    drawRoundRect(
        color = color,
        topLeft = Offset(insetPx, insetPx),
        size = Size(
            (size.width - insetPx * 2f).coerceAtLeast(0f),
            (size.height - insetPx * 2f).coerceAtLeast(0f),
        ),
        cornerRadius = CornerRadius(r, r),
        style = Stroke(
            width = strokeWidth.toPx(),
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f), 0f),
        ),
    )
}

/**
 * Soft handcrafted dashed divider line for diary & device cards.
 */
@Composable
fun DashedDivider(
    modifier: Modifier = Modifier,
    color: Color = WorldColors.Stitch.copy(alpha = 0.72f),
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
            strokeWidth = 1.2.dp.toPx(),
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
        )
    }
}

/**
 * Handcrafted stitched cream note badge with a tiny 3D clay heart pin on top.
 */
@Composable
fun StitchedNoteBadge(
    modifier: Modifier = Modifier,
    containerColor: Color = WorldColors.Cream,
    stitchColor: Color = WorldColors.Stitch,
    pinColor: Color = WorldColors.Pink,
    cornerRadius: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .padding(top = 7.dp)
                .clayShadow(
                    color = Color(0xFF7D745F),
                    cornerRadius = cornerRadius,
                    blurRadius = 14.dp,
                    offsetY = 6.dp,
                    alpha = 0.22f,
                )
                .clip(RoundedCornerShape(cornerRadius))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            lerp(containerColor, Color.White, 0.35f),
                            lerp(containerColor, Color(0xFFEDE2CE), 0.25f),
                        ),
                    ),
                )
                .clayBevelOverlay(cornerRadius = cornerRadius, highlightAlpha = 0.9f)
                .stitchedInsetBorder(color = stitchColor, cornerRadius = cornerRadius, inset = 5.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            content = content,
        )
        Box(
            modifier = Modifier
                .offset(y = 0.dp)
                .size(18.dp)
                .clayShadow(
                    color = pinColor,
                    cornerRadius = 9.dp,
                    blurRadius = 6.dp,
                    offsetY = 2.dp,
                    alpha = 0.35f,
                )
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(lerp(pinColor, Color.White, 0.3f), pinColor))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(10.dp),
            )
        }
    }
}

/**
 * Tactile 3D clay battery capsule with specular glass highlight, positive terminal cap,
 * smooth gradient fill, and optional charging lightning badge.
 */
@Composable
fun ClayBatteryCapsule(
    percent: Int,
    charging: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 24.dp,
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
                .height(height)
                .clayShadow(
                    color = fillColor,
                    cornerRadius = height / 2,
                    blurRadius = 8.dp,
                    offsetY = 3.dp,
                    alpha = 0.18f,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.height * 0.44f
                val pad = 2.5.dp.toPx()
                // Outer clay shell
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color(0xFFEEE8DA),
                            Color(0xFFFDFBF6),
                        ),
                    ),
                    cornerRadius = CornerRadius(r, r),
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.9f),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = 1.4.dp.toPx()),
                )
                // Inner liquid fill
                val innerW = (size.width - pad * 2f).coerceAtLeast(0f)
                val innerH = (size.height - pad * 2f).coerceAtLeast(0f)
                val fillW = (innerW * clamped).coerceAtLeast(if (clamped > 0f) innerH * 0.7f else 0f)
                val innerR = (r - pad * 0.6f).coerceAtLeast(4f)
                if (fillW > 0f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(
                                lerp(fillColor, Color.White, 0.34f),
                                fillColor,
                                lerp(fillColor, Color.Black, 0.10f),
                            ),
                        ),
                        topLeft = Offset(pad, pad),
                        size = Size(fillW, innerH),
                        cornerRadius = CornerRadius(innerR, innerR),
                    )
                    // Specular glossy highlight band
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.38f),
                        topLeft = Offset(pad + innerH * 0.25f, pad + innerH * 0.14f),
                        size = Size((fillW - innerH * 0.5f).coerceAtLeast(0f), innerH * 0.26f),
                        cornerRadius = CornerRadius(innerR, innerR),
                    )
                }
            }
            if (charging) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        // Battery terminal cap
        Box(
            modifier = Modifier
                .size(width = 4.dp, height = height * 0.44f)
                .clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFFD5CCB8),
                            Color(0xFFB5AA93),
                        ),
                    ),
                ),
        )
    }
}

/**
 * Soft warm multi-layered atmospheric backdrop with gentle radial sunlight,
 * pastel sage/rose ambient orbs, and delicate storybook cloud silhouettes so
 * floating 3D clay cards have genuine depth and warmth.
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
                        Color(0xFFEBEFE2),
                        Color(0xFFF3EFE3),
                        Color(0xFFE6ECDC),
                    ),
                ),
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Warm sunlit glow top-right
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFF3C8).copy(alpha = 0.85f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.06f),
                    radius = size.width * 0.78f,
                ),
                radius = size.width * 0.78f,
                center = Offset(size.width * 0.88f, size.height * 0.06f),
            )
            // Soft sage mist mid-left
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFCEE3BE).copy(alpha = 0.65f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.06f, size.height * 0.36f),
                    radius = size.width * 0.74f,
                ),
                radius = size.width * 0.74f,
                center = Offset(size.width * 0.06f, size.height * 0.36f),
            )
            // Gentle peach-blush warmth lower-right
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFBDAD4).copy(alpha = 0.62f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.94f, size.height * 0.74f),
                    radius = size.width * 0.72f,
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width * 0.94f, size.height * 0.74f),
            )
            // Subtle floating storybook cloud puffs in the upper sky
            val cloudColor = Color.White.copy(alpha = 0.42f)
            val c1x = size.width * 0.16f
            val c1y = size.height * 0.09f
            drawCircle(cloudColor, radius = 26.dp.toPx(), center = Offset(c1x, c1y))
            drawCircle(cloudColor, radius = 19.dp.toPx(), center = Offset(c1x - 20.dp.toPx(), c1y + 6.dp.toPx()))
            drawCircle(cloudColor, radius = 17.dp.toPx(), center = Offset(c1x + 21.dp.toPx(), c1y + 7.dp.toPx()))

            val c2x = size.width * 0.84f
            val c2y = size.height * 0.15f
            drawCircle(cloudColor, radius = 22.dp.toPx(), center = Offset(c2x, c2y))
            drawCircle(cloudColor, radius = 15.dp.toPx(), center = Offset(c2x - 16.dp.toPx(), c2y + 5.dp.toPx()))
            drawCircle(cloudColor, radius = 15.dp.toPx(), center = Offset(c2x + 17.dp.toPx(), c2y + 6.dp.toPx()))
        }
        content()
    }
}
