package com.coupleworld.app.feature.main

import android.content.Intent
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts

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
import androidx.compose.material.icons.rounded.Videocam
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LifecycleStartEffect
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
import com.coupleworld.app.data.database.WorldDatabase
import com.coupleworld.app.data.diary.RoomDiaryRepository
import com.coupleworld.app.data.model.Loadable
import com.coupleworld.app.data.model.Mood
import com.coupleworld.app.feature.diary.DiaryUiState
import com.coupleworld.app.feature.diary.DiaryViewModel
import kotlinx.coroutines.CancellationException

@Composable
fun DiaryRoute(viewModel: DiaryViewModel = viewModel(factory = DiaryViewModel.Factory), shared: Boolean = false) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    var archiveOpen by rememberSaveable { mutableStateOf(false) }
    var hasLocalDiary by remember { mutableStateOf(false) }
    if (shared) {
        LifecycleStartEffect(viewModel) {
            viewModel.reload()
            onStopOrDispose { viewModel.pauseEntries() }
        }
        LaunchedEffect(context) {
            val local = RoomDiaryRepository(WorldDatabase.getInstance(context.applicationContext))
            try {
                local.entries.collect { hasLocalDiary = it.isNotEmpty() || local.readDraft().text.isNotBlank() }
            } catch (failure: CancellationException) {
                throw failure
            } catch (_: Exception) {
                hasLocalDiary = false
            }
        }
        BackHandler(archiveOpen) { archiveOpen = false }
        if (archiveOpen) {
            Column {
                TextButton(onClick = { archiveOpen = false }) { Text("返回共享日记") }
                DiaryRoute()
            }
            return
        }
    }
    var pickerError by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                viewModel.selectVideo(uri.toString())
                pickerError = null
            } catch (_: SecurityException) {
                pickerError = "无法保留视频访问权限，请重新选择"
            }
        }
    }
    DiaryScreen(
        state,
        viewModel::openComposer,
        viewModel::closeComposer,
        viewModel::updateDraft,
        viewModel::publish,
        viewModel::delete,
        viewModel::reload,
        viewModel::retryDraft,
        shared = shared,
        onPickVideo = {
            pickerError = null
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
        },
        onRemoveVideo = { viewModel.selectVideo(null) },
        videoUrl = viewModel::videoUrl,
        pickerError = pickerError,
        onArchive = if (shared && hasLocalDiary) ({ archiveOpen = true }) else null,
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
    shared: Boolean = false,
    onPickVideo: () -> Unit = {},
    onRemoveVideo: () -> Unit = {},
    videoUrl: suspend (String) -> String = { error("Video is unavailable") },
    pickerError: String? = null,
    onArchive: (() -> Unit)? = null,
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
        if (onArchive != null) item { TextButton(onClick = onArchive) { Text("本机旧日记") } }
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
                            subtitle = if (shared) "写下一篇小记，和 TA 一起看" else "写下今天想留住的瞬间",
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
            is Loadable.Error -> item { DiaryMessage(value.message, if (shared) null else onRetry) }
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
                if (shared) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onPickVideo, enabled = !state.busy) {
                            Icon(Icons.Rounded.Videocam, null, modifier = Modifier.size(18.dp))
                            Text(if (state.draft.videoUri == null) " 添加视频" else " 更换视频")
                        }
                        if (state.draft.videoUri != null) {
                            TextButton(onClick = onRemoveVideo, enabled = !state.busy) { Text("移除") }
                        }
                    }
                }
                pickerError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                val draftStatus = state.draftError ?: when {
                    state.draftSaving -> "正在保存草稿…"
                    state.draft.text.isNotEmpty() || state.draft.videoUri != null -> "草稿已保存到本机"
                    else -> null
                }
                draftStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = WorldColors.Muted) }
                if (state.draftError != null) TextButton(onClick = onRetryDraft) { Text("重试保存草稿") }
                state.operationError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                WorldPrimaryButton(
                    text = when {
                        state.busy -> if (shared) "正在分享…" else "正在保存…"
                        shared -> "分享日记"
                        else -> "保存日记"
                    },
                    onClick = onPublish,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = (state.draft.text.isNotBlank() || state.draft.videoUri != null) && !state.busy,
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
                            listOfNotNull(selectedEntry.author, selectedEntry.mood.label, selectedEntry.time).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = WorldColors.Muted,
                        )
                    }
                }
                if (selectedEntry.body.isNotBlank()) {
                    SelectionContainer {
                        Text(selectedEntry.body, style = MaterialTheme.typography.bodyLarge, color = WorldColors.Ink)
                    }
                }
                selectedEntry.videoPath?.let { DiaryVideo(it, videoUrl) }
                state.operationError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (selectedEntry.canDelete) {
                    TextButton(onClick = { confirmDelete = true }, enabled = !state.busy) {
                        Text("删除日记", color = WorldColors.PinkDark)
                    }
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
private fun DiaryVideo(path: String, videoUrl: suspend (String) -> String) {
    var attempt by remember(path) { mutableStateOf(0) }
    var url by remember(path, attempt) { mutableStateOf<String?>(null) }
    var failed by remember(path, attempt) { mutableStateOf(false) }
    LaunchedEffect(path, attempt) {
        if (attempt == 0) return@LaunchedEffect
        try {
            url = videoUrl(path)
        } catch (failure: CancellationException) {
            throw failure
        } catch (_: Exception) {
            failed = true
        }
    }
    when {
        attempt == 0 || failed -> TextButton(onClick = { attempt++ }) {
            Text(if (failed) "视频暂时无法播放，重试" else "播放视频")
        }
        url == null -> CircularProgressIndicator(color = WorldColors.Sage)
        else -> AndroidView(
            modifier = Modifier.fillMaxWidth().height(220.dp),
            factory = { context ->
                VideoView(context).apply {
                    setMediaController(MediaController(context).also { it.setAnchorView(this) })
                    setOnErrorListener { _, _, _ -> failed = true; true }
                    setVideoURI(Uri.parse(url))
                    start()
                }
            },
            onRelease = { it.stopPlayback() },
        )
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
