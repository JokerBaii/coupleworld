package com.coupleworld.app.feature.device

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Date

@Composable
internal fun LocationSnapshotSection(state: DeviceState, model: DeviceStateViewModel) {
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        model.locationPermissionChanged()
    }
    val enabled = state.sharing?.locationConsent != null
    val partnerLocation = state.partnerLocation
    val latitude = partnerLocation?.latitudeHundredths
    val longitude = partnerLocation?.longitudeHundredths
    val capturedAt = partnerLocation?.capturedAtMs
    val locale = LocalLocale.current.platformLocale
    val summary = when {
        latitude != null && longitude != null && capturedAt != null -> {
            val coordinates = String.format(locale, "%.2f, %.2f", latitude / 100.0, longitude / 100.0)
            val time = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, locale).format(Date(capturedAt))
            "伴侣近似位置 $coordinates · $time"
        }
        partnerLocation?.state == "stale" -> "伴侣位置已过期"
        else -> "伴侣位置未共享或不可用"
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("位置快照", style = MaterialTheme.typography.titleMedium)
        Text(summary)
        OutlinedButton(onClick = model::readPartnerLocation, enabled = !state.busy) { Text("读取伴侣位置") }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("共享近似位置")
            Switch(
                checked = enabled,
                onCheckedChange = model::setLocationSharing,
                enabled = !state.busy && state.sharing != null && (state.locationAccess || enabled),
                modifier = Modifier.semantics { contentDescription = "共享近似位置" },
            )
        }
        Text("开启后，可主动分享一次当前位置。")
        if (state.locationAccess) {
            OutlinedButton(onClick = model::shareCurrentLocation, enabled = enabled && !state.busy) {
                Text("分享本次位置")
            }
        } else {
            OutlinedButton(onClick = { permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }) {
                Text("授权本机位置")
            }
        }
    }
}
