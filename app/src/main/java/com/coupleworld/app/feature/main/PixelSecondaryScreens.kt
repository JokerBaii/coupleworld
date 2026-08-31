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
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.coupleworld.app.core.ui.PixelPageSpec
import com.coupleworld.app.core.ui.PixelPageSpecs
import com.coupleworld.app.core.ui.WorldColors
import com.coupleworld.app.data.model.NoticeFilter
import com.coupleworld.app.data.model.WorldUiState

@Composable
fun PixelSettingsScreen(
    state: WorldUiState,
    onToggle: (String) -> Unit,
    onNotifications: () -> Unit,
    onLove: () -> Unit,
) {
    PixelPlate(R.drawable.screen_settings_content_pixel_template, PixelPageSpecs.Settings) {
        DesignText("设置 💗", 64f, 19f, 24.sp, FontWeight.Bold, WorldColors.SageDark)
        DesignText("caring for our days 💚", 65f, 96f, 10.sp, FontWeight.Normal, WorldColors.SageDark)
        SmallIcon(744f, 7f, Icons.Rounded.Notifications, "提醒与消息", onNotifications)
        SmallIcon(834f, 7f, Icons.Rounded.Favorite, "发送想念", onLove)
        DesignBox(113f, 150f, 115f, 115f) { Image(painterResource(R.drawable.avatar_mine), "我的头像", Modifier.fillMaxSize()) }
        DesignBox(688f, 150f, 115f, 115f) { Image(painterResource(R.drawable.avatar_partner), "TA的头像", Modifier.fillMaxSize()) }
        DesignText("已连接", 438f, 243f, 10.sp, FontWeight.Normal, WorldColors.Ink)
        DesignText(state.connectedDays.toString(), 426f, 279f, 22.sp, FontWeight.Bold, WorldColors.Sage)
        DesignText("天", 495f, 300f, 10.sp, FontWeight.Normal, WorldColors.Ink)
        DesignText("我", 176f, 312f, 12.sp, FontWeight.Bold, WorldColors.Ink)
        DesignText("● 在线", 150f, 350f, 9.sp, FontWeight.Normal, WorldColors.Sage)
        DesignText("TA", 743f, 312f, 12.sp, FontWeight.Bold, WorldColors.Ink)
        DesignText("● 在线", 719f, 350f, 9.sp, FontWeight.Normal, WorldColors.Sage)
        DesignText("👥  共享设置", 82f, 563f, 13.sp, FontWeight.Bold, WorldColors.SageDark)
        val rows = listOf(633f, 716f, 799f, 882f, 965f, 1048f)
        state.sharing.entries.forEachIndexed { index, (label, enabled) ->
            val y = rows[index]
            DesignText(label, 157f, y, 11.sp, FontWeight.SemiBold, WorldColors.Ink)
            DesignText(sharingDescription(label), 157f, y + 34f, 8.sp, FontWeight.Normal, WorldColors.Muted)
            DesignBox(755f, y + 2f, 88f, 52f) {
                Switch(
                    checked = enabled,
                    onCheckedChange = { onToggle(label) },
                    colors = SwitchDefaults.colors(checkedTrackColor = WorldColors.Sage, checkedThumbColor = Color.White),
                )
            }
        }
        DesignText("🔔  通知提醒", 86f, 1160f, 11.sp, FontWeight.SemiBold, WorldColors.Ink)
        DesignText("充电完成提醒、低电量提醒等", 553f, 1160f, 8.sp, FontWeight.Normal, WorldColors.Muted)
        DesignText("🛡  隐私与权限", 86f, 1227f, 11.sp, FontWeight.SemiBold, WorldColors.Ink)
        DesignText("管理数据权限与隐私设置", 571f, 1227f, 8.sp, FontWeight.Normal, WorldColors.Muted)
        DesignBox(72f, 1304f, 68f, 68f) { Image(painterResource(R.drawable.avatar_mine), "我", Modifier.fillMaxSize()) }
        DesignText("我", 164f, 1318f, 11.sp, FontWeight.Bold, WorldColors.Ink)
        DesignText(state.selfDevice.model, 367f, 1318f, 11.sp, FontWeight.Normal, WorldColors.Ink)
        DesignText("当前在线 ●", 718f, 1318f, 8.sp, FontWeight.Normal, WorldColors.Sage)
        DesignBox(72f, 1380f, 68f, 68f) { Image(painterResource(R.drawable.avatar_partner), "TA", Modifier.fillMaxSize()) }
        DesignText("TA", 164f, 1393f, 11.sp, FontWeight.Bold, WorldColors.Ink)
        DesignText("iQOO", 367f, 1393f, 11.sp, FontWeight.Normal, WorldColors.Ink)
        DesignText("当前在线 ●", 718f, 1393f, 8.sp, FontWeight.Normal, WorldColors.Sage)
    }
}

@Composable
fun PixelNotificationsScreen(state: WorldUiState, onFilter: (NoticeFilter) -> Unit, onBack: () -> Unit) {
    PixelPlate(R.drawable.screen_notifications_content_pixel_template, PixelPageSpecs.Notifications) {
        DesignText("提醒与消息 💗", 55f, 37f, 25.sp, FontWeight.Bold, WorldColors.SageDark)
        DesignText("不错过每一次变化", 55f, 135f, 10.sp, FontWeight.Normal, WorldColors.SageDark)
        SmallIcon(744f, 8f, Icons.Rounded.Notifications, "返回", onBack)
        SmallIcon(834f, 8f, Icons.Rounded.Favorite, "发送想念", null)
        val filters = listOf(NoticeFilter.ALL, NoticeFilter.SYSTEM, NoticeFilter.MOOD, NoticeFilter.LOCATION, NoticeFilter.CHARGING)
        val xs = listOf(76f, 242f, 413f, 583f, 753f)
        filters.forEachIndexed { index, filter ->
            DesignBox(xs[index], 401f, 132f, 67f) {
                Box(Modifier.fillMaxSize().clickable { onFilter(filter) }, contentAlignment = Alignment.Center) {
                    Text(filter.label, fontSize = 9.sp, color = if (state.noticeFilter == filter) Color.White else WorldColors.SageDark)
                }
            }
        }
        DesignText("🍃  今日提醒", 68f, 508f, 12.sp, FontWeight.Bold, WorldColors.SageDark)
        val notices = listOf(
            "🔋" to listOf("TA 开始充电了", "iQOO 正在充电", "08:12"),
            "☀️" to listOf("TA 今天心情：开心", "心情打卡已完成", "09:30"),
            "📚" to listOf("TA 到图书馆了", "和你一起沉浸在书的世界", "12:30"),
            "🌙" to listOf("今晚 23:00 早点休息", "记得放下手机，好好休息哦~", "20:30"),
            "📍" to listOf("位置共享已更新", "TA 的位置已更新", "20:45"),
            "🎙" to listOf("TA 给你发来了一条语音小记", "想念是一种温柔的习惯", "18:20"),
            "🖼" to listOf("TA 分享了 3 张照片", "一起记录生活中的美好瞬间", "17:45"),
            "💗" to listOf("纪念日提醒 520 天", "我们已经一起走过 520 天了", "09:00"),
        )
        val ys = listOf(568f, 672f, 776f, 880f, 984f, 1136f, 1240f, 1344f)
        notices.forEachIndexed { index, (emoji, data) ->
            val y = ys[index]
            DesignText(emoji, 88f, y + 18f, 15.sp, FontWeight.Normal, WorldColors.Sage)
            DesignText(data[0], 176f, y + 15f, 11.sp, FontWeight.SemiBold, WorldColors.Ink)
            DesignText(data[1], 176f, y + 52f, 8.sp, FontWeight.Normal, WorldColors.Muted)
            DesignText(data[2], 776f, y + 31f, 8.sp, FontWeight.Normal, WorldColors.Muted)
        }
    }
}

@Composable
fun PixelTrendsScreen(onBack: () -> Unit) {
    PixelPlate(R.drawable.screen_trends_content_pixel_template, PixelPageSpecs.Trends) {
        SmallIcon(36f, 12f, Icons.Rounded.ArrowBack, "返回", onBack)
        DesignText("趋势", 90f, 28f, 23.sp, FontWeight.Bold, WorldColors.SageDark)
        DesignText("关注彼此的数字生活", 52f, 118f, 10.sp, FontWeight.Normal, WorldColors.SageDark)
        val cards = listOf(
            Triple("屏幕使用时长", "4小时32分", "3小时28分"),
            Triple("充电次数", "2次", "1次"),
            Triple("平均充电时长", "1小时08分", "48分"),
            Triple("健康指数", "86", "72"),
        )
        val coords = listOf(54f to 470f, 478f to 470f, 54f to 825f, 478f to 825f)
        cards.forEachIndexed { index, data ->
            val (x, y) = coords[index]
            DesignText(data.first, x + 34f, y + 18f, 11.sp, FontWeight.Bold, WorldColors.Ink)
            DesignText("我  ${data.second}", x + 34f, y + 69f, 9.sp, FontWeight.SemiBold, WorldColors.SageDark)
            DesignText("TA  ${data.third}", x + 210f, y + 69f, 9.sp, FontWeight.SemiBold, WorldColors.Pink)
        }
        DesignText("屏幕使用时长趋势（本周）", 82f, 1217f, 11.sp, FontWeight.Bold, WorldColors.SageDark)
    }
}

@Composable
private fun PixelPlate(
    drawable: Int,
    spec: PixelPageSpec,
    content: @Composable androidx.compose.foundation.layout.BoxWithConstraintsScope.() -> Unit,
) {
    AdaptivePixelPlate(drawable, spec, Modifier.fillMaxSize().background(WorldColors.Canvas), content)
    }

@Composable
private fun androidx.compose.foundation.layout.BoxWithConstraintsScope.SmallIcon(
    x: Float,
    y: Float,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: (() -> Unit)?,
) {
    DesignBox(x, y, 70f, 70f) {
        val actionModifier = if (onClick == null) Modifier.fillMaxSize() else Modifier.fillMaxSize().clickable(onClick = onClick)
        Box(actionModifier, contentAlignment = Alignment.Center) {
            Icon(icon, description, Modifier.size(20.dp), tint = WorldColors.SageDark)
        }
    }
}
