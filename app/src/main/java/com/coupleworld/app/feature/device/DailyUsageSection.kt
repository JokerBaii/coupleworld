package com.coupleworld.app.feature.device

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

@Composable
internal fun DailyUsageSection(state: DeviceState) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val own = if (state.usageAccess) {
            state.own.todayUsageSeconds?.let(::formatDuration) ?: "暂无数据"
        } else {
            "未授权"
        }
        Text("本机今日亮屏 $own")
        val partner = state.partner?.todayUsageSeconds?.let(::formatDuration) ?: "未共享或不可用"
        Text("伴侣快照当天亮屏 $partner")

    }
}

private fun formatDuration(seconds: Int): String = when {
    seconds == 0 -> "0 分钟"
    seconds < 60 -> "不到 1 分钟"
    seconds < 3600 -> "${seconds / 60} 分钟"
    else -> "${seconds / 3600} 小时 ${seconds % 3600 / 60} 分钟"
}
