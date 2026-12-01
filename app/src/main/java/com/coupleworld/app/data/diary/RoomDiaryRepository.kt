package com.coupleworld.app.data.diary

import androidx.room.withTransaction
import com.coupleworld.app.data.database.DiaryDraftEntity
import com.coupleworld.app.data.database.DiaryEntryEntity
import com.coupleworld.app.data.database.WorldDatabase
import com.coupleworld.app.data.model.Mood
import kotlinx.coroutines.flow.map

class RoomDiaryRepository(private val database: WorldDatabase) : DiaryRepository {
    private val dao = database.diaryDao()

    override val entries = dao.observeEntries().map { entries ->
        entries.map { DiaryEntry(it.id, it.text, Mood.valueOf(it.mood), it.createdAtMillis) }
    }

    override suspend fun readDraft(): DiaryDraft = dao.readDraft()?.let {
        DiaryDraft(it.id, it.text, Mood.valueOf(it.mood))
    } ?: DiaryDraft()

    override suspend fun saveDraft(draft: DiaryDraft) = dao.saveDraft(
        DiaryDraftEntity(id = draft.id, text = draft.text, mood = draft.mood.name),
    )

    override suspend fun publish(draft: DiaryDraft, createdAtMillis: Long) {
        require(draft.text.isNotBlank())
        database.withTransaction {
            dao.insertEntry(DiaryEntryEntity(draft.id, draft.text.trim(), draft.mood.name, createdAtMillis))
            dao.deleteDraft(draft.id)
        }
    }

    override suspend fun delete(id: String) = dao.deleteEntry(id)
}
