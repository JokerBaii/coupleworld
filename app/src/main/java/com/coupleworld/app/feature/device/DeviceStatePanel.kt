package com.coupleworld.app.feature.device

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.coupleworld.app.data.cloud.DeviceField
import com.coupleworld.app.data.cloud.DeviceSnapshot
import com.coupleworld.app.data.cloud.DeviceStateRepository
import java.text.DateFormat
import java.util.Date

@Composable
internal fun DeviceStatePanel(repository: DeviceStateRepository, userId: String, coupleId: String) {
    val context = LocalContext.current
    val model: DeviceStateViewModel = viewModel(
        key = "device-state-$userId-$coupleId",
        factory = DeviceStateViewModel.factory(repository, coupleId, context),
    )
    val state by model.state.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(model, lifecycle, userId) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            model.listenForRefreshRequests(userId)
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.refresh() }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { model.cancelLocationCapture() }
    DisposableEffect(model) { onDispose(model::leave) }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("设备状态", style = MaterialTheme.typography.titleLarge)
            SnapshotText("本机", state.own)
            state.partner?.let { SnapshotText("伴侣", it) }
                ?: Text(if (state.busy) "正在读取伴侣状态" else "暂时无法读取伴侣状态")
            OutlinedButton(model::refresh, enabled = !state.busy) { Text("读取已共享状态") }
            OutlinedButton(model::requestPartnerRefresh, enabled = !state.busy) {
                Text(if (state.requestingPartnerRefresh) "等待伴侣刷新…" else "请求伴侣刷新")
            }

            DailyUsageSection(state)
            LocationSnapshotSection(state, model)

            Text("共享设置", style = MaterialTheme.typography.titleMedium)
            Text("共享默认关闭。开启后可手动更新，或在打开首页时响应伴侣的刷新请求。")
            val sharing = state.sharing
            if (sharing != null) {
                SharingSwitch("共享电量", sharing.battery, !state.busy) {
                    model.setSharing(DeviceField.BATTERY, it)
                }
                SharingSwitch("共享充电状态", sharing.charging, !state.busy) {
                    model.setSharing(DeviceField.CHARGING, it)
                }
                SharingSwitch("共享今日亮屏时长", sharing.usage, !state.busy) {
                    model.setSharing(DeviceField.USAGE, it)
                }
                Button(model::publish, enabled = !state.busy && sharing.hasSharedFields) {
                    Text("更新共享状态")
                }
            } else {
                Text(if (state.busy) "正在读取共享设置" else "共享设置暂不可用")
            }
            state.feedback?.let {
                Text(it, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
        }
    }
}

@Composable
private fun SnapshotText(title: String, snapshot: DeviceSnapshot) {
    val battery = snapshot.battery?.let { "${it}%" } ?: "未共享或不可用"
    val charging = when (snapshot.charging) {
        true -> "已接通电源"
        false -> "未接通电源"
        null -> "未共享或不可用"
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text("电量 $battery")
        Text("充电状态 $charging")
        snapshot.collectedAtMs?.let {
            Text("更新于 ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it))}")
        }
    }
}

@Composable
private fun SharingSwitch(label: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically) {
        Text(label)
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            modifier = Modifier.semantics { contentDescription = label },
            enabled = enabled,
        )
    }
}
