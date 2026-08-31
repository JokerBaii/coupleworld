package com.coupleworld.app.feature.main

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coupleworld.app.R
import com.coupleworld.app.core.ui.AdaptivePixelPlate
import com.coupleworld.app.core.ui.LocalPixelPageSpec
import com.coupleworld.app.core.ui.PixelPageSpecs
import com.coupleworld.app.core.ui.WorldColors
import com.coupleworld.app.core.ui.LoveBurst
import com.coupleworld.app.core.ui.mappedPixelY
import com.coupleworld.app.data.model.DeviceCardUiState
import com.coupleworld.app.data.model.Loadable
import com.coupleworld.app.data.model.Mood
import com.coupleworld.app.data.model.WorldUiState
import kotlinx.coroutines.launch

/** Source height for Y-coordinate normalization; width always uses the canonical 941px axis. */
/**
 * Pixel-locked home composition.
 *
 * Coordinates are measured from docs/assets/doc03/media/image5.png. The source status bar
 * (y=0..74) and bottom navigation (y=1554..1671) are intentionally outside this canvas:
 * Android owns the system bar and [WorldBottomBar] owns navigation. Every value that can
 * change is drawn from [WorldUiState] above a text-free plate.
 */
@Composable
fun PixelHomeScreen(
    state: WorldUiState,
    onMood: (Mood) -> Unit,
    onRefresh: () -> Unit,
    onTrends: () -> Unit,
    onNotifications: () -> Unit,
    onLove: () -> Unit,
) {
    AdaptivePixelPlate(
        drawable = R.drawable.screen_home_content_pixel_template,
        spec = PixelPageSpecs.Home,
        modifier = Modifier.fillMaxSize().background(WorldColors.Canvas),
    ) {
            HomeHeader(onNotifications, onLove)
            ConnectedDays(state.connectedDays)
            HeroSignLabels()

            DeviceOverlay(
                state = state.selfDevice,
                x = 64f,
                avatar = R.drawable.avatar_mine,
                onTrends = onTrends,
            )
            val partner = when (val snapshot = state.partnerSnapshot) {
                is Loadable.Content -> snapshot.value
                is Loadable.Stale -> snapshot.value
                else -> com.coupleworld.app.data.model.DemoContent.partnerDevice
            }
            DeviceOverlay(
                state = partner,
                x = 492f,
                avatar = R.drawable.avatar_partner,
                onTrends = onTrends,
                onRefresh = onRefresh,
            )

            MoodOverlay(state.selectedMood, onMood)
            LocationOverlay(state)
            HomeHeroInteractions()
            LoveBurst(state.favoriteBurst, Modifier.align(Alignment.TopCenter).offset(y = 86.dp))
    }
}

@Composable
private fun BoxWithConstraintsScope.HomeHeader(
    onNotifications: () -> Unit,
    onLove: () -> Unit,
) {
    DesignText("晚上好呀，宝贝 💗", 53f, 12f, 22.sp, FontWeight.Bold, WorldColors.SageDark)
    DesignText("感谢有你在身边，晚安，愿你做个好梦 💚", 53f, 100f, 10.sp, FontWeight.Normal, WorldColors.SageDark)
    DesignCircleButton(742f, 16f, Icons.Rounded.Notifications, "提醒与消息", onNotifications)
    DesignCircleButton(831f, 16f, Icons.Rounded.Favorite, "发送想念", onLove)
}

@Composable
private fun BoxWithConstraintsScope.ConnectedDays(days: Int) {
    DesignText("我们已经连接", 427f, 286f, 10.sp, FontWeight.Normal, WorldColors.Ink)
    DesignText(days.toString(), 451f, 326f, 22.sp, FontWeight.Bold, WorldColors.SageDark)
    DesignText("天", 474f, 382f, 10.sp, FontWeight.Normal, WorldColors.Ink)
}

@Composable
private fun BoxWithConstraintsScope.HeroSignLabels() {
    DesignText("一起探索 💗", 735f, 401f, 10.sp, FontWeight.Medium, WorldColors.Ink)
    DesignText("更多美好 💗", 735f, 450f, 10.sp, FontWeight.Medium, WorldColors.Ink)
}

@Composable
private fun BoxWithConstraintsScope.DeviceOverlay(
    state: DeviceCardUiState,
    x: Float,
    @androidx.annotation.DrawableRes avatar: Int,
    onTrends: () -> Unit,
    onRefresh: (() -> Unit)? = null,
) {
    DesignImage(avatar, x + 4f, 579f, 104f, 104f, "${state.owner}头像", CircleShape)
    DesignText(state.owner, x + 126f, 587f, 11.sp, FontWeight.Bold, WorldColors.Ink)
    DesignText(state.model, x + 126f, 629f, 9.sp, FontWeight.Normal, WorldColors.Ink)
    DesignText("● 在线", x + 126f, 663f, 8.sp, FontWeight.Normal, WorldColors.Sage)

    DesignBox(x + 306f, 587f, 62f, 92f) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(9.dp),
            color = if (state.isPartner) Color(0xFFD7E2C3) else Color(0xFFDCE8C8),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = .75f)),
        ) {
            Icon(
                Icons.Rounded.BatteryChargingFull,
                null,
                modifier = Modifier.scale(.72f),
                tint = if (state.battery < 50) WorldColors.Pink else WorldColors.Sage,
            )
        }
    }

    DesignText("电量", x + 30f, 723f, 8.sp, FontWeight.Normal, WorldColors.Ink)
    DesignText("${state.battery}%", x + 29f, 768f, 21.sp, FontWeight.Bold, WorldColors.SageDark)
    DesignBox(x + 202f, 742f, 151f, 72f) {
        PixelBattery(state.battery, state.isPartner)
    }
    DesignBox(x + 26f, 818f, 150f, 35f) {
        Surface(
            color = if (state.isPartner) Color(0xFFF39898) else WorldColors.Sage,
            shape = RoundedCornerShape(16.dp),
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    if (state.charging) "⚡ 正在充电" else "未在充电",
                    fontSize = 7.5.sp,
                    color = Color.White,
                    maxLines = 1,
                )
            }
        }
    }

    DesignBox(x + 22f, 862f, 344f, 86f) {
        Box(Modifier.fillMaxSize().clickable(onClick = onTrends)) {
            Icon(
                Icons.Rounded.AccessTime,
                null,
                tint = WorldColors.Sage,
                modifier = Modifier.align(Alignment.CenterStart).size(24.dp),
            )
            Text(
                "今日屏幕使用",
                Modifier.offset(x = 45.dp, y = 8.dp),
                fontSize = 7.5.sp,
                color = WorldColors.Ink,
            )
            Text(
                state.screenTime,
                Modifier.offset(x = 45.dp, y = 31.dp),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = WorldColors.Ink,
            )
        }
    }
    DesignText("最后更新", x + 18f, 968f, 7.5.sp, FontWeight.Normal, WorldColors.Muted)
    DesignText(state.updatedAt, x + 286f, 968f, 7.5.sp, FontWeight.Normal, WorldColors.Muted)
    if (onRefresh != null) {
        DesignBox(x + 353f, 958f, 34f, 34f) {
            Icon(
                Icons.Rounded.Refresh,
                "刷新伴侣状态",
                Modifier.fillMaxSize().clickable(onClick = onRefresh),
                tint = WorldColors.SageDark,
            )
        }
    }
}

@Composable
private fun PixelBattery(level: Int, pink: Boolean) {
    val tint = if (pink) WorldColors.Pink else Color(0xFF78B358)
    Canvas(Modifier.fillMaxSize()) {
        val left = size.width * .06f
        val top = size.height * .19f
        val width = size.width * .84f
        val height = size.height * .62f
        drawRoundRect(Color.White.copy(alpha = .9f), Offset(left, top), androidx.compose.ui.geometry.Size(width, height), androidx.compose.ui.geometry.CornerRadius(13f, 13f))
        drawRoundRect(Color(0xFF8B8D78), Offset(left, top), androidx.compose.ui.geometry.Size(width, height), androidx.compose.ui.geometry.CornerRadius(13f, 13f), style = Stroke(2.2f))
        drawRoundRect(tint, Offset(left + 7f, top + 7f), androidx.compose.ui.geometry.Size((width - 14f) * level / 100f, height - 14f), androidx.compose.ui.geometry.CornerRadius(8f, 8f))
        drawRoundRect(Color(0xFF8B8D78), Offset(left + width, top + height * .34f), androidx.compose.ui.geometry.Size(size.width * .06f, height * .32f), androidx.compose.ui.geometry.CornerRadius(3f, 3f))
    }
}

@Composable
private fun BoxWithConstraintsScope.MoodOverlay(selected: Mood, onMood: (Mood) -> Unit) {
    DesignText("💚  今日心情", 78f, 1036f, 12.sp, FontWeight.SemiBold, WorldColors.SageDark)
    val starts = listOf(89f, 266f, 443f, 620f, 797f)
    Mood.entries.forEachIndexed { index, mood ->
        val interaction = remember { MutableInteractionSource() }
        val pressed by interaction.collectIsPressedAsState()
        DesignBox(starts[index], 1068f, 150f, 135f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .scale(if (pressed) .985f else 1f)
                    .then(
                        if (selected == mood) Modifier.border(2.dp, WorldColors.Sage, RoundedCornerShape(21.dp))
                        else Modifier,
                    )
                    .clickable(interactionSource = interaction, indication = null) { onMood(mood) },
            ) {
                if (selected == mood) {
                    Surface(
                        modifier = Modifier.align(Alignment.TopEnd).offset(x = (-5).dp, y = 4.dp).size(21.dp),
                        shape = CircleShape,
                        color = WorldColors.Sage,
                    ) { Text("✓", color = Color.White, fontSize = 12.sp) }
                }
                Text(
                    mood.label,
                    modifier = Modifier.align(Alignment.BottomCenter).offset(y = (-7).dp),
                    fontSize = 10.sp,
                    color = WorldColors.Ink,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun BoxWithConstraintsScope.LocationOverlay(state: WorldUiState) {
    DesignText("📍  位置状态", 78f, 1241f, 12.sp, FontWeight.SemiBold, WorldColors.SageDark)
    DesignImage(R.drawable.avatar_mine, 78f, 1290f, 68f, 68f, "我的头像", CircleShape)
    DesignText("我", 154f, 1297f, 12.sp, FontWeight.Bold, WorldColors.Ink)
    DesignText("📍 ${state.location.mine}", 154f, 1333f, 10.sp, FontWeight.Normal, WorldColors.SageDark)
    DesignBox(145f, 1374f, 132f, 39f) {
        Surface(color = WorldColors.SageLight, shape = RoundedCornerShape(11.dp)) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("距离 800 米", fontSize = 9.sp, color = WorldColors.SageDark)
            }
        }
    }
    DesignText("更新于 ${state.location.updatedAt}", 81f, 1431f, 9.sp, FontWeight.Normal, WorldColors.Muted)

    DesignBox(490f, 1311f, 75f, 75f) {
        Icon(Icons.Rounded.LocationOn, "当前位置", Modifier.fillMaxSize(), tint = WorldColors.Sage)
    }

    DesignImage(R.drawable.avatar_partner, 666f, 1290f, 68f, 68f, "TA的头像", CircleShape)
    DesignText("TA", 748f, 1297f, 12.sp, FontWeight.Bold, WorldColors.Ink)
    DesignText("📍 ${state.location.partner}", 748f, 1333f, 10.sp, FontWeight.Normal, WorldColors.SageDark)
    DesignBox(738f, 1374f, 139f, 39f) {
        Surface(color = WorldColors.SageLight, shape = RoundedCornerShape(11.dp)) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("距离 ${state.location.distance}", fontSize = 9.sp, color = WorldColors.SageDark, maxLines = 1)
            }
        }
    }
    DesignText("更新于 ${state.location.updatedAt}", 743f, 1431f, 9.sp, FontWeight.Normal, WorldColors.Muted)
}

@Composable
private fun BoxWithConstraintsScope.HomeHeroInteractions() {
    val ripple = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    var origin by remember { androidx.compose.runtime.mutableStateOf(Offset.Unspecified) }
    var measuredSize by remember { androidx.compose.runtime.mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    fun play(at: Offset) {
        origin = at
        scope.launch {
            ripple.stop()
            ripple.snapTo(0f)
            ripple.animateTo(1f, tween(760, easing = FastOutSlowInEasing))
        }
    }
    DesignBox(305f, 411f, 410f, 142f) {
        Canvas(
            Modifier
                .fillMaxSize()
                .onSizeChanged { measuredSize = it }
                .semantics {
                    contentDescription = "首页湖面"
                    onClick(label = "泛起涟漪") {
                        play(Offset(measuredSize.width / 2f, measuredSize.height / 2f))
                        true
                    }
                }
                .pointerInput(Unit) { detectTapGestures(onTap = ::play) },
        ) {
            if (origin != Offset.Unspecified && ripple.value in .001f..0.999f) {
                repeat(3) { index ->
                    val p = (ripple.value - index * .11f).coerceIn(0f, 1f)
                    if (p > 0f) drawOval(
                        color = Color.White.copy(alpha = (1f - p) * (.42f - index * .08f)),
                        topLeft = Offset(origin.x - size.width * p * .23f, origin.y - size.height * p * .09f),
                        size = androidx.compose.ui.geometry.Size(size.width * p * .46f, size.height * p * .18f),
                        style = Stroke(1.5.dp.toPx()),
                    )
                }
            }
        }
    }
}

@Composable
private fun BoxWithConstraintsScope.DesignCircleButton(
    x: Float,
    y: Float,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    DesignBox(x, y, 70f, 70f) {
        Surface(shape = CircleShape, color = Color(0xFFF9F7EC), shadowElevation = 2.dp) {
            Box(Modifier.fillMaxSize().clickable(onClick = onClick), contentAlignment = Alignment.Center) {
                Icon(icon, description, tint = WorldColors.SageDark, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun BoxWithConstraintsScope.DesignImage(
    @androidx.annotation.DrawableRes drawable: Int,
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    description: String,
    shape: androidx.compose.ui.graphics.Shape,
) {
    DesignBox(x, y, width, height) {
        Image(
            painterResource(drawable),
            description,
            Modifier.fillMaxSize().clip(shape),
            contentScale = ContentScale.Crop,
        )
    }
}

@Composable
internal fun BoxWithConstraintsScope.DesignText(
    text: String,
    x: Float,
    y: Float,
    size: TextUnit,
    weight: FontWeight,
    color: Color,
) {
    DesignBox(x, y, 941f - x, 70f) {
        Text(
            text = text,
            color = color,
            fontSize = size,
            lineHeight = size * 1.18f,
            fontWeight = weight,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun BoxWithConstraintsScope.DesignBox(
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    content: @Composable () -> Unit,
) {
    val spec = LocalPixelPageSpec.current
    val top = mappedPixelY(y, maxWidth.value, maxHeight.value, spec)
    val bottom = mappedPixelY(y + height, maxWidth.value, maxHeight.value, spec)
    Box(
        Modifier
            .offset(x = maxWidth * (x / 941f), y = top.dp)
            .size(width = maxWidth * (width / 941f), height = (bottom - top).dp),
    ) { content() }
}
