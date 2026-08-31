package com.coupleworld.app.feature.main

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coupleworld.app.R
import com.coupleworld.app.core.ui.AdaptivePixelPlate
import com.coupleworld.app.core.ui.PixelPageSpecs
import com.coupleworld.app.core.ui.CameraShutterFlash
import com.coupleworld.app.core.ui.SceneBounds
import com.coupleworld.app.core.ui.WorldColors
import com.coupleworld.app.data.model.TimelineFilter
import com.coupleworld.app.data.model.WorldUiState

@Composable
fun PixelFootprintScreen(
    state: WorldUiState,
    onFilter: (TimelineFilter) -> Unit,
    onNotifications: () -> Unit,
    onLove: () -> Unit,
) {
    AdaptivePixelPlate(
        drawable = R.drawable.screen_footprint_content_pixel_template,
        spec = PixelPageSpecs.Footprint,
        modifier = Modifier.fillMaxSize().background(WorldColors.Canvas),
    ) {
            DesignText("我们的足迹 💗", 67f, 22f, 25.sp, FontWeight.Bold, WorldColors.SageDark)
            DesignText("把去过的地方、充过的电、记录的心情", 64f, 132f, 10.sp, FontWeight.Normal, WorldColors.SageDark)
            DesignText("都变成珍贵的回忆 💚", 64f, 175f, 10.sp, FontWeight.Normal, WorldColors.SageDark)
            FootRoundIcon(745f, 6f, Icons.Rounded.Notifications, "提醒与消息", onNotifications)
            FootRoundIcon(835f, 6f, Icons.Rounded.Favorite, "发送想念", onLove)
            DesignText("一起探索 💗", 735f, 286f, 9.sp, FontWeight.Medium, WorldColors.Ink)
            DesignText("更多美好 💗", 735f, 333f, 9.sp, FontWeight.Medium, WorldColors.Ink)
            CameraShutterFlash(SceneBounds(.68f, .20f, .18f, .23f))

            val filters = listOf(TimelineFilter.ALL, TimelineFilter.LOCATION, TimelineFilter.CHARGING, TimelineFilter.MOOD, TimelineFilter.DIARY)
            val filterX = listOf(68f, 248f, 410f, 574f, 748f)
            filters.forEachIndexed { index, filter ->
                DesignBox(filterX[index], 500f, if (index == 0) 145f else 132f, 74f) {
                    Box(
                        Modifier.fillMaxSize().clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onFilter(filter) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            (if (filter == TimelineFilter.ALL) "▦  " else "") + filter.label,
                            color = if (state.timelineFilter == filter) Color.White else WorldColors.SageDark,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            val events = listOf(
                listOf("🔌", "08:12", "拔下充电器，电量 96%", "新的一天，满电出发 ✨", "96%"),
                listOf("📍", "12:30", "在图书馆", "和你一起沉浸在书的世界 📚", "地点"),
                listOf("💗", "15:40", "发送了一条心情日记", "想念是一种温柔的习惯", "心情日记"),
                listOf("🏠", "20:10", "到家", "和你视频聊了很久 💕", "我的小窝"),
            )
            val rows = listOf(605f, 781f, 958f, 1134f)
            events.forEachIndexed { index, event ->
                val y = rows[index]
                DesignText(event[0], 136f, y + 33f, 16.sp, FontWeight.Normal, WorldColors.SageDark)
                DesignText(event[1], 251f, y + 14f, 13.sp, FontWeight.SemiBold, WorldColors.Sage)
                DesignText(event[2], 251f, y + 63f, 11.sp, FontWeight.SemiBold, WorldColors.Ink)
                DesignText(event[3], 251f, y + 106f, 9.sp, FontWeight.Normal, WorldColors.Muted)
                DesignText(event[4], 251f, y + 139f, 8.sp, FontWeight.Normal, WorldColors.Sage)
            }
            DesignText("此刻心情", 153f, 1353f, 13.sp, FontWeight.SemiBold, WorldColors.SageDark)
            listOf("☀️\n开心", "☁️\n平静", "💗\n想你", "⭐\n期待", "🌙\n晚安").forEachIndexed { index, label ->
                DesignBox(304f + index * 110f, 1340f, 100f, 115f) {
                    Text(label, Modifier.fillMaxSize(), fontSize = 9.sp, color = WorldColors.Ink)
                }
            }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxWithConstraintsScope.FootRoundIcon(
    x: Float,
    y: Float,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    DesignBox(x, y, 70f, 70f) {
        Box(Modifier.fillMaxSize().clickable(onClick = onClick), contentAlignment = Alignment.Center) {
            Icon(icon, description, Modifier.size(20.dp), tint = WorldColors.SageDark)
        }
    }
}
