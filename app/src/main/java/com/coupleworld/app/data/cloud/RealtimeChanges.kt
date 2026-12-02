package com.coupleworld.app.data.cloud

import android.util.Log
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun SupabaseClient.coupleChanges(tableName: String, coupleId: String) = channelFlow {
    launch {
        while (true) {
            send(Unit)
            delay(10_000)
        }
    }
    launch {
        channelFlow {
            val channel = channel("$tableName:$coupleId")
            try {
                val inserts = channel.postgresChangeFlow<PostgresAction.Insert>("public") {
                    table = tableName
                    filter("couple_id", FilterOperator.EQ, coupleId)
                }
                launch { inserts.collect { send(Unit) } }
                launch {
                    channel.status.collect {
                        if (it == RealtimeChannel.Status.SUBSCRIBED) send(Unit)
                    }
                }
                channel.subscribe(blockUntilSubscribed = true)
                awaitCancellation()
            } finally {
                withContext(NonCancellable) { realtime.removeChannel(channel) }
            }
        }.retryWhen { failure, _ ->
            Log.w("CoupleSync", "Realtime subscription failed (${failure.javaClass.simpleName})")
            delay(10_000)
            true
        }.collect { send(it) }
    }
}.conflate()
