package com.coupleworld.app.feature.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coupleworld.app.R
import com.coupleworld.app.core.ui.ClayProgressBar
import com.coupleworld.app.core.ui.HeroBannerCard
import com.coupleworld.app.core.ui.LoveBurst
import com.coupleworld.app.core.ui.MoodSelector
import com.coupleworld.app.core.ui.WorldAvatar
import com.coupleworld.app.core.ui.WorldCard
import com.coupleworld.app.core.ui.WorldCircleIconButton
import com.coupleworld.app.core.ui.WorldColors
import com.coupleworld.app.core.ui.WorldIconBadge
import com.coupleworld.app.core.ui.WorldSectionHeader
import com.coupleworld.app.core.ui.WorldTagPill
import com.coupleworld.app.core.ui.WorldTopBar
import com.coupleworld.app.core.ui.clayShadow
import com.coupleworld.app.data.model.DeviceCardUiState
import com.coupleworld.app.data.model.Loadable
import com.coupleworld.app.data.model.Mood
import com.coupleworld.app.data.model.WorldUiState

@Composable
internal fun ModernHomeScreen(
    state: WorldUiState,
    onMood: (Mood) -> Unit,
    onRefresh: () -> Unit,
    onTrends: () -> Unit,
    onNotifications: () -> Unit,
    onLove: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                WorldTopBar(
                    title = "晚上好呀，宝贝",
                    subtitle = "感谢有你在身边，愿你有个好梦",
                    actions = {
                        WorldCircleIconButton(
                            icon = Icons.Rounded.Notifications,
                            contentDescription = "提醒与消息",
                            onClick = onNotifications,
                            showDot = true,
                        )
                        WorldCircleIconButton(
                            icon = Icons.Rounded.Favorite,
                            contentDescription = "发送想念",
                            onClick = onLove,
                            tint = WorldColors.PinkDark,
                            containerColor = WorldColors.PinkLight,
                        )
                    },
                )
            }

            item {
                HeroBannerCard(
                    imageRes = R.drawable.hero_home,
                    height = 178.dp,
                    modifier = Modifier.semantics { contentDescription = "首页湖面" },
                ) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = WorldColors.Cream.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, WorldColors.CardBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            WorldAvatar(R.drawable.avatar_mine, "我的头像", size = 30.dp, borderColor = WorldColors.Sage)
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = WorldColors.Pink,
                                modifier = Modifier.size(16.dp),
                            )
                            WorldAvatar(R.drawable.avatar_partner, "TA 的头像", size = 30.dp, borderColor = WorldColors.Pink)
                            Spacer(Modifier.width(2.dp))
                            Column {
                                Text(
                                    text = "已连接",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WorldColors.Muted,
                                )
                                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "${state.connectedDays}",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = WorldColors.SageDark,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                    Text(
                                        text = "天",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WorldColors.SageDark,
                                        modifier = Modifier.padding(bottom = 2.dp),
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = onTrends,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(14.dp),
                        shape = RoundedCornerShape(50),
                        color = WorldColors.SageDark.copy(alpha = 0.88f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BarChart,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "使用趋势",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            item {
                WorldSectionHeader(title = "彼此状态", actionLabel = "刷新 TA", onAction = onRefresh)
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DeviceStatusCard(
                        device = state.selfDevice,
                        avatarRes = R.drawable.avatar_mine,
                        accentColor = WorldColors.Sage,
                        accentLight = WorldColors.SageLight,
                        modifier = Modifier.weight(1f),
                    )
                    PartnerStatusSlot(
                        snapshot = state.partnerSnapshot,
                        onRefresh = onRefresh,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item {
                WorldCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "今日心情",
                                style = MaterialTheme.typography.titleMedium,
                                color = WorldColors.SageDark,
                                fontWeight = FontWeight.Bold,
                            )
                            WorldTagPill(
                                text = "当前：${state.selectedMood.label}",
                                containerColor = WorldColors.SageLight,
                                contentColor = WorldColors.SageDark,
                            )
                        }
                        MoodSelector(selected = state.selectedMood, onSelect = onMood)
                    }
                }
            }

            item {
                WorldCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                WorldIconBadge(
                                    icon = Icons.Rounded.LocationOn,
                                    tint = WorldColors.Sky,
                                    containerColor = WorldColors.SkyLight,
                                    size = 32.dp,
                                    iconSize = 18.dp,
                                )
                                Text(
                                    text = "位置状态",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WorldColors.SageDark,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            WorldTagPill(
                                text = "相距 ${state.location.distance}",
                                containerColor = WorldColors.SkyLight,
                                contentColor = WorldColors.Sky,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            LocationMiniTile(
                                avatarRes = R.drawable.avatar_mine,
                                owner = "我",
                                place = state.location.mine,
                                detail = state.location.mineDetail,
                                modifier = Modifier.weight(1f),
                            )
                            LocationMiniTile(
                                avatarRes = R.drawable.avatar_partner,
                                owner = "TA",
                                place = state.location.partner,
                                detail = state.location.partnerDetail,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Text(
                            text = "更新于 ${state.location.updatedAt}",
                            style = MaterialTheme.typography.bodySmall,
                            color = WorldColors.Muted,
                        )
                    }
                }
            }
        }

        LoveBurst(
            burstKey = state.favoriteBurst,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 60.dp),
        )
    }
}

@Composable
private fun PartnerStatusSlot(
    snapshot: Loadable<DeviceCardUiState>,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (snapshot) {
        is Loadable.Content -> DeviceStatusCard(
            device = snapshot.value,
            avatarRes = R.drawable.avatar_partner,
            accentColor = WorldColors.Pink,
            accentLight = WorldColors.PinkLight,
            onRefresh = onRefresh,
            modifier = modifier,
        )
        is Loadable.Stale -> DeviceStatusCard(
            device = snapshot.value,
            avatarRes = R.drawable.avatar_partner,
            accentColor = WorldColors.Pink,
            accentLight = WorldColors.PinkLight,
            onRefresh = onRefresh,
            modifier = modifier,
        )
        is Loadable.Loading -> WorldCard(modifier = modifier) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp), color = WorldColors.Sage, strokeWidth = 3.dp)
                Text("正在更新 TA 的状态", style = MaterialTheme.typography.bodySmall, color = WorldColors.Muted)
            }
        }
        is Loadable.Error -> WorldCard(modifier = modifier) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("TA 的状态", style = MaterialTheme.typography.titleMedium, color = WorldColors.Ink)
                Text(snapshot.message, style = MaterialTheme.typography.bodySmall, color = WorldColors.Muted)
                TextButton(onClick = onRefresh) { Text("重试") }
            }
        }
        is Loadable.PermissionRequired -> WorldCard(modifier = modifier) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("需要授权", style = MaterialTheme.typography.titleMedium, color = WorldColors.Ink)
                Text(snapshot.permission, style = MaterialTheme.typography.bodySmall, color = WorldColors.Muted)
            }
        }
    }
}

@Composable
private fun DeviceStatusCard(
    device: DeviceCardUiState,
    avatarRes: Int,
    accentColor: Color,
    accentLight: Color,
    onRefresh: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    WorldCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WorldAvatar(
                    drawableRes = avatarRes,
                    contentDescription = "${device.owner}的头像",
                    size = 38.dp,
                    borderColor = accentColor.copy(alpha = 0.6f),
                    online = true,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = device.owner,
                        style = MaterialTheme.typography.titleMedium,
                        color = WorldColors.Ink,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                    Text(
                        text = device.model,
                        style = MaterialTheme.typography.bodySmall,
                        color = WorldColors.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = "${device.battery}%",
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 24.sp),
                        color = WorldColors.Ink,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    WorldTagPill(
                        text = if (device.charging) "正在充电" else "未在充电",
                        containerColor = if (device.charging) WorldColors.SageLight else WorldColors.SurfaceSoft,
                        contentColor = if (device.charging) WorldColors.SageDark else WorldColors.Muted,
                        icon = if (device.charging) Icons.Rounded.Bolt else Icons.Rounded.BatteryStd,
                    )
                }
                ClayProgressBar(
                    progress = (device.battery / 100f).coerceIn(0f, 1f),
                    color = accentColor,
                    trackColor = accentLight,
                    height = 10.dp,
                )
            }

            HorizontalDivider(color = WorldColors.CardBorder.copy(alpha = 0.7f))

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = WorldColors.Muted,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = "今日屏幕使用",
                        style = MaterialTheme.typography.labelSmall,
                        color = WorldColors.Muted,
                    )
                }
                Text(
                    text = device.screenTime,
                    style = MaterialTheme.typography.titleMedium,
                    color = WorldColors.Ink,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "最后更新",
                    style = MaterialTheme.typography.labelSmall,
                    color = WorldColors.Muted,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = device.updatedAt,
                        style = MaterialTheme.typography.labelSmall,
                        color = WorldColors.Muted,
                    )
                    if (onRefresh != null) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onRefresh),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "刷新伴侣状态",
                                tint = WorldColors.Sage,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LocationMiniTile(
    avatarRes: Int,
    owner: String,
    place: String,
    detail: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = WorldColors.Canvas.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, WorldColors.CardBorder),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WorldAvatar(avatarRes, "${owner}的头像", size = 26.dp)
                Text(owner, style = MaterialTheme.typography.labelLarge, color = WorldColors.Ink)
            }
            Text(
                text = place,
                style = MaterialTheme.typography.titleMedium,
                color = WorldColors.SageDark,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = WorldColors.Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
