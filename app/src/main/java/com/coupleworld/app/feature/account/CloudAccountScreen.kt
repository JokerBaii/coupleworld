package com.coupleworld.app.feature.account

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.coupleworld.app.R
import com.coupleworld.app.core.ui.HeroBannerCard
import com.coupleworld.app.core.ui.WorldAvatar
import com.coupleworld.app.core.ui.WorldCard
import com.coupleworld.app.core.ui.WorldColors
import com.coupleworld.app.core.ui.WorldIconBadge
import com.coupleworld.app.core.ui.WorldPrimaryButton
import com.coupleworld.app.core.ui.WorldSecondaryButton
import com.coupleworld.app.core.ui.WorldSegmentedToggle
import com.coupleworld.app.core.ui.WorldTagPill
import com.coupleworld.app.core.ui.WorldTopBar
import com.coupleworld.app.core.ui.clayBevelOverlay
import com.coupleworld.app.core.ui.clayShadow
import com.coupleworld.app.core.ui.rememberQrCode
import com.coupleworld.app.data.cloud.CloudRepository
import com.coupleworld.app.feature.device.DeviceStatePanel
import com.coupleworld.app.feature.interaction.InteractionComposer
import com.coupleworld.app.feature.interaction.InteractionInbox
import com.coupleworld.app.feature.interaction.InteractionNotificationSettings
import com.coupleworld.app.feature.interaction.InteractionViewModel
import com.coupleworld.app.feature.main.DiaryRoute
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
            AccountSession.Loading -> WorldCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("正在恢复登录", style = MaterialTheme.typography.headlineSmall, color = WorldColors.SageDark)
                    LinearProgressIndicator(Modifier.fillMaxWidth(), color = WorldColors.Sage, trackColor = WorldColors.SageLight)
                }
            }
            AccountSession.RestoreFailed -> WorldCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("暂时无法恢复登录", style = MaterialTheme.typography.headlineSmall, color = WorldColors.SageDark)
                    Text("请检查网络连接后重试，或重新登录账号。", style = MaterialTheme.typography.bodyMedium, color = WorldColors.Muted)
                    WorldPrimaryButton("重试", account::retrySession, Modifier.fillMaxWidth(), enabled = !state.busy)
                    WorldSecondaryButton("重新登录", account::signOut, Modifier.fillMaxWidth(), enabled = !state.busy)
                }
            }
            is AccountSession.SignedOut -> EmailLogin(session, state.busy, account)
            is AccountSession.SignedIn -> key(session.userId) {
                PairingContent(session, state.busy, account)
            }
        }
        AccountFeedback(state)
    }
}

private enum class PairedTab(val label: String, val icon: ImageVector) {
    HOME("首页", Icons.Rounded.Home),
    INBOX("消息", Icons.Rounded.Notifications),
    DIARY("日记", Icons.AutoMirrored.Rounded.MenuBook),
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

    com.coupleworld.app.core.ui.WorldBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                PairedBottomBar(selected = tab, onSelect = { tab = it })
            },
        ) { padding ->
            key(tab) {
                if (tab == PairedTab.DIARY) {
                    Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
                        DiaryRoute()
                    }
                } else {
                    AccountLayout(Modifier.padding(padding).consumeWindowInsets(padding), wrapBackdrop = false) {
                        AccountFeedback(accountState)
                        when (tab) {
                            PairedTab.HOME -> {
                                WorldTopBar(
                                    title = "我们的小世界",
                                    subtitle = "把温柔的想念与此刻状态分享给彼此",
                                )
                                HeroBannerCard(
                                    imageRes = R.drawable.hero_home,
                                    height = 206.dp,
                                    floatingSpriteRes = R.drawable.sprite_balloon,
                                    spriteSize = 54.dp,
                                ) {
                                    com.coupleworld.app.core.ui.StitchedNoteBadge(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(start = 14.dp, bottom = 12.dp),
                                        containerColor = WorldColors.Cream,
                                        pinColor = WorldColors.Pink,
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            WorldAvatar(R.drawable.portrait_home_mine, "我", size = 28.dp, borderColor = WorldColors.Sage)
                                            Icon(Icons.Rounded.Favorite, null, tint = WorldColors.Pink, modifier = Modifier.size(14.dp))
                                            WorldAvatar(R.drawable.portrait_home_partner, "TA", size = 28.dp, borderColor = WorldColors.Pink)
                                            Text("已连接", style = MaterialTheme.typography.labelMedium, color = WorldColors.SageDark, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                InteractionComposer(state, model)
                                DeviceStatePanel(repository.deviceState, session.userId, coupleId)
                            }
                            PairedTab.INBOX -> InteractionInbox(state, model, session.userId)
                            PairedTab.SETTINGS -> {
                                PairingContent(session, accountState.busy, account)
                                InteractionNotificationSettings(state, model)
                            }
                            PairedTab.DIARY -> Unit
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PairedBottomBar(selected: PairedTab, onSelect: (PairedTab) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clayShadow(
                    color = Color(0xFF6B634E),
                    cornerRadius = 28.dp,
                    blurRadius = 20.dp,
                    offsetY = 8.dp,
                    alpha = 0.18f,
                )
                .clip(RoundedCornerShape(28.dp))
                .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFFFFFEFB), Color(0xFFF4EFE3))))
                .clayBevelOverlay(cornerRadius = 28.dp, highlightAlpha = 0.92f)
                .padding(horizontal = 8.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PairedTab.entries.forEach { destination ->
                    val active = destination == selected
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onSelect(destination) }
                            .padding(vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .then(
                                    if (active) {
                                        Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF7DA665), Color(0xFF5D8549))))
                                    } else {
                                        Modifier.clip(RoundedCornerShape(50))
                                    },
                                )
                                .padding(horizontal = 16.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = null,
                                tint = if (active) Color.White else WorldColors.Muted,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Text(
                            text = destination.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (active) WorldColors.SageDark else WorldColors.Muted,
                            fontSize = 11.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountFeedback(state: CloudAccountState) {
    if (state.busy || state.session == AccountSession.Loading) {
        LinearProgressIndicator(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)),
            color = WorldColors.Sage,
            trackColor = WorldColors.SageLight,
        )
    }
    state.message?.let {
        Surface(
            modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
            shape = RoundedCornerShape(14.dp),
            color = WorldColors.PinkLight,
            border = BorderStroke(1.dp, WorldColors.PinkBorder),
        ) {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = WorldColors.PinkDark,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
internal fun CloudConfigurationMissing() {
    AccountLayout {
        WorldCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("暂时无法连接小世界", style = MaterialTheme.typography.headlineSmall, color = WorldColors.SageDark)
                Text("此安装包缺少服务器配置。", style = MaterialTheme.typography.bodyMedium, color = WorldColors.Muted)
            }
        }
    }
}

@Composable
private fun AccountLayout(
    modifier: Modifier = Modifier,
    wrapBackdrop: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val body: @Composable () -> Unit = {
        Column(
            modifier.fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier.widthIn(max = 460.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                content = content,
            )
        }
    }
    if (wrapBackdrop) {
        com.coupleworld.app.core.ui.WorldBackdrop { body() }
    } else {
        body()
    }
}

@Composable
private fun EmailLogin(session: AccountSession.SignedOut, busy: Boolean, account: CloudAccountViewModel) {
    var email by rememberSaveable { mutableStateOf("") }
    HeroBannerCard(
        imageRes = R.drawable.hero_welcome,
        height = 208.dp,
        floatingSpriteRes = R.drawable.sprite_balloon,
        spriteSize = 54.dp,
    )
    WorldTopBar(
        title = "登录小世界",
        subtitle = "使用邮箱验证码登录，首次验证将自动创建账号",
    )
    WorldCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (session.codeSentTo == null) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("邮箱地址") },
                    leadingIcon = { Icon(Icons.Rounded.MailOutline, null, tint = WorldColors.Sage) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = WorldColors.Sage,
                        unfocusedBorderColor = WorldColors.CardBorder,
                    ),
                )
                WorldPrimaryButton(
                    text = "获取登录验证码",
                    onClick = { account.sendEmailCode(email) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy && email.isNotBlank(),
                )
            } else {
                var otp by remember(session.codeSentTo) { mutableStateOf("") }
                Text("验证码已发送至 ${session.codeSentTo}", style = MaterialTheme.typography.bodyMedium, color = WorldColors.SageDark)
                CodeField(otp, { otp = it }, "6 位邮箱验证码", enabled = !busy)
                WorldPrimaryButton(
                    text = "验证并登录",
                    onClick = { account.verifyEmailCode(otp) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy && isSixDigitCode(otp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    WorldSecondaryButton(
                        text = "重新发送",
                        onClick = { account.sendEmailCode(session.codeSentTo) },
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = account::changeEmail,
                        enabled = !busy,
                        modifier = Modifier.align(Alignment.CenterVertically),
                    ) { Text("更换邮箱", color = WorldColors.Muted) }
                }
            }
        }
    }
}

@Composable
private fun PairingContent(
    session: AccountSession.SignedIn,
    busy: Boolean,
    account: CloudAccountViewModel,
) {
    var confirmUnlink by rememberSaveable { mutableStateOf(false) }
    val isPaired = session.relationship is Relationship.Paired

    WorldTopBar(
        title = if (isPaired) "设置" else "连接彼此",
        subtitle = if (session.email.isNotBlank()) session.email else "管理账号配对与推送提醒",
    )

    when (val relationship = session.relationship) {
        Relationship.Loading -> WorldCard(Modifier.fillMaxWidth()) {
            Text("正在读取配对状态…", Modifier.padding(18.dp), color = WorldColors.Muted)
        }
        Relationship.Unavailable -> WorldCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("暂时无法读取配对状态", style = MaterialTheme.typography.titleMedium, color = WorldColors.Ink)
                WorldSecondaryButton("刷新配对状态", { account.refreshPairing() }, Modifier.fillMaxWidth(), enabled = !busy, icon = Icons.Rounded.Refresh)
            }
        }
        Relationship.Unpaired -> {
            HeroBannerCard(
                imageRes = R.drawable.hero_pairing,
                height = 176.dp,
                floatingSpriteRes = R.drawable.sprite_envelope,
                spriteSize = 48.dp,
            )
            InviteActions(session.invite, busy, account)
        }
        is Relationship.Paired -> {
            WorldCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = WorldColors.SageCard,
                borderColor = WorldColors.SageBorder,
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            WorldAvatar(R.drawable.portrait_home_mine, "我", size = 44.dp, borderColor = WorldColors.Sage, online = true)
                            Icon(Icons.Rounded.Favorite, null, tint = WorldColors.Pink, modifier = Modifier.size(18.dp))
                            WorldAvatar(R.drawable.portrait_home_partner, "TA", size = 44.dp, borderColor = WorldColors.Pink, online = true)
                        }
                        WorldTagPill(
                            text = "已配对",
                            containerColor = WorldColors.Cream,
                            contentColor = WorldColors.SageDark,
                            icon = Icons.Rounded.CheckCircle,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        WorldSecondaryButton(
                            text = "刷新状态",
                            onClick = { account.refreshPairing() },
                            enabled = !busy,
                            icon = Icons.Rounded.Refresh,
                            modifier = Modifier.weight(1f),
                        )
                        WorldSecondaryButton(
                            text = "解除配对",
                            onClick = { confirmUnlink = true },
                            enabled = !busy,
                            icon = Icons.Rounded.LinkOff,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            if (confirmUnlink) {
                AlertDialog(
                    onDismissRequest = { confirmUnlink = false },
                    containerColor = WorldColors.Cream,
                    title = { Text("解除配对？") },
                    text = { Text("解除后，双方将无法再访问对方的共享数据。") },
                    confirmButton = {
                        TextButton({
                            confirmUnlink = false
                            account.unlink()
                        }) { Text("解除配对", color = WorldColors.PinkDark) }
                    },
                    dismissButton = { TextButton({ confirmUnlink = false }) { Text("取消") } },
                )
            }
        }
    }

    if (account.pushVendor != null || !isPaired) {
        WorldCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!isPaired) {
                    WorldSecondaryButton(
                        text = "刷新配对状态",
                        onClick = { account.refreshPairing() },
                        enabled = !busy,
                        icon = Icons.Rounded.Refresh,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (account.pushVendor != null) {
                    VivoPushControls(session.pushRegistered, busy, account)
                }
                HorizontalDivider(color = WorldColors.CardBorder.copy(alpha = 0.7f))
                TextButton(
                    onClick = account::signOut,
                    enabled = !busy,
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = WorldColors.PinkDark, modifier = Modifier.size(18.dp))
                    Text(" 退出登录", color = WorldColors.PinkDark)
                }
            }
        }
    } else {
        WorldCard(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !busy, onClick = account::signOut)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WorldIconBadge(Icons.AutoMirrored.Rounded.Logout, WorldColors.PinkDark, WorldColors.PinkLight, size = 38.dp)
                Text("退出登录", style = MaterialTheme.typography.titleMedium, color = WorldColors.PinkDark)
            }
        }
    }
}

@Composable
private fun VivoPushControls(enabled: Boolean?, busy: Boolean, account: CloudAccountViewModel) {
    var showConsent by remember { mutableStateOf(false) }
    var permissionDenied by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionDenied = !granted
        if (granted) account.enablePush()
    }
    if (enabled == true) {
        WorldSecondaryButton("关闭 vivo 推送", account::disablePush, Modifier.fillMaxWidth(), enabled = !busy, icon = Icons.Rounded.NotificationsActive)
    } else {
        WorldPrimaryButton(
            text = "开启 vivo 推送",
            onClick = {
                permissionDenied = false
                showConsent = true
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy && enabled != null,
            icon = Icons.Rounded.NotificationsActive,
        )
    }
    if (permissionDenied) Text("系统通知权限已拒绝，可在系统设置中开启。", style = MaterialTheme.typography.bodySmall, color = WorldColors.PinkDark)
    if (showConsent) {
        AlertDialog(
            onDismissRequest = { showConsent = false },
            containerColor = WorldColors.Cream,
            title = { Text("开启 vivo 推送？") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("vivo 推送 SDK 会使用应用信息、设备标识和设备系统信息，以便发送通知。")
                    TextButton({
                        uriHandler.openUri("https://developers.vivo.com/doc/d/23807c559e844cbeb06049ee69e71833")
                    }) { Text("vivo 推送 SDK 隐私说明") }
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
    var mode by rememberSaveable { mutableIntStateOf(0) }
    var code by rememberSaveable { mutableStateOf("") }
    var invalidQr by remember { mutableStateOf(false) }
    val cameraAvailable = LocalContext.current.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    val scanner = rememberLauncherForActivityResult(ScanContract()) { result ->
        val contents = result.contents ?: return@rememberLauncherForActivityResult
        val scanned = pairingCodeFromQr(contents)
        invalidQr = scanned == null
        if (scanned != null) code = scanned
    }

    WorldSegmentedToggle(
        options = listOf("我的邀请码", "输入或扫码"),
        selectedIndex = mode,
        onSelect = { mode = it },
    )

    if (mode == 0) {
        WorldCard(Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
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
                        Text("我的邀请码", style = MaterialTheme.typography.labelLarge, color = WorldColors.Muted)
                        Text(
                            text = invite.code.chunked(3).joinToString(" "),
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 32.sp, letterSpacing = 4.sp),
                            color = WorldColors.SageDark,
                        )
                        WorldTagPill(
                            text = "剩余 ${remaining / 60} 分 ${remaining % 60} 秒",
                            containerColor = WorldColors.SageLight,
                            contentColor = WorldColors.SageDark,
                            icon = Icons.Rounded.Timer,
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, WorldColors.CardBorder),
                        ) {
                            Image(
                                bitmap = rememberQrCode("coupleworld://pair?code=${invite.code}"),
                                contentDescription = "我的配对二维码",
                                modifier = Modifier.padding(12.dp).size(156.dp),
                            )
                        }
                    } else {
                        Text("我的邀请码已过期", style = MaterialTheme.typography.bodyMedium, color = WorldColors.Muted)
                    }
                } else {
                    Text(
                        text = "生成 6 位专属邀请码或二维码，发给伴侣即可建立连接。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WorldColors.Muted,
                        textAlign = TextAlign.Center,
                    )
                }
                WorldPrimaryButton(
                    text = if (invite == null) "生成邀请码" else "重新生成邀请码",
                    onClick = account::generateInvite,
                    enabled = !busy,
                    icon = Icons.Rounded.Refresh,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    } else {
        WorldCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("输入对方的 6 位邀请码，或扫描对方的配对二维码。", style = MaterialTheme.typography.bodyMedium, color = WorldColors.Muted)
                CodeField(code, { code = it; invalidQr = false }, "对方的邀请码", enabled = !busy)
                if (invalidQr) Text("无法识别为小世界的配对二维码", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                if (cameraAvailable) {
                    WorldSecondaryButton(
                        text = "扫一扫",
                        onClick = {
                            scanner.launch(
                                ScanOptions()
                                    .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                                    .setPrompt("扫描小世界配对二维码")
                                    .setBeepEnabled(false),
                            )
                        },
                        enabled = !busy,
                        icon = Icons.Rounded.QrCodeScanner,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                WorldPrimaryButton(
                    text = "确认配对",
                    onClick = { account.redeemInvite(code) },
                    enabled = !busy && isSixDigitCode(code),
                    icon = Icons.Rounded.Link,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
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
        shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = WorldColors.Sage,
            unfocusedBorderColor = WorldColors.CardBorder,
        ),
    )
}
