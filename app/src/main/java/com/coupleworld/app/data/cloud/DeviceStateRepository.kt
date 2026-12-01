package com.coupleworld.app.data.cloud

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.broadcastFlow
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
internal data class DeviceSharing(
    @SerialName("share_battery") val battery: Boolean = false,
    @SerialName("share_charging") val charging: Boolean = false,
)

internal enum class DeviceField(val key: String) {
    BATTERY("battery"),
    CHARGING("charging"),
}

@Serializable
internal data class DeviceSnapshot(
    @SerialName("battery_percent") val battery: Int? = null,
    val charging: Boolean? = null,
    @SerialName("collected_at_epoch_ms") val collectedAtMs: Long? = null,
)

@Serializable
internal enum class SnapshotRefreshStatus {
    @SerialName("pending") PENDING,
    @SerialName("completed") COMPLETED,
    @SerialName("stale") STALE,
    @SerialName("not_shared") NOT_SHARED,
}

@Serializable
internal data class SnapshotRefresh(
    @SerialName("request_id") val id: String? = null,
    val state: SnapshotRefreshStatus,
    @SerialName("collected_at_epoch_ms") val collectedAtMs: Long? = null,
)

internal class DeviceStateRepository(private val client: SupabaseClient) {
    fun refreshRequests(userId: String) = channelFlow {
        val channel = client.channel("device-snapshot-refresh:$userId") { isPrivate = true }
        try {
            launch {
                channel.broadcastFlow<JsonObject>("requested").collect { send(Unit) }
            }
            launch {
                channel.status.collect {
                    if (it == RealtimeChannel.Status.SUBSCRIBED) send(Unit)
                }
            }
            channel.subscribe()
            awaitCancellation()
        } finally {
            withContext(NonCancellable) { client.realtime.removeChannel(channel) }
        }
    }.conflate()

    suspend fun sharing(coupleId: String): DeviceSharing =
        client.from("sharing_settings").select {
            filter { eq("couple_id", coupleId) }
        }.decodeSingleOrNull<DeviceSharing>() ?: DeviceSharing()

    suspend fun setSharing(coupleId: String, field: DeviceField, enabled: Boolean) {
        client.postgrest.rpc("set_device_sharing", buildJsonObject {
            put("p_couple_id", coupleId)
            put("p_field", field.key)
            put("p_enabled", enabled)
        })
    }

    suspend fun publish(coupleId: String, battery: Int?, charging: Boolean?): Boolean =
        client.postgrest.rpc("publish_device_snapshot", buildJsonObject {
            put("p_couple_id", coupleId)
            put("p_battery_percent", battery)
            put("p_charging", charging)
        }).decodeAs<Boolean>()

    suspend fun partnerSnapshot(coupleId: String): DeviceSnapshot =
        client.postgrest.rpc("get_partner_device_snapshot", buildJsonObject {
            put("p_couple_id", coupleId)
        }).decodeAs<DeviceSnapshot>()

    suspend fun requestRefresh(coupleId: String, requestId: String): SnapshotRefresh =
        client.postgrest.rpc("request_device_snapshot_refresh", buildJsonObject {
            put("p_couple_id", coupleId)
            put("p_request_id", requestId)
        }).decodeAs<SnapshotRefresh>()

    suspend fun refreshStatus(coupleId: String, requestId: String): SnapshotRefresh? =
        client.postgrest.rpc("get_device_snapshot_refresh", buildJsonObject {
            put("p_couple_id", coupleId)
            put("p_request_id", requestId)
        }).decodeAs<SnapshotRefresh?>()

    suspend fun pendingRefresh(coupleId: String): SnapshotRefresh? =
        client.postgrest.rpc("get_pending_device_snapshot_refresh", buildJsonObject {
            put("p_couple_id", coupleId)
        }).decodeAs<SnapshotRefresh?>()

    suspend fun completeRefresh(coupleId: String, requestId: String, battery: Int?, charging: Boolean?): Boolean =
        client.postgrest.rpc("complete_device_snapshot_refresh", buildJsonObject {
            put("p_couple_id", coupleId)
            put("p_request_id", requestId)
            put("p_battery_percent", battery)
            put("p_charging", charging)
        }).decodeAs<Boolean>()
}
