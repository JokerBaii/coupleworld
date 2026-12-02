package com.coupleworld.app.core.ui

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

object WorldColors {
    val Sage = Color(0xFF4F7344)
    val SageDark = Color(0xFF21311E)
    val SageLight = Color(0xFFEAF2E5)
    val SageCard = Color(0xFFF2F6EE)
    val SageBorder = Color(0xFFD2E0CA)
    val Cream = Color(0xFFFFFEFA)
    val Canvas = Color(0xFFF5F2EB)
    val SurfaceSoft = Color(0xFFEDE9DF)
    val CardBorder = Color(0xFFE5DFD2)
    val Stitch = Color(0xFFDCD5C6)
    val Pink = Color(0xFFD96B6B)
    val PinkDark = Color(0xFFA44545)
    val PinkLight = Color(0xFFFCEEEB)
    val PinkCard = Color(0xFFFEF4F2)
    val PinkBorder = Color(0xFFF0D0CA)
    val Sun = Color(0xFFD9962B)
    val SunLight = Color(0xFFFDF4DE)
    val SunCard = Color(0xFFFEF8E9)
    val SunBorder = Color(0xFFEED9A8)
    val Sky = Color(0xFF4A85B5)
    val SkyLight = Color(0xFFEAF2F9)
    val SkyCard = Color(0xFFF1F7FC)
    val SkyBorder = Color(0xFFC8DDF0)
    val Lavender = Color(0xFF7A6EB8)
    val LavenderLight = Color(0xFFF1EEF9)
    val LavenderCard = Color(0xFFF5F3FC)
    val LavenderBorder = Color(0xFFD8D1EC)
    val Ink = Color(0xFF1F261E)
    val Muted = Color(0xFF6B7266)
    val Outline = Color(0x142A3224)
    val WhiteWash = Color(0xF5FFFEFA)
}

private val LittleWorldScheme = lightColorScheme(
    primary = WorldColors.Sage,
    onPrimary = Color.White,
    primaryContainer = WorldColors.SageLight,
    onPrimaryContainer = WorldColors.SageDark,
    secondary = WorldColors.Pink,
    onSecondary = Color.White,
    secondaryContainer = WorldColors.PinkLight,
    onSecondaryContainer = WorldColors.PinkDark,
    tertiary = WorldColors.Sun,
    tertiaryContainer = WorldColors.SunLight,
    background = WorldColors.Canvas,
    onBackground = WorldColors.Ink,
    surface = WorldColors.Cream,
    onSurface = WorldColors.Ink,
    surfaceVariant = WorldColors.SurfaceSoft,
    onSurfaceVariant = WorldColors.Muted,
    outline = WorldColors.CardBorder,
)

@Composable
fun LittleWorldTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            @Suppress("DEPRECATION")
            window.statusBarColor = WorldColors.Canvas.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = WorldColors.Canvas.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = true
                isAppearanceLightNavigationBars = true
            }
        }
    }
    MaterialTheme(colorScheme = LittleWorldScheme, typography = WorldTypography, content = content)
}

private fun Color.toArgb(): Int = android.graphics.Color.argb(
    (alpha * 255).toInt(),
    (red * 255).toInt(),
    (green * 255).toInt(),
    (blue * 255).toInt(),
)
