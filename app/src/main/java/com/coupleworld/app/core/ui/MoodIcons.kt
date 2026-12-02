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
import kotlin.math.cos
import kotlin.math.sin

/**
 * Handcrafted warm matte-gouache mood illustrations rendered in Compose Canvas.
 * Intentionally avoids plastic specular glare dots and harsh 3D marble shading
 * in favor of soft editorial paper/plush tones and expressive botanical motifs.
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
        val faceR = r * 0.78f

        when (mood) {
            Mood.HAPPY -> {
                // Soft sunlit petal aura behind face
                val rayColor = Color(0xFFF3C969).copy(alpha = 0.55f)
                for (i in 0 until 8) {
                    val angle = i * (Math.PI / 4.0)
                    val rx = cx + (faceR * 1.12f * cos(angle)).toFloat()
                    val ry = cy + (faceR * 1.12f * sin(angle)).toFloat()
                    drawCircle(color = rayColor, radius = faceR * 0.13f, center = Offset(rx, ry))
                }
                drawMatteDisc(cx, cy, faceR, Color(0xFFFCE29E), Color(0xFFF3C35F), Color(0xFFE5AE42))
                drawSoftBlush(cx, cy, faceR, Color(0xFFE77E6C).copy(alpha = 0.36f))
                val stroke = Stroke(width = faceR * 0.125f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val ink = Color(0xFF4F371F)
                drawArc(
                    color = ink,
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx - faceR * 0.46f, cy - faceR * 0.22f),
                    size = Size(faceR * 0.28f, faceR * 0.24f),
                    style = stroke,
                )
                drawArc(
                    color = ink,
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx + faceR * 0.18f, cy - faceR * 0.22f),
                    size = Size(faceR * 0.28f, faceR * 0.24f),
                    style = stroke,
                )
                drawArc(
                    color = ink,
                    startAngle = 16f,
                    sweepAngle = 148f,
                    useCenter = false,
                    topLeft = Offset(cx - faceR * 0.32f, cy - faceR * 0.02f),
                    size = Size(faceR * 0.64f, faceR * 0.42f),
                    style = stroke,
                )
            }

            Mood.CALM -> {
                // Delicate twin sage sprout on crown
                val stemX = cx
                val stemBaseY = cy - faceR * 0.82f
                val leftLeaf = Path().apply {
                    moveTo(stemX, stemBaseY)
                    quadraticTo(stemX - faceR * 0.36f, stemBaseY - faceR * 0.34f, stemX - faceR * 0.42f, stemBaseY - faceR * 0.04f)
                    quadraticTo(stemX - faceR * 0.18f, stemBaseY + faceR * 0.04f, stemX, stemBaseY)
                }
                val rightLeaf = Path().apply {
                    moveTo(stemX, stemBaseY)
                    quadraticTo(stemX + faceR * 0.32f, stemBaseY - faceR * 0.42f, stemX + faceR * 0.46f, stemBaseY - faceR * 0.12f)
                    quadraticTo(stemX + faceR * 0.22f, stemBaseY + faceR * 0.04f, stemX, stemBaseY)
                }
                drawPath(leftLeaf, color = Color(0xFF7FA668))
                drawPath(rightLeaf, color = Color(0xFF5D844B))

                val ccy = cy + faceR * 0.10f
                val fr = faceR * 0.96f
                drawMatteDisc(cx, ccy, fr, Color(0xFFDFECCF), Color(0xFFB9D2A2), Color(0xFF9AB981))
                drawSoftBlush(cx, ccy, fr, Color(0xFFE09A8E).copy(alpha = 0.28f))
                val stroke = Stroke(width = fr * 0.115f, cap = StrokeCap.Round)
                val ink = Color(0xFF2F452A)
                drawArc(
                    color = ink,
                    startAngle = 20f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx - fr * 0.45f, ccy - fr * 0.16f),
                    size = Size(fr * 0.26f, fr * 0.18f),
                    style = stroke,
                )
                drawArc(
                    color = ink,
                    startAngle = 20f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx + fr * 0.19f, ccy - fr * 0.16f),
                    size = Size(fr * 0.26f, fr * 0.18f),
                    style = stroke,
                )
                drawArc(
                    color = ink,
                    startAngle = 25f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(cx - fr * 0.19f, ccy + fr * 0.08f),
                    size = Size(fr * 0.38f, fr * 0.22f),
                    style = stroke,
                )
            }

            Mood.TIRED -> {
                // Soft warm oatmeal-linen pillow face
                drawMatteDisc(cx, cy, faceR, Color(0xFFF3E6D4), Color(0xFFDFC7A9), Color(0xFFC8AC89))
                drawSoftBlush(cx, cy, faceR, Color(0xFFD68D7A).copy(alpha = 0.26f))
                val stroke = Stroke(width = faceR * 0.115f, cap = StrokeCap.Round)
                val ink = Color(0xFF564231)
                // Gentle droopy eyes
                drawLine(
                    color = ink,
                    start = Offset(cx - faceR * 0.44f, cy - faceR * 0.08f),
                    end = Offset(cx - faceR * 0.18f, cy - faceR * 0.02f),
                    strokeWidth = faceR * 0.115f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = ink,
                    start = Offset(cx + faceR * 0.44f, cy - faceR * 0.08f),
                    end = Offset(cx + faceR * 0.18f, cy - faceR * 0.02f),
                    strokeWidth = faceR * 0.115f,
                    cap = StrokeCap.Round,
                )
                // Soft sigh / tiny curve
                drawArc(
                    color = ink,
                    startAngle = 210f,
                    sweepAngle = 120f,
                    useCenter = false,
                    topLeft = Offset(cx - faceR * 0.18f, cy + faceR * 0.19f),
                    size = Size(faceR * 0.36f, faceR * 0.20f),
                    style = stroke,
                )
                // Delicate resting cloud puff top-right
                drawCircle(color = Color(0xFFF6EFE5), radius = faceR * 0.20f, center = Offset(cx + faceR * 0.72f, cy - faceR * 0.62f))
                drawCircle(color = Color(0xFFE7DAC8), radius = faceR * 0.14f, center = Offset(cx + faceR * 0.88f, cy - faceR * 0.56f))
            }

            Mood.MISS_YOU -> {
                drawMatteDisc(cx, cy, faceR, Color(0xFFFCE0DC), Color(0xFFF0ABA6), Color(0xFFDC8883))
                drawSoftBlush(cx, cy, faceR, Color(0xFFD65E5E).copy(alpha = 0.30f))
                val ink = Color(0xFF612B2B)
                val stroke = Stroke(width = faceR * 0.115f, cap = StrokeCap.Round)
                drawCircle(color = ink, radius = faceR * 0.085f, center = Offset(cx - faceR * 0.29f, cy - faceR * 0.08f))
                drawCircle(color = ink, radius = faceR * 0.085f, center = Offset(cx + faceR * 0.29f, cy - faceR * 0.08f))
                drawCircle(color = Color(0xFFFFFEFA), radius = faceR * 0.032f, center = Offset(cx - faceR * 0.31f, cy - faceR * 0.11f))
                drawCircle(color = Color(0xFFFFFEFA), radius = faceR * 0.032f, center = Offset(cx + faceR * 0.27f, cy - faceR * 0.11f))
                drawArc(
                    color = ink,
                    startAngle = 20f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx - faceR * 0.22f, cy + faceR * 0.08f),
                    size = Size(faceR * 0.44f, faceR * 0.26f),
                    style = stroke,
                )
                drawEditorialHeart(
                    center = Offset(cx + faceR * 0.76f, cy - faceR * 0.64f),
                    radius = faceR * 0.28f,
                    color = Color(0xFFD96464),
                )
            }

            Mood.GOOD_NIGHT -> {
                drawMatteDisc(cx, cy, faceR, Color(0xFFE4E0F7), Color(0xFFB8B0E2), Color(0xFF9187C8))
                drawSoftBlush(cx, cy, faceR, Color(0xFFDDA1BC).copy(alpha = 0.32f))
                val stroke = Stroke(width = faceR * 0.11f, cap = StrokeCap.Round)
                val ink = Color(0xFF3A3261)
                drawArc(
                    color = ink,
                    startAngle = 20f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx - faceR * 0.45f, cy - faceR * 0.11f),
                    size = Size(faceR * 0.26f, faceR * 0.17f),
                    style = stroke,
                )
                drawArc(
                    color = ink,
                    startAngle = 20f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx + faceR * 0.19f, cy - faceR * 0.11f),
                    size = Size(faceR * 0.26f, faceR * 0.17f),
                    style = stroke,
                )
                drawArc(
                    color = ink,
                    startAngle = 25f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(cx - faceR * 0.15f, cy + faceR * 0.13f),
                    size = Size(faceR * 0.30f, faceR * 0.17f),
                    style = stroke,
                )
                // Warm golden crescent moon + tiny star
                val moonCenter = Offset(cx + faceR * 0.74f, cy - faceR * 0.62f)
                val moonR = faceR * 0.28f
                drawCircle(color = Color(0xFFF3C860), radius = moonR, center = moonCenter)
                drawCircle(
                    color = Color(0xFFF5F3FC),
                    radius = moonR * 0.76f,
                    center = Offset(moonCenter.x + moonR * 0.38f, moonCenter.y - moonR * 0.22f),
                )
                drawCircle(color = Color(0xFFF3C860), radius = faceR * 0.07f, center = Offset(cx - faceR * 0.78f, cy - faceR * 0.56f))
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
    Mood.TIRED -> Color(0xFFAE8C64)
    Mood.MISS_YOU -> WorldColors.Pink
    Mood.GOOD_NIGHT -> WorldColors.Lavender
}

/**
 * Matte gouache disc with gentle directional warmth and crisp paper rim —
 * completely eliminates the glossy plastic-marble highlight spot.
 */
private fun DrawScope.drawMatteDisc(
    cx: Float,
    cy: Float,
    radius: Float,
    topWarm: Color,
    mid: Color,
    rim: Color,
) {
    drawCircle(
        brush = Brush.verticalGradient(
            colors = listOf(topWarm, mid, rim),
            startY = cy - radius,
            endY = cy + radius,
        ),
        radius = radius,
        center = Offset(cx, cy),
    )
    drawCircle(
        color = rim.copy(alpha = 0.45f),
        radius = radius,
        center = Offset(cx, cy),
        style = Stroke(width = (radius * 0.055f).coerceAtLeast(1f)),
    )
}

private fun DrawScope.drawSoftBlush(cx: Float, cy: Float, radius: Float, color: Color) {
    drawOval(
        color = color,
        topLeft = Offset(cx - radius * 0.60f, cy + radius * 0.06f),
        size = Size(radius * 0.26f, radius * 0.14f),
    )
    drawOval(
        color = color,
        topLeft = Offset(cx + radius * 0.34f, cy + radius * 0.06f),
        size = Size(radius * 0.26f, radius * 0.14f),
    )
}

private fun DrawScope.drawEditorialHeart(center: Offset, radius: Float, color: Color) {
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
