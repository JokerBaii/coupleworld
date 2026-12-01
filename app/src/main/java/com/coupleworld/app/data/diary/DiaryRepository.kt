package com.coupleworld.app.data.diary

import com.coupleworld.app.data.model.Mood
import kotlinx.coroutines.flow.Flow
import java.util.UUID

data class DiaryEntry(val id: String, val text: String, val mood: Mood, val createdAtMillis: Long)

data class DiaryDraft(
    val id: String = UUID.randomUUID().toString(),
    val text: String = "",
    val mood: Mood = Mood.HAPPY,
)

interface DiaryRepository {
    val entries: Flow<List<DiaryEntry>>
    suspend fun readDraft(): DiaryDraft
    suspend fun saveDraft(draft: DiaryDraft)
    /** Saving the entry and removing its draft must be atomic and idempotent. */
    suspend fun publish(draft: DiaryDraft, createdAtMillis: Long)
    suspend fun delete(id: String)
}
