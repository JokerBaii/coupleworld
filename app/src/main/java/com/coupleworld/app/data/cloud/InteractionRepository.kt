package com.coupleworld.app.data.cloud

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
internal enum class InteractionKind(val key: String, val label: String) {
    @SerialName("mood") MOOD("mood", "心情"),
    @SerialName("goodnight") GOODNIGHT("goodnight", "晚安"),
    @SerialName("miss_you") MISS_YOU("miss_you", "想你"),
    @SerialName("hug") HUG("hug", "抱抱"),
}

@Serializable
internal enum class InteractionMood(val label: String) {
    @SerialName("happy") HAPPY("开心"),
    @SerialName("calm") CALM("平静"),
    @SerialName("tired") TIRED("疲惫"),
    @SerialName("miss_you") MISS_YOU("想念"),
    @SerialName("goodnight") GOODNIGHT("想休息"),
}

@Serializable
internal data class InteractionEvent(
    val id: String,
    @SerialName("author_id") val authorId: String,
    val kind: InteractionKind,
    val mood: InteractionMood?,
    val note: String,
    @SerialName("created_at") val createdAt: String,
)

internal data class OutgoingInteraction(
    val id: String,
    val ownerId: String,
    val coupleId: String,
    val kind: InteractionKind,
    val mood: InteractionMood?,
    val note: String,
)

@Serializable
internal enum class NotificationCategory(val key: String, val label: String) {
    @SerialName("interaction") INTERACTION("interaction", "互动"),
    @SerialName("mood") MOOD("mood", "心情"),
}

@Serializable
internal data class NotificationPreference(
    @SerialName("owner_id") val ownerId: String,
    val category: NotificationCategory,
    val enabled: Boolean,
)

internal class InteractionRepository(private val client: SupabaseClient) {
    fun changes(coupleId: String) = client.coupleChanges("interaction_events", coupleId)

    suspend fun send(item: OutgoingInteraction): String =
        client.postgrest.rpc("send_interaction", buildJsonObject {
            put("p_couple_id", item.coupleId)
            put("p_author_id", item.ownerId)
            put("p_id", item.id)
            put("p_kind", item.kind.key)
            put("p_mood", item.mood?.name?.lowercase())
            put("p_note", item.note)
        }).decodeAs<String>()

    suspend fun recent(coupleId: String, kind: InteractionKind?): List<InteractionEvent> =
        client.from("interaction_events").select {
            filter {
                eq("couple_id", coupleId)
                if (kind != null) eq("kind", kind.key)
            }
            order("created_at", Order.DESCENDING)
            order("id", Order.DESCENDING)
            limit(50)
        }.decodeList<InteractionEvent>()

    suspend fun detail(coupleId: String, id: String): InteractionEvent? =
        client.from("interaction_events").select {
            filter {
                eq("couple_id", coupleId)
                eq("id", id)
            }
        }.decodeSingleOrNull<InteractionEvent>()

    suspend fun preferences(): Map<NotificationCategory, Boolean> {
        val overrides = client.from("notification_preferences").select {
            filter { isIn("category", NotificationCategory.entries.map { it.key }) }
        }
            .decodeList<NotificationPreference>().associate { it.category to it.enabled }
        return NotificationCategory.entries.associateWith { overrides[it] ?: true }
    }

    suspend fun updatePreference(preference: NotificationPreference) {
        client.from("notification_preferences").upsert(preference)
    }
}
