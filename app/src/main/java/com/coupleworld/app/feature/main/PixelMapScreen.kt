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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coupleworld.app.R
import com.coupleworld.app.core.ui.AdaptivePixelPlate
import com.coupleworld.app.core.ui.PixelPageSpecs
import com.coupleworld.app.core.ui.MapRoutePlayback
import com.coupleworld.app.core.ui.SceneBounds
import com.coupleworld.app.core.ui.WorldColors
import com.coupleworld.app.data.model.WorldUiState

@Composable
fun PixelMapScreen(state: WorldUiState, onNotifications: () -> Unit, onLove: () -> Unit) {
    AdaptivePixelPlate(
        drawable = R.drawable.screen_map_content_pixel_template,
        spec = PixelPageSpecs.Map,
        modifier = Modifier.fillMaxSize().background(WorldColors.Canvas),
    ) {
            DesignText("位置动态 💗", 65f, 26f, 25.sp, FontWeight.Bold, WorldColors.SageDark)
            DesignText("知道彼此在哪里，心更近一点 💚", 66f, 134f, 10.sp, FontWeight.Normal, WorldColors.SageDark)
            MapIcon(744f, 7f, Icons.Rounded.Notifications, "提醒与消息", onNotifications)
            MapIcon(833f, 7f, Icons.Rounded.Favorite, "发送想念", onLove)

            DesignText("学校", 281f, 341f, 9.sp, FontWeight.Medium, WorldColors.Ink)
            DesignText("图书馆", 410f, 302f, 9.sp, FontWeight.Medium, WorldColors.Ink)
            DesignText(state.location.partner, 695f, 352f, 9.sp, FontWeight.Medium, WorldColors.Ink)
            DesignText("家", 204f, 592f, 9.sp, FontWeight.Medium, WorldColors.Ink)
            DesignBox(246f, 395f, 108f, 108f) { Image(painterResource(R.drawable.avatar_mine), "我在地图上的位置", Modifier.fillMaxSize()) }
            DesignBox(648f, 400f, 108f, 108f) { Image(painterResource(R.drawable.avatar_partner), "TA在地图上的位置", Modifier.fillMaxSize()) }
            MapRoutePlayback(SceneBounds(.14f, .18f, .72f, .50f))

            val x = listOf(48f, 330f, 611f)
            DesignText("💗  我", x[0] + 32f, 801f, 12.sp, FontWeight.Bold, WorldColors.Ink)
            DesignText("💚  TA", x[1] + 32f, 801f, 12.sp, FontWeight.Bold, WorldColors.Ink)
            DesignText("👣  今日轨迹", x[2] + 32f, 801f, 12.sp, FontWeight.Bold, WorldColors.Ink)
            DesignBox(x[0] + 38f, 862f, 112f, 112f) { Image(painterResource(R.drawable.avatar_mine), "我的头像", Modifier.fillMaxSize()) }
            DesignBox(x[1] + 38f, 862f, 112f, 112f) { Image(painterResource(R.drawable.avatar_partner), "TA的头像", Modifier.fillMaxSize()) }
            DesignText("● 在线", x[0] + 164f, 940f, 8.sp, FontWeight.Normal, WorldColors.Sage)
            DesignText("● 在线", x[1] + 164f, 940f, 8.sp, FontWeight.Normal, WorldColors.Sage)
            DesignText("我的位置", x[0] + 34f, 1016f, 9.sp, FontWeight.Normal, WorldColors.Muted)
            DesignText(state.location.mine, x[0] + 34f, 1062f, 14.sp, FontWeight.SemiBold, WorldColors.Ink)
            DesignText(state.location.mineDetail, x[0] + 34f, 1114f, 10.sp, FontWeight.Normal, WorldColors.Muted)
            DesignText(state.location.mineDistanceToPartner, x[0] + 34f, 1170f, 9.sp, FontWeight.Normal, WorldColors.Sage)
            DesignText("TA的位置", x[1] + 34f, 1016f, 9.sp, FontWeight.Normal, WorldColors.Muted)
            DesignText(state.location.partner, x[1] + 34f, 1062f, 12.sp, FontWeight.SemiBold, WorldColors.Ink)
            DesignText(state.location.partnerDetail, x[1] + 34f, 1114f, 9.sp, FontWeight.Normal, WorldColors.Muted)
            DesignText(state.location.partnerDistanceToMe, x[1] + 34f, 1170f, 9.sp, FontWeight.Normal, WorldColors.Sage)
            state.location.todayTrack.forEachIndexed { index, event -> DesignText(event, x[2] + 58f, 880f + index * 112f, 9.sp, FontWeight.Medium, WorldColors.Ink) }

            DesignBox(205f, 1314f, 530f, 95f) {
                Box(Modifier.fillMaxSize().clickable(onClick = onLove), contentAlignment = Alignment.Center) {
                    Text("💗   发送想念", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
            DesignText("🍀  地图基于双方授权位置更新，保护隐私，请放心使用", 170f, 1431f, 9.sp, FontWeight.Normal, WorldColors.Muted)
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxWithConstraintsScope.MapIcon(
    x: Float,
    y: Float,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    DesignBox(x, y, 70f, 70f) {
        Box(Modifier.fillMaxSize().clickable(onClick = onClick), contentAlignment = Alignment.Center) {
            Icon(icon, description, Modifier.size(20.dp), WorldColors.SageDark)
        }
    }
}
