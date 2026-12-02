package com.coupleworld.app.data.cloud

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
internal data class DeviceSharing(
    @SerialName("share_battery") val battery: Boolean = false,
    @SerialName("share_charging") val charging: Boolean = false,
    @SerialName("share_usage") val usage: Boolean = false,
    @SerialName("location_consent_token") val locationConsent: String? = null,
) {
    val hasSharedFields: Boolean get() = battery || charging || usage
}

internal enum class DeviceField(val key: String) {
    BATTERY("battery"),
    CHARGING("charging"),
    USAGE("usage"),
}

@Serializable
internal data class DeviceSnapshot(
    @SerialName("battery_percent") val battery: Int? = null,
    val charging: Boolean? = null,
    @SerialName("collected_at_epoch_ms") val collectedAtMs: Long? = null,
    @SerialName("today_usage_seconds") val todayUsageSeconds: Int? = null,
) {
    fun sharedValues(settings: DeviceSharing): DeviceSnapshot = copy(
        battery = battery.takeIf { settings.battery },
        charging = charging.takeIf { settings.charging },
        todayUsageSeconds = todayUsageSeconds.takeIf { settings.usage },
    )
}

@Serializable
internal data class SharedLocation(
    val state: String = "unavailable",
    @SerialName("latitude_hundredths") val latitudeHundredths: Int? = null,
    @SerialName("longitude_hundredths") val longitudeHundredths: Int? = null,
    @SerialName("captured_at_epoch_ms") val capturedAtMs: Long? = null,
)

internal class DeviceStateRepository(private val client: SupabaseClient) {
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

    suspend fun setLocationSharing(coupleId: String, enabled: Boolean) {
        client.postgrest.rpc("set_location_sharing", buildJsonObject {
            put("p_couple_id", coupleId)
            put("p_enabled", enabled)
        })
    }

    suspend fun partnerLocation(coupleId: String): SharedLocation =
        client.postgrest.rpc("get_partner_location_snapshot", buildJsonObject {
            put("p_couple_id", coupleId)
        }).decodeAs<SharedLocation>()

    suspend fun publishLocation(coupleId: String, consent: String, location: SharedLocation): Boolean =
        client.postgrest.rpc("publish_location_snapshot", buildJsonObject {
            put("p_couple_id", coupleId)
            put("p_consent_token", consent)
            put("p_latitude_hundredths", location.latitudeHundredths)
            put("p_longitude_hundredths", location.longitudeHundredths)
            put("p_captured_at_epoch_ms", location.capturedAtMs)
        }).decodeAs<Boolean>()

    suspend fun publish(coupleId: String, values: DeviceSnapshot): Boolean =
        client.postgrest.rpc("publish_device_snapshot", buildJsonObject {
            put("p_couple_id", coupleId)
            put("p_battery_percent", values.battery)
            put("p_charging", values.charging)
            put("p_today_usage_seconds", values.todayUsageSeconds)
        }).decodeAs<Boolean>()

    suspend fun partnerSnapshot(coupleId: String): DeviceSnapshot =
        client.postgrest.rpc("get_partner_device_snapshot", buildJsonObject {
            put("p_couple_id", coupleId)
        }).decodeAs<DeviceSnapshot>()
}
