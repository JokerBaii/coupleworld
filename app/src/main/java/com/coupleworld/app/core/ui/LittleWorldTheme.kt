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
    val Sage = Color(0xFF6B9455)
    val SageDark = Color(0xFF334A29)
    val SageLight = Color(0xFFE7F1DF)
    val SageCard = Color(0xFFEDF4E6)
    val SageBorder = Color(0xFFD2E2C4)
    val Cream = Color(0xFFFFFCF6)
    val Canvas = Color(0xFFF3EFE4)
    val SurfaceSoft = Color(0xFFEDE8DB)
    val CardBorder = Color(0xFFE2DAC8)
    val Stitch = Color(0xFFD5C8B0)
    val Pink = Color(0xFFE57E7E)
    val PinkDark = Color(0xFFB35454)
    val PinkLight = Color(0xFFFCECE9)
    val PinkCard = Color(0xFFFDF0ED)
    val PinkBorder = Color(0xFFF2CFC8)
    val Sun = Color(0xFFE9A93A)
    val SunLight = Color(0xFFFDF3DA)
    val SunCard = Color(0xFFFEF7E5)
    val SunBorder = Color(0xFFF1DCAA)
    val Sky = Color(0xFF5A98C9)
    val SkyLight = Color(0xFFE7F2FB)
    val SkyCard = Color(0xFFEEF6FC)
    val SkyBorder = Color(0xFFC8E0F4)
    val Lavender = Color(0xFF8A7EC6)
    val LavenderLight = Color(0xFFF0ECFA)
    val LavenderCard = Color(0xFFF4F1FC)
    val LavenderBorder = Color(0xFFD8D0EE)
    val Ink = Color(0xFF2E352B)
    val Muted = Color(0xFF727A6C)
    val Outline = Color(0x1F6E5F47)
    val WhiteWash = Color(0xF5FFFCF6)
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
            window.navigationBarColor = WorldColors.Cream.toArgb()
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
