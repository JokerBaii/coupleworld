package com.coupleworld.app.feature.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.coupleworld.app.core.ui.DiaryEntryCard
import com.coupleworld.app.core.ui.DiarySceneHero
import com.coupleworld.app.core.ui.MoodClayIcon
import com.coupleworld.app.core.ui.MoodSelector
import com.coupleworld.app.core.ui.WorldCard
import com.coupleworld.app.core.ui.WorldColors
import com.coupleworld.app.core.ui.WorldEmptyState
import com.coupleworld.app.core.ui.WorldPrimaryButton
import com.coupleworld.app.core.ui.WorldTopBar
import com.coupleworld.app.core.ui.moodTintContainer
import com.coupleworld.app.data.model.Loadable
import com.coupleworld.app.data.model.Mood
import com.coupleworld.app.feature.diary.DiaryUiState
import com.coupleworld.app.feature.diary.DiaryViewModel

@Composable
fun DiaryRoute(viewModel: DiaryViewModel = viewModel(factory = DiaryViewModel.Factory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    DiaryScreen(
        state,
        viewModel::openComposer,
        viewModel::closeComposer,
        viewModel::updateDraft,
        viewModel::publish,
        viewModel::delete,
        viewModel::reload,
        viewModel::retryDraft,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryScreen(
    state: DiaryUiState,
    onOpen: () -> Unit = {},
    onDismiss: () -> Unit = {},
    onDraft: (String, Mood) -> Unit = { _, _ -> },
    onPublish: () -> Unit = {},
    onDelete: (String) -> Unit = {},
    onRetry: () -> Unit = {},
    onRetryDraft: () -> Unit = {},
) {
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val entries = (state.entries as? Loadable.Content)?.value.orEmpty()
    val selectedEntry = entries.firstOrNull { it.id == selectedId }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { WorldTopBar("我们的日记", "把说不完的话，慢慢写进共同的时光") }
        item { DiarySceneHero(Modifier.height(190.dp)) }
        item {
            WorldPrimaryButton(
                text = "写一篇小记",
                onClick = onOpen,
                modifier = Modifier.fillMaxWidth(),
                enabled = state.draftReady,
                icon = Icons.Rounded.Edit,
            )
        }
        if (!state.draftReady && state.draftError != null) {
            item { DiaryMessage(state.draftError, onRetryDraft) }
        }
        when (val value = state.entries) {
            is Loadable.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = WorldColors.Sage)
                }
            }
            is Loadable.Content -> {
                if (value.value.isEmpty()) {
                    item {
                        WorldEmptyState(
                            icon = Icons.AutoMirrored.Rounded.MenuBook,
                            title = "还没有小记",
                            subtitle = "写下今天想留住的瞬间，日记会保存在本机",
                            spriteRes = com.coupleworld.app.R.drawable.sprite_diary_book,
                        )
                    }
                }
                items(value.value, key = { it.id }) { entry ->
                    DiaryEntryCard(entry, Modifier.fillMaxWidth()) {
                        selectedId = entry.id
                        confirmDelete = false
                    }
                }
            }
            is Loadable.Error -> item { DiaryMessage(value.message, onRetry) }
            else -> Unit
        }
    }

    if (state.composerOpen) {
        ModalBottomSheet(onDismissRequest = onDismiss, containerColor = WorldColors.Cream) {
            Column(
                Modifier
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("记录这一刻", style = MaterialTheme.typography.headlineMedium, color = WorldColors.SageDark)
                MoodSelector(selected = state.draft.mood, onSelect = { onDraft(state.draft.text, it) })
                OutlinedTextField(
                    value = state.draft.text,
                    onValueChange = { onDraft(it, state.draft.mood) },
                    modifier = Modifier.fillMaxWidth().height(140.dp),
                    enabled = !state.busy,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = WorldColors.Sage,
                        unfocusedBorderColor = WorldColors.CardBorder,
                        focusedContainerColor = WorldColors.Canvas.copy(alpha = 0.5f),
                        unfocusedContainerColor = WorldColors.Canvas.copy(alpha = 0.35f),
                    ),
                    label = { Text("今天想记录什么？") },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton(onClick = {}, enabled = false) {
                        Icon(Icons.Rounded.Photo, null, modifier = Modifier.size(18.dp))
                        Text(" 照片")
                    }
                    TextButton(onClick = {}, enabled = false) {
                        Icon(Icons.Rounded.Mic, null, modifier = Modifier.size(18.dp))
                        Text(" 语音")
                    }
                }
                Text(
                    when {
                        state.draftError != null -> state.draftError
                        state.draftSaving -> "正在保存草稿…"
                        state.draft.text.isNotEmpty() -> "草稿已保存到本机"
                        else -> "日记保存在本机"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = WorldColors.Muted,
                )
                if (state.draftError != null) TextButton(onClick = onRetryDraft) { Text("重试保存草稿") }
                state.operationError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                WorldPrimaryButton(
                    text = if (state.busy) "正在保存…" else "保存日记",
                    onClick = onPublish,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = state.draft.text.isNotBlank() && !state.busy,
                )
            }
        }
    }

    if (selectedEntry != null && !state.composerOpen) {
        ModalBottomSheet(
            onDismissRequest = {
                if (!state.busy) {
                    selectedId = null
                    confirmDelete = false
                }
            },
            containerColor = WorldColors.Cream,
        ) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(moodTintContainer(selectedEntry.mood)),
                        contentAlignment = Alignment.Center,
                    ) {
                        MoodClayIcon(mood = selectedEntry.mood, size = 30.dp)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(selectedEntry.title, style = MaterialTheme.typography.headlineMedium, color = WorldColors.SageDark)
                        Text(
                            "${selectedEntry.mood.label} · ${selectedEntry.time}",
                            style = MaterialTheme.typography.bodySmall,
                            color = WorldColors.Muted,
                        )
                    }
                }
                SelectionContainer {
                    Text(selectedEntry.body, style = MaterialTheme.typography.bodyLarge, color = WorldColors.Ink)
                }
                state.operationError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                TextButton(onClick = { confirmDelete = true }, enabled = !state.busy) {
                    Text("删除日记", color = WorldColors.PinkDark)
                }
            }
        }
        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                containerColor = WorldColors.Cream,
                title = { Text("删除这篇日记？") },
                text = { Text("删除后无法恢复。") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            confirmDelete = false
                            onDelete(selectedEntry.id)
                        },
                        enabled = !state.busy,
                    ) { Text("删除", color = WorldColors.PinkDark) }
                },
                dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("取消") } },
            )
        }
    }
}

@Composable
private fun DiaryMessage(message: String, onRetry: (() -> Unit)? = null) {
    WorldCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(message, style = MaterialTheme.typography.bodyMedium, color = WorldColors.Muted)
            if (onRetry != null) TextButton(onClick = onRetry) { Text("重试") }
        }
    }
}
