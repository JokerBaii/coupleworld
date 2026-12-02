package com.coupleworld.app.feature.device

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.coupleworld.app.data.cloud.DeviceField
import com.coupleworld.app.data.cloud.DeviceSharing
import com.coupleworld.app.data.cloud.DeviceSnapshot
import com.coupleworld.app.data.cloud.DeviceStateRepository
import com.coupleworld.app.data.cloud.SharedLocation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal data class DeviceState(
    val own: DeviceSnapshot,
    val sharing: DeviceSharing? = null,
    val partner: DeviceSnapshot? = null,
    val busy: Boolean = false,
    val feedback: String? = null,
    val usageAccess: Boolean = false,
    val locationAccess: Boolean = false,
    val partnerLocation: SharedLocation? = null,
)

internal class DeviceStateViewModel(
    private val repository: DeviceStateRepository,
    private val coupleId: String,
    private val context: Context,
) : ViewModel() {
    private val screenUsage = DailyScreenUsage(context)
    private val locationReader = LocationSnapshotReader(context)
    private val mutableState = MutableStateFlow(DeviceState(own = DeviceSnapshot()))
    val state = mutableState.asStateFlow()
    private val sync = Mutex()
    private val invalidated = Channel<Unit>(Channel.CONFLATED)
    private var lastPublished = 0L
    private var lastLocation = 0L

    suspend fun syncWhileForeground() {
        lastPublished = 0L
        lastLocation = 0L
        while (true) {
            try {
                sync.withLock { refresh() }
                captureLocationIfDue()
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: Exception) {
                Log.w("DeviceState", "Device sync failed (${failure.javaClass.simpleName})")
                mutableState.update { it.copy(feedback = "设备状态暂未同步") }
            }
            withTimeoutOrNull(15_000) { invalidated.receive() }
        }
    }

    private suspend fun refresh() {
        val sharing = repository.sharing(coupleId)
        val usageAccess = screenUsage.hasAccess()
        val locationAccess = locationReader.hasAccess()
        val own = readDevice(usageAccess)
        val partner = repository.partnerSnapshot(coupleId)
        val partnerLocation = repository.partnerLocation(coupleId)
        mutableState.update {
            it.copy(own = own, sharing = sharing, partner = partner, usageAccess = usageAccess,
                locationAccess = locationAccess, partnerLocation = partnerLocation, feedback = null)
        }
        val now = SystemClock.elapsedRealtime()
        if (sharing.hasSharedFields && (lastPublished == 0L || now - lastPublished >= 60_000)) {
            repository.publish(coupleId, own.sharedValues(sharing))
            lastPublished = now
        }
        if (sharing.locationConsent != null && !locationAccess) {
            repository.setLocationSharing(coupleId, false)
            mutableState.update { it.copy(sharing = sharing.copy(locationConsent = null)) }
        }
    }

    fun setLocationSharing(enabled: Boolean) = operate("位置共享设置未保存") {
        if (enabled && !locationReader.hasAccess()) return@operate
        repository.setLocationSharing(coupleId, enabled)
        val sharing = repository.sharing(coupleId)
        mutableState.update { it.copy(sharing = sharing, locationAccess = locationReader.hasAccess()) }
        lastLocation = 0L
        invalidated.trySend(Unit)
    }

    fun setSharing(field: DeviceField, enabled: Boolean) = operate("共享设置未保存") {
        val usageAccess = screenUsage.hasAccess()
        if (field == DeviceField.USAGE && enabled && !usageAccess) return@operate
        repository.setSharing(coupleId, field, enabled)
        val sharing = repository.sharing(coupleId)
        val own = readDevice(usageAccess)
        mutableState.update { it.copy(sharing = sharing, own = own, usageAccess = usageAccess) }
        lastPublished = 0L
        invalidated.trySend(Unit)
    }

    fun usageSettingsUnavailable() {
        mutableState.update { it.copy(feedback = "此设备无法打开使用情况访问设置") }
    }

    private suspend fun captureLocationIfDue() {
        val consent = state.value.sharing?.locationConsent ?: return
        val now = SystemClock.elapsedRealtime()
        if (lastLocation != 0L && now - lastLocation < 300_000) return
        val location = locationReader.capture() ?: return
        if (state.value.sharing?.locationConsent == consent && locationReader.hasAccess() &&
            repository.publishLocation(coupleId, consent, location)
        ) {
            lastLocation = now
        }
    }

    private fun operate(errorText: String, action: suspend () -> Unit) {
        if (state.value.busy) return
        mutableState.update { it.copy(busy = true, feedback = null) }
        viewModelScope.launch {
            try {
                sync.withLock { action() }
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: Exception) {
                Log.w("DeviceState", "Device sync failed (${failure.javaClass.simpleName})")
                mutableState.update { it.copy(feedback = errorText) }
            } finally {
                mutableState.update { it.copy(busy = false) }
            }
        }
    }

    private suspend fun readDevice(includeUsage: Boolean): DeviceSnapshot {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1) ?: -1
        val now = System.currentTimeMillis()
        return DeviceSnapshot(
            battery = if (scale > 0 && level in 0..scale) (level * 100L / scale).toInt() else null,
            charging = plugged.takeIf { it >= 0 }?.let { it != 0 },
            collectedAtMs = now,
            todayUsageSeconds = if (includeUsage) withContext(Dispatchers.IO) { screenUsage.readSeconds(now) } else null,
        )
    }

    companion object {
        fun factory(repository: DeviceStateRepository, coupleId: String, context: Context) =
            viewModelFactory {
                initializer { DeviceStateViewModel(repository, coupleId, context.applicationContext) }
            }
    }
}
