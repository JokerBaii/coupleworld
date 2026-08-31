package com.coupleworld.app.feature.onboarding

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coupleworld.app.core.ui.PairingSceneHero
import com.coupleworld.app.core.ui.PermissionsSceneHero
import com.coupleworld.app.core.ui.WelcomeSceneHero
import com.coupleworld.app.core.ui.WorldCard
import com.coupleworld.app.core.ui.WorldColors
import com.coupleworld.app.core.ui.WorldPrimaryButton
import com.coupleworld.app.core.ui.WorldSecondaryButton
import com.coupleworld.app.core.ui.rememberQrCode

@Composable
fun WelcomeScreen(onStart: () -> Unit, onExplore: () -> Unit) {
    PixelWelcomeScreen(onStart, onExplore)
}

@Composable
fun PairingScreen(
    inviteCode: String,
    remainingSeconds: Int,
    onRegenerate: () -> Unit,
    onConnected: () -> Unit,
    onSkip: () -> Unit,
) {
    var showInput by remember { mutableStateOf(false) }
    PixelPairingScreen(inviteCode, remainingSeconds, onRegenerate, onConnected, onSkip)
}

private data class PermissionItem(
    val title: String,
    val description: String,
    val icon: @Composable () -> Unit,
    val onClick: () -> Unit,
    val granted: Boolean,
)

@Composable
fun PermissionsScreen(onContinue: () -> Unit) {
    val context = LocalContext.current
    var batteryReady by remember { mutableStateOf(true) }
    var usageOpened by remember { mutableStateOf(false) }
    var locationGranted by remember { mutableStateOf(false) }
    var notificationsGranted by remember { mutableStateOf(Build.VERSION.SDK_INT < 33) }
    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        locationGranted = result.values.any { it }
    }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notificationsGranted = it
    }
    val icon: @Composable (androidx.compose.ui.graphics.vector.ImageVector) -> Unit = { vector ->
        Icon(vector, null, tint = WorldColors.Sage, modifier = Modifier.size(28.dp))
    }
    val items = listOf(
        PermissionItem("电量与充电状态", "系统直接提供，无需额外授权", { icon(Icons.Rounded.BatteryChargingFull) }, { batteryReady = true }, batteryReady),
        PermissionItem("屏幕使用时长", "前往系统页面开启使用情况访问", { icon(Icons.Rounded.Timer) }, {
            usageOpened = true
            context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        }, usageOpened),
        PermissionItem("位置共享", "用于双方主动查看位置快照", { icon(Icons.Rounded.LocationOn) }, {
            locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }, locationGranted),
        PermissionItem("通知提醒", "用于接收主动互动与重要提醒", { icon(Icons.Rounded.Notifications) }, {
            if (Build.VERSION.SDK_INT >= 33) notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            else notificationsGranted = true
        }, notificationsGranted),
    )

    PixelPermissionsScreen(
        items.map { item ->
            PixelPermissionItem(item.title, item.description, permissionIconFor(item.title), item.granted, item.onClick)
        },
        onContinue,
    )
}
