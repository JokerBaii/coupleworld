package com.coupleworld.app.data.push

import android.content.Context
import android.os.Build
import android.util.AtomicFile
import androidx.core.app.NotificationManagerCompat
import com.coupleworld.app.BuildConfig
import com.vivo.push.PushClient
import com.vivo.push.PushConfig
import com.vivo.push.listener.IPushQueryActionListener
import com.vivo.push.sdk.OpenClientPushMessageReceiver
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.FileNotFoundException
import java.util.UUID

internal class VivoPushProvider private constructor(private val context: Context) {
    val notificationsAllowed: Boolean
        get() = NotificationManagerCompat.from(context).areNotificationsEnabled()

    private var installationId: String? = null

    suspend fun installationId(): String {
        installationId?.let { return it }
        return withContext(Dispatchers.IO) {
            val file = AtomicFile(File(context.noBackupFilesDir, "push-installation-id"))
            try {
                String(file.readFully(), Charsets.UTF_8).let { UUID.fromString(it).toString() }
            } catch (_: FileNotFoundException) {
                val generated = UUID.randomUUID().toString()
                val output = file.startWrite()
                try {
                    output.write(generated.toByteArray(Charsets.UTF_8))
                    file.finishWrite(output)
                } catch (failure: Exception) {
                    file.failWrite(output)
                    throw failure
                }
                generated
            }
        }.also { installationId = it }
    }

    // Call only after the user accepts vivo's push privacy disclosure and allows notifications.
    suspend fun register(): String {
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

    suspend fun disable() {
        val result = CompletableDeferred<Int>()
        initialize().turnOffPush { result.complete(it) }
        check(withTimeoutOrNull(SDK_TIMEOUT_MS) { result.await() } == 0)
    }

    private fun initialize(): PushClient = PushClient.getInstance(context).also {
        it.initialize(PushConfig.Builder().agreePrivacyStatement(true).build())
        check(it.isSupport)
    }

    companion object {
        const val PROVIDER = "vivo"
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
