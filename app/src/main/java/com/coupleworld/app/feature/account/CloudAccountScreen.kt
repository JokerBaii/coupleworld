package com.coupleworld.app.feature.account

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.coupleworld.app.core.ui.WorldColors
import com.coupleworld.app.core.ui.rememberQrCode
import com.coupleworld.app.data.cloud.CloudRepository
import com.coupleworld.app.data.push.PushVendor
import com.coupleworld.app.feature.device.DeviceStatePanel
import com.coupleworld.app.feature.interaction.InteractionComposer
import com.coupleworld.app.feature.interaction.InteractionInbox
import com.coupleworld.app.feature.interaction.InteractionNotificationSettings
import com.coupleworld.app.feature.interaction.InteractionViewModel
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import kotlinx.coroutines.delay

@Composable
internal fun CloudAccountRoute(
    repository: CloudRepository,
    pendingInteraction: String?,
    onInteractionConsumed: (String) -> Unit,
) {
    val context = LocalContext.current.applicationContext
    val account: CloudAccountViewModel = viewModel(factory = CloudAccountViewModel.factory(repository, context))
    val state by account.state.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { account.refreshPairing() }

    val signedIn = state.session as? AccountSession.SignedIn
    val paired = signedIn?.relationship as? Relationship.Paired
    if (signedIn != null && paired != null) {
        key(signedIn.userId, paired.id) {
            PairedWorld(repository, signedIn, paired.id, account, state, pendingInteraction, onInteractionConsumed)
        }
        return
    }

    AccountLayout {
        when (val session = state.session) {
            AccountSession.Loading -> Text("正在恢复登录", style = MaterialTheme.typography.headlineSmall)
            AccountSession.RestoreFailed -> {
                Text("暂时无法恢复登录", style = MaterialTheme.typography.headlineSmall)
                Button(account::retrySession, enabled = !state.busy) { Text("重试") }
                TextButton(account::signOut, enabled = !state.busy) { Text("重新登录") }
            }
            is AccountSession.SignedOut -> EmailLogin(session, state.busy, account)
            is AccountSession.SignedIn -> key(session.userId) {
                PairingContent(session, state.busy, account)
            }
        }
        AccountFeedback(state)
    }
}

private enum class PairedTab(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    HOME("首页", Icons.Rounded.Home),
    INBOX("消息", Icons.Rounded.Notifications),
    SETTINGS("设置", Icons.Rounded.Settings),
}

@Composable
private fun PairedWorld(
    repository: CloudRepository,
    session: AccountSession.SignedIn,
    coupleId: String,
    account: CloudAccountViewModel,
    accountState: CloudAccountState,
    pendingInteraction: String?,
    onInteractionConsumed: (String) -> Unit,
) {
    val context = LocalContext.current
    val model: InteractionViewModel = viewModel(
        key = "interactions-${session.userId}-$coupleId",
        factory = InteractionViewModel.factory(repository.interactions, session.userId, coupleId, context),
    )
    val state by model.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(PairedTab.HOME) }
    LaunchedEffect(pendingInteraction) {
        if (pendingInteraction != null) {
            tab = PairedTab.INBOX
            model.openDetail(pendingInteraction)
            onInteractionConsumed(pendingInteraction)
        }
    }
    BackHandler(tab != PairedTab.HOME) { tab = PairedTab.HOME }

    Scaffold(
        containerColor = WorldColors.Canvas,
        bottomBar = {
            NavigationBar {
                PairedTab.entries.forEach { destination ->
                    NavigationBarItem(
                        selected = tab == destination,
                        onClick = { tab = destination },
                        icon = { Icon(destination.icon, contentDescription = null) },
                        label = { Text(destination.label) },
                    )
                }
            }
        },
    ) { padding ->
        key(tab) {
            AccountLayout(Modifier.padding(padding).consumeWindowInsets(padding)) {
                AccountFeedback(accountState)
                when (tab) {
                    PairedTab.HOME -> {
                        Text("我们的小世界", style = MaterialTheme.typography.headlineMedium)
                        InteractionComposer(state, model)
                        DeviceStatePanel(repository.deviceState, session.userId, coupleId)
                    }
                    PairedTab.INBOX -> InteractionInbox(state, model, session.userId)
                    PairedTab.SETTINGS -> {
                        PairingContent(session, accountState.busy, account)
                        InteractionNotificationSettings(state, model)
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountFeedback(state: CloudAccountState) {
    if (state.busy || state.session == AccountSession.Loading) {
        LinearProgressIndicator(Modifier.fillMaxWidth())
    }
    state.message?.let {
        Text(it, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = MaterialTheme.colorScheme.error)
    }
}

@Composable
internal fun CloudConfigurationMissing() {
    AccountLayout {
        Text("暂时无法连接小世界", style = MaterialTheme.typography.headlineSmall)
        Text("此安装包缺少服务器配置。")
    }
}

@Composable
private fun AccountLayout(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxSize()
            .background(WorldColors.Canvas)
            .safeDrawingPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier.widthIn(max = 440.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
    }
}

@Composable
private fun EmailLogin(session: AccountSession.SignedOut, busy: Boolean, account: CloudAccountViewModel) {
    var email by rememberSaveable { mutableStateOf("") }
    Text("登录小世界", style = MaterialTheme.typography.headlineMedium)
    if (session.codeSentTo == null) {
        Text("使用自己的邮箱登录，首次验证后会创建账号。")
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("邮箱地址") },
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        )
        Button({ account.sendEmailCode(email) }, enabled = !busy && email.isNotBlank()) {
            Text("获取登录验证码")
        }
    } else {
        var otp by remember(session.codeSentTo) { mutableStateOf("") }
        Text("验证码已发送到 ${session.codeSentTo}。")
        CodeField(otp, { otp = it }, "邮箱验证码", enabled = !busy)
        Button({ account.verifyEmailCode(otp) }, enabled = !busy && isSixDigitCode(otp)) {
            Text("验证并登录")
        }
        OutlinedButton({ account.sendEmailCode(session.codeSentTo) }, enabled = !busy) {
            Text("重新发送")
        }
        TextButton(account::changeEmail, enabled = !busy) { Text("更换邮箱") }
    }
}

@Composable
private fun PairingContent(
    session: AccountSession.SignedIn,
    busy: Boolean,
    account: CloudAccountViewModel,
) {
    var confirmUnlink by rememberSaveable { mutableStateOf(false) }
    Text("连接彼此", style = MaterialTheme.typography.headlineMedium)
    if (session.email.isNotBlank()) Text(session.email, color = WorldColors.Muted)
    when (val relationship = session.relationship) {
        Relationship.Loading -> Text("正在读取配对状态")
        Relationship.Unavailable -> Text("暂时无法读取配对状态")
        Relationship.Unpaired -> InviteActions(session.invite, busy, account)
        is Relationship.Paired -> {
            Text("已配对", style = MaterialTheme.typography.titleLarge)
            OutlinedButton({ confirmUnlink = true }, enabled = !busy) { Text("解除配对") }
            if (confirmUnlink) {
                AlertDialog(
                    onDismissRequest = { confirmUnlink = false },
                    title = { Text("解除配对？") },
                    text = { Text("解除后，双方将无法再访问对方的共享数据。") },
                    confirmButton = {
                        TextButton({
                            confirmUnlink = false
                            account.unlink()
                        }) { Text("解除配对") }
                    },
                    dismissButton = { TextButton({ confirmUnlink = false }) { Text("取消") } },
                )
            }
        }
    }
    OutlinedButton({ account.refreshPairing() }, enabled = !busy) { Text("刷新配对状态") }
    account.pushVendor?.let { vendor ->
        VendorPushControls(vendor, session.pushRegistered, busy, account)
    }
    TextButton(account::signOut, enabled = !busy) { Text("退出登录") }
}

@Composable
private fun VendorPushControls(vendor: PushVendor, enabled: Boolean?, busy: Boolean, account: CloudAccountViewModel) {
    var showConsent by remember { mutableStateOf(false) }
    var permissionDenied by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionDenied = !granted
        if (granted) account.enablePush()
    }
    if (enabled == true) {
        OutlinedButton(account::disablePush, enabled = !busy) { Text("关闭${vendor.label}") }
    } else {
        OutlinedButton({
            permissionDenied = false
            showConsent = true
        }, enabled = !busy && enabled != null) { Text("开启${vendor.label}") }
    }
    if (permissionDenied) Text("系统通知权限已拒绝，可在系统设置中开启。")
    if (showConsent) {
        AlertDialog(
            onDismissRequest = { showConsent = false },
            title = { Text("开启${vendor.label}？") },
            text = {
                Column {
                    Text("${vendor.label} SDK 会使用应用信息、设备标识和设备系统信息，以便发送通知。")
                    TextButton({
                        uriHandler.openUri(vendor.privacyUrl)
                    }) { Text("${vendor.label} SDK 隐私说明") }
                }
            },
            confirmButton = {
                TextButton({
                    showConsent = false
                    if (Build.VERSION.SDK_INT >= 33) {
                        permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        account.enablePush()
                    }
                }) { Text("同意并开启") }
            },
            dismissButton = {
                TextButton({ showConsent = false }) { Text("取消") }
            },
        )
    }
}

@Composable
private fun InviteActions(invite: PairInvite?, busy: Boolean, account: CloudAccountViewModel) {
    var code by rememberSaveable { mutableStateOf("") }
    var invalidQr by remember { mutableStateOf(false) }
    val cameraAvailable = LocalContext.current.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    val scanner = rememberLauncherForActivityResult(ScanContract()) { result ->
        val contents = result.contents ?: return@rememberLauncherForActivityResult
        val scanned = pairingCodeFromQr(contents)
        invalidQr = scanned == null
        if (scanned != null) code = scanned
    }

    if (invite != null) {
        var now by remember(invite) { mutableLongStateOf(System.currentTimeMillis()) }
        LaunchedEffect(invite) {
            while (now < invite.expiresAtMs) {
                delay(1_000)
                now = System.currentTimeMillis()
            }
        }

        if (now < invite.expiresAtMs) {
            val remaining = (invite.expiresAtMs - now + 999) / 1_000
            Text("我的邀请码", style = MaterialTheme.typography.titleMedium)
            Text(invite.code, style = MaterialTheme.typography.headlineMedium)
            Text("剩余 ${remaining / 60} 分 ${remaining % 60} 秒")
            Image(rememberQrCode("coupleworld://pair?code=${invite.code}"), "我的配对二维码", Modifier.size(160.dp))
        } else {
            Text("我的邀请码已过期")
        }
    }
    OutlinedButton(account::generateInvite, enabled = !busy) {
        Text(if (invite == null) "生成邀请码" else "重新生成邀请码")
    }
    Text("输入对方的 6 位邀请码，或扫描对方的配对二维码。")
    CodeField(code, { code = it; invalidQr = false }, "对方的邀请码", enabled = !busy)
    if (invalidQr) Text("无法识别为小世界的配对二维码", color = MaterialTheme.colorScheme.error)
    if (cameraAvailable) {
        OutlinedButton({
            scanner.launch(ScanOptions()
                .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                .setPrompt("扫描小世界配对二维码")
                .setBeepEnabled(false))
        }, enabled = !busy) { Text("扫一扫") }
    }
    Button({ account.redeemInvite(code) }, enabled = !busy && isSixDigitCode(code)) {
        Text("确认配对")
    }
}

@Composable
private fun CodeField(value: String, onChange: (String) -> Unit, label: String, enabled: Boolean) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.filter { digit -> digit in '0'..'9' }.take(6)) },
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
}
