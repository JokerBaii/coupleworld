package com.coupleworld.app.feature.interaction

import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.coupleworld.app.data.cloud.InteractionEvent
import com.coupleworld.app.data.cloud.InteractionKind
import com.coupleworld.app.data.cloud.InteractionMood
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun InteractionComposer(state: InteractionState, model: InteractionViewModel) {
    var composing by rememberSaveable { mutableStateOf<InteractionKind?>(null) }
    var mood by rememberSaveable { mutableStateOf(InteractionMood.HAPPY) }
    var note by rememberSaveable { mutableStateOf("") }
    Text("给 TA", style = MaterialTheme.typography.titleLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        InteractionKind.entries.forEach { kind ->
            val pending = kind in state.pending
            OutlinedButton(
                onClick = {
                    if (kind == InteractionKind.MOOD || kind == InteractionKind.GOODNIGHT) {
                        composing = kind
                        note = ""
                    } else {
                        model.send(kind)
                    }
                },
                modifier = Modifier.heightIn(min = 48.dp),
                enabled = state.outboxReady && !pending && !state.enqueueing,
            ) {
                Text(if (pending) "${kind.label} · 待发送" else kind.label)
            }
        }
    }
    val message = if (state.pending.isNotEmpty()) "互动已保存，联网后发送" else state.sendMessage
    message?.let { Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }

    val kind = composing ?: return
    AlertDialog(
        onDismissRequest = { if (!state.enqueueing) composing = null },
        title = { Text(if (kind == InteractionKind.MOOD) "分享心情" else "说声晚安") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (kind == InteractionKind.MOOD) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        InteractionMood.entries.forEach { option ->
                            FilterChip(mood == option, { mood = option }, label = { Text(option.label) })
                        }
                    }
                }
                OutlinedTextField(note, { if (it.length <= 160) note = it },
                    modifier = Modifier.fillMaxWidth(), label = { Text("留言（选填）") },
                    supportingText = { Text("${note.length}/160") }, enabled = !state.enqueueing)
                if (state.pending.isEmpty()) state.sendMessage?.let { Text(it) }
            }
        },
        confirmButton = {
            TextButton({
                model.send(kind, mood.takeIf { kind == InteractionKind.MOOD }, note) {
                    composing = null
                    note = ""
                }
            }, enabled = !state.enqueueing && kind !in state.pending) { Text("发送") }
        },
        dismissButton = {
            TextButton({ composing = null }, enabled = !state.enqueueing) { Text("取消") }
        },
    )
}

@Composable
internal fun InteractionInbox(state: InteractionState, model: InteractionViewModel, userId: String) {
    LifecycleResumeEffect(model) {
        model.openInbox()
        onPauseOrDispose { model.closeInbox() }
    }
    Text("消息", style = MaterialTheme.typography.headlineMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(state.filter == null, { model.closeDetail(); model.loadInbox(null) }, label = { Text("全部") })
        InteractionKind.entries.forEach { kind ->
            FilterChip(state.filter == kind, { model.closeDetail(); model.loadInbox(kind) },
                label = { Text(kind.label) })
        }
    }
    OutlinedButton({ model.loadInbox() }, enabled = !state.inboxLoading) { Text("刷新消息") }
    when {
        state.inboxLoading -> Text("正在读取消息")
        state.inboxError -> Text("暂时无法读取消息，请刷新重试")
        state.events.isEmpty() -> Text("暂无互动消息")
        else -> {
            state.events.forEach { item ->
                val sender = if (item.authorId == userId) "我" else "TA"
                OutlinedButton({ model.openDetail(item.id) }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("$sender · ${eventLabel(item)} · ${eventTime(item.createdAt)}")
                }
            }
        }
    }
    val detail = state.detail ?: return
    val item = (detail as? InteractionDetail.Content)?.event
    AlertDialog(
        onDismissRequest = model::closeDetail,
        title = { Text(item?.let(::eventLabel) ?: "互动详情") },
        text = {
            when (detail) {
                InteractionDetail.Loading -> Text("正在读取互动")
                InteractionDetail.Unavailable -> Text("这条互动暂时无法查看")
                is InteractionDetail.Content -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val sender = if (detail.event.authorId == userId) "我" else "TA"
                    Text("$sender · ${eventTime(detail.event.createdAt)}")
                    if (detail.event.note.isNotEmpty()) Text(detail.event.note)
                }
            }
        },
        confirmButton = { TextButton(model::closeDetail) { Text("关闭") } },
    )
}

@Composable
internal fun InteractionNotificationSettings(state: InteractionState, model: InteractionViewModel) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.loadPreferences() }
    Text("通知偏好", style = MaterialTheme.typography.titleLarge)
    val preferences = state.preferences
    if (preferences == null) {
        if (state.preferencesError) Button(model::loadPreferences) { Text("重新读取通知偏好") }
        else Text("正在读取通知偏好")
        return
    }
    preferences.forEach { (category, enabled) ->
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .toggleable(
                    value = enabled,
                    enabled = !state.preferencesBusy,
                    role = Role.Switch,
                    onValueChange = { model.setPreference(category, it) },
                ).semantics { contentDescription = "${category.label}通知" },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(category.label)
            Switch(checked = enabled, onCheckedChange = null, enabled = !state.preferencesBusy)
        }
    }
}

private fun eventLabel(event: InteractionEvent): String =
    event.mood?.let { "${event.kind.label} · ${it.label}" } ?: event.kind.label

private fun eventTime(value: String): String =
    OffsetDateTime.parse(value).atZoneSameInstant(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT))
