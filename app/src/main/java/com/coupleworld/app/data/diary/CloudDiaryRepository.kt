package com.coupleworld.app.data.diary

import android.content.Context
import android.net.Uri
import android.util.Log
import com.coupleworld.app.data.cloud.coupleChanges
import com.coupleworld.app.data.model.Mood
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import io.github.jan.supabase.storage.upload
import io.ktor.client.plugins.timeout
import io.ktor.http.ContentType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.time.Instant
import kotlin.time.Duration.Companion.minutes

internal class CloudDiaryRepository(
    client: SupabaseClient,
    private val context: Context,
    private val userId: String,
    private val coupleId: String,
) : DiaryRepository {
    private val table = client.from("diary_entries")
    private val videos = client.storage.from("diary-videos")
    private val drafts = context.getSharedPreferences("shared-diary-drafts", Context.MODE_PRIVATE)
    private val draftKey = "$userId/$coupleId"
    private val changes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    override val entries = flow {
        var loaded = false
        merge(client.coupleChanges("diary_entries", coupleId), changes).conflate().collect {
            val list = try {
                table.select {
                    filter { eq("couple_id", coupleId) }
                    order("created_at", Order.DESCENDING)
                    order("id", Order.DESCENDING)
                }.decodeList<CloudEntry>().map { record ->
                    val own = record.authorId == userId
                    DiaryEntry(record.id, record.body, record.mood, Instant.parse(record.createdAt).toEpochMilli(),
                        record.videoPath, if (own) "我" else "TA", own)
                }
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: Exception) {
                if (!loaded) throw failure
                Log.w("SharedDiary", "Diary sync failed (${failure.javaClass.simpleName})")
                return@collect
            }
            loaded = true
            emit(list)
        }
    }

    override suspend fun readDraft(): DiaryDraft = withContext(Dispatchers.IO) {
        drafts.getString(draftKey, null)?.let { Json.decodeFromString<DiaryDraft>(it) } ?: DiaryDraft()
    }

    override suspend fun saveDraft(draft: DiaryDraft) {
        withContext(Dispatchers.IO) {
            check(drafts.edit().putString(draftKey, Json.encodeToString(draft)).commit())
        }
    }

    override suspend fun publish(draft: DiaryDraft, createdAtMillis: Long) {
        if (find(draft.id) == null) {
            val path = draft.videoUri?.let {
                "$coupleId/$userId/${draft.id}".also { path -> uploadVideo(Uri.parse(it), path) }
            }
            table.upsert(
                CloudWrite(draft.id, coupleId, userId, draft.text.trim(), draft.mood, path),
            ) {
                onConflict = "id"
                ignoreDuplicates = true
            }
            if (path == null) {
                // A previous attempt may have uploaded a video before the draft was edited.
                removeUnusedVideo(draft.id)
            }
        }
        withContext(Dispatchers.IO) { check(drafts.edit().remove(draftKey).commit()) }
        changes.tryEmit(Unit)
    }

    override suspend fun delete(id: String) {
        val record = find(id) ?: return
        check(record.authorId == userId)
        record.videoPath?.let { videos.delete(it) }
        table.delete { filter { eq("couple_id", coupleId); eq("id", id) } }
        changes.tryEmit(Unit)
    }

    override suspend fun videoUrl(path: String): String = videos.createSignedUrl(path, 5.minutes)

    private suspend fun find(id: String): CloudEntry? = table.select {
        filter {
            eq("couple_id", coupleId)
            eq("id", id)
        }
    }.decodeSingleOrNull()

    private suspend fun removeUnusedVideo(id: String) {
        try {
            videos.delete("$coupleId/$userId/$id")
        } catch (failure: CancellationException) {
            throw failure
        } catch (failure: Exception) {
            Log.w("SharedDiary", "Unused video cleanup failed (${failure.javaClass.simpleName})")
        }
    }

    private suspend fun uploadVideo(uri: Uri, path: String) = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri)
        if (mime !in setOf("video/mp4", "video/webm")) {
            throw DiaryVideoException("请选择 MP4 或 WebM 视频")
        }
        val file = File.createTempFile("diary-video-", null, context.cacheDir)
        try {
            val input = resolver.openInputStream(uri) ?: throw DiaryVideoException("无法读取视频，请重新选择")
            input.use { source ->
                file.outputStream().use { target ->
                    copyDiaryVideo(source, target)
                }
            }
            videos.upload(path, file) {
                upsert = true
                contentType = ContentType.parse(checkNotNull(mime))
                httpOverride { timeout { requestTimeoutMillis = 10.minutes.inWholeMilliseconds } }
            }
        } finally {
            file.delete()
        }
    }

    @Serializable
    private data class CloudEntry(
        val id: String,
        @SerialName("author_id") val authorId: String,
        val body: String,
        val mood: Mood,
        @SerialName("video_path") val videoPath: String?,
        @SerialName("created_at") val createdAt: String,
    )

    @Serializable
    private data class CloudWrite(
        val id: String,
        @SerialName("couple_id") val coupleId: String,
        @SerialName("author_id") val authorId: String,
        val body: String,
        val mood: Mood,
        @SerialName("video_path") val videoPath: String?,
    )
}

internal fun copyDiaryVideo(source: InputStream, target: OutputStream) {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var length = 0L
    while (true) {
        val count = source.read(buffer)
        if (count < 0) break
        length += count
        if (length > 50_000_000L) throw DiaryVideoException("视频最大支持 50 MB")
        target.write(buffer, 0, count)
    }
    if (length == 0L) throw DiaryVideoException("视频为空，请重新选择")
}

internal class DiaryVideoException(message: String) : Exception(message)
