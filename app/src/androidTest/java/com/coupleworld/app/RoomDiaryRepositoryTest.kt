package com.coupleworld.app

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.coupleworld.app.data.database.WorldDatabase
import com.coupleworld.app.data.diary.DiaryDraft
import com.coupleworld.app.data.diary.RoomDiaryRepository
import com.coupleworld.app.data.model.Mood
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class RoomDiaryRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val databaseName = "diary-test-${UUID.randomUUID()}.db"
    private var database = openDatabase()
    private var repository = RoomDiaryRepository(database)

    private fun openDatabase() = Room.databaseBuilder(context, WorldDatabase::class.java, databaseName).build()
    private fun reopen() {
        database.close()
        database = openDatabase()
        repository = RoomDiaryRepository(database)
    }

    @After fun cleanup() {
        database.close()
        context.deleteDatabase(databaseName)
    }

    @Test fun draftAndPublishedEntrySurviveDatabaseReopen() = runBlocking {
        val draft = DiaryDraft(text = "和你看晚霞。", mood = Mood.MISS_YOU)
        repository.saveDraft(draft)
        reopen()
        assertEquals(draft, repository.readDraft())
        repository.publish(draft, 1_000)
        reopen()
        assertEquals("和你看晚霞。", repository.entries.first().single().text)
        assertEquals(Mood.MISS_YOU, repository.entries.first().single().mood)
        assertTrue(repository.readDraft().text.isEmpty())
        assertNotEquals(draft.id, repository.readDraft().id)
    }

    @Test fun publishIsIdempotentEntriesAreOrderedAndDeletionPersists() = runBlocking {
        val first = DiaryDraft(text = "第一篇")
        val second = DiaryDraft(text = "第二篇")
        repository.saveDraft(first)
        repository.publish(first, 1_000)
        repository.publish(first, 1_000)
        repository.saveDraft(second)
        repository.publish(second, 2_000)
        assertEquals(listOf(second.id, first.id), repository.entries.first().map { it.id })
        repository.delete(first.id)
        reopen()
        assertEquals(listOf(second.id), repository.entries.first().map { it.id })
    }

    @Test fun retryingOldPublishDoesNotClearANewerDraft() = runBlocking {
        val first = DiaryDraft(text = "已保存的日记")
        val next = DiaryDraft(text = "新的草稿", mood = Mood.CALM)
        repository.publish(first, 1_000)
        repository.saveDraft(next)
        repository.publish(first, 1_000)
        assertEquals(next, repository.readDraft())
        assertEquals(1, repository.entries.first().size)
    }
}
