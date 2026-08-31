package com.coupleworld.app.data

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coupleworld.app.data.model.DiaryEntryUiState
import com.coupleworld.app.data.model.Loadable
import com.coupleworld.app.data.model.MainTab
import com.coupleworld.app.data.model.Mood
import com.coupleworld.app.data.model.NoticeFilter
import com.coupleworld.app.data.model.TimelineFilter
import com.coupleworld.app.data.model.WorldUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.random.Random

class DemoStateStore : ViewModel() {
    private val _state = MutableStateFlow(WorldUiState(inviteCode = generateInviteCode()))
    val state: StateFlow<WorldUiState> = _state.asStateFlow()

    private var refreshJob: Job? = null

    init {
        viewModelScope.launch {
            while (true) {
                delay(1_000)
                _state.update { current ->
                    current.copy(inviteRemainingSeconds = (current.inviteRemainingSeconds - 1).coerceAtLeast(0))
                }
            }
        }
    }

    fun selectTab(tab: MainTab) = _state.update { it.copy(selectedTab = tab) }
    fun selectMood(mood: Mood) = _state.update { it.copy(selectedMood = mood) }
    fun selectTimelineFilter(filter: TimelineFilter) = _state.update { it.copy(timelineFilter = filter) }
    fun selectNoticeFilter(filter: NoticeFilter) = _state.update { it.copy(noticeFilter = filter) }

    fun toggleSharing(label: String) = _state.update { current ->
        current.copy(sharing = current.sharing.toMutableMap().apply {
            this[label] = !(this[label] ?: false)
        })
    }

    fun regenerateInvite() = _state.update {
        it.copy(inviteCode = generateInviteCode(), inviteRemainingSeconds = 30 * 60)
    }

    fun completePairing() = _state.update { it.copy(isPaired = true) }

    fun sendLove() = _state.update { it.copy(favoriteBurst = it.favoriteBurst + 1) }

    fun refreshPartner() {
        refreshJob?.cancel()
        val previous = when (val value = _state.value.partnerSnapshot) {
            is Loadable.Content -> value.value
            is Loadable.Stale -> value.value
            else -> com.coupleworld.app.data.model.DemoContent.partnerDevice
        }
        _state.update { it.copy(partnerSnapshot = Loadable.Loading) }
        refreshJob = viewModelScope.launch {
            delay(10_000)
            _state.update {
                it.copy(partnerSnapshot = Loadable.Stale(previous, "暂未获取到最新状态"))
            }
        }
    }

    fun publishDiary(text: String, mood: Mood) {
        if (text.isBlank()) return
        val timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("今天 HH:mm"))
        val entry = DiaryEntryUiState(
            id = (_state.value.diaryEntries.maxOfOrNull { it.id } ?: 0) + 1,
            time = timestamp,
            title = "今天的小记",
            body = text.trim(),
            mood = mood,
        )
        _state.update { it.copy(diaryEntries = listOf(entry) + it.diaryEntries) }
    }

    internal fun closeForTest() {
        viewModelScope.cancel()
    }

    companion object {
        internal fun generateInviteCode(random: Random = Random.Default): String =
            buildString { repeat(6) { append(random.nextInt(0, 10)) } }
    }
}
