package com.coupleworld.app.data.diary

import com.coupleworld.app.data.model.Mood
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import java.util.UUID

data class DiaryEntry(
    val id: String,
    val text: String,
    val mood: Mood,
    val createdAtMillis: Long,
    val videoPath: String? = null,
    val author: String? = null,
    val canDelete: Boolean = true,
)

@Serializable
data class DiaryDraft(
    val id: String = UUID.randomUUID().toString(),
    val text: String = "",
    val mood: Mood = Mood.HAPPY,
    val videoUri: String? = null,
)

interface DiaryRepository {
    val entries: Flow<List<DiaryEntry>>
    suspend fun readDraft(): DiaryDraft
    suspend fun saveDraft(draft: DiaryDraft)
    /** The draft ID identifies the published entry across retries. */
    suspend fun publish(draft: DiaryDraft, createdAtMillis: Long)
    suspend fun delete(id: String)
    suspend fun videoUrl(path: String): String = error("Video is unavailable")
}
