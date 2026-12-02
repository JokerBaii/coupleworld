package com.coupleworld.app.feature.interaction

import android.content.Context
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.work.WorkInfo
import com.coupleworld.app.data.cloud.InteractionEvent
import com.coupleworld.app.data.cloud.InteractionKind
import com.coupleworld.app.data.cloud.InteractionMood
import com.coupleworld.app.data.cloud.InteractionRepository
import com.coupleworld.app.data.cloud.NotificationCategory
import com.coupleworld.app.data.cloud.NotificationPreference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal sealed interface InteractionDetail {
    data object Loading : InteractionDetail
    data object Unavailable : InteractionDetail
    data class Content(val event: InteractionEvent) : InteractionDetail
}

internal data class InteractionState(
    val events: List<InteractionEvent> = emptyList(),
    val filter: InteractionKind? = null,
    val inboxLoading: Boolean = true,
    val inboxError: Boolean = false,
    val detail: InteractionDetail? = null,
    val pending: Set<InteractionKind> = emptySet(),
    val outboxReady: Boolean = false,
    val enqueueing: Boolean = false,
    val sendMessage: String? = null,
    val preferences: Map<NotificationCategory, Boolean>? = null,
    val preferencesBusy: Boolean = false,
    val preferencesError: Boolean = false,
)

internal class InteractionViewModel(
    private val repository: InteractionRepository,
    private val outbox: InteractionOutbox,
    private val userId: String,
    private val coupleId: String,
) : ViewModel() {
    private val mutableState = MutableStateFlow(InteractionState())
    val state = mutableState.asStateFlow()
    private var inboxJob: Job? = null
    private var detailJob: Job? = null
    private var inboxVisible = false
    private var seenEvents: Set<String>? = null
    private var latestEventTime: java.time.Instant? = null
    private var lastQueuedAt: Long? = null

    init {
        viewModelScope.launch {
            var previousFinished: Set<java.util.UUID>? = null
            outbox.work.collect { jobs ->
                val active = jobs.filterNot { it.state.isFinished }
                val finished = jobs.filter { it.state.isFinished }
                val completed = previousFinished?.let { seen -> finished.filterNot { it.id in seen } }.orEmpty()
                previousFinished = finished.mapTo(mutableSetOf()) { it.id }
                mutableState.update { current ->
                    current.copy(
                        outboxReady = true,
                        pending = InteractionKind.entries.filterTo(mutableSetOf()) { kind ->
                            active.any { InteractionOutbox.kindTag(kind) in it.tags }
                        },
                        sendMessage = when {
                            completed.any { it.state == WorkInfo.State.FAILED } -> "互动发送失败，可重新发送"
                            completed.any { it.state == WorkInfo.State.SUCCEEDED } -> "互动已发送"
                            else -> current.sendMessage
                        },
                    )
                }
                if (inboxVisible && completed.any { it.state == WorkInfo.State.SUCCEEDED }) loadInbox()
            }
        }
    }

    suspend fun syncWhileForeground(notify: (InteractionEvent) -> Unit) {
        repository.changes(coupleId).collect {
            try {
                val events = repository.recent(coupleId, null)
                val seen = seenEvents
                val last = latestEventTime
                seenEvents = events.mapTo(mutableSetOf()) { it.id }
                latestEventTime = events.firstOrNull()?.let { java.time.Instant.parse(it.createdAt) } ?: last
                if (seen != null && !inboxVisible) {
                    val incoming = events.asReversed().filter { event ->
                        event.authorId != userId && event.id !in seen &&
                            (last == null || !java.time.Instant.parse(event.createdAt).isBefore(last))
                    }
                    if (incoming.isNotEmpty()) {
                        val preferences = repository.preferences()
                        for (event in incoming) {
                            val category = if (event.kind == InteractionKind.MOOD) NotificationCategory.MOOD
                                else NotificationCategory.INTERACTION
                            if (preferences[category] == true && !inboxVisible) notify(event)
                        }
                    }
                }
                if (inboxVisible) {
                    if (state.value.filter == null) {
                        inboxJob?.cancel()
                        mutableState.update { it.copy(events = events, inboxLoading = false, inboxError = false) }
                    } else {
                        loadInbox()
                    }
                }
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: Exception) {
                Log.w("InteractionInbox", "Interaction sync failed (${failure.javaClass.simpleName})")
            }
        }
    }

    fun loadInbox(filter: InteractionKind? = state.value.filter) {
        inboxJob?.cancel()
        mutableState.update {
            if (it.filter != filter) it.copy(events = emptyList(), filter = filter, inboxLoading = true, inboxError = false)
            else it
        }
        inboxJob = viewModelScope.launch {
            try {
                val events = repository.recent(coupleId, filter)
                ensureActive()
                mutableState.update { it.copy(events = events, inboxLoading = false) }
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: Exception) {
                Log.w("InteractionInbox", "Interaction read failed (${failure.javaClass.simpleName})")
                mutableState.update { it.copy(inboxLoading = false, inboxError = true) }
            }
        }
    }

    fun openInbox() {
        inboxVisible = true
        loadInbox()
    }

    fun closeInbox() {
        inboxVisible = false
        inboxJob?.cancel()
        closeDetail()

    }

    fun openDetail(id: String) {
        detailJob?.cancel()
        mutableState.update { it.copy(detail = InteractionDetail.Loading) }
        detailJob = viewModelScope.launch {
            val detail = try {
                repository.detail(coupleId, id)?.let { InteractionDetail.Content(it) } ?: InteractionDetail.Unavailable
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: Exception) {
                Log.w("InteractionInbox", "Interaction detail failed (${failure.javaClass.simpleName})")
                InteractionDetail.Unavailable
            }
            ensureActive()
            mutableState.update { it.copy(detail = detail) }
        }
    }

    fun closeDetail() {
        detailJob?.cancel()
        mutableState.update { it.copy(detail = null) }
    }

    fun send(kind: InteractionKind, mood: InteractionMood? = null, note: String = "", onQueued: () -> Unit = {}) {
        if (!state.value.outboxReady || state.value.enqueueing || kind in state.value.pending) return
        if ((kind == InteractionKind.MOOD) != (mood != null) || note.length > 160) return
        val now = SystemClock.elapsedRealtime()
        if (lastQueuedAt?.let { now - it < 3_000 } == true) {
            mutableState.update { it.copy(sendMessage = "请稍等几秒再发送") }
            return
        }
        mutableState.update { it.copy(enqueueing = true, sendMessage = null) }
        viewModelScope.launch {
            try {
                if (outbox.enqueue(kind, mood, note.trim())) {
                    lastQueuedAt = SystemClock.elapsedRealtime()
                    onQueued()
                } else {
                    mutableState.update { it.copy(sendMessage = "此类互动已有待发送记录") }
                }
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: Exception) {
                Log.w("InteractionOutbox", "Interaction enqueue failed (${failure.javaClass.simpleName})")
                mutableState.update { it.copy(sendMessage = "互动未保存，请重试") }
            } finally {
                mutableState.update { it.copy(enqueueing = false) }
            }
        }
    }

    fun loadPreferences() = changePreferences { repository.preferences() }

    fun setPreference(category: NotificationCategory, enabled: Boolean) {
        changePreferences {
            repository.updatePreference(NotificationPreference(userId, category, enabled))
            repository.preferences()
        }
    }

    private fun changePreferences(action: suspend () -> Map<NotificationCategory, Boolean>) {
        if (state.value.preferencesBusy) return
        mutableState.update { it.copy(preferencesBusy = true, preferencesError = false) }
        viewModelScope.launch {
            try {
                val preferences = action()
                mutableState.update { it.copy(preferences = preferences) }
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: Exception) {
                Log.w("NotificationPreferences", "Preference request failed (${failure.javaClass.simpleName})")
                mutableState.update { it.copy(preferencesError = true, preferences = null) }
            } finally {
                mutableState.update { it.copy(preferencesBusy = false) }
            }
        }
    }

    companion object {
        fun factory(repository: InteractionRepository, userId: String, coupleId: String, context: Context) =
            viewModelFactory {
                initializer {
                    InteractionViewModel(repository, InteractionOutbox(context.applicationContext, userId, coupleId),
                        userId, coupleId)
                }
            }
    }
}
