package com.coupleworld.app.data.push

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import com.coupleworld.app.BuildConfig
import com.xiaomi.mipush.sdk.MiPushClient
import com.xiaomi.mipush.sdk.MiPushCommandMessage
import com.xiaomi.mipush.sdk.PushMessageReceiver
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

internal fun configuredXiaomiPush(context: Context): VendorPushProvider? {
    if (BuildConfig.MIPUSH_APP_ID.isBlank() || BuildConfig.MIPUSH_APP_KEY.isBlank()) return null
    val brands = setOf("xiaomi", "redmi", "poco")
    if (listOf(Build.BRAND, Build.MANUFACTURER).none { it.lowercase() in brands }) return null
    // Use the system channel on HyperOS rather than starting MiPush on other phones.
    val pushSystem = try {
        @Suppress("DEPRECATION")
        context.packageManager.getApplicationInfo("com.xiaomi.xmsf", 0)
    } catch (_: PackageManager.NameNotFoundException) {
        return null
    }
    if (!pushSystem.enabled || pushSystem.flags and (ApplicationInfo.FLAG_SYSTEM or
            ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
    ) return null
    return XiaomiPushProvider(context)
}

private class XiaomiPushProvider(context: Context) : VendorPushProvider(context, PushVendor.XIAOMI) {
    override suspend fun register(): String {
        val result = CompletableDeferred<Unit>()
        XiaomiRegistration.callback = result
        try {
            MiPushClient.registerPush(context, BuildConfig.MIPUSH_APP_ID, BuildConfig.MIPUSH_APP_KEY)
            MiPushClient.getRegId(context)?.takeIf(String::isNotBlank)?.let { return it }
            withTimeoutOrNull(15_000) { result.await() }
            return checkNotNull(MiPushClient.getRegId(context)?.takeIf(String::isNotBlank))
        } finally {
            XiaomiRegistration.callback = null
        }
    }

    override suspend fun disable() {
        MiPushClient.unregisterPush(context)
    }
}

private object XiaomiRegistration {
    @Volatile
    var callback: CompletableDeferred<Unit>? = null
}

class XiaomiPushReceiver : PushMessageReceiver() {
    override fun onReceiveRegisterResult(context: Context, message: MiPushCommandMessage) {
        if (message.command == MiPushClient.COMMAND_REGISTER) XiaomiRegistration.callback?.complete(Unit)
    }
}
