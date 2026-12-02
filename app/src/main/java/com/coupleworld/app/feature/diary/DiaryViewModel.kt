package com.coupleworld.app.feature.diary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewModelScope
import com.coupleworld.app.data.diary.DiaryDraft
import com.coupleworld.app.data.diary.DiaryEntry
import com.coupleworld.app.data.diary.DiaryRepository
import com.coupleworld.app.data.diary.DiaryVideoException
import com.coupleworld.app.data.diary.RoomDiaryRepository
import com.coupleworld.app.data.database.WorldDatabase
import com.coupleworld.app.data.model.Loadable
import com.coupleworld.app.data.model.DiaryEntryUiState
import com.coupleworld.app.data.model.Mood
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class DiaryUiState(
    val entries: Loadable<List<DiaryEntryUiState>> = Loadable.Loading,
    val draft: DiaryDraft = DiaryDraft(),
    val draftReady: Boolean = false,
    val draftSaving: Boolean = false,
    val draftError: String? = null,
    val composerOpen: Boolean = false,
    val busy: Boolean = false,
    val operationError: String? = null,
)

class DiaryViewModel(
    private val repository: DiaryRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val observeImmediately: Boolean = true,
) : ViewModel() {
    private val _state = MutableStateFlow(DiaryUiState())
    val state = _state.asStateFlow()
    private var revision = 0L
    private var entriesJob: Job? = null
    private var draftJob: Job? = null
    private val commands = Channel<Command>(Channel.UNLIMITED)

    private sealed interface Command {
        data class SaveDraft(val draft: DiaryDraft, val revision: Long) : Command
        data class Publish(val draft: DiaryDraft) : Command
        data class Delete(val id: String) : Command
    }

    init {
        if (observeImmediately) reload()
        viewModelScope.launch {
            for (command in commands) {
                try {
                    when (command) {
                        is Command.SaveDraft -> {
                            repository.saveDraft(command.draft)
                            if (command.revision == revision) {
                                _state.update { it.copy(draftSaving = false, draftError = null) }
                            }
                        }
                        is Command.Publish -> {
                            repository.publish(command.draft, clock.millis())
                            _state.update {
                                it.copy(draft = DiaryDraft(mood = command.draft.mood), composerOpen = false,
                                    draftSaving = false, draftError = null, busy = false, operationError = null)
                            }
                        }
                        is Command.Delete -> {
                            repository.delete(command.id)
                            _state.update { it.copy(busy = false, operationError = null) }
                        }
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    if (command is Command.SaveDraft) {
                        if (command.revision == revision) {
                            _state.update { it.copy(draftSaving = false, draftError = "草稿暂未保存，请重试") }
                        }
                    } else {
                        _state.update { it.copy(busy = false, operationError =
                            if (command is Command.Publish) {
                                (error as? DiaryVideoException)?.message ?: "保存失败，内容已保留，请重试"
                            } else "删除失败，请重试") }
                    }
                }
            }
        }
    }

    fun reload() {
        entriesJob?.cancel()
        entriesJob = viewModelScope.launch {
            _state.update { if (it.entries is Loadable.Content) it else it.copy(entries = Loadable.Loading) }
            try {
                repository.entries.retryWhen { _, _ ->
                    if (observeImmediately) return@retryWhen false
                    _state.update {
                        it.copy(entries = Loadable.Error("日记暂时无法读取，正在重连…"))
                    }
                    delay(5_000)
                    true
                }.collect { entries ->
                    _state.update { it.copy(entries = Loadable.Content(entries.map { entry -> entry.toUi() })) }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _state.update { it.copy(entries = Loadable.Error("日记暂时无法读取，请重试")) }
            }
        }
        if (!_state.value.draftReady && draftJob?.isActive != true) {
            draftJob = viewModelScope.launch {
                try {
                    val draft = repository.readDraft()
                    _state.update { it.copy(draft = draft, draftReady = true, draftError = null) }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    _state.update { it.copy(draftError = "草稿暂时无法读取，请重试") }
                }
            }
        }
    }

    fun pauseEntries() {
        entriesJob?.cancel()
    }

    suspend fun videoUrl(path: String): String = repository.videoUrl(path)

    fun openComposer() {
        if (_state.value.draftReady) _state.update { it.copy(composerOpen = true, operationError = null) }
    }

    fun closeComposer() {
        if (!_state.value.busy) _state.update { it.copy(composerOpen = false) }
    }

    fun updateDraft(text: String, mood: Mood) {
        saveDraft(_state.value.draft.copy(text = text, mood = mood))
    }

    fun selectVideo(uri: String?) {
        saveDraft(_state.value.draft.copy(videoUri = uri))
    }

    private fun saveDraft(draft: DiaryDraft) {
        if (!_state.value.draftReady || _state.value.busy) return
        revision++
        _state.update { it.copy(draft = draft, draftSaving = true, draftError = null, operationError = null) }
        commands.trySend(Command.SaveDraft(draft, revision))
    }

    fun retryDraft() {
        if (!_state.value.draftReady) reload()
        else updateDraft(_state.value.draft.text, _state.value.draft.mood)
    }

    fun publish() {
        val current = _state.value
        if (!current.draftReady || current.busy || (current.draft.text.isBlank() && current.draft.videoUri == null)) return
        _state.update { it.copy(busy = true, operationError = null) }
        commands.trySend(Command.Publish(current.draft))
    }

    fun delete(id: String) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, operationError = null) }
        commands.trySend(Command.Delete(id))
    }

    companion object {
        internal fun sharedFactory(repository: DiaryRepository) = viewModelFactory {
            initializer { DiaryViewModel(repository, observeImmediately = false) }
        }

        val Factory = viewModelFactory {
            initializer {
                DiaryViewModel(RoomDiaryRepository(WorldDatabase.getInstance(requireNotNull(this[APPLICATION_KEY]))))
            }
        }
    }
}

private fun DiaryEntry.toUi() = DiaryEntryUiState(
    id = id,
    time = Instant.ofEpochMilli(createdAtMillis).atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")),
    title = "今天的小记",
    body = text,
    mood = mood,
    mediaLabel = videoPath?.let { "视频" },
    videoPath = videoPath,
    author = author,
    canDelete = canDelete,
)
