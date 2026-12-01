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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class DeviceState(
    val own: DeviceSnapshot,
    val sharing: DeviceSharing? = null,
    val partner: DeviceSnapshot? = null,
    val busy: Boolean = false,
    val feedback: String? = null,
)

internal class DeviceStateViewModel(
    private val repository: DeviceStateRepository,
    private val coupleId: String,
    private val context: Context,
) : ViewModel() {
    private val mutableState = MutableStateFlow(DeviceState(own = readDevice()))
    val state = mutableState.asStateFlow()
    private var operation: Job? = null
    private var operationGeneration = 0

    init {
        refresh()
    }

    fun refresh() = operate("暂时无法读取共享状态，请重试") {
        mutableState.update { it.copy(partner = null) }
        val sharing = repository.sharing(coupleId)
        val partner = repository.partnerSnapshot(coupleId)
        mutableState.update { it.copy(own = readDevice(), sharing = sharing, partner = partner) }
    }

    fun setSharing(field: DeviceField, enabled: Boolean) = operate("共享设置更新失败，请重试") {
        repository.setSharing(coupleId, field, enabled)
        val sharing = repository.sharing(coupleId)
        mutableState.update { it.copy(sharing = sharing) }
    }

    fun publish() = operate("无法更新共享状态，请检查网络后重试") {
        val device = readDevice()
        val sharing = repository.sharing(coupleId)
        mutableState.update { it.copy(own = device, sharing = sharing) }
        val battery = device.battery.takeIf { sharing.battery }
        val charging = device.charging.takeIf { sharing.charging }
        if (battery == null && charging == null) {
            mutableState.update { it.copy(feedback = "没有可分享的设备状态") }
            return@operate
        }
        if (repository.publish(coupleId, battery, charging)) {
            mutableState.update { it.copy(feedback = "已更新共享状态") }
        } else {
            val current = repository.sharing(coupleId)
            mutableState.update { it.copy(sharing = current, feedback = "共享设置已变化，请重新确认") }
        }
    }

    fun leave() {
        operationGeneration++
        operation?.cancel()
        mutableState.update { it.copy(sharing = null, partner = null, feedback = null, busy = false) }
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
                mutableState.update { it.copy(sharing = null, partner = null, feedback = errorText) }
            } finally {
                if (generation == operationGeneration) mutableState.update { it.copy(busy = false) }
            }
        }
    }

    private fun readDevice(): DeviceSnapshot {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return DeviceSnapshot()
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)
        return DeviceSnapshot(
            battery = if (scale > 0 && level in 0..scale) (level * 100L / scale).toInt() else null,
            charging = plugged.takeIf { it >= 0 }?.let { it != 0 },
            collectedAtMs = System.currentTimeMillis(),
        )
    }

    companion object {
        fun factory(repository: DeviceStateRepository, coupleId: String, context: Context) =
            viewModelFactory {
                initializer { DeviceStateViewModel(repository, coupleId, context.applicationContext) }
            }
    }
}
