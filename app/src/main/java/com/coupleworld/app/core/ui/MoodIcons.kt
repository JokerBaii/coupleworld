package com.coupleworld.app.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.coupleworld.app.data.model.Mood

/**
 * Bespoke soft-3D clay-inspired mood icons rendered with Compose Canvas.
 * Keeps a unified warm pastel aesthetic across all screens with zero system emojis.
 */
@Composable
fun MoodClayIcon(
    mood: Mood,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val faceR = r * 0.84f

        when (mood) {
            Mood.HAPPY -> {
                drawClaySphere(cx, cy, faceR, Color(0xFFFFEAB6), Color(0xFFF6C667), Color(0xFFD99B38))
                drawBlush(cx, cy, faceR, Color(0xFFF08A7E).copy(alpha = 0.42f))
                val stroke = Stroke(width = faceR * 0.13f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val ink = Color(0xFF5A3E24)
                // Happy curved eyes
                drawArc(
                    color = ink,
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx - faceR * 0.48f, cy - faceR * 0.24f),
                    size = Size(faceR * 0.30f, faceR * 0.26f),
                    style = stroke,
                )
                drawArc(
                    color = ink,
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx + faceR * 0.18f, cy - faceR * 0.24f),
                    size = Size(faceR * 0.30f, faceR * 0.26f),
                    style = stroke,
                )
                // Warm wide smile
                drawArc(
                    color = ink,
                    startAngle = 18f,
                    sweepAngle = 144f,
                    useCenter = false,
                    topLeft = Offset(cx - faceR * 0.34f, cy - faceR * 0.04f),
                    size = Size(faceR * 0.68f, faceR * 0.46f),
                    style = stroke,
                )
            }

            Mood.CALM -> {
                // Tiny sage sprout on top
                val leafColor = Color(0xFF77A25D)
                val leafPath = Path().apply {
                    moveTo(cx, cy - faceR * 0.92f)
                    quadraticTo(cx + faceR * 0.28f, cy - faceR * 1.26f, cx + faceR * 0.42f, cy - faceR * 0.96f)
                    quadraticTo(cx + faceR * 0.20f, cy - faceR * 0.80f, cx, cy - faceR * 0.92f)
                }
                drawPath(leafPath, color = leafColor)
                drawClaySphere(cx, cy + faceR * 0.06f, faceR * 0.96f, Color(0xFFE3F0D6), Color(0xFFBBD6A2), Color(0xFF8EB173))
                val ccy = cy + faceR * 0.06f
                val fr = faceR * 0.96f
                drawBlush(cx, ccy, fr, Color(0xFFE8A49B).copy(alpha = 0.34f))
                val stroke = Stroke(width = fr * 0.12f, cap = StrokeCap.Round)
                val ink = Color(0xFF395031)
                // Serene closed downward curves
                drawArc(
                    color = ink,
                    startAngle = 20f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx - fr * 0.46f, ccy - fr * 0.18f),
                    size = Size(fr * 0.28f, fr * 0.20f),
                    style = stroke,
                )
                drawArc(
                    color = ink,
                    startAngle = 20f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx + fr * 0.18f, ccy - fr * 0.18f),
                    size = Size(fr * 0.28f, fr * 0.20f),
                    style = stroke,
                )
                // Gentle small smile
                drawArc(
                    color = ink,
                    startAngle = 25f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(cx - fr * 0.20f, ccy + fr * 0.08f),
                    size = Size(fr * 0.40f, fr * 0.24f),
                    style = stroke,
                )
            }

            Mood.TIRED -> {
                drawClaySphere(cx, cy, faceR, Color(0xFFF3E6D3), Color(0xFFDEC39D), Color(0xFFBA9971))
                drawBlush(cx, cy, faceR, Color(0xFFD99582).copy(alpha = 0.30f))
                val stroke = Stroke(width = faceR * 0.12f, cap = StrokeCap.Round)
                val ink = Color(0xFF5A4634)
                // Droopy sleepy eyes
                drawLine(
                    color = ink,
                    start = Offset(cx - faceR * 0.46f, cy - faceR * 0.08f),
                    end = Offset(cx - faceR * 0.18f, cy - faceR * 0.02f),
                    strokeWidth = faceR * 0.12f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = ink,
                    start = Offset(cx + faceR * 0.46f, cy - faceR * 0.08f),
                    end = Offset(cx + faceR * 0.18f, cy - faceR * 0.02f),
                    strokeWidth = faceR * 0.12f,
                    cap = StrokeCap.Round,
                )
                // Soft wave / tiny pout
                drawArc(
                    color = ink,
                    startAngle = 210f,
                    sweepAngle = 120f,
                    useCenter = false,
                    topLeft = Offset(cx - faceR * 0.20f, cy + faceR * 0.20f),
                    size = Size(faceR * 0.40f, faceR * 0.22f),
                    style = stroke,
                )
            }

            Mood.MISS_YOU -> {
                drawClaySphere(cx, cy, faceR, Color(0xFFFFE0DF), Color(0xFFF4A9A8), Color(0xFFD97C7C))
                drawBlush(cx, cy, faceR, Color(0xFFE06666).copy(alpha = 0.35f))
                val ink = Color(0xFF6B3131)
                val stroke = Stroke(width = faceR * 0.12f, cap = StrokeCap.Round)
                // Soft smiling eyes
                drawCircle(color = ink, radius = faceR * 0.09f, center = Offset(cx - faceR * 0.30f, cy - faceR * 0.08f))
                drawCircle(color = ink, radius = faceR * 0.09f, center = Offset(cx + faceR * 0.30f, cy - faceR * 0.08f))
                // Eye highlights
                drawCircle(color = Color.White, radius = faceR * 0.035f, center = Offset(cx - faceR * 0.33f, cy - faceR * 0.11f))
                drawCircle(color = Color.White, radius = faceR * 0.035f, center = Offset(cx + faceR * 0.27f, cy - faceR * 0.11f))
                // Sweet smile
                drawArc(
                    color = ink,
                    startAngle = 20f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx - faceR * 0.22f, cy + faceR * 0.08f),
                    size = Size(faceR * 0.44f, faceR * 0.28f),
                    style = stroke,
                )
                // Floating coral heart accent at top-right
                drawMiniHeart(
                    center = Offset(cx + faceR * 0.72f, cy - faceR * 0.62f),
                    radius = faceR * 0.28f,
                    color = Color(0xFFE56B6F),
                )
            }

            Mood.GOOD_NIGHT -> {
                drawClaySphere(cx, cy, faceR, Color(0xFFE2DEF8), Color(0xFFB2A9E2), Color(0xFF8177BD))
                drawBlush(cx, cy, faceR, Color(0xFFE2A8C2).copy(alpha = 0.36f))
                val stroke = Stroke(width = faceR * 0.11f, cap = StrokeCap.Round)
                val ink = Color(0xFF3E356B)
                // Peaceful sleeping eyes
                drawArc(
                    color = ink,
                    startAngle = 20f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx - faceR * 0.46f, cy - faceR * 0.12f),
                    size = Size(faceR * 0.26f, faceR * 0.18f),
                    style = stroke,
                )
                drawArc(
                    color = ink,
                    startAngle = 20f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx + faceR * 0.20f, cy - faceR * 0.12f),
                    size = Size(faceR * 0.26f, faceR * 0.18f),
                    style = stroke,
                )
                // Cozy tiny smile
                drawArc(
                    color = ink,
                    startAngle = 25f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(cx - faceR * 0.16f, cy + faceR * 0.14f),
                    size = Size(faceR * 0.32f, faceR * 0.18f),
                    style = stroke,
                )
                // Warm golden crescent moon at top-right
                val moonCenter = Offset(cx + faceR * 0.72f, cy - faceR * 0.62f)
                val moonR = faceR * 0.30f
                drawCircle(color = Color(0xFFF7CE68), radius = moonR, center = moonCenter)
                drawCircle(
                    color = Color(0xFFE2DEF8),
                    radius = moonR * 0.78f,
                    center = Offset(moonCenter.x + moonR * 0.38f, moonCenter.y - moonR * 0.22f),
                )
            }
        }
    }
}

fun moodTintContainer(mood: Mood): Color = when (mood) {
    Mood.HAPPY -> WorldColors.SunLight
    Mood.CALM -> WorldColors.SageLight
    Mood.TIRED -> WorldColors.SurfaceSoft
    Mood.MISS_YOU -> WorldColors.PinkLight
    Mood.GOOD_NIGHT -> WorldColors.LavenderLight
}

fun moodAccentColor(mood: Mood): Color = when (mood) {
    Mood.HAPPY -> WorldColors.Sun
    Mood.CALM -> WorldColors.Sage
    Mood.TIRED -> Color(0xFFB5946B)
    Mood.MISS_YOU -> WorldColors.Pink
    Mood.GOOD_NIGHT -> WorldColors.Lavender
}

private fun DrawScope.drawClaySphere(
    cx: Float,
    cy: Float,
    radius: Float,
    highlight: Color,
    mid: Color,
    shadow: Color,
) {
    // Soft ambient shadow underneath
    drawCircle(
        color = shadow.copy(alpha = 0.20f),
        radius = radius * 0.96f,
        center = Offset(cx, cy + radius * 0.10f),
    )
    // Main 3D clay body
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(highlight, mid, shadow),
            center = Offset(cx - radius * 0.32f, cy - radius * 0.34f),
            radius = radius * 1.48f,
        ),
        radius = radius,
        center = Offset(cx, cy),
    )
    // Soft specular glaze dot
    drawOval(
        color = Color.White.copy(alpha = 0.38f),
        topLeft = Offset(cx - radius * 0.48f, cy - radius * 0.64f),
        size = Size(radius * 0.38f, radius * 0.22f),
    )
}

private fun DrawScope.drawBlush(cx: Float, cy: Float, radius: Float, color: Color) {
    drawOval(
        color = color,
        topLeft = Offset(cx - radius * 0.62f, cy + radius * 0.05f),
        size = Size(radius * 0.28f, radius * 0.16f),
    )
    drawOval(
        color = color,
        topLeft = Offset(cx + radius * 0.34f, cy + radius * 0.05f),
        size = Size(radius * 0.28f, radius * 0.16f),
    )
}

private fun DrawScope.drawMiniHeart(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y + radius * 0.85f)
        cubicTo(
            center.x - radius * 1.25f, center.y + radius * 0.10f,
            center.x - radius * 0.95f, center.y - radius * 0.95f,
            center.x, center.y - radius * 0.25f,
        )
        cubicTo(
            center.x + radius * 0.95f, center.y - radius * 0.95f,
            center.x + radius * 1.25f, center.y + radius * 0.10f,
            center.x, center.y + radius * 0.85f,
        )
        close()
    }
    drawPath(path, color = color)
}
