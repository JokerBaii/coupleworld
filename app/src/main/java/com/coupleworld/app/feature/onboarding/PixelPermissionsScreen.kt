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
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coupleworld.app.R
import com.coupleworld.app.core.ui.AdaptivePixelPlate
import com.coupleworld.app.core.ui.PixelPageSpecs
import com.coupleworld.app.core.ui.FlippingBook
import com.coupleworld.app.core.ui.PageTheme
import com.coupleworld.app.core.ui.SceneBounds
import com.coupleworld.app.core.ui.WorldColors
import com.coupleworld.app.feature.main.DesignBox
import com.coupleworld.app.feature.main.DesignText

internal data class PixelPermissionItem(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val granted: Boolean,
    val onClick: () -> Unit,
)

@Composable
internal fun PixelPermissionsScreen(items: List<PixelPermissionItem>, onContinue: () -> Unit) {
    AdaptivePixelPlate(
        drawable = R.drawable.screen_permissions_content_pixel_template,
        spec = PixelPageSpecs.Permissions,
        modifier = Modifier.fillMaxSize().background(WorldColors.Canvas),
    ) {
            DesignText("开启温柔陪伴 💗", 73f, 39f, 28.sp, FontWeight.Bold, WorldColors.SageDark)
            DesignText("授权以下功能，让我们更好地为你服务", 74f, 163f, 11.sp, FontWeight.Normal, WorldColors.SageDark)
            DesignText("每一次的授权，", 257f, 301f, 10.sp, FontWeight.Normal, WorldColors.Muted)
            DesignText("都是信任的开始，", 257f, 348f, 10.sp, FontWeight.Normal, WorldColors.Muted)
            DesignText("让我们一起记录更多美好。", 257f, 395f, 10.sp, FontWeight.Normal, WorldColors.Muted)
            FlippingBook(SceneBounds(.18f, .12f, .66f, .32f), PageTheme.MAP)

            val rows = listOf(703f, 860f, 1017f, 1174f)
            items.forEachIndexed { index, item ->
                val y = rows[index]
                DesignBox(78f, y + 27f, 82f, 82f) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(item.icon, null, Modifier.size(28.dp), tint = WorldColors.Sage)
                    }
                }
                DesignText(item.title, 196f, y + 29f, 12.sp, FontWeight.Bold, WorldColors.Ink)
                DesignText(item.description, 196f, y + 77f, 9.sp, FontWeight.Normal, WorldColors.Muted)
                DesignBox(695f, y + 32f, 160f, 65f) {
                    Box(
                        Modifier.fillMaxSize().clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = item.onClick,
                        ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(if (item.granted) "✓ 已开启" else "去授权", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            DesignText("🛡  这些权限你可以随时在设置中关闭，", 80f, 1350f, 9.sp, FontWeight.Normal, WorldColors.Muted)
            DesignText("不会影响基础功能的使用，请放心授权。", 174f, 1395f, 9.sp, FontWeight.Normal, WorldColors.Muted)
            DesignBox(48f, 1453f, 845f, 110f) {
                Box(
                    Modifier.fillMaxSize().semantics { contentDescription = "我知道了，继续" }.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onContinue,
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("我知道了，继续", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
    }
}

internal fun permissionIconFor(title: String): ImageVector = when (title) {
    "电量与充电状态" -> Icons.Rounded.BatteryChargingFull
    "屏幕使用时长" -> Icons.Rounded.Timer
    "位置共享" -> Icons.Rounded.LocationOn
    else -> Icons.Rounded.Notifications
}
