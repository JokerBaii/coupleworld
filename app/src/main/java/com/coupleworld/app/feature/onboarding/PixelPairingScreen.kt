package com.coupleworld.app.feature.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coupleworld.app.R
import com.coupleworld.app.core.ui.AdaptivePixelPlate
import com.coupleworld.app.core.ui.PixelPageSpecs
import com.coupleworld.app.core.ui.WorldColors
import com.coupleworld.app.core.ui.rememberQrCode
import com.coupleworld.app.feature.main.DesignBox
import com.coupleworld.app.feature.main.DesignText

@Composable
fun PixelPairingScreen(
    inviteCode: String,
    remainingSeconds: Int,
    onRegenerate: () -> Unit,
    onConnect: () -> Unit,
    onSkip: () -> Unit,
) {
    val qr = rememberQrCode("coupleworld://pair?code=$inviteCode")
    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60
    AdaptivePixelPlate(
        drawable = R.drawable.screen_pairing_content_pixel_template,
        spec = PixelPageSpecs.Pairing,
        modifier = Modifier.fillMaxSize().background(WorldColors.Canvas),
    ) {
            DesignText("连接彼此 💗", 54f, 41f, 29.sp, FontWeight.Bold, WorldColors.SageDark)
            DesignText("输入邀请码或扫码完成配对", 55f, 164f, 11.sp, FontWeight.Normal, WorldColors.SageDark)
            RoundIcon(741f, 23f, Icons.Rounded.Notifications, "提醒与消息")
            RoundIcon(832f, 23f, Icons.Rounded.Favorite, "发送想念")
            DesignText("一起探索 💗", 800f, 476f, 9.sp, FontWeight.Medium, WorldColors.Ink)
            DesignText("更多美好 💗", 800f, 524f, 9.sp, FontWeight.Medium, WorldColors.Ink)

            DesignText("🍃  邀请码", 91f, 684f, 13.sp, FontWeight.Bold, WorldColors.Ink)
            inviteCode.padEnd(6, ' ').take(6).forEachIndexed { index, digit ->
                DesignText(digit.toString(), 112f + index * 76f, 762f, 22.sp, FontWeight.SemiBold, WorldColors.SageDark)
            }
            DesignText("6 位数字邀请码，有效期 30 分钟", 88f, 872f, 9.sp, FontWeight.Normal, WorldColors.Muted)
            DesignText("◷  %02d:%02d".format(minutes, seconds), 448f, 872f, 10.sp, FontWeight.Medium, WorldColors.Sage)
            DesignBox(651f, 686f, 182f, 182f) { Image(qr, "配对二维码", Modifier.fillMaxSize()) }

            PairAction("生成邀请码", 85f, 950f, 378f, 146f, onRegenerate)
            DesignText("分享给 TA", 222f, 1031f, 9.sp, FontWeight.Normal, WorldColors.Muted)
            PairAction("扫一扫", 493f, 950f, 370f, 146f, onConnect)
            DesignText("扫描 TA 的二维码", 623f, 1031f, 9.sp, FontWeight.Normal, WorldColors.Muted)

            DesignText("你的 小米 15 Pro", 188f, 1208f, 11.sp, FontWeight.SemiBold, WorldColors.SageDark)
            DesignText("● 在线", 188f, 1255f, 9.sp, FontWeight.Normal, WorldColors.Sage)
            DesignText("💗", 461f, 1225f, 14.sp, FontWeight.Normal, WorldColors.Pink)
            DesignText("TA 的 iQOO", 608f, 1208f, 11.sp, FontWeight.SemiBold, WorldColors.SageDark)
            DesignText("● 在线", 636f, 1255f, 9.sp, FontWeight.Normal, WorldColors.Sage)
            PairAction("💗   立即连接", 220f, 1340f, 500f, 102f, onConnect, Color.White, 16.sp)
            PairAction("稍后再说", 365f, 1455f, 220f, 58f, onSkip, WorldColors.SageDark, 11.sp)
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxWithConstraintsScope.RoundIcon(
    x: Float,
    y: Float,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
) {
    DesignBox(x, y, 70f, 70f) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(icon, description, Modifier.size(20.dp), tint = WorldColors.SageDark)
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxWithConstraintsScope.PairAction(
    text: String,
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    onClick: () -> Unit,
    color: Color = WorldColors.Ink,
    fontSize: androidx.compose.ui.unit.TextUnit = 13.sp,
) {
    DesignBox(x, y, width, height) {
        Box(
            Modifier.fillMaxSize().clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
            contentAlignment = Alignment.Center,
        ) { Text(text, color = color, fontSize = fontSize, fontWeight = FontWeight.SemiBold) }
    }
}
