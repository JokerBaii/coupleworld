package com.coupleworld.app.data.push

import android.content.Context
import android.util.AtomicFile
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException
import java.util.UUID

internal enum class PushVendor(val id: String, val label: String, val privacyUrl: String) {
    XIAOMI("xiaomi", "小米推送", "https://dev.mi.com/console/doc/detail?pId=1822"),
    VIVO("vivo", "vivo 推送", "https://developers.vivo.com/doc/d/23807c559e844cbeb06049ee69e71833"),
}

internal abstract class VendorPushProvider(protected val context: Context, val vendor: PushVendor) {
    val notificationsAllowed: Boolean
        get() = NotificationManagerCompat.from(context).areNotificationsEnabled()

    private var installationId: String? = null

    suspend fun installationId(): String {
        installationId?.let { return it }
        return withContext(Dispatchers.IO) {
            val file = AtomicFile(File(context.noBackupFilesDir, "push-installation-id"))
            try {
                UUID.fromString(String(file.readFully(), Charsets.UTF_8)).toString()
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

    abstract suspend fun register(): String
    abstract suspend fun disable()

    companion object {
        fun configured(context: Context): VendorPushProvider? =
            configuredXiaomiPush(context.applicationContext) ?: VivoPushProvider.configured(context)
    }
}
