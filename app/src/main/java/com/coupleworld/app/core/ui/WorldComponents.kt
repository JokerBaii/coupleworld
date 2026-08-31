package com.coupleworld.app.core.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coupleworld.app.data.model.DeviceCardUiState
import com.coupleworld.app.data.model.DiaryEntryUiState
import com.coupleworld.app.data.model.MainTab
import com.coupleworld.app.data.model.LocationUiState
import com.coupleworld.app.data.model.Mood
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

val WorldCardShape = RoundedCornerShape(24.dp)
val WorldHeroShape = RoundedCornerShape(30.dp)

@Composable
fun WorldCard(
    modifier: Modifier = Modifier,
    tint: Color = WorldColors.Cream,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier,
        shape = WorldCardShape,
        colors = CardDefaults.cardColors(containerColor = tint),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        content = content,
    )
}

@Composable
fun HeroArtwork(
    @DrawableRes drawable: Int,
    description: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    Image(
        painter = painterResource(drawable),
        contentDescription = description,
        contentScale = contentScale,
        modifier = modifier.fillMaxWidth().clip(WorldHeroShape),
    )
}

@Composable
fun ConnectionHero(
    @DrawableRes drawable: Int,
    description: String,
    days: Int,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxWidth().clip(WorldHeroShape)) {
        Image(
            painter = painterResource(drawable),
            contentDescription = description,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Surface(
            modifier = Modifier.align(Alignment.Center),
            shape = RoundedCornerShape(24.dp),
            color = WorldColors.Cream.copy(alpha = .94f),
            shadowElevation = 3.dp,
        ) {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("我们已经连接", style = MaterialTheme.typography.labelMedium, color = WorldColors.Muted)
                Text(days.toString(), fontSize = 30.sp, fontWeight = FontWeight.Bold, color = WorldColors.SageDark)
                Text("天", style = MaterialTheme.typography.labelMedium, color = WorldColors.SageDark)
            }
        }
    }
}

@Composable
fun DynamicMapHero(
    @DrawableRes drawable: Int,
    location: LocationUiState,
    modifier: Modifier = Modifier,
) {
    val routeMotion = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val routeIntensity = kotlin.math.abs(routeMotion.value).coerceIn(0f, 1f)
    val pulse = 1f + routeIntensity * .045f
    Box(
        modifier
            .fillMaxWidth()
            .clip(WorldHeroShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClickLabel = "播放相遇轨迹",
            ) {
                scope.launch {
                    routeMotion.stop()
                    routeMotion.animateTo(1f, tween(80, easing = FastOutSlowInEasing))
                    routeMotion.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = .55f, stiffness = 120f))
                }
            },
    ) {
        Image(
            painter = painterResource(drawable),
            contentDescription = "地图场景",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Canvas(Modifier.fillMaxSize()) {
            val route = Path().apply {
                moveTo(size.width * .27f, size.height * .43f)
                cubicTo(
                    size.width * .38f,
                    size.height * .69f,
                    size.width * .61f,
                    size.height * .34f,
                    size.width * .74f,
                    size.height * .58f,
                )
            }
            drawPath(
                path = route,
                color = WorldColors.Pink,
                style = Stroke(
                    width = 3.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(
                        intervals = floatArrayOf(10.dp.toPx(), 7.dp.toPx()),
                        phase = routeIntensity * 34.dp.toPx(),
                    ),
                ),
            )
        }
        MapMarker(
            owner = "我",
            place = location.mine,
            color = WorldColors.Pink,
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 18.dp, bottom = 54.dp).scale(pulse),
        )
        MapMarker(
            owner = "TA",
            place = location.partner,
            color = WorldColors.Sage,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 16.dp, top = 70.dp).scale(pulse),
        )
    }
}

@Composable
private fun MapMarker(owner: String, place: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = WorldColors.Cream.copy(alpha = .96f),
        shadowElevation = 4.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = .55f)),
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            Column {
                Text(owner, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
                Text(place, style = MaterialTheme.typography.labelMedium, color = WorldColors.SageDark, maxLines = 1)
            }
        }
    }
}

@Composable
fun WorldTopBar(
    title: String,
    subtitle: String,
    onNotifications: (() -> Unit)? = null,
    onLove: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        if (onBack != null) {
            WorldRoundIcon(Icons.AutoMirrored.Rounded.ArrowBack, "返回", onBack)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineLarge, color = WorldColors.SageDark)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = WorldColors.Muted)
        }
        if (onNotifications != null) WorldRoundIcon(Icons.Rounded.Notifications, "提醒与消息", onNotifications)
        if (onLove != null) WorldRoundIcon(Icons.Rounded.Favorite, "发送想念", onLove)
    }
}

@Composable
fun WorldRoundIcon(icon: ImageVector, description: String, onClick: () -> Unit) {
    Surface(shape = CircleShape, color = WorldColors.Cream, shadowElevation = 3.dp) {
        IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
            Icon(icon, description, tint = WorldColors.SageDark)
        }
    }
}

@Composable
fun WorldPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(56.dp),
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = WorldColors.Sage,
            contentColor = Color.White,
            disabledContainerColor = WorldColors.SageLight,
            disabledContentColor = WorldColors.Muted,
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 5.dp, pressedElevation = 2.dp),
    ) {
        if (icon != null) {
            Icon(icon, null)
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
fun WorldSecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier.height(54.dp),
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(containerColor = WorldColors.Cream, contentColor = WorldColors.SageDark),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
    ) { Text(text, style = MaterialTheme.typography.titleMedium) }
}

@Composable
fun WorldBottomBar(selected: MainTab, onSelect: (MainTab) -> Unit) {
    val icons = listOf(
        MainTab.HOME to Icons.Rounded.Home,
        MainTab.FOOTPRINT to Icons.Rounded.Pets,
        MainTab.MAP to Icons.Rounded.LocationOn,
        MainTab.DIARY to Icons.AutoMirrored.Rounded.MenuBook,
        MainTab.SETTINGS to Icons.Rounded.Settings,
    )
    NavigationBar(
        modifier = Modifier.height(50.dp).padding(horizontal = 20.dp, vertical = 4.dp).clip(RoundedCornerShape(28.dp)),
        containerColor = WorldColors.Cream,
        tonalElevation = 3.dp,
        windowInsets = androidx.compose.foundation.layout.WindowInsets(0),
    ) {
        icons.forEach { (tab, icon) ->
            NavigationBarItem(
                selected = selected == tab,
                onClick = { onSelect(tab) },
                icon = { Icon(icon, tab.label, Modifier.size(20.dp)) },
                label = { Text(tab.label, maxLines = 1, fontSize = 9.sp) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = WorldColors.Sage,
                    selectedTextColor = WorldColors.SageDark,
                    indicatorColor = Color.Transparent,
                    unselectedIconColor = Color(0xFFA7A298),
                    unselectedTextColor = WorldColors.Muted,
                ),
            )
        }
    }
}

@Composable
fun PartnerDeviceCard(
    state: DeviceCardUiState,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    staleMessage: String? = null,
    onRefresh: (() -> Unit)? = null,
    onScreenTimeClick: (() -> Unit)? = null,
) {
    WorldCard(modifier, if (state.isPartner) WorldColors.PinkLight else WorldColors.Cream) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = if (state.isPartner) WorldColors.Pink else WorldColors.SageLight) {
                    Text(
                        if (state.isPartner) "TA" else "我",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(state.owner, style = MaterialTheme.typography.titleMedium)
                    Text(state.model, style = MaterialTheme.typography.labelMedium, color = WorldColors.Muted, maxLines = 1)
                    Text("● 在线", style = MaterialTheme.typography.labelSmall, color = WorldColors.Sage)
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(WorldColors.Outline))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("电量", style = MaterialTheme.typography.labelSmall, color = WorldColors.Muted)
                    Text("${state.battery}%", fontSize = 28.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, color = WorldColors.SageDark)
                    Surface(shape = RoundedCornerShape(14.dp), color = if (state.charging) WorldColors.Sage else WorldColors.Pink) {
                        Text(
                            if (state.charging) "⚡ 正在充电" else "未在充电",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
                Icon(
                    Icons.Rounded.BatteryChargingFull,
                    null,
                    Modifier.size(32.dp),
                    if (state.battery < 50) WorldColors.Pink else WorldColors.Sage,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().clickable(enabled = onScreenTimeClick != null) { onScreenTimeClick?.invoke() },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.AccessTime, null, Modifier.size(19.dp), tint = WorldColors.Sage)
                Spacer(Modifier.width(6.dp))
                Column {
                    Text("今日屏幕使用", style = MaterialTheme.typography.labelSmall, color = WorldColors.Muted)
                    Text(state.screenTime, style = MaterialTheme.typography.labelLarge)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    staleMessage ?: if (loading) "正在请求最新状态…" else "最后更新 ${state.updatedAt}",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = WorldColors.Muted,
                    maxLines = 1,
                )
                if (onRefresh != null) IconButton(onClick = onRefresh, enabled = !loading, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Refresh, "刷新状态", Modifier.size(18.dp), tint = WorldColors.SageDark)
                }
            }
            if (loading) ShimmerLine()
        }
    }
}

@Composable
private fun ShimmerLine() {
    var bright by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) { bright = !bright; delay(550) }
    }
    val alpha by animateFloatAsState(if (bright) 0.8f else 0.25f, tween(500), label = "shimmer")
    Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(WorldColors.Sage.copy(alpha = alpha)))
}

@Composable
fun MoodSelector(selected: Mood, onSelected: (Mood) -> Unit) {
    MoodSelector(selected, onSelected, Modifier.fillMaxWidth())
}

@Composable
fun MoodSelector(selected: Mood, onSelected: (Mood) -> Unit, modifier: Modifier) {
    WorldCard(modifier) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text("♥ 今日心情", style = MaterialTheme.typography.titleMedium, color = WorldColors.SageDark)
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Mood.entries.forEach { mood ->
                    val isSelected = mood == selected
                    val scale by animateFloatAsState(
                        if (isSelected) 1.015f else 1f,
                        tween(180, easing = FastOutSlowInEasing),
                        label = "moodScale",
                    )
                    Column(
                        modifier = Modifier.weight(1f).scale(scale).clip(RoundedCornerShape(18.dp))
                            .background(if (isSelected) WorldColors.SageLight else Color.Transparent)
                            .then(if (isSelected) Modifier.border(2.dp, WorldColors.Sage, RoundedCornerShape(18.dp)) else Modifier)
                            .clickable { onSelected(mood) }.padding(vertical = 5.dp, horizontal = 1.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(mood.emoji, fontSize = 21.sp)
                        Text(mood.label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
fun LocationSummaryCard(mine: String, partner: String, distance: String, updatedAt: String, modifier: Modifier = Modifier.fillMaxWidth()) {
    WorldCard(modifier) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("● 位置状态", style = MaterialTheme.typography.titleMedium, color = WorldColors.SageDark)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LocationPerson("我", mine, "距 TA 800 米", Modifier.weight(1f))
                Box(Modifier.width(1.dp).height(54.dp).background(WorldColors.Outline))
                LocationPerson("TA", partner, distance, Modifier.weight(1f))
            }
            Text("位置快照更新于 $updatedAt", style = MaterialTheme.typography.labelMedium, color = WorldColors.Muted)
        }
    }
}

@Composable
private fun LocationPerson(name: String, place: String, distance: String, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        Text(place, style = MaterialTheme.typography.labelMedium)
        Text(distance, style = MaterialTheme.typography.labelSmall, color = WorldColors.Sage)
    }
}

@Composable
fun <T> WorldFilterRow(values: List<T>, selected: T, label: (T) -> String, onSelected: (T) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        values.forEach { item ->
            FilterChip(
                selected = item == selected,
                onClick = { onSelected(item) },
                label = { Text(label(item), maxLines = 1) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = WorldColors.Sage,
                    selectedLabelColor = Color.White,
                    containerColor = WorldColors.Cream,
                ),
                border = null,
            )
        }
    }
}

@Composable
fun TimelineEventCard(icon: String, time: String, title: String, body: String, tag: String, modifier: Modifier = Modifier.fillMaxWidth()) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = CircleShape, color = WorldColors.Cream, shadowElevation = 2.dp) {
            Text(icon, modifier = Modifier.padding(9.dp), fontSize = 19.sp)
        }
        Spacer(Modifier.width(8.dp))
        WorldCard(Modifier.weight(1f)) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text(time, style = MaterialTheme.typography.labelMedium, color = WorldColors.Sage, fontWeight = FontWeight.SemiBold)
                Text(title, style = MaterialTheme.typography.labelLarge)
                Text(body, style = MaterialTheme.typography.labelMedium, color = WorldColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("● $tag", style = MaterialTheme.typography.labelSmall, color = WorldColors.Sage)
            }
        }
    }
}

@Composable
fun DiaryEntryCard(entry: DiaryEntryUiState, modifier: Modifier = Modifier.fillMaxWidth(), onClick: () -> Unit = {}) {
    WorldCard(modifier.clickable(onClick = onClick)) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.Top) {
            Text(entry.mood.emoji, fontSize = 25.sp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(entry.time, style = MaterialTheme.typography.labelMedium, color = WorldColors.Sage)
                Text(entry.title, style = MaterialTheme.typography.titleMedium)
                Text(entry.body, style = MaterialTheme.typography.bodyMedium, color = WorldColors.Muted, maxLines = 3, overflow = TextOverflow.Ellipsis)
                entry.mediaLabel?.let { Text("▣ $it", style = MaterialTheme.typography.labelMedium, color = WorldColors.Pink) }
            }
        }
    }
}

@Composable
fun ShareSettingRow(label: String, description: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(shape = RoundedCornerShape(14.dp), color = WorldColors.SageLight) {
            Icon(Icons.Rounded.Favorite, null, Modifier.padding(7.dp).size(18.dp), WorldColors.Sage)
        }
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            Text(description, style = MaterialTheme.typography.labelMedium, color = WorldColors.Muted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.size(width = 48.dp, height = 32.dp),
            colors = SwitchDefaults.colors(checkedTrackColor = WorldColors.Sage, checkedThumbColor = Color.White),
        )
    }
}

@Composable
fun NotificationRow(icon: String, title: String, body: String, time: String, unread: Boolean) {
    WorldCard(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(icon, fontSize = 23.sp)
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(body, style = MaterialTheme.typography.bodyMedium, color = WorldColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(time, style = MaterialTheme.typography.labelMedium, color = WorldColors.Muted)
                if (unread) Box(Modifier.padding(top = 6.dp).size(8.dp).background(WorldColors.Pink, CircleShape))
            }
        }
    }
}

@Composable
fun MetricChartCard(title: String, mine: String, partner: String, modifier: Modifier = Modifier) {
    WorldCard(modifier) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = WorldColors.SageDark)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("我  $mine", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 2)
                Text("TA  $partner", style = MaterialTheme.typography.bodyMedium, color = WorldColors.Muted, maxLines = 2)
            }
            Canvas(Modifier.fillMaxWidth().height(68.dp)) {
                val width = size.width / 7f
                repeat(7) { index ->
                    val mineHeight = size.height * (0.35f + (index % 4) * 0.13f)
                    val taHeight = size.height * (0.28f + ((index + 2) % 4) * 0.11f)
                    drawRoundRect(WorldColors.Sage, topLeft = androidx.compose.ui.geometry.Offset(index * width + 5f, size.height - mineHeight), size = androidx.compose.ui.geometry.Size(width * .3f, mineHeight), cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f))
                    drawRoundRect(WorldColors.Pink, topLeft = androidx.compose.ui.geometry.Offset(index * width + width * .5f, size.height - taHeight), size = androidx.compose.ui.geometry.Size(width * .3f, taHeight), cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f))
                }
            }
        }
    }
}

@Composable
fun LoveBurst(counter: Int, modifier: Modifier = Modifier) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(counter) {
        if (counter > 0) {
            visible = true
            delay(400)
            visible = false
        }
    }
    AnimatedVisibility(visible, enter = fadeIn(tween(120)), exit = fadeOut(tween(180)), modifier = modifier) {
        Text("💗  🍃  💗", fontSize = 32.sp)
    }
}
