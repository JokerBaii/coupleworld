package com.coupleworld.app.feature.main

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalLibrary
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.coupleworld.app.R
import com.coupleworld.app.core.ui.LoveBurst
import com.coupleworld.app.core.ui.WorldAvatar
import com.coupleworld.app.core.ui.WorldBackTopBar
import com.coupleworld.app.core.ui.WorldCard
import com.coupleworld.app.core.ui.WorldCircleIconButton
import com.coupleworld.app.core.ui.WorldColors
import com.coupleworld.app.core.ui.WorldEmptyState
import com.coupleworld.app.core.ui.WorldFilterRow
import com.coupleworld.app.core.ui.WorldIconBadge
import com.coupleworld.app.core.ui.WorldSectionHeader
import com.coupleworld.app.core.ui.WorldTagPill
import com.coupleworld.app.core.ui.WorldTopBar
import com.coupleworld.app.data.model.NoticeFilter
import com.coupleworld.app.data.model.TrendMetricUiState
import com.coupleworld.app.data.model.TrendUiState
import com.coupleworld.app.data.model.WorldUiState

@Composable
internal fun ModernSettingsScreen(
    state: WorldUiState,
    onToggle: (String) -> Unit,
    onTrends: () -> Unit,
    onNotifications: () -> Unit,
    onLove: () -> Unit,
) {
    var showPrivacyDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                WorldTopBar(
                    title = "设置",
                    subtitle = "管理双方的共享权限与提醒偏好",
                    actions = {
                        WorldCircleIconButton(
                            icon = Icons.Rounded.Notifications,
                            contentDescription = "提醒与消息",
                            onClick = onNotifications,
                            showDot = true,
                            glyph = com.coupleworld.app.core.ui.WorldGlyph.BELL,
                        )
                        WorldCircleIconButton(
                            icon = Icons.Rounded.Favorite,
                            contentDescription = "发送想念",
                            onClick = onLove,
                            tint = WorldColors.PinkDark,
                            containerColor = WorldColors.PinkLight,
                            glyph = com.coupleworld.app.core.ui.WorldGlyph.HEART,
                        )
                    },
                )
            }

            item {
                com.coupleworld.app.core.ui.WorldCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = WorldColors.SageCard,
                    borderColor = WorldColors.SageBorder,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            WorldAvatar(R.drawable.portrait_home_mine, "我的头像", size = 56.dp, borderColor = WorldColors.Sage, online = true)
                            Text("我", style = MaterialTheme.typography.titleMedium, color = WorldColors.Ink, fontWeight = FontWeight.Bold)
                            Text(state.selfDevice.model, style = MaterialTheme.typography.labelSmall, color = WorldColors.Muted)
                        }

                        com.coupleworld.app.core.ui.StitchedNoteBadge(
                            containerColor = WorldColors.Cream,
                            pinColor = WorldColors.Pink,
                        ) {
                            Text("已连接", style = MaterialTheme.typography.labelSmall, color = WorldColors.Muted)
                            Text(
                                text = "${state.connectedDays} 天",
                                style = MaterialTheme.typography.headlineMedium,
                                color = WorldColors.SageDark,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            WorldAvatar(R.drawable.portrait_home_partner, "TA 的头像", size = 56.dp, borderColor = WorldColors.Pink, online = true)
                            Text("TA", style = MaterialTheme.typography.titleMedium, color = WorldColors.Ink, fontWeight = FontWeight.Bold)
                            Text("iQOO", style = MaterialTheme.typography.labelSmall, color = WorldColors.Muted)
                        }
                    }
                }
            }

            item {
                WorldSectionHeader(title = "数据共享设置")
            }

            item {
                WorldCard(modifier = Modifier.fillMaxWidth()) {
                    val entries = state.sharing.entries.toList()
                    entries.forEachIndexed { index, (label, enabled) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggle(label) }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(label, style = MaterialTheme.typography.titleMedium, color = WorldColors.Ink)
                                Text(sharingDescription(label), style = MaterialTheme.typography.bodySmall, color = WorldColors.Muted)
                            }
                            Switch(
                                checked = enabled,
                                onCheckedChange = { onToggle(label) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = WorldColors.Sage,
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = WorldColors.CardBorder,
                                    uncheckedBorderColor = Color.Transparent,
                                ),
                            )
                        }
                        if (index < entries.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = WorldColors.CardBorder.copy(alpha = 0.7f),
                            )
                        }
                    }
                }
            }

            item {
                WorldSectionHeader(title = "功能与隐私")
            }

            item {
                WorldCard(modifier = Modifier.fillMaxWidth()) {
                    SettingsNavRow(
                        icon = Icons.Rounded.BarChart,
                        tint = WorldColors.Sage,
                        container = WorldColors.SageLight,
                        title = "使用趋势",
                        subtitle = "查看双方屏幕时长、充电与健康指数",
                        glyph = com.coupleworld.app.core.ui.WorldGlyph.TRENDS,
                        onClick = onTrends,
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = WorldColors.CardBorder.copy(alpha = 0.7f))
                    SettingsNavRow(
                        icon = Icons.Rounded.Notifications,
                        tint = WorldColors.Sun,
                        container = WorldColors.SunLight,
                        title = "提醒与消息",
                        subtitle = "充电完成、低电量及互动提醒",
                        glyph = com.coupleworld.app.core.ui.WorldGlyph.BELL,
                        onClick = onNotifications,
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = WorldColors.CardBorder.copy(alpha = 0.7f))
                    SettingsNavRow(
                        icon = Icons.Rounded.PrivacyTip,
                        tint = WorldColors.Sky,
                        container = WorldColors.SkyLight,
                        title = "隐私与权限说明",
                        subtitle = "了解知情授权与按需快照机制",
                        glyph = com.coupleworld.app.core.ui.WorldGlyph.SHIELD,
                        onClick = { showPrivacyDialog = true },
                    )
                }
            }
        }

        LoveBurst(
            burstKey = state.favoriteBurst,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 60.dp),
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = WorldColors.Cream,
            title = { Text("隐私与知情授权") },
            text = {
                Text("小世界严格遵循双方知情授权原则：所有共享项均可随时独立关闭，关闭后不再向伴侣返回该字段，解除配对后双方立即失去访问权限。")
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("知道了") }
            },
        )
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    tint: Color,
    container: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    glyph: com.coupleworld.app.core.ui.WorldGlyph? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WorldIconBadge(icon = icon, tint = tint, containerColor = container, size = 42.dp, iconSize = 22.dp, glyph = glyph)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = WorldColors.Ink)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = WorldColors.Muted)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = WorldColors.Muted,
        )
    }
}

@Composable
internal fun ModernTrendsScreen(
    trends: TrendUiState,
    onBack: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            WorldBackTopBar(
                title = "使用趋势",
                subtitle = "互相督促，保持健康规律的作息",
                onBack = onBack,
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                trends.metrics.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        pair.forEach { metric ->
                            TrendMetricCard(metric, Modifier.weight(1f))
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        item {
            WorldCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("24 小时活跃分布", style = MaterialTheme.typography.titleMedium, color = WorldColors.SageDark, fontWeight = FontWeight.Bold)
                        WorldTagPill("今日", WorldColors.SageLight, WorldColors.SageDark)
                    }
                    Canvas(modifier = Modifier.fillMaxWidth().height(114.dp)) {
                        val bars = trends.hourlyUsage
                        if (bars.isEmpty()) return@Canvas
                        // Subtle editorial horizontal guide lines
                        for (g in 0..2) {
                            val gy = size.height * (0.20f + g * 0.35f)
                            drawLine(
                                color = WorldColors.CardBorder.copy(alpha = 0.55f),
                                start = Offset(0f, gy),
                                end = Offset(size.width, gy),
                                strokeWidth = 0.75.dp.toPx(),
                            )
                        }
                        val slot = size.width / bars.size
                        val barW = (slot * 0.52f).coerceAtLeast(3f)
                        bars.forEachIndexed { index, value ->
                            val barH = (size.height * value.coerceIn(0.06f, 0.96f))
                            val left = index * slot + (slot - barW) / 2f
                            drawRoundRect(
                                color = if (value > 0.72f) WorldColors.Sage else WorldColors.Sage.copy(alpha = 0.34f),
                                topLeft = Offset(left, size.height - barH),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf("00:00", "06:00", "12:00", "18:00", "24:00").forEach {
                            Text(it, style = MaterialTheme.typography.labelSmall, color = WorldColors.Muted)
                        }
                    }
                }
            }
        }

        item {
            WorldCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("近 7 天屏幕时长", style = MaterialTheme.typography.titleMedium, color = WorldColors.SageDark, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LegendDot("我", WorldColors.Sage)
                            LegendDot("TA", WorldColors.Pink)
                        }
                    }
                    Canvas(modifier = Modifier.fillMaxWidth().height(126.dp)) {
                        val maxVal = (trends.mineWeeklyHours + trends.partnerWeeklyHours).maxOrNull()?.coerceAtLeast(1f) ?: 1f
                        // Subtle horizontal gridlines
                        for (g in 0..2) {
                            val gy = size.height * (0.16f + g * 0.34f)
                            drawLine(
                                color = WorldColors.CardBorder.copy(alpha = 0.55f),
                                start = Offset(0f, gy),
                                end = Offset(size.width, gy),
                                strokeWidth = 0.75.dp.toPx(),
                            )
                        }
                        fun drawSeries(values: List<Float>, color: Color) {
                            if (values.size < 2) return
                            val stepX = size.width / (values.size - 1)
                            val pts = values.mapIndexed { i, v ->
                                Offset(
                                    x = i * stepX,
                                    y = size.height - (v / maxVal) * (size.height * 0.80f) - size.height * 0.10f,
                                )
                            }
                            val linePath = Path().apply {
                                moveTo(pts.first().x, pts.first().y)
                                for (i in 0 until pts.lastIndex) {
                                    val midX = (pts[i].x + pts[i + 1].x) / 2f
                                    cubicTo(midX, pts[i].y, midX, pts[i + 1].y, pts[i + 1].x, pts[i + 1].y)
                                }
                            }
                            val areaPath = Path().apply {
                                addPath(linePath)
                                lineTo(pts.last().x, size.height)
                                lineTo(pts.first().x, size.height)
                                close()
                            }
                            drawPath(
                                path = areaPath,
                                brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                                    colors = listOf(color.copy(alpha = 0.16f), Color.Transparent),
                                ),
                            )
                            drawPath(
                                path = linePath,
                                color = color,
                                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                            )
                            pts.forEach { p ->
                                drawCircle(color = WorldColors.Cream, radius = 4.2.dp.toPx(), center = p)
                                drawCircle(color = color, radius = 2.6.dp.toPx(), center = p)
                            }
                        }
                        drawSeries(trends.mineWeeklyHours, WorldColors.Sage)
                        drawSeries(trends.partnerWeeklyHours, WorldColors.Pink)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日").forEach {
                            Text(it, style = MaterialTheme.typography.labelSmall, color = WorldColors.Muted)
                        }
                    }
                }
            }
        }

        item {
            WorldCard(modifier = Modifier.fillMaxWidth(), containerColor = WorldColors.SageLight.copy(alpha = 0.7f)) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WorldIconBadge(
                        icon = Icons.Rounded.Spa,
                        tint = WorldColors.SageDark,
                        containerColor = WorldColors.Cream,
                        size = 40.dp,
                        iconSize = 20.dp,
                    )
                    Text(
                        text = "保持规律作息，睡前少看一会儿手机，一起早睡早起。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WorldColors.SageDark,
                    )
                }
            }
        }
    }
}

@Composable
private fun TrendMetricCard(metric: TrendMetricUiState, modifier: Modifier = Modifier) {
    WorldCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(metric.title, style = MaterialTheme.typography.labelLarge, color = WorldColors.Muted)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("我", style = MaterialTheme.typography.labelSmall, color = WorldColors.Sage)
                Text(metric.mine, style = MaterialTheme.typography.titleMedium, color = WorldColors.Ink, fontWeight = FontWeight.Bold)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("TA", style = MaterialTheme.typography.labelSmall, color = WorldColors.PinkDark)
                Text(metric.partner, style = MaterialTheme.typography.titleMedium, color = WorldColors.Ink, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = WorldColors.Muted)
    }
}

private data class NoticeItem(
    val icon: ImageVector,
    val tint: Color,
    val container: Color,
    val title: String,
    val subtitle: String,
    val time: String,
    val unread: Boolean,
    val today: Boolean,
    val filter: NoticeFilter,
)

private val demoNotices = listOf(
    NoticeItem(Icons.Rounded.BatteryChargingFull, WorldColors.Sage, WorldColors.SageLight, "TA 开始充电了", "iQOO 正在充电", "08:12", true, true, NoticeFilter.CHARGING),
    NoticeItem(Icons.Rounded.WbSunny, WorldColors.Sun, WorldColors.SunLight, "TA 今天心情：开心", "心情打卡已完成", "09:30", true, true, NoticeFilter.MOOD),
    NoticeItem(Icons.Rounded.LocalLibrary, WorldColors.Sky, WorldColors.SkyLight, "TA 到图书馆了", "和你一起沉浸在书的世界", "12:30", false, true, NoticeFilter.LOCATION),
    NoticeItem(Icons.Rounded.Bedtime, WorldColors.Lavender, WorldColors.LavenderLight, "今晚 23:00 早点休息", "记得放下手机，好好休息", "20:30", false, true, NoticeFilter.SYSTEM),
    NoticeItem(Icons.Rounded.LocationOn, WorldColors.Sky, WorldColors.SkyLight, "位置共享已更新", "TA 的位置已更新", "20:45", false, true, NoticeFilter.LOCATION),
    NoticeItem(Icons.Rounded.Mic, WorldColors.PinkDark, WorldColors.PinkLight, "TA 给你发来了一条语音小记", "想念是一种温柔的习惯", "18:20", true, false, NoticeFilter.MOOD),
    NoticeItem(Icons.Rounded.Photo, WorldColors.SageDark, WorldColors.SageLight, "TA 分享了 3 张照片", "一起记录生活中的美好瞬间", "17:45", false, false, NoticeFilter.SYSTEM),
    NoticeItem(Icons.Rounded.Favorite, WorldColors.PinkDark, WorldColors.PinkLight, "纪念日提醒 520 天", "我们已经一起走过 520 天了", "09:00", false, false, NoticeFilter.SYSTEM),
)

@Composable
internal fun ModernNotificationsScreen(
    state: WorldUiState,
    onFilter: (NoticeFilter) -> Unit,
    onBack: () -> Unit,
) {
    val filtered = if (state.noticeFilter == NoticeFilter.ALL) {
        demoNotices
    } else {
        demoNotices.filter { it.filter == state.noticeFilter }
    }
    val todayItems = filtered.filter { it.today }
    val earlierItems = filtered.filter { !it.today }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            WorldBackTopBar(
                title = "提醒与消息",
                subtitle = "不错过彼此的每一次变化",
                onBack = onBack,
            )
        }

        item {
            WorldFilterRow(
                items = NoticeFilter.entries,
                selected = state.noticeFilter,
                labelOf = { it.label },
                onSelect = onFilter,
            )
        }

        if (filtered.isEmpty()) {
            item {
                WorldEmptyState(
                    icon = Icons.Rounded.Notifications,
                    title = "暂无相关提醒",
                    subtitle = "切换其他分类或稍后再来查看",
                )
            }
        } else {
            if (todayItems.isNotEmpty()) {
                item { WorldSectionHeader(title = "今日提醒", modifier = Modifier.padding(top = 4.dp)) }
                items(todayItems) { notice -> NoticeCard(notice) }
            }
            if (earlierItems.isNotEmpty()) {
                item { WorldSectionHeader(title = "更早消息", modifier = Modifier.padding(top = 4.dp)) }
                items(earlierItems) { notice -> NoticeCard(notice) }
            }
        }
    }
}

@Composable
private fun NoticeCard(notice: NoticeItem) {
    WorldCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WorldIconBadge(
                icon = notice.icon,
                tint = notice.tint,
                containerColor = notice.container,
                size = 42.dp,
                iconSize = 20.dp,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = notice.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = WorldColors.Ink,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (notice.unread) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(WorldColors.Pink))
                    }
                }
                Text(notice.subtitle, style = MaterialTheme.typography.bodySmall, color = WorldColors.Muted)
            }
            Text(notice.time, style = MaterialTheme.typography.labelSmall, color = WorldColors.Muted)
        }
    }
}
