package com.coupleworld.app.feature.interaction

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.coupleworld.app.core.ui.MoodClayIcon
import com.coupleworld.app.core.ui.WorldCard
import com.coupleworld.app.core.ui.WorldColors
import com.coupleworld.app.core.ui.WorldEmptyState
import com.coupleworld.app.core.ui.WorldFilterRow
import com.coupleworld.app.core.ui.WorldIconBadge
import com.coupleworld.app.core.ui.WorldSecondaryButton
import com.coupleworld.app.core.ui.WorldSectionHeader
import com.coupleworld.app.core.ui.WorldTagPill
import com.coupleworld.app.core.ui.WorldTopBar
import com.coupleworld.app.core.ui.moodAccentColor
import com.coupleworld.app.core.ui.moodTintContainer
import com.coupleworld.app.data.cloud.InteractionEvent
import com.coupleworld.app.data.cloud.InteractionKind
import com.coupleworld.app.data.cloud.InteractionMood
import com.coupleworld.app.data.model.Mood
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun InteractionComposer(state: InteractionState, model: InteractionViewModel) {
    var composing by rememberSaveable { mutableStateOf<InteractionKind?>(null) }
    var mood by rememberSaveable { mutableStateOf(InteractionMood.HAPPY) }
    var note by rememberSaveable { mutableStateOf("") }

    WorldCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = WorldColors.SunCard,
        borderColor = WorldColors.SunBorder,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            WorldSectionHeader(title = "给 TA 发信号")
            InteractionKind.entries.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    pair.forEach { kind ->
                        val pending = kind in state.pending
                        val enabled = state.outboxReady && !pending && !state.enqueueing
                        val (icon, tint, container) = kindVisual(kind)
                        Surface(
                            onClick = {
                                if (kind == InteractionKind.MOOD || kind == InteractionKind.GOODNIGHT) {
                                    composing = kind
                                    note = ""
                                } else {
                                    model.send(kind)
                                }
                            },
                            enabled = enabled,
                            modifier = Modifier.weight(1f).heightIn(min = 62.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = if (enabled) container else WorldColors.SurfaceSoft,
                            border = BorderStroke(1.2.dp, if (enabled) tint.copy(alpha = 0.28f) else WorldColors.CardBorder),
                            shadowElevation = if (enabled) 2.dp else 0.dp,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                WorldIconBadge(icon = icon, tint = tint, containerColor = WorldColors.Cream, size = 34.dp, iconSize = 18.dp)
                                Column {
                                    Text(
                                        text = kind.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (enabled) WorldColors.Ink else WorldColors.Muted,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    if (pending) {
                                        Text("待发送", style = MaterialTheme.typography.labelSmall, color = WorldColors.Muted)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val message = if (state.pending.isNotEmpty()) "互动已保存，联网后发送" else state.sendMessage
            message?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = WorldColors.SageDark,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
    }

    val kind = composing ?: return
    AlertDialog(
        onDismissRequest = { if (!state.enqueueing) composing = null },
        containerColor = WorldColors.Cream,
        title = { Text(if (kind == InteractionKind.MOOD) "分享心情" else "说声晚安", color = WorldColors.SageDark) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (kind == InteractionKind.MOOD) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        InteractionMood.entries.forEach { option ->
                            val active = mood == option
                            val uiMood = option.toUiMood()
                            Surface(
                                onClick = { mood = option },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = if (active) moodTintContainer(uiMood) else WorldColors.Canvas,
                                border = BorderStroke(
                                    width = if (active) 1.5.dp else 1.dp,
                                    color = if (active) moodAccentColor(uiMood) else WorldColors.CardBorder,
                                ),
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    MoodClayIcon(mood = uiMood, size = 28.dp)
                                    Text(
                                        text = option.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) WorldColors.Ink else WorldColors.Muted,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 160) note = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("留言（选填）") },
                    supportingText = { Text("${note.length}/160") },
                    enabled = !state.enqueueing,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = WorldColors.Sage,
                        unfocusedBorderColor = WorldColors.CardBorder,
                    ),
                )
                if (state.pending.isEmpty()) state.sendMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton({
                model.send(kind, mood.takeIf { kind == InteractionKind.MOOD }, note) {
                    composing = null
                    note = ""
                }
            }, enabled = !state.enqueueing && kind !in state.pending) { Text("发送", color = WorldColors.SageDark) }
        },
        dismissButton = {
            TextButton({ composing = null }, enabled = !state.enqueueing) { Text("取消", color = WorldColors.Muted) }
        },
    )
}

@Composable
internal fun InteractionInbox(state: InteractionState, model: InteractionViewModel, userId: String) {
    LifecycleResumeEffect(model) {
        model.openInbox()
        onPauseOrDispose { model.closeInbox() }
    }
    WorldTopBar(
        title = "消息",
        subtitle = "查看双方最近的互动与留言",
    )

    val filters: List<InteractionKind?> = listOf(null) + InteractionKind.entries
    WorldFilterRow(
        items = filters,
        selected = state.filter,
        labelOf = { it?.label ?: "全部" },
        onSelect = {
            model.closeDetail()
            model.loadInbox(it)
        },
    )

    WorldSecondaryButton(
        text = if (state.inboxLoading) "正在刷新…" else "刷新消息",
        onClick = { model.loadInbox() },
        enabled = !state.inboxLoading,
        icon = Icons.Rounded.Refresh,
        modifier = Modifier.fillMaxWidth(),
    )

    when {
        state.inboxLoading -> WorldCard(Modifier.fillMaxWidth()) {
            Text("正在读取消息…", Modifier.padding(18.dp), color = WorldColors.Muted)
        }
        state.inboxError -> WorldCard(Modifier.fillMaxWidth()) {
            Text("暂时无法读取消息，请刷新重试", Modifier.padding(18.dp), color = WorldColors.PinkDark)
        }
        state.events.isEmpty() -> WorldEmptyState(
            icon = Icons.Rounded.Notifications,
            title = "暂无互动消息",
            subtitle = "去首页给 TA 发一个想你或心情吧",
            spriteRes = com.coupleworld.app.R.drawable.sprite_mailbox,
        )
        else -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.events.forEach { item ->
                    val isMine = item.authorId == userId
                    val sender = if (isMine) "我" else "TA"
                    val (icon, tint, container) = kindVisual(item.kind)
                    WorldCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { model.openDetail(item.id) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (item.mood != null) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = moodTintContainer(item.mood.toUiMood()),
                                    modifier = Modifier.padding(0.dp),
                                ) {
                                    MoodClayIcon(
                                        mood = item.mood.toUiMood(),
                                        size = 32.dp,
                                        modifier = Modifier.padding(5.dp),
                                    )
                                }
                            } else {
                                WorldIconBadge(icon = icon, tint = tint, containerColor = container, size = 42.dp, iconSize = 20.dp)
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    WorldTagPill(
                                        text = sender,
                                        containerColor = if (isMine) WorldColors.SageLight else WorldColors.PinkLight,
                                        contentColor = if (isMine) WorldColors.SageDark else WorldColors.PinkDark,
                                    )
                                    Text(
                                        text = eventLabel(item),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = WorldColors.Ink,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                Text(
                                    text = eventTime(item.createdAt),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WorldColors.Muted,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val detail = state.detail ?: return
    val item = (detail as? InteractionDetail.Content)?.event
    AlertDialog(
        onDismissRequest = model::closeDetail,
        containerColor = WorldColors.Cream,
        title = { Text(item?.let(::eventLabel) ?: "互动详情", color = WorldColors.SageDark) },
        text = {
            when (detail) {
                InteractionDetail.Loading -> Text("正在读取互动…", color = WorldColors.Muted)
                InteractionDetail.Unavailable -> Text("这条互动暂时无法查看", color = WorldColors.Muted)
                is InteractionDetail.Content -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val sender = if (detail.event.authorId == userId) "我" else "TA"
                    Text("$sender · ${eventTime(detail.event.createdAt)}", style = MaterialTheme.typography.bodySmall, color = WorldColors.Muted)
                    if (detail.event.note.isNotEmpty()) {
                        Text(detail.event.note, style = MaterialTheme.typography.bodyLarge, color = WorldColors.Ink)
                    }
                }
            }
        },
        confirmButton = { TextButton(model::closeDetail) { Text("关闭") } },
    )
}

@Composable
internal fun InteractionNotificationSettings(state: InteractionState, model: InteractionViewModel) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.loadPreferences() }
    WorldSectionHeader(title = "通知偏好")
    val preferences = state.preferences
    if (preferences == null) {
        WorldCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.preferencesError) {
                    Text("暂时无法读取通知偏好", style = MaterialTheme.typography.bodyMedium, color = WorldColors.Muted)
                    WorldSecondaryButton("重新读取通知偏好", model::loadPreferences, Modifier.fillMaxWidth())
                } else {
                    Text("正在读取通知偏好…", style = MaterialTheme.typography.bodyMedium, color = WorldColors.Muted)
                }
            }
        }
        return
    }
    WorldCard(Modifier.fillMaxWidth()) {
        val entries = preferences.entries.toList()
        entries.forEachIndexed { index, (category, enabled) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .toggleable(
                        value = enabled,
                        enabled = !state.preferencesBusy,
                        role = Role.Switch,
                        onValueChange = { model.setPreference(category, it) },
                    )
                    .semantics { contentDescription = "${category.label}通知" }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(category.label, style = MaterialTheme.typography.titleMedium, color = WorldColors.Ink)
                Switch(
                    checked = enabled,
                    onCheckedChange = null,
                    enabled = !state.preferencesBusy,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = WorldColors.Sage,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = WorldColors.CardBorder,
                        uncheckedBorderColor = Color.Transparent,
                    ),
                )
            }
            if (index < entries.lastIndex) {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = WorldColors.CardBorder.copy(alpha = 0.7f))
            }
        }
    }
}

private fun kindVisual(kind: InteractionKind): Triple<ImageVector, Color, Color> = when (kind) {
    InteractionKind.MOOD -> Triple(Icons.Rounded.Mood, WorldColors.Sun, WorldColors.SunLight)
    InteractionKind.GOODNIGHT -> Triple(Icons.Rounded.Bedtime, WorldColors.Lavender, WorldColors.LavenderLight)
    InteractionKind.MISS_YOU -> Triple(Icons.Rounded.Favorite, WorldColors.PinkDark, WorldColors.PinkLight)
    InteractionKind.HUG -> Triple(Icons.Rounded.VolunteerActivism, WorldColors.SageDark, WorldColors.SageLight)
}

private fun InteractionMood.toUiMood(): Mood = when (this) {
    InteractionMood.HAPPY -> Mood.HAPPY
    InteractionMood.CALM -> Mood.CALM
    InteractionMood.TIRED -> Mood.TIRED
    InteractionMood.MISS_YOU -> Mood.MISS_YOU
    InteractionMood.GOODNIGHT -> Mood.GOOD_NIGHT
}

private fun eventLabel(event: InteractionEvent): String =
    event.mood?.let { "${event.kind.label} · ${it.label}" } ?: event.kind.label

private fun eventTime(value: String): String =
    OffsetDateTime.parse(value).atZoneSameInstant(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT))
