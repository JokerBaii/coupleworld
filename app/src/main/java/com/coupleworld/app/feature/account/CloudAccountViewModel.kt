package com.coupleworld.app.feature.account

import android.content.Context
import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.coupleworld.app.data.cloud.CloudRepository
import com.coupleworld.app.data.push.VivoPushProvider
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.exceptions.RestException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class PairInvite(val code: String, val expiresAtMs: Long)

internal sealed interface Relationship {
    data object Loading : Relationship
    data object Unavailable : Relationship
    data object Unpaired : Relationship
    data class Paired(val id: String) : Relationship
}

internal sealed interface AccountSession {
    data object Loading : AccountSession
    data object RestoreFailed : AccountSession
    data class SignedOut(val codeSentTo: String? = null) : AccountSession
    data class SignedIn(
        val userId: String,
        val email: String,
        val relationship: Relationship = Relationship.Loading,
        val invite: PairInvite? = null,
        val pushRegistered: Boolean? = null,
    ) : AccountSession
}

internal data class CloudAccountState(
    val session: AccountSession = AccountSession.Loading,
    val busy: Boolean = false,
    val message: String? = null,
)

internal class CloudAccountViewModel(
    private val repository: CloudRepository,
    private val push: VivoPushProvider?,
) : ViewModel() {
    val hasVendorPush: Boolean get() = push != null
    private val mutableState = MutableStateFlow(CloudAccountState())
    val state = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.sessionStatus.collect { status ->
                when (status) {
                    SessionStatus.Initializing -> replaceSession(AccountSession.Loading)
                    is SessionStatus.RefreshFailure -> replaceSession(AccountSession.RestoreFailed)
                    is SessionStatus.NotAuthenticated -> {
                        if (state.value.session !is AccountSession.SignedOut) {
                            replaceSession(AccountSession.SignedOut())
                        }
                    }
                    is SessionStatus.Authenticated -> {
                        val user = status.session.user ?: return@collect
                        if ((state.value.session as? AccountSession.SignedIn)?.userId != user.id) {
                            replaceSession(AccountSession.SignedIn(user.id, user.email.orEmpty()))
                            launch {
                                state.first { !it.busy }
                                refreshPairing(renewPush = true)
                            }
                        }
                    }
                }
            }
        }
    }

    fun sendEmailCode(email: String) {
        val address = email.trim()
        if (state.value.session !is AccountSession.SignedOut) return
        if (!Patterns.EMAIL_ADDRESS.matcher(address).matches()) {
            showMessage("请输入有效的邮箱地址")
            return
        }
        runOperation("验证码发送失败，请稍后重试") {
            repository.requestEmailCode(address)
            replaceSession(AccountSession.SignedOut(codeSentTo = address))
        }
    }

    fun verifyEmailCode(code: String) {
        val address = (state.value.session as? AccountSession.SignedOut)?.codeSentTo ?: return
        if (!isSixDigitCode(code)) return
        runOperation("无法验证登录验证码，请重试") {
            repository.verifyEmailCode(address, code)
        }
    }

    fun changeEmail() {
        if (!state.value.busy && state.value.session is AccountSession.SignedOut) {
            replaceSession(AccountSession.SignedOut())
        }
    }

    fun retrySession() = runOperation("会话恢复失败，请检查网络") { repository.refreshSession() }

    fun signOut() {
        val account = state.value.session as? AccountSession.SignedIn
        runOperation("退出登录失败，请联网后重试") {
            if (push != null && account != null) {
                val installationId = push.installationId()
                val registered = repository.isPushRegistered(VivoPushProvider.PROVIDER, installationId)
                if (registered) disablePushForAccount(account, push, installationId)
            }
            repository.signOut()
        }
    }

    fun enablePush() {
        val account = state.value.session as? AccountSession.SignedIn ?: return
        val provider = push ?: return
        if (!provider.notificationsAllowed) {
            showMessage("请在系统设置中允许小世界发送通知")
            return
        }
        runOperation("无法开启 vivo 推送，请稍后重试") {
            val installationId = provider.installationId()
            val token = provider.register()
            repository.registerPush(VivoPushProvider.PROVIDER, installationId, token)
            updateAccount(account.userId) { it.copy(pushRegistered = true) }
        }
    }

    fun disablePush() {
        val account = state.value.session as? AccountSession.SignedIn ?: return
        val provider = push ?: return
        runOperation("无法关闭 vivo 推送，请稍后重试") {
            disablePushForAccount(account, provider, provider.installationId())
        }
    }

    private suspend fun disablePushForAccount(
        account: AccountSession.SignedIn,
        provider: VivoPushProvider,
        installationId: String,
    ) {
        repository.unregisterPush(VivoPushProvider.PROVIDER, installationId)
        updateAccount(account.userId) { it.copy(pushRegistered = false) }
        provider.disable()
    }

    private suspend fun refreshPush(account: AccountSession.SignedIn, renewToken: Boolean) {
        val provider = push ?: return
        val installationId = provider.installationId()
        val registered = repository.isPushRegistered(VivoPushProvider.PROVIDER, installationId)
        updateAccount(account.userId) { it.copy(pushRegistered = registered) }
        if (!registered) return
        if (!provider.notificationsAllowed) {
            disablePushForAccount(account, provider, installationId)
        } else if (renewToken) {
            val token = provider.register()
            repository.registerPush(VivoPushProvider.PROVIDER, installationId, token)
        }
    }

    fun refreshPairing(renewPush: Boolean = false) {
        val account = state.value.session as? AccountSession.SignedIn ?: return
        if (state.value.busy) return
        runOperation("无法获取配对状态，请重试") {
            readRelationship(account)
            try {
                refreshPush(account, renewToken = renewPush)
            } catch (failure: CancellationException) {
                throw failure
            } catch (_: Exception) {
                showMessage("暂时无法更新 vivo 推送状态")
            }
        }
    }

    fun generateInvite() {
        val account = state.value.session as? AccountSession.SignedIn ?: return
        runOperation("生成邀请码失败，请重试") {
            val result = repository.generateInvite()
            when (result.status) {
                "created" -> {
                    val invite = PairInvite(checkNotNull(result.code), checkNotNull(result.expiresAtMs))
                    updateAccount(account.userId) { it.copy(invite = invite) }
                }
                "already_paired" -> readRelationship(account)
                "rate_limited" -> showMessage("请等待几秒后再生成邀请码")
                else -> showMessage("暂时无法生成邀请码，请稍后重试")
            }
        }
    }

    fun redeemInvite(code: String) {
        val account = state.value.session as? AccountSession.SignedIn ?: return
        if (!isSixDigitCode(code)) return
        runOperation("连接失败，请检查网络后重试") {
            val result = repository.redeemInvite(code)
            when (result.status) {
                "paired" -> updateAccount(account.userId) {
                    it.copy(relationship = Relationship.Paired(checkNotNull(result.coupleId)), invite = null)
                }
                "already_paired" -> readRelationship(account)
                "rate_limited" -> showMessage("尝试次数过多，请稍后重试")
                else -> showMessage("邀请码无效、已过期或已使用，请向对方确认")
            }
        }
    }

    fun unlink() {
        val account = state.value.session as? AccountSession.SignedIn ?: return
        val couple = account.relationship as? Relationship.Paired ?: return
        runOperation("解绑失败，请检查网络后重试") {
            repository.unlink(couple.id)
            readRelationship(account)
        }
    }

    private suspend fun readRelationship(account: AccountSession.SignedIn) {
        val id = try {
            repository.activeCoupleId(account.userId)
        } catch (failure: Exception) {
            if (failure is CancellationException) throw failure
            val accessDenied = failure is RestException && failure.statusCode in setOf(401, 403)
            if (account.relationship !is Relationship.Paired || accessDenied) {
                updateAccount(account.userId) { it.copy(relationship = Relationship.Unavailable) }
            }
            throw failure
        }
        updateAccount(account.userId) {
            if (id == null) it.copy(relationship = Relationship.Unpaired)
            else it.copy(relationship = Relationship.Paired(id), invite = null)
        }
    }

    private fun updateAccount(userId: String, update: (AccountSession.SignedIn) -> AccountSession.SignedIn) {
        mutableState.update {
            val account = it.session as? AccountSession.SignedIn
            if (account?.userId == userId) it.copy(session = update(account)) else it
        }
    }

    private fun replaceSession(session: AccountSession) =
        mutableState.update { it.copy(session = session, message = null) }

    private fun showMessage(message: String) = mutableState.update { it.copy(message = message) }

    private fun runOperation(fallback: String, action: suspend () -> Unit) {
        if (state.value.busy) return
        mutableState.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            try {
                action()
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: AuthRestException) {
                showMessage(when (failure.error) {
                    "otp_expired" -> "登录验证码无效或已过期，请重新获取"
                    "over_email_send_rate_limit", "over_request_rate_limit" -> "请求过于频繁，请稍后再试"
                    else -> fallback
                })
            } catch (_: Exception) {
                showMessage(fallback)
            } finally {
                mutableState.update { it.copy(busy = false) }
            }
        }
    }

    companion object {
        fun factory(repository: CloudRepository, context: Context) = viewModelFactory {
            initializer { CloudAccountViewModel(repository, VivoPushProvider.configured(context)) }
        }
    }
}

internal fun isSixDigitCode(value: String): Boolean =
    value.length == 6 && value.all { it in '0'..'9' }

internal fun pairingCodeFromQr(contents: String): String? =
    Regex("""coupleworld://pair\?code=([0-9]{6})""").matchEntire(contents)?.groupValues?.get(1)
