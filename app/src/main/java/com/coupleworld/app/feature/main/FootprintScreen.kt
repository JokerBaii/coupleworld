package com.coupleworld.app.feature.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalLibrary
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.coupleworld.app.R
import com.coupleworld.app.core.ui.HeroBannerCard
import com.coupleworld.app.core.ui.LoveBurst
import com.coupleworld.app.core.ui.WorldCard
import com.coupleworld.app.core.ui.WorldCircleIconButton
import com.coupleworld.app.core.ui.WorldColors
import com.coupleworld.app.core.ui.WorldEmptyState
import com.coupleworld.app.core.ui.WorldFilterRow
import com.coupleworld.app.core.ui.WorldIconBadge
import com.coupleworld.app.core.ui.WorldTagPill
import com.coupleworld.app.core.ui.WorldTopBar
import com.coupleworld.app.data.model.TimelineFilter
import com.coupleworld.app.data.model.WorldUiState

private data class FootprintEventItem(
    val icon: ImageVector,
    val tint: Color,
    val container: Color,
    val time: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val filter: TimelineFilter,
)

private val demoFootprints = listOf(
    FootprintEventItem(
        icon = Icons.Rounded.Bolt,
        tint = WorldColors.Sage,
        container = WorldColors.SageLight,
        time = "08:12",
        title = "拔下充电器，电量 96%",
        subtitle = "新的一天，满电出发",
        badge = "96%",
        filter = TimelineFilter.CHARGING,
    ),
    FootprintEventItem(
        icon = Icons.Rounded.LocalLibrary,
        tint = WorldColors.Sky,
        container = WorldColors.SkyLight,
        time = "12:30",
        title = "在图书馆",
        subtitle = "和你一起沉浸在书的世界",
        badge = "地点",
        filter = TimelineFilter.LOCATION,
    ),
    FootprintEventItem(
        icon = Icons.Rounded.Favorite,
        tint = WorldColors.PinkDark,
        container = WorldColors.PinkLight,
        time = "15:40",
        title = "发送了一条心情日记",
        subtitle = "想念是一种温柔的习惯",
        badge = "心情日记",
        filter = TimelineFilter.DIARY,
    ),
    FootprintEventItem(
        icon = Icons.Rounded.WbSunny,
        tint = WorldColors.Sun,
        container = WorldColors.SunLight,
        time = "18:05",
        title = "打卡心情：超开心",
        subtitle = "下课后看到了温柔的晚霞",
        badge = "心情",
        filter = TimelineFilter.MOOD,
    ),
    FootprintEventItem(
        icon = Icons.Rounded.Home,
        tint = WorldColors.SageDark,
        container = WorldColors.SageLight,
        time = "20:10",
        title = "回到小窝",
        subtitle = "和你视频聊了很久",
        badge = "地点",
        filter = TimelineFilter.LOCATION,
    ),
)

@Composable
internal fun ModernFootprintScreen(
    state: WorldUiState,
    onFilter: (TimelineFilter) -> Unit,
    onNotifications: () -> Unit,
    onLove: () -> Unit,
) {
    var captureCount by remember { mutableStateOf(0) }
    val visibleEvents = if (state.timelineFilter == TimelineFilter.ALL) {
        demoFootprints
    } else {
        demoFootprints.filter { it.filter == state.timelineFilter }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                WorldTopBar(
                    title = "我们的足迹",
                    subtitle = "把去过的地方、充过的电和心情变成珍贵回忆",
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
                HeroBannerCard(
                    imageRes = R.drawable.hero_footprint,
                    height = 186.dp,
                    floatingSpriteRes = R.drawable.sprite_camera,
                    spriteSize = 54.dp,
                ) {
                    Surface(
                        onClick = { captureCount++ },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp)
                            .semantics { contentDescription = "拍一张照片" },
                        shape = RoundedCornerShape(50),
                        color = WorldColors.Cream.copy(alpha = 0.94f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                tint = WorldColors.SageDark,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (captureCount == 0) "留住此刻" else "已记录 $captureCount 次",
                                style = MaterialTheme.typography.labelSmall,
                                color = WorldColors.SageDark,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            item {
                WorldFilterRow(
                    items = TimelineFilter.entries,
                    selected = state.timelineFilter,
                    labelOf = { it.label },
                    onSelect = onFilter,
                )
            }

            if (visibleEvents.isEmpty()) {
                item {
                    WorldEmptyState(
                        icon = Icons.Rounded.Timeline,
                        title = "暂无该分类足迹",
                        subtitle = "今天还没有新的记录，稍后再来看看吧",
                        spriteRes = R.drawable.sprite_camper,
                    )
                }
            } else {
                itemsIndexed(visibleEvents) { index, event ->
                    TimelineRow(
                        event = event,
                        isLast = index == visibleEvents.lastIndex,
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
}

@Composable
private fun TimelineRow(
    event: FootprintEventItem,
    isLast: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier
                .width(18.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 18.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(WorldColors.Sage),
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 4.dp)
                        .width(2.dp)
                        .background(WorldColors.CardBorder),
                )
            }
        }

        val cardTint = when (event.filter) {
            TimelineFilter.LOCATION -> WorldColors.SkyCard
            TimelineFilter.CHARGING -> WorldColors.SageCard
            TimelineFilter.DIARY -> WorldColors.PinkCard
            TimelineFilter.MOOD -> WorldColors.SunCard
            else -> WorldColors.Cream
        }
        val cardBorder = when (event.filter) {
            TimelineFilter.LOCATION -> WorldColors.SkyBorder
            TimelineFilter.CHARGING -> WorldColors.SageBorder
            TimelineFilter.DIARY -> WorldColors.PinkBorder
            TimelineFilter.MOOD -> WorldColors.SunBorder
            else -> WorldColors.CardBorder
        }
        WorldCard(
            modifier = Modifier.weight(1f),
            containerColor = cardTint,
            borderColor = cardBorder,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WorldIconBadge(
                    icon = event.icon,
                    tint = event.tint,
                    containerColor = event.container,
                    size = 42.dp,
                    iconSize = 20.dp,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = event.time,
                            style = MaterialTheme.typography.labelMedium,
                            color = WorldColors.Sage,
                            fontWeight = FontWeight.Bold,
                        )
                        WorldTagPill(
                            text = event.badge,
                            containerColor = event.container,
                            contentColor = event.tint,
                        )
                    }
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = WorldColors.Ink,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = event.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = WorldColors.Muted,
                    )
                }
            }
        }
    }
}
