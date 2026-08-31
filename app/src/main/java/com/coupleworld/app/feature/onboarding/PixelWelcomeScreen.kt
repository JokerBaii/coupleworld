package com.coupleworld.app.feature.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.coupleworld.app.R
import com.coupleworld.app.core.ui.AdaptivePixelPlate
import com.coupleworld.app.core.ui.PixelPageSpecs
import com.coupleworld.app.core.ui.WorldColors
import com.coupleworld.app.feature.main.DesignBox
import com.coupleworld.app.feature.main.DesignText
import kotlinx.coroutines.launch

@Composable
fun PixelWelcomeScreen(onStart: () -> Unit, onExplore: () -> Unit) {
    AdaptivePixelPlate(
        drawable = R.drawable.screen_welcome_content_pixel_template,
        spec = PixelPageSpecs.Welcome,
        modifier = Modifier.fillMaxSize().background(WorldColors.Canvas),
    ) {
            DesignText("欢迎来到", 309f, 111f, 29.sp, FontWeight.Bold, WorldColors.SageDark)
            DesignText("我们的小世界", 232f, 213f, 29.sp, FontWeight.Bold, WorldColors.SageDark)
            DesignText("在这里，双方分享每日状态、心情、日记和位置", 226f, 335f, 11.sp, FontWeight.Normal, WorldColors.SageDark)
            DesignText("在彼此的陪伴中，创造更多美好回忆 💚", 274f, 380f, 11.sp, FontWeight.Normal, WorldColors.SageDark)
            DesignText("一起探索", 137f, 997f, 10.sp, FontWeight.SemiBold, WorldColors.Ink)
            DesignText("更多美好 💗", 160f, 1071f, 10.sp, FontWeight.SemiBold, WorldColors.Ink)

            WelcomeButton("开始使用", 183f, 1219f, 574f, 122f, onStart, Color.White)
            WelcomeButton("看看功能", 183f, 1360f, 574f, 115f, onExplore, WorldColors.SageDark)
            DesignBox(250f, 1492f, 450f, 55f) {
                Text(
                    "♢  双方授权后使用，更安全、更放心",
                    Modifier.fillMaxSize(),
                    color = WorldColors.Muted,
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                )
            }
            WelcomeHeroInteraction()
    }
}

@Composable
private fun BoxWithConstraintsScope.WelcomeButton(
    text: String,
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    onClick: () -> Unit,
    color: Color,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    DesignBox(x, y, width, height) {
        Box(
            Modifier
                .fillMaxSize()
                .clickable(interactionSource = interaction, indication = null, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, color = color, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.offset(y = if (pressed) 1.dp else 0.dp))
        }
    }
}

@Composable
private fun BoxWithConstraintsScope.WelcomeHeroInteraction() {
    val water = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    var waterOrigin by remember { androidx.compose.runtime.mutableStateOf(Offset.Unspecified) }
    var measuredWaterSize by remember { androidx.compose.runtime.mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }

    fun ripple(at: Offset) {
        waterOrigin = at
        scope.launch {
            water.stop()
            water.snapTo(0f)
            water.animateTo(1f, tween(760, easing = FastOutSlowInEasing))
        }
    }

    DesignBox(280f, 885f, 440f, 238f) {
        Canvas(
            Modifier
                .fillMaxSize()
                .onSizeChanged { measuredWaterSize = it }
                .semantics {
                    contentDescription = "水面"
                    onClick(label = "泛起涟漪") {
                        ripple(Offset(measuredWaterSize.width / 2f, measuredWaterSize.height / 2f))
                        true
                    }
                }
                .pointerInput(Unit) { detectTapGestures(onTap = ::ripple) },
        ) {
            if (waterOrigin != Offset.Unspecified && water.value < 1f) repeat(3) { index ->
                val p = (water.value - index * .11f).coerceIn(0f, 1f)
                if (p > 0f) {
                    val radius = size.minDimension * (.06f + p * .38f)
                    drawOval(
                        Color.White.copy(alpha = (1f - p) * (.42f - index * .08f)),
                        Offset(waterOrigin.x - radius, waterOrigin.y - radius * .28f),
                        androidx.compose.ui.geometry.Size(radius * 2f, radius * .56f),
                        style = Stroke(1.5.dp.toPx()),
                    )
                }
            }
        }
    }
}
