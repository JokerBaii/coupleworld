package com.coupleworld.app.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.coupleworld.app.data.model.MainTab

/**
 * Rich multi-color storybook / cozy-journal navigation icons (inspired by Finch & Nintendo Cozy UI).
 * Active tabs glow with full warm multi-hue richness; inactive tabs stay soft warm-muted yet layered.
 */
@Composable
fun WorldNavIcon(
    tab: MainTab,
    active: Boolean,
    @Suppress("UNUSED_PARAMETER") tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = (w * 0.068f).coerceAtLeast(1.3.dp.toPx())
        val ink = if (active) Color(0xFF33472B) else Color(0xFF7B8073)
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (tab) {
            MainTab.HOME -> {
                val wallFill = if (active) Color(0xFFFFF4DC) else Color(0xFFEDEAE0)
                val roofFill = if (active) Color(0xFF6A9954) else Color(0xFFB5BDAE)
                val doorFill = if (active) Color(0xFFE38B6F) else Color(0xFFC8C5BA)
                val glowFill = if (active) Color(0xFFFFD86B) else Color(0xFFDCD8CC)

                // Cottage walls
                val body = Path().apply {
                    moveTo(w * 0.22f, h * 0.44f)
                    lineTo(w * 0.78f, h * 0.44f)
                    lineTo(w * 0.78f, h * 0.84f)
                    quadraticTo(w * 0.78f, h * 0.89f, w * 0.72f, h * 0.89f)
                    lineTo(w * 0.28f, h * 0.89f)
                    quadraticTo(w * 0.22f, h * 0.89f, w * 0.22f, h * 0.84f)
                    close()
                }
                drawPath(body, color = wallFill)
                drawPath(body, color = ink, style = stroke)

                // Cozy pitched roof
                val roof = Path().apply {
                    moveTo(w * 0.50f, h * 0.12f)
                    lineTo(w * 0.89f, h * 0.46f)
                    lineTo(w * 0.78f, h * 0.48f)
                    lineTo(w * 0.50f, h * 0.25f)
                    lineTo(w * 0.22f, h * 0.48f)
                    lineTo(w * 0.11f, h * 0.46f)
                    close()
                }
                drawPath(roof, color = roofFill)
                drawPath(roof, color = ink, style = stroke)

                // Warm arched door
                drawRoundRect(
                    color = doorFill,
                    topLeft = Offset(w * 0.41f, h * 0.58f),
                    size = Size(w * 0.18f, h * 0.30f),
                    cornerRadius = CornerRadius(w * 0.09f, w * 0.09f),
                )
                // Warm attic round window
                drawCircle(color = glowFill, radius = w * 0.075f, center = Offset(w * 0.50f, h * 0.41f))
                drawCircle(color = ink, radius = w * 0.075f, center = Offset(w * 0.50f, h * 0.41f), style = Stroke(width = sw * 0.8f))
            }

            MainTab.FOOTPRINT -> {
                val pathColor = if (active) Color(0xFF9EBC89) else Color(0xFFC5C7BC)
                val node1 = if (active) Color(0xFF6A9954) else Color(0xFFAFB4A7)
                val node2 = if (active) Color(0xFFF2BE54) else Color(0xFFC7C4B8)
                val node3 = if (active) Color(0xFFE57F78) else Color(0xFFAFB4A7)

                val trail = Path().apply {
                    moveTo(w * 0.20f, h * 0.78f)
                    cubicTo(w * 0.22f, h * 0.48f, w * 0.54f, h * 0.62f, w * 0.55f, h * 0.44f)
                    cubicTo(w * 0.56f, h * 0.24f, w * 0.78f, h * 0.30f, w * 0.80f, h * 0.22f)
                }
                drawPath(trail, color = pathColor, style = Stroke(width = sw * 1.45f, cap = StrokeCap.Round))
                drawCircle(color = node1, radius = w * 0.13f, center = Offset(w * 0.20f, h * 0.78f))
                drawCircle(color = ink, radius = w * 0.13f, center = Offset(w * 0.20f, h * 0.78f), style = stroke)

                drawCircle(color = node2, radius = w * 0.11f, center = Offset(w * 0.53f, h * 0.49f))
                drawCircle(color = ink, radius = w * 0.11f, center = Offset(w * 0.53f, h * 0.49f), style = stroke)

                drawCircle(color = node3, radius = w * 0.14f, center = Offset(w * 0.80f, h * 0.22f))
                drawCircle(color = ink, radius = w * 0.14f, center = Offset(w * 0.80f, h * 0.22f), style = stroke)
            }

            MainTab.MAP -> {
                val meadow = if (active) Color(0xFFCDE2BA) else Color(0xFFE1E2DA)
                val pinBody = if (active) Color(0xFFE57F78) else Color(0xFFB5B9AC)
                val pinCore = if (active) Color(0xFFFFF5DC) else Color(0xFFF5F3EC)

                drawOval(
                    color = meadow,
                    topLeft = Offset(w * 0.16f, h * 0.70f),
                    size = Size(w * 0.68f, h * 0.20f),
                )
                val pin = Path().apply {
                    moveTo(w * 0.50f, h * 0.80f)
                    cubicTo(w * 0.23f, h * 0.56f, w * 0.20f, h * 0.34f, w * 0.25f, h * 0.24f)
                    cubicTo(w * 0.31f, h * 0.12f, w * 0.69f, h * 0.12f, w * 0.75f, h * 0.24f)
                    cubicTo(w * 0.80f, h * 0.34f, w * 0.77f, h * 0.56f, w * 0.50f, h * 0.80f)
                    close()
                }
                drawPath(pin, color = pinBody)
                drawPath(pin, color = ink, style = stroke)
                drawCircle(color = pinCore, radius = w * 0.12f, center = Offset(w * 0.50f, h * 0.37f))
                drawCircle(color = ink, radius = w * 0.12f, center = Offset(w * 0.50f, h * 0.37f), style = Stroke(width = sw * 0.8f))
            }

            MainTab.DIARY -> {
                val cover = if (active) Color(0xFF7CA666) else Color(0xFFBDC3B5)
                val pages = if (active) Color(0xFFFFF8E8) else Color(0xFFF0EDE5)
                val ribbon = if (active) Color(0xFFE57F78) else Color(0xFFC5B9B4)

                // Back cream pages peeking out
                drawRoundRect(
                    color = pages,
                    topLeft = Offset(w * 0.24f, h * 0.19f),
                    size = Size(w * 0.58f, h * 0.67f),
                    cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
                )
                // Front linen cover
                drawRoundRect(
                    color = cover,
                    topLeft = Offset(w * 0.18f, h * 0.14f),
                    size = Size(w * 0.60f, h * 0.69f),
                    cornerRadius = CornerRadius(w * 0.11f, w * 0.11f),
                )
                drawRoundRect(
                    color = ink,
                    topLeft = Offset(w * 0.18f, h * 0.14f),
                    size = Size(w * 0.60f, h * 0.69f),
                    cornerRadius = CornerRadius(w * 0.11f, w * 0.11f),
                    style = stroke,
                )
                // Spine band
                drawLine(color = ink.copy(alpha = 0.65f), start = Offset(w * 0.32f, h * 0.16f), end = Offset(w * 0.32f, h * 0.81f), strokeWidth = sw * 0.9f)
                // Bookmark ribbon
                val rib = Path().apply {
                    moveTo(w * 0.56f, h * 0.78f)
                    lineTo(w * 0.69f, h * 0.78f)
                    lineTo(w * 0.69f, h * 0.93f)
                    lineTo(w * 0.625f, h * 0.87f)
                    lineTo(w * 0.56f, h * 0.93f)
                    close()
                }
                drawPath(rib, color = ribbon)
                // Cream label plaque on cover
                drawRoundRect(
                    color = pages,
                    topLeft = Offset(w * 0.42f, h * 0.33f),
                    size = Size(w * 0.25f, h * 0.18f),
                    cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
                )
            }

            MainTab.SETTINGS -> {
                val track = if (active) Color(0xFFD6DEC9) else Color(0xFFDCDBD3)
                val knob1 = if (active) Color(0xFF6A9954) else Color(0xFFB5BAAD)
                val knob2 = if (active) Color(0xFFF2BE54) else Color(0xFFC5C2B7)

                drawRoundRect(
                    color = track,
                    topLeft = Offset(w * 0.14f, h * 0.28f),
                    size = Size(w * 0.72f, h * 0.12f),
                    cornerRadius = CornerRadius(h * 0.06f, h * 0.06f),
                )
                drawRoundRect(
                    color = track,
                    topLeft = Offset(w * 0.14f, h * 0.60f),
                    size = Size(w * 0.72f, h * 0.12f),
                    cornerRadius = CornerRadius(h * 0.06f, h * 0.06f),
                )
                drawCircle(color = knob1, radius = w * 0.14f, center = Offset(w * 0.36f, h * 0.34f))
                drawCircle(color = ink, radius = w * 0.14f, center = Offset(w * 0.36f, h * 0.34f), style = stroke)

                drawCircle(color = knob2, radius = w * 0.14f, center = Offset(w * 0.64f, h * 0.66f))
                drawCircle(color = ink, radius = w * 0.14f, center = Offset(w * 0.64f, h * 0.66f), style = stroke)
            }
        }
    }
}

enum class WorldGlyph {
    BELL,
    HEART,
    BATTERY,
    LOCATION,
    TRENDS,
    SHIELD,
    DIARY,
    SUN,
    CLOCK,
    PEN,
}

/**
 * Rich, multi-color storybook illustrated icons (3-5 warm colors + subtle warm-ink contour)
 * so UI badges feel charming, alive, and handcrafted alongside the 3D miniature scenes.
 */
@Composable
fun WorldDuotoneGlyph(
    glyph: WorldGlyph,
    @Suppress("UNUSED_PARAMETER") tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = (w * 0.062f).coerceAtLeast(1.25.dp.toPx())
        val ink = Color(0xFF3A4333)
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (glyph) {
            WorldGlyph.BATTERY -> {
                // Multi-color cozy energy battery: cream shell, lush sage fill, golden bolt, brass cap
                drawRoundRect(
                    color = Color(0xFFFFF8E8),
                    topLeft = Offset(w * 0.10f, h * 0.24f),
                    size = Size(w * 0.68f, h * 0.52f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF8CC46D), Color(0xFF5D8F47))),
                    topLeft = Offset(w * 0.15f, h * 0.29f),
                    size = Size(w * 0.46f, h * 0.42f),
                    cornerRadius = CornerRadius(w * 0.09f, w * 0.09f),
                )
                drawRoundRect(
                    color = ink,
                    topLeft = Offset(w * 0.10f, h * 0.24f),
                    size = Size(w * 0.68f, h * 0.52f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                    style = stroke,
                )
                // Honey-brass terminal cap
                drawRoundRect(
                    color = Color(0xFFE7B655),
                    topLeft = Offset(w * 0.81f, h * 0.39f),
                    size = Size(w * 0.11f, h * 0.22f),
                    cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
                )
                drawRoundRect(
                    color = ink,
                    topLeft = Offset(w * 0.81f, h * 0.39f),
                    size = Size(w * 0.11f, h * 0.22f),
                    cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
                    style = Stroke(width = sw * 0.85f),
                )
                // Warm golden lightning bolt
                val bolt = Path().apply {
                    moveTo(w * 0.48f, h * 0.32f)
                    lineTo(w * 0.34f, h * 0.52f)
                    lineTo(w * 0.44f, h * 0.52f)
                    lineTo(w * 0.40f, h * 0.68f)
                    lineTo(w * 0.56f, h * 0.47f)
                    lineTo(w * 0.46f, h * 0.47f)
                    close()
                }
                drawPath(bolt, color = Color(0xFFFFD868))
                drawPath(bolt, color = Color(0xFF7B4F19), style = Stroke(width = sw * 0.65f, join = StrokeJoin.Round))
            }

            WorldGlyph.DIARY -> {
                // Multi-color storybook hardcover diary: warm rose cover, cream pages, gold clasp, coral ribbon
                drawRoundRect(
                    color = Color(0xFFFFF7E6),
                    topLeft = Offset(w * 0.22f, h * 0.18f),
                    size = Size(w * 0.62f, h * 0.68f),
                    cornerRadius = CornerRadius(w * 0.11f, w * 0.11f),
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFF09992), Color(0xFFD9726C))),
                    topLeft = Offset(w * 0.16f, h * 0.13f),
                    size = Size(w * 0.62f, h * 0.69f),
                    cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
                )
                drawRoundRect(
                    color = ink,
                    topLeft = Offset(w * 0.16f, h * 0.13f),
                    size = Size(w * 0.62f, h * 0.69f),
                    cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
                    style = stroke,
                )
                // Spine stripe
                drawLine(color = Color(0xFFB5514C), start = Offset(w * 0.30f, h * 0.15f), end = Offset(w * 0.30f, h * 0.80f), strokeWidth = sw * 1.1f)
                // Cream title label
                drawRoundRect(
                    color = Color(0xFFFFFAF0),
                    topLeft = Offset(w * 0.40f, h * 0.28f),
                    size = Size(w * 0.28f, h * 0.22f),
                    cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                )
                // Tiny gold clasp on right edge
                drawRoundRect(
                    color = Color(0xFFF3C662),
                    topLeft = Offset(w * 0.70f, h * 0.44f),
                    size = Size(w * 0.14f, h * 0.13f),
                    cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                )
                // Sage bookmark ribbon
                val rib = Path().apply {
                    moveTo(w * 0.48f, h * 0.79f)
                    lineTo(w * 0.60f, h * 0.79f)
                    lineTo(w * 0.60f, h * 0.94f)
                    lineTo(w * 0.54f, h * 0.88f)
                    lineTo(w * 0.48f, h * 0.94f)
                    close()
                }
                drawPath(rib, color = Color(0xFF74A05C))
            }

            WorldGlyph.SHIELD -> {
                // Multi-color sky-blue & cream botanical shield with golden rim and emerald check
                val shield = Path().apply {
                    moveTo(w * 0.50f, h * 0.11f)
                    lineTo(w * 0.84f, h * 0.24f)
                    cubicTo(w * 0.84f, h * 0.58f, w * 0.71f, h * 0.77f, w * 0.50f, h * 0.89f)
                    cubicTo(w * 0.29f, h * 0.77f, w * 0.16f, h * 0.58f, w * 0.16f, h * 0.24f)
                    close()
                }
                drawPath(
                    shield,
                    brush = Brush.verticalGradient(listOf(Color(0xFF8CC1E8), Color(0xFF5A94C2))),
                )
                drawPath(shield, color = ink, style = stroke)

                // Inner warm cream crest
                val crest = Path().apply {
                    moveTo(w * 0.50f, h * 0.21f)
                    lineTo(w * 0.73f, h * 0.30f)
                    cubicTo(w * 0.73f, h * 0.54f, w * 0.64f, h * 0.68f, w * 0.50f, h * 0.77f)
                    cubicTo(w * 0.36f, h * 0.68f, w * 0.27f, h * 0.54f, w * 0.27f, h * 0.30f)
                    close()
                }
                drawPath(crest, color = Color(0xFFFFFBF2))
                val check = Path().apply {
                    moveTo(w * 0.38f, h * 0.49f)
                    lineTo(w * 0.47f, h * 0.59f)
                    lineTo(w * 0.64f, h * 0.40f)
                }
                drawPath(check, color = Color(0xFF5C8D47), style = Stroke(width = sw * 1.45f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            WorldGlyph.BELL -> {
                val bell = Path().apply {
                    moveTo(w * 0.50f, h * 0.16f)
                    cubicTo(w * 0.28f, h * 0.16f, w * 0.23f, h * 0.38f, w * 0.23f, h * 0.57f)
                    lineTo(w * 0.15f, h * 0.73f)
                    lineTo(w * 0.85f, h * 0.73f)
                    lineTo(w * 0.77f, h * 0.57f)
                    cubicTo(w * 0.77f, h * 0.38f, w * 0.72f, h * 0.16f, w * 0.50f, h * 0.16f)
                    close()
                }
                drawCircle(color = Color(0xFFD99534), radius = w * 0.10f, center = Offset(w * 0.50f, h * 0.77f))
                drawPath(bell, brush = Brush.verticalGradient(listOf(Color(0xFFFCE08B), Color(0xFFE7AE41))))
                drawPath(bell, color = ink, style = stroke)
                drawLine(color = Color(0xFFFFF7DB), start = Offset(w * 0.36f, h * 0.34f), end = Offset(w * 0.32f, h * 0.54f), strokeWidth = sw * 0.9f, cap = StrokeCap.Round)
            }

            WorldGlyph.HEART -> {
                val heart = Path().apply {
                    moveTo(w * 0.50f, h * 0.85f)
                    cubicTo(w * 0.12f, h * 0.58f, w * 0.11f, h * 0.22f, w * 0.34f, h * 0.18f)
                    cubicTo(w * 0.44f, h * 0.16f, w * 0.49f, h * 0.25f, w * 0.50f, h * 0.30f)
                    cubicTo(w * 0.51f, h * 0.25f, w * 0.56f, h * 0.16f, w * 0.66f, h * 0.18f)
                    cubicTo(w * 0.89f, h * 0.22f, w * 0.88f, h * 0.58f, w * 0.50f, h * 0.85f)
                    close()
                }
                drawPath(heart, brush = Brush.verticalGradient(listOf(Color(0xFFF49D96), Color(0xFFD96462))))
                drawPath(heart, color = Color(0xFF7D3434), style = stroke)
                drawCircle(color = Color(0xFFFFDFDC).copy(alpha = 0.85f), radius = w * 0.06f, center = Offset(w * 0.33f, h * 0.34f))
            }

            WorldGlyph.LOCATION -> {
                drawOval(color = Color(0xFFC8E0B4), topLeft = Offset(w * 0.18f, h * 0.72f), size = Size(w * 0.64f, h * 0.18f))
                val pin = Path().apply {
                    moveTo(w * 0.50f, h * 0.82f)
                    cubicTo(w * 0.23f, h * 0.57f, w * 0.20f, h * 0.35f, w * 0.25f, h * 0.25f)
                    cubicTo(w * 0.31f, h * 0.13f, w * 0.69f, h * 0.13f, w * 0.75f, h * 0.25f)
                    cubicTo(w * 0.80f, h * 0.35f, w * 0.77f, h * 0.57f, w * 0.50f, h * 0.82f)
                    close()
                }
                drawPath(pin, brush = Brush.verticalGradient(listOf(Color(0xFFF1958E), Color(0xFFD76661))))
                drawPath(pin, color = ink, style = stroke)
                drawCircle(color = Color(0xFFFFF8E8), radius = w * 0.12f, center = Offset(w * 0.50f, h * 0.38f))
            }

            WorldGlyph.TRENDS -> {
                val barW = w * 0.18f
                drawRoundRect(color = Color(0xFFF4C55E), topLeft = Offset(w * 0.14f, h * 0.50f), size = Size(barW, h * 0.34f), cornerRadius = CornerRadius(barW / 2f, barW / 2f))
                drawRoundRect(color = Color(0xFFE7867F), topLeft = Offset(w * 0.41f, h * 0.34f), size = Size(barW, h * 0.50f), cornerRadius = CornerRadius(barW / 2f, barW / 2f))
                drawRoundRect(color = Color(0xFF6B9A54), topLeft = Offset(w * 0.68f, h * 0.18f), size = Size(barW, h * 0.66f), cornerRadius = CornerRadius(barW / 2f, barW / 2f))
                drawRoundRect(color = ink, topLeft = Offset(w * 0.14f, h * 0.50f), size = Size(barW, h * 0.34f), cornerRadius = CornerRadius(barW / 2f, barW / 2f), style = Stroke(width = sw * 0.8f))
                drawRoundRect(color = ink, topLeft = Offset(w * 0.41f, h * 0.34f), size = Size(barW, h * 0.50f), cornerRadius = CornerRadius(barW / 2f, barW / 2f), style = Stroke(width = sw * 0.8f))
                drawRoundRect(color = ink, topLeft = Offset(w * 0.68f, h * 0.18f), size = Size(barW, h * 0.66f), cornerRadius = CornerRadius(barW / 2f, barW / 2f), style = Stroke(width = sw * 0.8f))
            }

            WorldGlyph.SUN -> {
                drawCircle(color = Color(0xFFFDE59D), radius = w * 0.34f, center = Offset(w * 0.50f, h * 0.50f))
                drawCircle(color = Color(0xFFF0B43E), radius = w * 0.24f, center = Offset(w * 0.50f, h * 0.50f))
                drawCircle(color = ink, radius = w * 0.24f, center = Offset(w * 0.50f, h * 0.50f), style = stroke)
            }

            WorldGlyph.CLOCK -> {
                drawCircle(color = Color(0xFFF3C662), radius = w * 0.38f, center = Offset(w * 0.50f, h * 0.50f))
                drawCircle(color = Color(0xFFFFFAF0), radius = w * 0.30f, center = Offset(w * 0.50f, h * 0.50f))
                drawCircle(color = ink, radius = w * 0.38f, center = Offset(w * 0.50f, h * 0.50f), style = stroke)
                drawLine(color = Color(0xFF5D8A47), start = Offset(w * 0.50f, h * 0.50f), end = Offset(w * 0.50f, h * 0.29f), strokeWidth = sw * 1.1f, cap = StrokeCap.Round)
                drawLine(color = Color(0xFFD96D68), start = Offset(w * 0.50f, h * 0.50f), end = Offset(w * 0.66f, h * 0.56f), strokeWidth = sw * 1.1f, cap = StrokeCap.Round)
            }

            WorldGlyph.PEN -> {
                val nib = Path().apply {
                    moveTo(w * 0.74f, h * 0.16f)
                    lineTo(w * 0.84f, h * 0.26f)
                    lineTo(w * 0.36f, h * 0.74f)
                    lineTo(w * 0.18f, h * 0.82f)
                    lineTo(w * 0.26f, h * 0.64f)
                    close()
                }
                drawPath(nib, color = Color(0xFF6B9A54))
                drawPath(nib, color = ink, style = stroke)
            }
        }
    }
}
