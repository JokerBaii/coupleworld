package com.coupleworld.app.feature.device

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
internal fun DailyUsageSection(state: DeviceState) {
    val context = LocalContext.current
    var settingsUnavailable by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val own = if (state.usageAccess) {
            state.own.todayUsageSeconds?.let(::formatDuration) ?: "暂无数据"
        } else {
            "未授权"
        }
        Text("本机今日亮屏 $own")
        val partner = state.partner?.todayUsageSeconds?.let(::formatDuration) ?: "未共享或不可用"
        Text("伴侣快照当天亮屏 $partner")
        if (!state.usageAccess) {
            OutlinedButton(onClick = {
                settingsUnavailable = try {
                    context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                    false
                } catch (_: ActivityNotFoundException) {
                    true
                }
            }) {
                Text("打开使用情况访问设置")
            }
            if (settingsUnavailable) Text("请在系统设置中开启使用情况访问权限")
        }
    }
}

private fun formatDuration(seconds: Int): String = when {
    seconds == 0 -> "0 分钟"
    seconds < 60 -> "不到 1 分钟"
    seconds < 3600 -> "${seconds / 60} 分钟"
    else -> "${seconds / 3600} 小时 ${seconds % 3600 / 60} 分钟"
}
