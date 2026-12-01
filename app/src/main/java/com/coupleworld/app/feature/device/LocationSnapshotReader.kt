package com.coupleworld.app.feature.device

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.core.location.LocationManagerCompat
import com.coupleworld.app.data.cloud.SharedLocation
import kotlin.coroutines.resume
import kotlin.math.roundToInt
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

internal class LocationSnapshotReader(private val context: Context) {
    fun hasAccess(): Boolean =
        context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    suspend fun capture(): SharedLocation? {
        if (!hasAccess()) return null
        val manager = context.getSystemService(LocationManager::class.java) ?: return null
        val allowed = manager.getProviders(true)
        val provider = listOf("fused", LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .firstOrNull { it in allowed } ?: return null
        val fix = withTimeoutOrNull(10_000L) {
            suspendCancellableCoroutine<Location?> { reply ->
                val cancellation = CancellationSignal()
                reply.invokeOnCancellation { cancellation.cancel() }
                try {
                    LocationManagerCompat.getCurrentLocation(manager, provider, cancellation, { it.run() }) {
                        reply.resume(it)
                    }
                } catch (_: SecurityException) {
                    reply.resume(null)
                } catch (_: IllegalArgumentException) {
                    reply.resume(null)
                }
            }
        } ?: return null

        return SharedLocation(
            latitudeHundredths = (fix.latitude * 100).roundToInt(),
            longitudeHundredths = (fix.longitude * 100).roundToInt(),
            capturedAtMs = fix.time,
        )
    }
}
