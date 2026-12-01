package com.coupleworld.app.feature.device

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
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
import com.coupleworld.app.data.cloud.SnapshotRefresh
import com.coupleworld.app.data.cloud.SnapshotRefreshStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.withContext
import java.util.UUID

internal data class DeviceState(
    val own: DeviceSnapshot,
    val sharing: DeviceSharing? = null,
    val partner: DeviceSnapshot? = null,
    val busy: Boolean = false,
    val feedback: String? = null,
    val requestingPartnerRefresh: Boolean = false,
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
    private var operation: Job? = null
    private var operationGeneration = 0
    private var capturingLocation = false
    private val refreshResponder = Mutex()

    init {
        refresh()
    }

    fun refresh() = operate("暂时无法读取共享状态，请重试") {
        mutableState.update { it.copy(partner = null) }
        val sharing = repository.sharing(coupleId)
        val partner = repository.partnerSnapshot(coupleId)
        val usageAccess = screenUsage.hasAccess()
        val own = readDevice(usageAccess)
        mutableState.update { it.copy(own = own, sharing = sharing, partner = partner, usageAccess = usageAccess) }
        if (sharing.usage && !usageAccess) {
            repository.publish(coupleId, DeviceSnapshot())
        }
        if (sharing.hasSharedFields) {
            answerPendingRefresh(sharing)
        }
        try {
            val locationAccess = locationReader.hasAccess()
            val currentSharing = if (!locationAccess && sharing.locationConsent != null) {
                repository.setLocationSharing(coupleId, false)
                repository.sharing(coupleId)
            } else {
                sharing
            }
            val location = repository.partnerLocation(coupleId)
            mutableState.update {
                it.copy(sharing = currentSharing, locationAccess = locationAccess, partnerLocation = location)
            }
        } catch (failure: CancellationException) {
            throw failure
        } catch (failure: Exception) {
            Log.w("DeviceState", "Could not read location state (${failure.javaClass.simpleName})")
            mutableState.update { it.copy(partnerLocation = null, locationAccess = locationReader.hasAccess()) }
        }
    }

    fun locationPermissionChanged() {
        mutableState.update { it.copy(locationAccess = locationReader.hasAccess()) }
        refresh()
    }

    fun readPartnerLocation() = operate("无法读取伴侣位置，请重试") {
        val location = repository.partnerLocation(coupleId)
        mutableState.update { it.copy(partnerLocation = location) }
    }

    fun setLocationSharing(enabled: Boolean) = operate("无法更新位置共享，请重试") {
        if (enabled && !locationReader.hasAccess()) {
            mutableState.update { it.copy(locationAccess = false, feedback = "请先授权本机位置") }
            return@operate
        }
        repository.setLocationSharing(coupleId, enabled)
        val sharing = repository.sharing(coupleId)
        mutableState.update { it.copy(sharing = sharing) }
    }

    fun shareCurrentLocation() = operate("无法分享位置，请重试") {
        capturingLocation = true
        try {
            shareDeviceLocation()
        } finally {
            capturingLocation = false
        }
    }

    private suspend fun shareDeviceLocation() {
        val consent = repository.sharing(coupleId).locationConsent
        if (consent == null) {
            mutableState.update { it.copy(feedback = "请先开启位置共享") }
            return
        }
        val location = locationReader.capture()
        if (!locationReader.hasAccess()) {
            repository.setLocationSharing(coupleId, false)
            val sharing = repository.sharing(coupleId)
            mutableState.update { it.copy(sharing = sharing, locationAccess = false, feedback = "本机位置未授权") }
            return
        }
        val message = when {
            location == null -> "暂未取得当前位置，请重试"
            repository.publishLocation(coupleId, consent, location) -> "已分享本次位置"
            else -> "位置已失效或共享设置已变化，请重试"
        }
        mutableState.update { it.copy(feedback = message) }
    }

    fun cancelLocationCapture() {
        if (capturingLocation) operation?.cancel()
    }

    suspend fun listenForRefreshRequests(userId: String) {
        try {
            repository.refreshRequests(userId).collect {
                answerPendingRefresh()
            }
        } catch (failure: CancellationException) {
            throw failure
        } catch (failure: Exception) {
            Log.w("DeviceState", "Refresh subscription unavailable (${failure.javaClass.simpleName})")
        }
    }

    fun requestPartnerRefresh() = operate("无法请求刷新，请检查网络后重试") {
        mutableState.update { it.copy(requestingPartnerRefresh = true) }
        val finished = withTimeoutOrNull(12_000L) {
            showRefreshResult(awaitPartnerRefresh())
            true
        } ?: false
        if (!finished) showRefreshResult(SnapshotRefresh(state = SnapshotRefreshStatus.STALE))
    }

    private suspend fun awaitPartnerRefresh(): SnapshotRefresh {
        var response = repository.requestRefresh(coupleId, UUID.randomUUID().toString())
        while (response.state == SnapshotRefreshStatus.PENDING) {
            val requestId = checkNotNull(response.id)
            delay(1_000L)
            response = repository.refreshStatus(coupleId, requestId)
                ?: return SnapshotRefresh(state = SnapshotRefreshStatus.NOT_SHARED)
        }
        return response
    }

    private suspend fun showRefreshResult(received: SnapshotRefresh) {
        when (received.state) {
            SnapshotRefreshStatus.COMPLETED -> {
                val partner = repository.partnerSnapshot(coupleId)
                val completedAt = checkNotNull(received.collectedAtMs)
                val hasNewSnapshot = (partner.collectedAtMs ?: Long.MIN_VALUE) >= completedAt
                mutableState.update {
                    it.copy(
                        partner = partner.takeIf { hasNewSnapshot },
                        feedback = if (hasNewSnapshot) "伴侣状态已刷新" else "伴侣状态暂不可用",
                    )
                }
            }
            SnapshotRefreshStatus.NOT_SHARED -> mutableState.update {
                it.copy(partner = null, feedback = "伴侣暂未共享设备状态")
            }
            SnapshotRefreshStatus.STALE -> mutableState.update {
                it.copy(feedback = "伴侣未及时响应，暂未获取到最新状态")
            }
            SnapshotRefreshStatus.PENDING -> error("Refresh wait returned a pending request")
        }
    }

    private suspend fun answerPendingRefresh(sharing: DeviceSharing? = null) {
        try {
            refreshResponder.withLock {
                val requestId = repository.pendingRefresh(coupleId)?.id ?: return
                val currentSharing = sharing ?: repository.sharing(coupleId)
                val usageAccess = screenUsage.hasAccess()
                val device = readDevice(usageAccess && currentSharing.usage)
                repository.completeRefresh(coupleId, requestId, device.sharedValues(currentSharing))
            }
        } catch (failure: CancellationException) {
            throw failure
        } catch (failure: Exception) {
            Log.w("DeviceState", "Could not answer snapshot refresh (${failure.javaClass.simpleName})")
        }
    }

    fun setSharing(field: DeviceField, enabled: Boolean) = operate("共享设置更新失败，请重试") {
        repository.setSharing(coupleId, field, enabled)
        val sharing = repository.sharing(coupleId)
        mutableState.update { it.copy(sharing = sharing) }
    }

    fun publish() = operate("无法更新共享状态，请检查网络后重试") {
        val usageAccess = screenUsage.hasAccess()
        val device = readDevice(usageAccess)
        val sharing = repository.sharing(coupleId)
        mutableState.update { it.copy(own = device, sharing = sharing, usageAccess = usageAccess) }
        if (repository.publish(coupleId, device.sharedValues(sharing))) {
            mutableState.update { it.copy(feedback = "已更新共享状态") }
        } else {
            val current = repository.sharing(coupleId)
            mutableState.update { it.copy(sharing = current, feedback = "没有可分享的设备状态") }
        }
    }

    fun leave() {
        operationGeneration++
        operation?.cancel()
        mutableState.update {
            it.copy(
                sharing = null, partner = null, partnerLocation = null, feedback = null,
                busy = false, requestingPartnerRefresh = false,
            )
        }
    }

    private fun operate(errorText: String, action: suspend () -> Unit) {
        if (state.value.busy) return
        mutableState.update { it.copy(busy = true, feedback = null) }
        val generation = ++operationGeneration
        operation = viewModelScope.launch {
            try {
                action()
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: Exception) {
                Log.w("DeviceState", "Device state operation failed (${failure.javaClass.simpleName})")
                mutableState.update { it.copy(sharing = null, partner = null, partnerLocation = null, feedback = errorText) }
            } finally {
                if (generation == operationGeneration) {
                    mutableState.update { it.copy(busy = false, requestingPartnerRefresh = false) }
                }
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
