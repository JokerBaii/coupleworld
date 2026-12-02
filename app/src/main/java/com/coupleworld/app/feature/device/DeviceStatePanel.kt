package com.coupleworld.app.feature.device

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coupleworld.app.R
import com.coupleworld.app.core.ui.WorldAvatar
import com.coupleworld.app.core.ui.WorldCard
import com.coupleworld.app.core.ui.WorldColors
import com.coupleworld.app.core.ui.WorldSectionHeader
import com.coupleworld.app.core.ui.WorldTagPill
import com.coupleworld.app.data.cloud.DeviceField
import com.coupleworld.app.data.cloud.DeviceSnapshot
import java.text.DateFormat
import java.util.Date

@Composable
internal fun DeviceStatePanel(state: DeviceState, model: DeviceStateViewModel) {
    val usageSettings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        model.setSharing(DeviceField.USAGE, true)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WorldSectionHeader(title = "设备状态")

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SnapshotCard(
                title = "本机",
                avatarRes = R.drawable.portrait_home_mine,
                snapshot = state.own,
                cardColor = WorldColors.SageCard,
                borderColor = WorldColors.SageBorder,
                accentColor = WorldColors.Sage,
                fallbackMessage = null,
                modifier = Modifier.weight(1f),
            )
            SnapshotCard(
                title = "伴侣",
                avatarRes = R.drawable.portrait_home_partner,
                snapshot = state.partner,
                cardColor = WorldColors.PinkCard,
                borderColor = WorldColors.PinkBorder,
                accentColor = WorldColors.Pink,
                fallbackMessage = if (state.busy) "正在读取…" else "暂未共享或不可用",
                modifier = Modifier.weight(1f),
            )
        }

        DailyUsageSection(state)
        LocationSnapshotSection(state, model)

        WorldCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("共享设置", style = MaterialTheme.typography.titleMedium, color = WorldColors.SageDark, fontWeight = FontWeight.Bold)
                val sharing = state.sharing
                if (sharing != null) {
                    SharingSwitch("共享电量", sharing.battery, !state.busy) {
                        model.setSharing(DeviceField.BATTERY, it)
                    }
                    HorizontalDivider(color = WorldColors.CardBorder.copy(alpha = 0.7f))
                    SharingSwitch("共享充电状态", sharing.charging, !state.busy) {
                        model.setSharing(DeviceField.CHARGING, it)
                    }
                    HorizontalDivider(color = WorldColors.CardBorder.copy(alpha = 0.7f))
                    SharingSwitch("共享今日亮屏时长", sharing.usage, !state.busy) {
                        if (it && !state.usageAccess) {
                            try {
                                usageSettings.launch(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                            } catch (_: ActivityNotFoundException) {
                                model.usageSettingsUnavailable()
                            }
                        } else {
                            model.setSharing(DeviceField.USAGE, it)
                        }
                    }
                } else {
                    Text(
                        text = if (state.busy) "正在读取共享设置…" else "共享设置暂不可用",
                        style = MaterialTheme.typography.bodySmall,
                        color = WorldColors.Muted,
                    )
                }
                state.feedback?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = WorldColors.SageDark,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
        }
    }
}

@Composable
private fun SnapshotCard(
    title: String,
    avatarRes: Int,
    snapshot: DeviceSnapshot?,
    cardColor: Color,
    borderColor: Color,
    accentColor: Color,
    fallbackMessage: String?,
    modifier: Modifier = Modifier,
) {
    WorldCard(
        modifier = modifier,
        containerColor = cardColor,
        borderColor = borderColor,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                WorldAvatar(avatarRes, title, size = 34.dp, borderColor = accentColor, online = snapshot != null)
                Text(title, style = MaterialTheme.typography.titleMedium, color = WorldColors.Ink, fontWeight = FontWeight.Bold)
            }
            if (snapshot == null) {
                Text(fallbackMessage.orEmpty(), style = MaterialTheme.typography.bodySmall, color = WorldColors.Muted)
            } else {
                val batteryText = snapshot.battery?.let { "$it%" } ?: "--"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = batteryText,
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 23.sp),
                        color = WorldColors.Ink,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    com.coupleworld.app.core.ui.ClayBatteryCapsule(
                        percent = snapshot.battery ?: 0,
                        charging = snapshot.charging == true,
                        accentColor = accentColor,
                        height = 20.dp,
                        modifier = Modifier.weight(1f),
                    )
                }
                val chargingLabel = when (snapshot.charging) {
                    true -> "已接通电源"
                    false -> "未接通电源"
                    null -> "未共享"
                }
                WorldTagPill(
                    text = chargingLabel,
                    containerColor = WorldColors.Cream,
                    contentColor = if (snapshot.charging == true) WorldColors.SageDark else WorldColors.Muted,
                    icon = if (snapshot.charging == true) Icons.Rounded.Bolt else Icons.Rounded.BatteryStd,
                )
                snapshot.collectedAtMs?.let {
                    com.coupleworld.app.core.ui.DashedDivider(color = borderColor)
                    Text(
                        text = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it)),
                        style = MaterialTheme.typography.labelSmall,
                        color = WorldColors.Muted,
                    )
                }
            }
        }
    }
}

@Composable
private fun SharingSwitch(label: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium, color = WorldColors.Ink)
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            modifier = Modifier.semantics { contentDescription = label },
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = WorldColors.Sage,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = WorldColors.CardBorder,
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}
