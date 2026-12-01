package com.coupleworld.app.data.cloud

import com.coupleworld.app.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.OTP
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.logging.LogLevel
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
internal data class PairingResult(
    val status: String,
    @SerialName("couple_id") val coupleId: String? = null,
    val code: String? = null,
    @SerialName("expires_at_epoch_ms") val expiresAtMs: Long? = null,
)

@Serializable
private data class CoupleMembership(
    @SerialName("couple_id") val coupleId: String,
    @SerialName("user_id") val userId: String,
)

internal class CloudRepository(private val client: SupabaseClient) {
    val sessionStatus = client.auth.sessionStatus

    suspend fun requestEmailCode(address: String) = client.auth.signInWith(OTP) {
        email = address
    }

    suspend fun verifyEmailCode(address: String, code: String) {
        client.auth.verifyEmailOtp(OtpType.Email.EMAIL, email = address, token = code)
    }

    suspend fun refreshSession() {
        client.auth.loadFromStorage()
    }

    suspend fun signOut() = client.auth.signOut()

    suspend fun activeCoupleId(userId: String): String? =
        client.from("couple_members").select {
            filter { eq("user_id", userId) }
        }.decodeSingleOrNull<CoupleMembership>()?.coupleId

    suspend fun generateInvite(): PairingResult =
        client.postgrest.rpc("create_pair_invite").decodeAs<PairingResult>()

    suspend fun redeemInvite(code: String): PairingResult =
        client.postgrest.rpc("redeem_pair_invite", buildJsonObject {
            put("p_code", code)
        }).decodeAs<PairingResult>()

    suspend fun unlink(coupleId: String) {
        client.postgrest.rpc("unlink_couple", buildJsonObject {
            put("p_couple_id", coupleId)
        })
    }

    companion object {
        val configured: CloudRepository? by lazy {
            if (BuildConfig.SUPABASE_URL.isBlank() || BuildConfig.SUPABASE_PUBLISHABLE_KEY.isBlank()) {
                null
            } else {
                CloudRepository(createSupabaseClient(
                    supabaseUrl = BuildConfig.SUPABASE_URL.trimEnd('/'),
                    supabaseKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY,
                ) {
                    httpEngine = OkHttp.create()
                    defaultLogLevel = LogLevel.NONE
                    install(Auth)
                    install(Postgrest)
                })
            }
        }
    }
}
