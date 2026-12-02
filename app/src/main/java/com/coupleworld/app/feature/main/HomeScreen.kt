package com.coupleworld.app.feature.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coupleworld.app.R
import com.coupleworld.app.core.ui.ClayBatteryCapsule
import com.coupleworld.app.core.ui.DashedDivider
import com.coupleworld.app.core.ui.HeroBannerCard
import com.coupleworld.app.core.ui.LoveBurst
import com.coupleworld.app.core.ui.MoodSelector
import com.coupleworld.app.core.ui.StitchedNoteBadge
import com.coupleworld.app.core.ui.WorldAvatar
import com.coupleworld.app.core.ui.WorldCard
import com.coupleworld.app.core.ui.WorldCircleIconButton
import com.coupleworld.app.core.ui.WorldColors
import com.coupleworld.app.core.ui.WorldIconBadge
import com.coupleworld.app.core.ui.WorldSectionHeader
import com.coupleworld.app.core.ui.WorldTagPill
import com.coupleworld.app.core.ui.WorldTopBar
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
    var lakeRipples by remember { mutableIntStateOf(0) }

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
                            glyph = com.coupleworld.app.core.ui.WorldGlyph.BELL,
                        )
                        WorldCircleIconButton(
                            icon = Icons.Rounded.Favorite,
                            contentDescription = "发送想念",
                            onClick = onLove,
                            tint = WorldColors.PinkDark,
                            containerColor = WorldColors.PinkLight,
                            glyph = com.coupleworld.app.core.ui.WorldGlyph.HEART,
                        )
                    },
                )
            }

            item {
                HeroBannerCard(
                    imageRes = R.drawable.hero_home,
                    height = 216.dp,
                    onClick = { lakeRipples++ },
                    modifier = Modifier.semantics { contentDescription = "首页湖面" },
                ) {
                    StitchedNoteBadge(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 14.dp, bottom = 12.dp),
                        containerColor = WorldColors.Cream,
                        pinColor = WorldColors.Pink,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            WorldAvatar(
                                R.drawable.portrait_home_mine,
                                "我的头像",
                                size = 28.dp,
                                borderColor = WorldColors.Sage,
                            )
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = WorldColors.Pink,
                                modifier = Modifier.size(14.dp),
                            )
                            WorldAvatar(
                                R.drawable.portrait_home_partner,
                                "TA 的头像",
                                size = 28.dp,
                                borderColor = WorldColors.Pink,
                            )
                            Spacer(Modifier.width(4.dp))
                            Column {
                                Text(
                                    text = "已连接",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WorldColors.Muted,
                                )
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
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
                        color = WorldColors.SageDark.copy(alpha = 0.90f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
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

                    if (lakeRipples > 0) {
                        WorldTagPill(
                            text = "湖面微风轻拂 ✨",
                            containerColor = WorldColors.Cream.copy(alpha = 0.92f),
                            contentColor = WorldColors.SageDark,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp),
                        )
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
                        avatarRes = R.drawable.portrait_home_mine,
                        cardColor = WorldColors.SageCard,
                        borderColor = WorldColors.SageBorder,
                        accentColor = WorldColors.Sage,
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
                WorldCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = WorldColors.SunCard,
                    borderColor = WorldColors.SunBorder,
                ) {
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
                                    icon = Icons.Rounded.Favorite,
                                    tint = WorldColors.PinkDark,
                                    containerColor = WorldColors.Cream,
                                    size = 34.dp,
                                    iconSize = 19.dp,
                                    glyph = com.coupleworld.app.core.ui.WorldGlyph.HEART,
                                )
                                Text(
                                    text = "今日心情",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WorldColors.SageDark,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            WorldTagPill(
                                text = "当前：${state.selectedMood.label}",
                                containerColor = WorldColors.Cream,
                                contentColor = WorldColors.SageDark,
                            )
                        }
                        MoodSelector(selected = state.selectedMood, onSelect = onMood)
                    }
                }
            }

            item {
                WorldCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = WorldColors.SkyCard,
                    borderColor = WorldColors.SkyBorder,
                ) {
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
                                    containerColor = WorldColors.Cream,
                                    size = 34.dp,
                                    iconSize = 20.dp,
                                    glyph = com.coupleworld.app.core.ui.WorldGlyph.LOCATION,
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
                                containerColor = WorldColors.Cream,
                                contentColor = WorldColors.Sky,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            LocationMiniTile(
                                avatarRes = R.drawable.portrait_home_mine,
                                owner = "我",
                                place = state.location.mine,
                                detail = state.location.mineDetail,
                                accentColor = WorldColors.Sage,
                                modifier = Modifier.weight(1f),
                            )
                            Image(
                                painter = painterResource(R.drawable.sprite_cottage),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(54.dp),
                            )
                            LocationMiniTile(
                                avatarRes = R.drawable.portrait_home_partner,
                                owner = "TA",
                                place = state.location.partner,
                                detail = state.location.partnerDetail,
                                accentColor = WorldColors.Pink,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        DashedDivider(color = WorldColors.SkyBorder)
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
            avatarRes = R.drawable.portrait_home_partner,
            cardColor = WorldColors.PinkCard,
            borderColor = WorldColors.PinkBorder,
            accentColor = WorldColors.Pink,
            onRefresh = onRefresh,
            modifier = modifier,
        )
        is Loadable.Stale -> DeviceStatusCard(
            device = snapshot.value,
            avatarRes = R.drawable.portrait_home_partner,
            cardColor = WorldColors.PinkCard,
            borderColor = WorldColors.PinkBorder,
            accentColor = WorldColors.Pink,
            onRefresh = onRefresh,
            modifier = modifier,
        )
        is Loadable.Loading -> WorldCard(
            modifier = modifier,
            containerColor = WorldColors.PinkCard,
            borderColor = WorldColors.PinkBorder,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp), color = WorldColors.Pink, strokeWidth = 3.dp)
                Text("正在更新 TA 的状态", style = MaterialTheme.typography.bodySmall, color = WorldColors.Muted)
            }
        }
        is Loadable.Error -> WorldCard(
            modifier = modifier,
            containerColor = WorldColors.PinkCard,
            borderColor = WorldColors.PinkBorder,
        ) {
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
        is Loadable.PermissionRequired -> WorldCard(
            modifier = modifier,
            containerColor = WorldColors.PinkCard,
            borderColor = WorldColors.PinkBorder,
        ) {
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
    cardColor: Color,
    borderColor: Color,
    accentColor: Color,
    onRefresh: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    WorldCard(
        modifier = modifier,
        containerColor = cardColor,
        borderColor = borderColor,
    ) {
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
                    size = 40.dp,
                    borderColor = accentColor.copy(alpha = 0.7f),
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

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${device.battery}%",
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 23.sp),
                        color = WorldColors.Ink,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    ClayBatteryCapsule(
                        percent = device.battery,
                        charging = device.charging,
                        accentColor = accentColor,
                        height = 20.dp,
                        modifier = Modifier.weight(1f),
                    )
                }
                WorldTagPill(
                    text = if (device.charging) "正在充电" else "未在充电",
                    containerColor = WorldColors.Cream,
                    contentColor = if (device.charging) WorldColors.SageDark else WorldColors.Muted,
                    icon = if (device.charging) Icons.Rounded.Bolt else Icons.Rounded.BatteryStd,
                )
            }

            DashedDivider(color = borderColor)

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
                    fontWeight = FontWeight.Bold,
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
                                .background(WorldColors.Cream.copy(alpha = 0.85f))
                                .clickable(onClick = onRefresh),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "刷新伴侣状态",
                                tint = WorldColors.PinkDark,
                                modifier = Modifier.size(14.dp),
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
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = WorldColors.Cream.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WorldAvatar(avatarRes, "${owner}的头像", size = 24.dp, borderColor = accentColor)
                Text(owner, style = MaterialTheme.typography.labelLarge, color = WorldColors.Ink, fontWeight = FontWeight.Bold)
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
