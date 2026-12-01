package com.coupleworld.app.feature.diary

import androidx.lifecycle.viewModelScope
import com.coupleworld.app.data.diary.DiaryDraft
import com.coupleworld.app.data.diary.DiaryEntry
import com.coupleworld.app.data.diary.DiaryRepository
import com.coupleworld.app.data.model.Loadable
import com.coupleworld.app.data.model.Mood
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class DiaryViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val models = mutableListOf<DiaryViewModel>()
    private val clock = Clock.fixed(Instant.parse("2026-10-12T14:30:00Z"), ZoneOffset.UTC)

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() {
        models.forEach { it.viewModelScope.cancel() }
        Dispatchers.resetMain()
    }

    private fun model(repository: FakeDiaryRepository) = DiaryViewModel(repository, clock).also { models += it }

    @Test fun draftRestoresTextAndMoodAfterViewModelRecreation() = runTest(dispatcher) {
        val repository = FakeDiaryRepository()
        val first = model(repository)
        runCurrent()
        first.openComposer()
        first.updateDraft("明天一起看日落。", Mood.MISS_YOU)
        first.closeComposer()
        runCurrent()
        first.viewModelScope.cancel()
        val restored = model(repository)
        runCurrent()
        assertEquals("明天一起看日落。", restored.state.value.draft.text)
        assertEquals(Mood.MISS_YOU, restored.state.value.draft.mood)
        assertTrue(restored.state.value.draftReady)
        assertFalse(restored.state.value.composerOpen)
    }

    @Test fun latestDraftSurvivesRapidEditsAndMoodChanges() = runTest(dispatcher) {
        val repository = FakeDiaryRepository()
        val model = model(repository)
        runCurrent()
        repeat(30) { model.updateDraft("文字 $it", Mood.HAPPY) }
        model.updateDraft("最后的文字", Mood.GOOD_NIGHT)
        runCurrent()
        assertEquals("最后的文字", repository.draft.text)
        assertEquals(Mood.GOOD_NIGHT, repository.draft.mood)
        assertFalse(model.state.value.draftSaving)
    }

    @Test fun repeatedPublishSavesOneEntryThenClearsDraft() = runTest(dispatcher) {
        val repository = FakeDiaryRepository()
        val model = model(repository)
        runCurrent()
        model.openComposer()
        model.updateDraft("  今天很开心。  ", Mood.HAPPY)
        repeat(10) { model.publish() }
        runCurrent()
        assertEquals(1, repository.publishCalls)
        assertEquals(1, repository.entries.value.size)
        assertEquals("今天很开心。", repository.entries.value.single().text)
        assertEquals(clock.millis(), repository.entries.value.single().createdAtMillis)
        assertEquals("", model.state.value.draft.text)
        assertFalse(model.state.value.composerOpen)
        assertFalse(model.state.value.busy)
    }

    @Test fun failedPublishKeepsDraftAndComposerForRetry() = runTest(dispatcher) {
        val repository = FakeDiaryRepository()
        val model = model(repository)
        runCurrent()
        model.openComposer()
        model.updateDraft("不能丢失的日记", Mood.CALM)
        repository.failPublish = true
        model.publish()
        runCurrent()
        assertEquals("不能丢失的日记", model.state.value.draft.text)
        assertTrue(model.state.value.composerOpen)
        assertNotNull(model.state.value.operationError)
        assertFalse(model.state.value.busy)
        repository.failPublish = false
        model.publish()
        runCurrent()
        assertEquals("不能丢失的日记", repository.entries.value.single().text)
        assertFalse(model.state.value.composerOpen)
    }

    @Test fun failedDraftWriteIsVisibleAndCanBeRetried() = runTest(dispatcher) {
        val repository = FakeDiaryRepository()
        val model = model(repository)
        runCurrent()
        repository.failDraftWrite = true
        model.updateDraft("草稿还在", Mood.TIRED)
        runCurrent()
        assertNotNull(model.state.value.draftError)
        assertEquals("草稿还在", model.state.value.draft.text)
        repository.failDraftWrite = false
        model.retryDraft()
        runCurrent()
        assertEquals("草稿还在", repository.draft.text)
        assertEquals(null, model.state.value.draftError)
    }

    @Test fun failedDraftReadPreventsOverwritingExistingDraft() = runTest(dispatcher) {
        val repository = FakeDiaryRepository().apply {
            draft = DiaryDraft(text = "之前的草稿", mood = Mood.CALM)
            failDraftRead = true
        }
        val model = model(repository)
        runCurrent()
        model.openComposer()
        model.updateDraft("新内容", Mood.HAPPY)
        model.publish()
        runCurrent()
        assertFalse(model.state.value.draftReady)
        assertFalse(model.state.value.composerOpen)
        assertEquals("之前的草稿", repository.draft.text)
        assertEquals(0, repository.publishCalls)
        repository.failDraftRead = false
        model.retryDraft()
        runCurrent()
        assertEquals("之前的草稿", model.state.value.draft.text)
        assertTrue(model.state.value.draftReady)
    }

    @Test fun blankDiaryCannotBePublished() = runTest(dispatcher) {
        val repository = FakeDiaryRepository()
        val model = model(repository)
        runCurrent()
        model.updateDraft(" \n ", Mood.CALM)
        model.publish()
        runCurrent()
        assertEquals(0, repository.publishCalls)
    }

    @Test fun failedDeletionKeepsEntryAndRetryRemovesIt() = runTest(dispatcher) {
        val repository = FakeDiaryRepository()
        val model = model(repository)
        runCurrent()
        model.updateDraft("待删除", Mood.HAPPY)
        model.publish()
        runCurrent()
        val id = repository.entries.value.single().id
        repository.failDelete = true
        model.delete(id)
        runCurrent()
        assertEquals(1, repository.entries.value.size)
        assertNotNull(model.state.value.operationError)
        repository.failDelete = false
        model.delete(id)
        runCurrent()
        assertTrue((model.state.value.entries as Loadable.Content).value.isEmpty())
    }

    private class FakeDiaryRepository : DiaryRepository {
        override val entries = MutableStateFlow<List<DiaryEntry>>(emptyList())
        var draft = DiaryDraft()
        var failDraftRead = false
        var failDraftWrite = false
        var failPublish = false
        var failDelete = false
        var publishCalls = 0

        override suspend fun readDraft(): DiaryDraft {
            if (failDraftRead) throw IOException()
            return draft
        }
        override suspend fun saveDraft(draft: DiaryDraft) {
            if (failDraftWrite) throw IOException()
            this.draft = draft
        }
        override suspend fun publish(draft: DiaryDraft, createdAtMillis: Long) {
            publishCalls++
            if (failPublish) throw IOException()
            if (entries.value.none { it.id == draft.id }) {
                entries.value = listOf(DiaryEntry(draft.id, draft.text.trim(), draft.mood, createdAtMillis)) + entries.value
            }
            this.draft = DiaryDraft()
        }
        override suspend fun delete(id: String) {
            if (failDelete) throw IOException()
            entries.value = entries.value.filterNot { it.id == id }
        }
    }
}
