package com.coupleworld.app.core.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coupleworld.app.R
import kotlinx.coroutines.launch

/** Normalized bounds keep scene composition independent of the device size. */
data class SceneBounds(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
)

enum class HeroMotion { SWAY, LIFT, DRIVE, WIGGLE, PULSE, FLASH }

enum class PageTheme { DIARY, MAP }

@Composable
private fun LayeredHeroScene(
    @DrawableRes background: Int,
    description: String,
    modifier: Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    content: @Composable BoxWithConstraintsScope.() -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxWidth().clip(WorldHeroShape)) {
        Image(
            painter = painterResource(background),
            contentDescription = description,
            contentScale = contentScale,
            modifier = Modifier.fillMaxSize(),
        )
        BoxWithConstraints(Modifier.fillMaxSize()) {
            content()
        }
    }
}

@Composable
private fun BoxWithConstraintsScope.TapSprite(
    description: String,
    bounds: SceneBounds,
    motion: HeroMotion,
    mirrored: Boolean = false,
) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val p = progress.value
    val intensity = kotlin.math.abs(p).coerceIn(0f, 1f)

    LaunchedEffect(pressed) {
        if (motion == HeroMotion.FLASH && pressed) return@LaunchedEffect
        progress.stop()
        if (pressed) {
            progress.animateTo(1f, tween(72, easing = FastOutSlowInEasing))
        } else {
            progress.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = when (motion) {
                        HeroMotion.SWAY, HeroMotion.WIGGLE -> .28f
                        HeroMotion.LIFT -> .48f
                        HeroMotion.DRIVE -> .54f
                        HeroMotion.PULSE, HeroMotion.FLASH -> .62f
                    },
                    stiffness = when (motion) {
                        HeroMotion.SWAY, HeroMotion.WIGGLE -> 105f
                        HeroMotion.LIFT -> 90f
                        HeroMotion.DRIVE -> 125f
                        HeroMotion.PULSE, HeroMotion.FLASH -> Spring.StiffnessMediumLow
                    },
                ),
            )
        }
    }

    val playFlash: () -> Unit = {
        if (motion == HeroMotion.FLASH) scope.launch {
            progress.stop()
            progress.snapTo(1f)
            progress.animateTo(0f, tween(260, easing = FastOutSlowInEasing))
        }
        Unit
    }

    Box(
        modifier = Modifier
            .offset(x = maxWidth * bounds.x, y = maxHeight * bounds.y)
            .size(width = maxWidth * bounds.width, height = maxHeight * bounds.height)
            .semantics { contentDescription = description }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClickLabel = description,
                onClick = playFlash,
            ),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            if (intensity > .01f) {
                val glow = when (motion) {
                    HeroMotion.FLASH -> Color.White
                    HeroMotion.LIFT, HeroMotion.SWAY -> WorldColors.Sun
                    HeroMotion.DRIVE, HeroMotion.WIGGLE -> WorldColors.SageLight
                    HeroMotion.PULSE -> WorldColors.Pink
                }
                drawCircle(
                    color = glow.copy(alpha = intensity * if (motion == HeroMotion.FLASH) .58f else .25f),
                    radius = size.minDimension * (.40f + (1f - intensity) * .18f),
                    center = center,
                )
                repeat(3) { index ->
                    val side = if ((index + if (mirrored) 1 else 0) % 2 == 0) 1f else -1f
                    drawCircle(
                        color = glow.copy(alpha = intensity * .55f),
                        radius = (2.2f + index).dp.toPx(),
                        center = Offset(
                            center.x + side * size.width * (.22f + index * .08f),
                            center.y - intensity * size.height * (.12f + index * .13f),
                        ),
                    )
                }
            }
        }
    }
}

@Composable
fun BoxWithConstraintsScope.WaterRippleLayer(
    bounds: SceneBounds,
    description: String = "水面",
) {
    val progress = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    var origin by remember { mutableStateOf(Offset.Unspecified) }
    var measuredSize by remember { mutableStateOf(IntSize.Zero) }

    fun play(at: Offset) {
        origin = at
        scope.launch {
            progress.stop()
            progress.snapTo(0f)
            progress.animateTo(1f, tween(760, easing = FastOutSlowInEasing))
        }
    }

    Canvas(
        Modifier
            .offset(x = maxWidth * bounds.x, y = maxHeight * bounds.y)
            .size(width = maxWidth * bounds.width, height = maxHeight * bounds.height)
            .onSizeChanged { measuredSize = it }
            .semantics {
                contentDescription = description
                role = Role.Button
                onClick(label = "泛起涟漪") {
                    play(Offset(measuredSize.width / 2f, measuredSize.height / 2f))
                    true
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(onTap = { play(it) })
            },
    ) {
        if (origin != Offset.Unspecified && progress.value < 1f) {
            repeat(3) { index ->
                val local = (progress.value - index * .11f).coerceIn(0f, 1f)
                if (local > 0f) {
                    val radius = size.minDimension * (.06f + local * .38f)
                    drawOval(
                        color = Color.White.copy(alpha = (1f - local) * (.42f - index * .08f)),
                        topLeft = Offset(origin.x - radius, origin.y - radius * .28f),
                        size = Size(radius * 2f, radius * .56f),
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                }
            }
        }
    }
}

@Composable
private fun BoxWithConstraintsScope.HeartConnection(bounds: SceneBounds) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val p = progress.value
    val intensity = kotlin.math.abs(p).coerceIn(0f, 1f)
    val pulse = 1f + intensity * .10f

    Box(
        Modifier
            .offset(x = maxWidth * bounds.x, y = maxHeight * bounds.y)
            .size(width = maxWidth * bounds.width, height = maxHeight * bounds.height)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClickLabel = "点亮连接",
            ) {
                scope.launch {
                    progress.stop()
                    progress.animateTo(1f, tween(80, easing = FastOutSlowInEasing))
                    progress.animateTo(0f, spring(dampingRatio = .46f, stiffness = 115f))
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val path = Path().apply {
                moveTo(0f, size.height * .72f)
                cubicTo(size.width * .28f, 0f, size.width * .72f, 0f, size.width, size.height * .72f)
            }
            drawPath(
                path,
                color = WorldColors.Pink.copy(alpha = intensity * .92f),
                style = Stroke(
                    width = 2.5.dp.toPx(),
                    pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 5.dp.toPx())),
                ),
            )
        }
        Text(
            "♥",
            color = WorldColors.Pink,
            fontSize = 26.sp,
            modifier = Modifier.graphicsLayer { alpha = intensity; scaleX = pulse; scaleY = pulse },
        )
    }
}

@Composable
fun BoxWithConstraintsScope.FlippingBook(bounds: SceneBounds, theme: PageTheme) {
    val rotation = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var page by remember { mutableIntStateOf(0) }
    var flipping by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val density = LocalDensity.current

    fun flip() {
        if (flipping) return
        scope.launch {
            flipping = true
            try {
                rotation.animateTo(-88f, tween(230, easing = FastOutSlowInEasing))
                page += 1
                rotation.snapTo(88f)
                rotation.animateTo(0f, spring(dampingRatio = .78f, stiffness = 220f))
            } finally {
                flipping = false
            }
        }
    }

    BoxWithConstraints(
        Modifier
            .offset(x = maxWidth * bounds.x, y = maxHeight * bounds.y)
            .size(width = maxWidth * bounds.width, height = maxHeight * bounds.height)
            .semantics {
                contentDescription = "翻一页"
                stateDescription = "第 ${page + 1} 页"
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClickLabel = "翻一页",
                onClick = ::flip,
            ),
    ) {
        Surface(
            modifier = Modifier
                .offset(x = maxWidth * .50f, y = maxHeight * .20f)
                .size(width = maxWidth * .37f, height = maxHeight * .58f)
                .graphicsLayer {
                    alpha = if (flipping) 1f else 0f
                    rotationY = rotation.value
                    transformOrigin = TransformOrigin(0f, .5f)
                    cameraDistance = 12f * density.density
                },
            color = WorldColors.Cream,
            shape = RoundedCornerShape(topEnd = 13.dp, bottomEnd = 13.dp),
            shadowElevation = 1.dp,
        ) {
            PageDecoration(theme, page)
        }
    }
}

/** One-shot map route: tap anywhere in [bounds] to replay from the beginning. */
@Composable
fun BoxWithConstraintsScope.MapRoutePlayback(bounds: SceneBounds) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val interaction = remember { MutableInteractionSource() }
    val p = progress.value.coerceIn(0f, 1f)

    Canvas(
        Modifier
            .offset(x = maxWidth * bounds.x, y = maxHeight * bounds.y)
            .size(width = maxWidth * bounds.width, height = maxHeight * bounds.height)
            .semantics {
                contentDescription = "今日轨迹"
                stateDescription = if (p in .001f..0.999f) "播放中" else "可播放"
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClickLabel = "播放今日轨迹",
            ) {
                scope.launch {
                    progress.stop()
                    progress.snapTo(0f)
                    progress.animateTo(1f, tween(680, easing = FastOutSlowInEasing))
                }
            },
    ) {
        if (p > .001f) {
            val points = listOf(
                Offset(size.width * .27f, size.height * .60f),
                Offset(size.width * .43f, size.height * .49f),
                Offset(size.width * .53f, size.height * .64f),
                Offset(size.width * .68f, size.height * .53f),
                Offset(size.width * .76f, size.height * .37f),
            )
            val segments = points.size - 1
            val reached = p * segments
            repeat(segments) { index ->
                val local = (reached - index).coerceIn(0f, 1f)
                if (local > 0f) {
                    val start = points[index]
                    val end = points[index + 1]
                    val visibleEnd = Offset(
                        start.x + (end.x - start.x) * local,
                        start.y + (end.y - start.y) * local,
                    )
                    drawLine(
                        color = WorldColors.Pink.copy(alpha = .82f),
                        start = start,
                        end = visibleEnd,
                        strokeWidth = 2.dp.toPx(),
                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                            floatArrayOf(7.dp.toPx(), 5.dp.toPx()),
                        ),
                    )
                }
            }
            val pointIndex = reached.toInt().coerceAtMost(segments - 1)
            val local = (reached - pointIndex).coerceIn(0f, 1f)
            val start = points[pointIndex]
            val end = points[pointIndex + 1]
            drawCircle(
                color = WorldColors.Pink,
                radius = 4.dp.toPx(),
                center = Offset(
                    start.x + (end.x - start.x) * local,
                    start.y + (end.y - start.y) * local,
                ),
            )
        }
    }
}

/** A localized camera result: crisp shutter flash, never a scale/glow on the whole hero. */
@Composable
fun BoxWithConstraintsScope.CameraShutterFlash(bounds: SceneBounds) {
    val flash = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val interaction = remember { MutableInteractionSource() }
    Canvas(
        Modifier
            .offset(x = maxWidth * bounds.x, y = maxHeight * bounds.y)
            .size(width = maxWidth * bounds.width, height = maxHeight * bounds.height)
            .semantics { contentDescription = "拍一张照片" }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClickLabel = "拍一张照片",
            ) {
                scope.launch {
                    flash.stop()
                    flash.snapTo(1f)
                    flash.animateTo(0f, tween(260, easing = FastOutSlowInEasing))
                }
            },
    ) {
        val alpha = flash.value.coerceIn(0f, 1f)
        if (alpha > .001f) {
            drawCircle(Color.White.copy(alpha = alpha * .82f), size.minDimension * .48f, center)
            val inset = size.minDimension * .14f
            val arm = size.minDimension * .16f
            val stroke = 2.dp.toPx()
            val tint = WorldColors.SageDark.copy(alpha = alpha)
            drawLine(tint, Offset(inset, inset), Offset(inset + arm, inset), stroke)
            drawLine(tint, Offset(inset, inset), Offset(inset, inset + arm), stroke)
            drawLine(tint, Offset(size.width - inset, inset), Offset(size.width - inset - arm, inset), stroke)
            drawLine(tint, Offset(size.width - inset, inset), Offset(size.width - inset, inset + arm), stroke)
            drawLine(tint, Offset(inset, size.height - inset), Offset(inset + arm, size.height - inset), stroke)
            drawLine(tint, Offset(inset, size.height - inset), Offset(inset, size.height - inset - arm), stroke)
            drawLine(tint, Offset(size.width - inset, size.height - inset), Offset(size.width - inset - arm, size.height - inset), stroke)
            drawLine(tint, Offset(size.width - inset, size.height - inset), Offset(size.width - inset, size.height - inset - arm), stroke)
        }
    }
}

@Composable
private fun PageDecoration(theme: PageTheme, page: Int) {
    Canvas(Modifier.fillMaxSize().padding(10.dp)) {
        if (theme == PageTheme.MAP) {
            val river = Path().apply {
                moveTo(size.width * .15f, size.height)
                cubicTo(size.width * .8f, size.height * .72f, size.width * .12f, size.height * .34f, size.width * .72f, 0f)
            }
            drawPath(river, Color(0xFFB8D9D3), style = Stroke(6.dp.toPx()))
            drawCircle(WorldColors.Pink, 6.dp.toPx(), Offset(size.width * (.62f + page % 2 * .08f), size.height * .42f))
            drawCircle(WorldColors.Sage, 4.dp.toPx(), Offset(size.width * .28f, size.height * .72f))
        } else {
            val accent = if (page % 2 == 0) WorldColors.Pink else WorldColors.Sage
            drawCircle(accent.copy(alpha = .72f), 8.dp.toPx(), Offset(size.width * .68f, size.height * .28f))
            drawCircle(WorldColors.Sun.copy(alpha = .85f), 4.dp.toPx(), Offset(size.width * .35f, size.height * .62f))
            drawLine(WorldColors.Sage.copy(alpha = .55f), Offset(size.width * .2f, size.height * .78f), Offset(size.width * .72f, size.height * .48f), 2.dp.toPx())
        }
    }
}

@Composable
private fun ConnectionBadge(days: Int, modifier: Modifier = Modifier) {
    Surface(modifier, shape = RoundedCornerShape(24.dp), color = WorldColors.Cream.copy(alpha = .94f), shadowElevation = 3.dp) {
        androidx.compose.foundation.layout.Column(
            Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("我们已经连接", style = MaterialTheme.typography.labelMedium, color = WorldColors.Muted)
            Text(days.toString(), fontSize = 30.sp, fontWeight = FontWeight.Bold, color = WorldColors.SageDark)
            Text("天", style = MaterialTheme.typography.labelMedium, color = WorldColors.SageDark)
        }
    }
}

@Composable
fun WelcomeSceneHero(modifier: Modifier = Modifier) {
    LayeredHeroScene(R.drawable.hero_welcome, "树屋、河流与小屋", modifier) {
        TapSprite("摇一摇秋千", SceneBounds(.29f, .17f, .18f, .48f), HeroMotion.SWAY)
        WaterRippleLayer(SceneBounds(.27f, .48f, .50f, .45f))
    }
}

@Composable
fun HomeSceneHero(days: Int, modifier: Modifier = Modifier) {
    LayeredHeroScene(R.drawable.hero_home, "湖泊与群山", modifier) {
        TapSprite("点亮树屋", SceneBounds(.00f, .08f, .43f, .86f), HeroMotion.PULSE)
        TapSprite("放飞热气球", SceneBounds(.76f, .04f, .18f, .45f), HeroMotion.LIFT)
        WaterRippleLayer(SceneBounds(.24f, .48f, .58f, .48f))
        ConnectionBadge(days, Modifier.align(Alignment.Center))
    }
}

@Composable
fun PairingSceneHero(modifier: Modifier = Modifier) {
    LayeredHeroScene(R.drawable.hero_pairing, "两座相连的小屋", modifier) {
        TapSprite("左边的小屋", SceneBounds(.02f, .18f, .36f, .76f), HeroMotion.PULSE)
        TapSprite("右边的小屋", SceneBounds(.62f, .18f, .36f, .76f), HeroMotion.PULSE, mirrored = true)
        TapSprite("打开信箱", SceneBounds(.00f, .48f, .16f, .43f), HeroMotion.WIGGLE)
        TapSprite("放飞热气球", SceneBounds(.87f, .00f, .12f, .34f), HeroMotion.LIFT)
        HeartConnection(SceneBounds(.34f, .16f, .32f, .34f))
    }
}

@Composable
fun PermissionsSceneHero(modifier: Modifier = Modifier) {
    LayeredHeroScene(R.drawable.hero_permissions, "授权日记花园", modifier, ContentScale.Crop) {
        FlippingBook(SceneBounds(.18f, .18f, .66f, .72f), PageTheme.MAP)
    }
}

@Composable
fun FootprintSceneHero(modifier: Modifier = Modifier) {
    LayeredHeroScene(R.drawable.hero_footprint, "露营足迹花园", modifier) {
        TapSprite("回忆小屋", SceneBounds(.00f, .16f, .28f, .72f), HeroMotion.PULSE)
        TapSprite("开动露营车", SceneBounds(.48f, .10f, .40f, .70f), HeroMotion.DRIVE)
        TapSprite("打开野餐篮", SceneBounds(.27f, .52f, .43f, .43f), HeroMotion.PULSE)
        TapSprite("拍一张照片", SceneBounds(.79f, .55f, .19f, .35f), HeroMotion.FLASH)
    }
}

@Composable
fun DiarySceneHero(modifier: Modifier = Modifier) {
    LayeredHeroScene(R.drawable.hero_diary, "月亮日记花园", modifier, ContentScale.Fit) {
        FlippingBook(SceneBounds(.16f, .16f, .70f, .76f), PageTheme.DIARY)
    }
}

@Composable
fun SettingsSceneHero(days: Int, modifier: Modifier = Modifier) {
    LayeredHeroScene(R.drawable.hero_settings, "共同生活的花园", modifier) {
        TapSprite("我的小屋", SceneBounds(.18f, .26f, .27f, .66f), HeroMotion.PULSE)
        TapSprite("TA 的小屋", SceneBounds(.55f, .26f, .27f, .66f), HeroMotion.PULSE, mirrored = true)
        HeartConnection(SceneBounds(.38f, .14f, .24f, .32f))
        ConnectionBadge(days, Modifier.align(Alignment.Center))
    }
}

@Composable
fun TrendsSceneHero(modifier: Modifier = Modifier) {
    LayeredHeroScene(R.drawable.hero_trends, "湖泊旅行场景", modifier) {
        TapSprite("开动露营车", SceneBounds(.48f, .38f, .38f, .57f), HeroMotion.DRIVE)
        TapSprite("放飞热气球", SceneBounds(.82f, .02f, .14f, .40f), HeroMotion.LIFT)
    }
}

@Composable
fun NotificationsSceneHero(modifier: Modifier = Modifier) {
    LayeredHeroScene(R.drawable.hero_notifications, "消息花园", modifier) {
        TapSprite("查看信件", SceneBounds(.25f, .48f, .28f, .34f), HeroMotion.LIFT)
        TapSprite("打开信箱", SceneBounds(.57f, .17f, .27f, .72f), HeroMotion.WIGGLE)
        InteractiveBell(SceneBounds(.40f, .10f, .18f, .30f))
    }
}

@Composable
private fun BoxWithConstraintsScope.InteractiveBell(bounds: SceneBounds) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    val intensity = kotlin.math.abs(progress.value).coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .offset(x = maxWidth * bounds.x, y = maxHeight * bounds.y)
            .size(width = maxWidth * bounds.width, height = maxHeight * bounds.height)
            .clickable(interactionSource, indication = null, onClickLabel = "摇响铃铛") {
                scope.launch {
                    progress.stop()
                    progress.animateTo(1f, tween(75, easing = FastOutSlowInEasing))
                    progress.animateTo(0f, spring(dampingRatio = .27f, stiffness = 135f))
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            if (intensity > .01f) {
                repeat(3) { index ->
                    val inset = size.minDimension * (.08f + index * .10f)
                    drawArc(
                        color = WorldColors.Sun.copy(alpha = intensity * (.72f - index * .16f)),
                        startAngle = -65f,
                        sweepAngle = 130f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - inset * 2f, size.height - inset * 2f),
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                }
            }
        }
    }
}
