package com.coupleworld.app.feature.main

import androidx.compose.runtime.Composable
import com.coupleworld.app.data.model.Mood
import com.coupleworld.app.data.model.NoticeFilter
import com.coupleworld.app.data.model.TimelineFilter
import com.coupleworld.app.data.model.WorldUiState

@Composable
fun HomeScreen(
    state: WorldUiState,
    onMood: (Mood) -> Unit,
    onRefresh: () -> Unit,
    onTrends: () -> Unit,
    onNotifications: () -> Unit,
    onLove: () -> Unit,
) {
    ModernHomeScreen(state, onMood, onRefresh, onTrends, onNotifications, onLove)
}

@Composable
fun FootprintScreen(
    state: WorldUiState,
    onFilter: (TimelineFilter) -> Unit,
    onNotifications: () -> Unit,
    onLove: () -> Unit,
) {
    ModernFootprintScreen(state, onFilter, onNotifications, onLove)
}

@Composable
fun MapScreen(state: WorldUiState, onNotifications: () -> Unit, onLove: () -> Unit) {
    ModernMapScreen(state, onNotifications, onLove)
}

@Composable
fun SettingsScreen(state: WorldUiState, onToggle: (String) -> Unit, onTrends: () -> Unit, onNotifications: () -> Unit, onLove: () -> Unit) {
    ModernSettingsScreen(state, onToggle, onTrends, onNotifications, onLove)
}

internal fun sharingDescription(label: String): String = when (label) {
    "共享电量" -> "让对方查看你的电量情况"
    "共享充电状态" -> "让对方知道你是否正在充电"
    "共享今日使用时长" -> "展示今日设备使用时长"
    "共享应用使用详情" -> "展示已授权的应用统计"
    "共享位置" -> "分享带时间戳的位置快照"
    else -> "让彼此记录的心情日记同步可见"
}

@Composable
fun TrendsScreen(state: WorldUiState, onBack: () -> Unit) {
    ModernTrendsScreen(state.trends, onBack)
}

@Composable
fun NotificationsScreen(state: WorldUiState, onFilter: (NoticeFilter) -> Unit, onBack: () -> Unit) {
    ModernNotificationsScreen(state, onFilter, onBack)
}
