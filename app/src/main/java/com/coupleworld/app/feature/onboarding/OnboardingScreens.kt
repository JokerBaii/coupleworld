package com.coupleworld.app.feature.onboarding

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coupleworld.app.R
import com.coupleworld.app.core.ui.HeroBannerCard
import com.coupleworld.app.core.ui.WorldCard
import com.coupleworld.app.core.ui.WorldColors
import com.coupleworld.app.core.ui.WorldIconBadge
import com.coupleworld.app.core.ui.WorldPrimaryButton
import com.coupleworld.app.core.ui.WorldSecondaryButton
import com.coupleworld.app.core.ui.WorldSegmentedToggle
import com.coupleworld.app.core.ui.WorldTagPill
import com.coupleworld.app.core.ui.WorldTopBar
import com.coupleworld.app.core.ui.rememberQrCode

@Composable
fun WelcomeScreen(onStart: () -> Unit, onExplore: () -> Unit) {
    var waterTapped by remember { mutableIntStateOf(0) }
    com.coupleworld.app.core.ui.WorldBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
        Spacer(Modifier.height(4.dp))
        HeroBannerCard(
            imageRes = R.drawable.hero_welcome,
            height = 258.dp,
            floatingSpriteRes = R.drawable.sprite_balloon,
            spriteSize = 58.dp,
            onClick = { waterTapped++ },
            modifier = Modifier.semantics { contentDescription = "水面" },
        ) {
            WorldTagPill(
                text = if (waterTapped > 0) "湖面泛起温柔涟漪 ✨" else "双方知情 · 轻盈陪伴",
                containerColor = WorldColors.Cream.copy(alpha = 0.94f),
                contentColor = WorldColors.SageDark,
                icon = Icons.Rounded.VerifiedUser,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "欢迎来到我们的小世界",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 28.sp, lineHeight = 36.sp),
                color = WorldColors.SageDark,
            )
            Text(
                text = "在彼此知情授权的前提下，按需查看状态、记录心情日记，把平凡的日常温柔收藏。",
                style = MaterialTheme.typography.bodyLarge,
                color = WorldColors.Muted,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StoryBentoCard(
                    glyph = com.coupleworld.app.core.ui.WorldGlyph.BATTERY,
                    title = "按需状态",
                    subtitle = "电量与屏幕陪伴",
                    cardColor = WorldColors.SageCard,
                    borderColor = WorldColors.SageBorder,
                    badgeColor = WorldColors.Cream,
                    accentColor = WorldColors.Sage,
                    modifier = Modifier.weight(1f),
                )
                StoryBentoCard(
                    glyph = com.coupleworld.app.core.ui.WorldGlyph.DIARY,
                    title = "心情日记",
                    subtitle = "把平凡温柔收藏",
                    cardColor = WorldColors.PinkCard,
                    borderColor = WorldColors.PinkBorder,
                    badgeColor = WorldColors.Cream,
                    accentColor = WorldColors.PinkDark,
                    modifier = Modifier.weight(1f),
                )
            }
            WorldCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = WorldColors.SkyCard,
                borderColor = WorldColors.SkyBorder,
                cornerRadius = 20.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WorldIconBadge(
                        icon = Icons.Rounded.VerifiedUser,
                        tint = WorldColors.Sky,
                        containerColor = WorldColors.Cream,
                        size = 46.dp,
                        iconSize = 26.dp,
                        glyph = com.coupleworld.app.core.ui.WorldGlyph.SHIELD,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "隐私可控 · 双方知情",
                            style = MaterialTheme.typography.titleMedium,
                            color = WorldColors.SageDark,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "每项共享独立开关，随时可一键关闭",
                            style = MaterialTheme.typography.bodySmall,
                            color = WorldColors.Muted,
                        )
                    }
                    WorldTagPill(
                        text = "零打扰",
                        containerColor = WorldColors.Cream,
                        contentColor = WorldColors.Sky,
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f, fill = true))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            WorldPrimaryButton(
                text = "开始使用",
                onClick = onStart,
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Rounded.ArrowForward,
            )
            WorldSecondaryButton(
                text = "看看功能",
                onClick = onExplore,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = WorldColors.Muted,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = " 双方授权后使用，随时可关闭任意共享项",
                    style = MaterialTheme.typography.bodySmall,
                    color = WorldColors.Muted,
                )
            }
        }
        }
    }
}

@Composable
private fun StoryBentoCard(
    glyph: com.coupleworld.app.core.ui.WorldGlyph,
    title: String,
    subtitle: String,
    cardColor: Color,
    borderColor: Color,
    badgeColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    WorldCard(
        modifier = modifier,
        containerColor = cardColor,
        borderColor = borderColor,
        cornerRadius = 20.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            WorldIconBadge(
                icon = Icons.Rounded.BatteryChargingFull,
                tint = accentColor,
                containerColor = badgeColor,
                size = 48.dp,
                iconSize = 28.dp,
                glyph = glyph,
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = WorldColors.SageDark,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = WorldColors.Muted,
                )
            }
        }
    }
}

@Composable
fun PairingScreen(
    inviteCode: String,
    remainingSeconds: Int,
    onRegenerate: () -> Unit,
    onConnected: () -> Unit,
    onSkip: () -> Unit,
) {
    var mode by rememberSaveable { mutableIntStateOf(0) }
    var partnerCode by rememberSaveable { mutableStateOf("") }
    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60

    com.coupleworld.app.core.ui.WorldBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
        WorldTopBar(
            title = "连接彼此",
            subtitle = "把邀请码发给 TA，或输入对方的邀请码完成配对",
        )

        HeroBannerCard(
            imageRes = R.drawable.hero_pairing,
            height = 172.dp,
            floatingSpriteRes = R.drawable.sprite_envelope,
            spriteSize = 48.dp,
        )

        WorldSegmentedToggle(
            options = listOf("我的邀请码", "输入邀请码"),
            selectedIndex = mode,
            onSelect = { mode = it },
        )

        if (mode == 0) {
            WorldCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = WorldColors.SunCard,
                borderColor = WorldColors.SunBorder,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = "专属配对码",
                        style = MaterialTheme.typography.labelLarge,
                        color = WorldColors.Muted,
                    )
                    Text(
                        text = inviteCode.chunked(3).joinToString(" "),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 34.sp,
                            letterSpacing = 4.sp,
                        ),
                        color = WorldColors.SageDark,
                    )
                    WorldTagPill(
                        text = "有效期剩余 %02d:%02d".format(minutes, seconds),
                        containerColor = WorldColors.SageLight,
                        contentColor = WorldColors.SageDark,
                        icon = Icons.Rounded.Timer,
                    )
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, WorldColors.CardBorder),
                    ) {
                        Image(
                            bitmap = rememberQrCode("coupleworld://pair?code=$inviteCode"),
                            contentDescription = "我的配对二维码",
                            modifier = Modifier
                                .padding(12.dp)
                                .size(156.dp),
                        )
                    }
                    Text(
                        text = "让 TA 使用小世界扫描二维码或输入上方数字",
                        style = MaterialTheme.typography.bodySmall,
                        color = WorldColors.Muted,
                        textAlign = TextAlign.Center,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        WorldSecondaryButton(
                            text = "刷新",
                            onClick = onRegenerate,
                            icon = Icons.Rounded.Refresh,
                            modifier = Modifier.weight(1f),
                        )
                        WorldPrimaryButton(
                            text = "完成配对",
                            onClick = onConnected,
                            icon = Icons.Rounded.Link,
                            modifier = Modifier.weight(1.3f),
                        )
                    }
                }
            }
        } else {
            WorldCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = "输入对方的 6 位邀请码",
                        style = MaterialTheme.typography.titleMedium,
                        color = WorldColors.SageDark,
                    )
                    OutlinedTextField(
                        value = partnerCode,
                        onValueChange = { raw ->
                            partnerCode = raw.filter { it in '0'..'9' }.take(6)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        label = { Text("6 位数字邀请码") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = WorldColors.Sage,
                            unfocusedBorderColor = WorldColors.CardBorder,
                            focusedContainerColor = WorldColors.Canvas.copy(alpha = 0.5f),
                            unfocusedContainerColor = WorldColors.Canvas.copy(alpha = 0.35f),
                        ),
                    )
                    WorldPrimaryButton(
                        text = "确认配对",
                        onClick = onConnected,
                        enabled = partnerCode.length == 6,
                        icon = Icons.Rounded.Link,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            TextButton(onClick = onSkip) {
                Text("稍后再说", style = MaterialTheme.typography.labelLarge, color = WorldColors.Muted)
            }
        }
        }
    }
}

private data class PermissionItem(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val tint: Color,
    val container: Color,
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

    val items = listOf(
        PermissionItem(
            title = "电量与充电状态",
            description = "系统直接提供，无需额外授权",
            icon = Icons.Rounded.BatteryChargingFull,
            tint = WorldColors.Sage,
            container = WorldColors.SageLight,
            onClick = { batteryReady = true },
            granted = batteryReady,
        ),
        PermissionItem(
            title = "屏幕使用时长",
            description = "前往系统页面开启使用情况访问",
            icon = Icons.Rounded.Timer,
            tint = WorldColors.Sun,
            container = WorldColors.SunLight,
            onClick = {
                usageOpened = true
                context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            },
            granted = usageOpened,
        ),
        PermissionItem(
            title = "位置共享",
            description = "用于双方主动查看带时间戳的位置快照",
            icon = Icons.Rounded.LocationOn,
            tint = WorldColors.Sky,
            container = WorldColors.SkyLight,
            onClick = {
                locationLauncher.launch(
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                )
            },
            granted = locationGranted,
        ),
        PermissionItem(
            title = "通知提醒",
            description = "用于接收主动互动与重要提醒",
            icon = Icons.Rounded.Notifications,
            tint = WorldColors.PinkDark,
            container = WorldColors.PinkLight,
            onClick = {
                if (Build.VERSION.SDK_INT >= 33) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    notificationsGranted = true
                }
            },
            granted = notificationsGranted,
        ),
    )

    com.coupleworld.app.core.ui.WorldBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
        WorldTopBar(
            title = "开启温柔陪伴",
            subtitle = "所有共享项均可独立控制，你可以先了解再决定是否开启",
        )

        HeroBannerCard(
            imageRes = R.drawable.hero_permissions,
            height = 166.dp,
            floatingSpriteRes = R.drawable.sprite_cottage,
            spriteSize = 54.dp,
        )

        WorldCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = WorldColors.SageCard,
            borderColor = WorldColors.SageBorder,
        ) {
            items.forEachIndexed { index, item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = item.onClick)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val rowGlyph = when (index) {
                        0 -> com.coupleworld.app.core.ui.WorldGlyph.BATTERY
                        1 -> com.coupleworld.app.core.ui.WorldGlyph.CLOCK
                        2 -> com.coupleworld.app.core.ui.WorldGlyph.LOCATION
                        else -> com.coupleworld.app.core.ui.WorldGlyph.BELL
                    }
                    WorldIconBadge(
                        icon = item.icon,
                        tint = item.tint,
                        containerColor = WorldColors.Cream,
                        size = 44.dp,
                        iconSize = 24.dp,
                        glyph = rowGlyph,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = WorldColors.Ink,
                        )
                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = WorldColors.Muted,
                        )
                    }
                    if (item.granted) {
                        WorldTagPill(
                            text = "已就绪",
                            containerColor = WorldColors.SageLight,
                            contentColor = WorldColors.SageDark,
                            icon = Icons.Rounded.CheckCircle,
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = WorldColors.SurfaceSoft,
                            border = BorderStroke(1.dp, WorldColors.CardBorder),
                        ) {
                            Text(
                                text = "去开启",
                                style = MaterialTheme.typography.labelSmall,
                                color = WorldColors.SageDark,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
                if (index < items.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = WorldColors.CardBorder.copy(alpha = 0.7f),
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f, fill = true))

        WorldPrimaryButton(
            text = "我知道了，继续",
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth(),
        )
        }
    }
}
