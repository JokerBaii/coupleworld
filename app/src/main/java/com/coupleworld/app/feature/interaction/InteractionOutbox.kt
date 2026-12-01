package com.coupleworld.app.feature.interaction

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.await
import androidx.work.workDataOf
import com.coupleworld.app.data.cloud.CloudRepository
import com.coupleworld.app.data.cloud.InteractionKind
import com.coupleworld.app.data.cloud.InteractionMood
import com.coupleworld.app.data.cloud.OutgoingInteraction
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.exceptions.RestException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.TimeUnit

internal class InteractionOutbox(context: Context, private val userId: String, private val coupleId: String) {
    private val manager = WorkManager.getInstance(context)
    private val scopeTag = "interactions:$userId:$coupleId"
    val work = manager.getWorkInfosByTagFlow(scopeTag)

    suspend fun enqueue(kind: InteractionKind, mood: InteractionMood?, note: String): Boolean {
        val request = OneTimeWorkRequestBuilder<InteractionSendWorker>()
            .setInputData(workDataOf(
                "owner" to userId,
                "couple" to coupleId,
                "kind" to kind.name,
                "mood" to mood?.name,
                "note" to note,
            ))
            .setConstraints(Constraints(requiredNetworkType = NetworkType.CONNECTED))
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
            .addTag(scopeTag)
            .addTag(kindTag(kind))
            .build()
        manager.enqueueUniqueWork("$scopeTag:${kind.name}", ExistingWorkPolicy.KEEP, request).await()
        return manager.getWorkInfoByIdFlow(request.id).first() != null
    }

    companion object {
        fun kindTag(kind: InteractionKind) = "interaction-kind:${kind.name}"
    }
}

class InteractionSendWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val repository = CloudRepository.configured ?: return Result.failure()
        val owner = inputData.getString("owner") ?: return Result.failure()
        val couple = inputData.getString("couple") ?: return Result.failure()
        val kind = InteractionKind.entries.find { it.name == inputData.getString("kind") }
            ?: return Result.failure()
        val mood = InteractionMood.entries.find { it.name == inputData.getString("mood") }
        val note = inputData.getString("note").orEmpty()
        val session = withTimeoutOrNull(15_000) {
            repository.sessionStatus.first { it !is SessionStatus.Initializing }
        }
        when (session) {
            null, is SessionStatus.RefreshFailure -> return Result.retry()
            is SessionStatus.Authenticated -> if (session.session.user?.id != owner) return Result.failure()
            else -> return Result.failure()
        }
        return try {
            when (repository.interactions.send(OutgoingInteraction(id.toString(), owner, couple, kind, mood, note))) {
                "sent" -> Result.success()
                "rate_limited" -> Result.retry()
                else -> Result.failure()
            }
        } catch (failure: CancellationException) {
            throw failure
        } catch (failure: RestException) {
            Log.w("InteractionOutbox", "Interaction upload HTTP ${failure.statusCode}")
            if (failure.statusCode in setOf(400, 403, 404, 409, 422)) Result.failure() else Result.retry()
        } catch (failure: Exception) {
            Log.w("InteractionOutbox", "Interaction upload failed (${failure.javaClass.simpleName})")
            Result.retry()
        }
    }
}
