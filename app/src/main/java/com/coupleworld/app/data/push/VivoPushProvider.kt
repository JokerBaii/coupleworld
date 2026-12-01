package com.coupleworld.app.data.push

import android.content.Context
import android.os.Build
import com.coupleworld.app.BuildConfig
import com.vivo.push.PushClient
import com.vivo.push.PushConfig
import com.vivo.push.listener.IPushQueryActionListener
import com.vivo.push.sdk.OpenClientPushMessageReceiver
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

internal class VivoPushProvider private constructor(context: Context) : VendorPushProvider(context, PushVendor.VIVO) {
    // Call only after the user accepts vivo's push privacy disclosure and allows notifications.
    override suspend fun register(): String {
        val client = initialize()
        val registration = CompletableDeferred<Int>()
        client.turnOnPush { registration.complete(it) }
        check(withTimeoutOrNull(SDK_TIMEOUT_MS) { registration.await() } == 0)

        val token = CompletableDeferred<String?>()
        client.getRegId(object : IPushQueryActionListener {
            override fun onSuccess(value: String) {
                token.complete(value.takeIf { it.isNotBlank() })
            }

            override fun onFail(errorCode: Int) {
                token.complete(null)
            }
        })
        return checkNotNull(withTimeoutOrNull(SDK_TIMEOUT_MS) { token.await() })
    }

    override suspend fun disable() {
        val result = CompletableDeferred<Int>()
        initialize().turnOffPush { result.complete(it) }
        check(withTimeoutOrNull(SDK_TIMEOUT_MS) { result.await() } == 0)
    }

    private fun initialize(): PushClient = PushClient.getInstance(context).also {
        it.initialize(PushConfig.Builder().agreePrivacyStatement(true).build())
        check(it.isSupport)
    }

    companion object {
        private const val SDK_TIMEOUT_MS = 10_000L

        fun configured(context: Context): VivoPushProvider? {
            val vendors = listOf(Build.BRAND, Build.MANUFACTURER)
            return if (BuildConfig.VIVO_PUSH_CONFIGURED &&
                vendors.any { it.equals("vivo", ignoreCase = true) || it.equals("iqoo", ignoreCase = true) }
            ) VivoPushProvider(context.applicationContext) else null
        }
    }
}

class VivoPushReceiver : OpenClientPushMessageReceiver()
