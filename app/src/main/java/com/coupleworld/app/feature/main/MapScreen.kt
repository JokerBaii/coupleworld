package com.coupleworld.app.feature.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.coupleworld.app.R
import com.coupleworld.app.core.ui.LoveBurst
import com.coupleworld.app.core.ui.WorldAvatar
import com.coupleworld.app.core.ui.WorldCard
import com.coupleworld.app.core.ui.WorldCircleIconButton
import com.coupleworld.app.core.ui.WorldColors
import com.coupleworld.app.core.ui.WorldIconBadge
import com.coupleworld.app.core.ui.WorldPrimaryButton
import com.coupleworld.app.core.ui.WorldTagPill
import com.coupleworld.app.core.ui.WorldTopBar
import com.coupleworld.app.data.model.WorldUiState

@Composable
internal fun ModernMapScreen(
    state: WorldUiState,
    onNotifications: () -> Unit,
    onLove: () -> Unit,
) {
    var highlightedTrack by remember { mutableIntStateOf(0) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                WorldTopBar(
                    title = "位置动态",
                    subtitle = "知道彼此在哪里，心更近一点",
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
                com.coupleworld.app.core.ui.HeroBannerCard(
                    imageRes = R.drawable.hero_map,
                    height = 232.dp,
                    scrimColor = WorldColors.SageDark.copy(alpha = 0.14f),
                    floatingSpriteRes = R.drawable.sprite_balloon,
                    spriteSize = 56.dp,
                ) {
                    MapPinBadge(
                        avatarRes = R.drawable.portrait_home_mine,
                        label = state.location.mine,
                        borderColor = WorldColors.Sage,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 22.dp, bottom = 24.dp),
                    )
                    MapPinBadge(
                        avatarRes = R.drawable.portrait_home_partner,
                        label = state.location.partner,
                        borderColor = WorldColors.Pink,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 22.dp, top = 16.dp),
                    )
                    WorldTagPill(
                        text = "相距 ${state.location.distance} · ${state.location.updatedAt}",
                        containerColor = WorldColors.Cream.copy(alpha = 0.96f),
                        contentColor = WorldColors.SageDark,
                        icon = Icons.Rounded.LocationOn,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp),
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    LocationDetailCard(
                        avatarRes = R.drawable.portrait_home_mine,
                        owner = "我",
                        label = "我的位置",
                        place = state.location.mine,
                        detail = state.location.mineDetail,
                        distance = state.location.mineDistanceToPartner,
                        accentColor = WorldColors.Sage,
                        accentLight = WorldColors.SageCard,
                        modifier = Modifier.weight(1f),
                    )
                    LocationDetailCard(
                        avatarRes = R.drawable.portrait_home_partner,
                        owner = "TA",
                        label = "TA 的位置",
                        place = state.location.partner,
                        detail = state.location.partnerDetail,
                        distance = state.location.partnerDistanceToMe,
                        accentColor = WorldColors.PinkDark,
                        accentLight = WorldColors.PinkCard,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item {
                WorldCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = "今日轨迹" },
                    containerColor = WorldColors.SunCard,
                    borderColor = WorldColors.SunBorder,
                    onClick = {
                        highlightedTrack = (highlightedTrack + 1) % state.location.todayTrack.size.coerceAtLeast(1)
                    },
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
                                    icon = Icons.Rounded.Route,
                                    tint = WorldColors.Sky,
                                    containerColor = WorldColors.SkyLight,
                                    size = 34.dp,
                                    iconSize = 18.dp,
                                )
                                Text(
                                    text = "今日轨迹",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WorldColors.SageDark,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Text(
                                text = "轻点切换高亮",
                                style = MaterialTheme.typography.labelSmall,
                                color = WorldColors.Muted,
                            )
                        }

                        state.location.todayTrack.forEachIndexed { index, track ->
                            val active = index == highlightedTrack
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) WorldColors.SageLight.copy(alpha = 0.6f) else Color.Transparent)
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (active) WorldColors.Sage else WorldColors.CardBorder),
                                )
                                Text(
                                    text = track.time,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = WorldColors.SageDark,
                                    fontWeight = FontWeight.Bold,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.place,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = WorldColors.Ink,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = track.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WorldColors.Muted,
                                    )
                                }
                            }
                            if (index < state.location.todayTrack.lastIndex) {
                                HorizontalDivider(color = WorldColors.CardBorder.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    WorldPrimaryButton(
                        text = "发送想念",
                        onClick = onLove,
                        icon = Icons.Rounded.Favorite,
                        containerColor = WorldColors.Sage,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = WorldColors.Muted,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = " 地图基于双方授权位置快照更新，保护隐私请放心使用",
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
private fun MapPinBadge(
    avatarRes: Int,
    label: String,
    borderColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        WorldAvatar(avatarRes, label, size = 44.dp, borderColor = borderColor)
        Surface(
            shape = RoundedCornerShape(50),
            color = WorldColors.Cream.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, borderColor.copy(alpha = 0.5f)),
            shadowElevation = 2.dp,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = WorldColors.Ink,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}

@Composable
private fun LocationDetailCard(
    avatarRes: Int,
    owner: String,
    label: String,
    place: String,
    detail: String,
    distance: String,
    accentColor: Color,
    accentLight: Color,
    modifier: Modifier = Modifier,
) {
    WorldCard(
        modifier = modifier,
        containerColor = accentLight,
        borderColor = accentColor.copy(alpha = 0.35f),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WorldAvatar(avatarRes, "${owner}的头像", size = 34.dp, borderColor = accentColor, online = true)
                Column {
                    Text(owner, style = MaterialTheme.typography.titleMedium, color = WorldColors.Ink, fontWeight = FontWeight.Bold)
                    Text(label, style = MaterialTheme.typography.labelSmall, color = WorldColors.Muted)
                }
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
            WorldTagPill(
                text = distance,
                containerColor = accentLight,
                contentColor = accentColor,
            )
        }
    }
}
