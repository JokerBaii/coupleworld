package com.coupleworld.app.core.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

object WorldColors {
    val Sage = Color(0xFF7E9B69)
    val SageDark = Color(0xFF3F5A38)
    val SageLight = Color(0xFFE7EEDC)
    val Cream = Color(0xFFFBF7EE)
    val Canvas = Color(0xFFF3F4DC)
    val Pink = Color(0xFFECAAAA)
    val PinkLight = Color(0xFFFBE9E5)
    val Sun = Color(0xFFF4D77B)
    val Ink = Color(0xFF2E362B)
    val Muted = Color(0xFF6D7568)
    val Outline = Color(0x1A3F5A38)
    val WhiteWash = Color(0xF7FFFCF5)
}

private val LittleWorldScheme = lightColorScheme(
    primary = WorldColors.Sage,
    onPrimary = Color.White,
    primaryContainer = WorldColors.SageLight,
    onPrimaryContainer = WorldColors.SageDark,
    secondary = WorldColors.Pink,
    onSecondary = WorldColors.Ink,
    secondaryContainer = WorldColors.PinkLight,
    background = WorldColors.Canvas,
    onBackground = WorldColors.Ink,
    surface = WorldColors.Cream,
    onSurface = WorldColors.Ink,
    surfaceVariant = WorldColors.SageLight,
    onSurfaceVariant = WorldColors.Muted,
    outline = WorldColors.Outline,
)

@Composable
fun LittleWorldTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = WorldColors.Canvas.toArgb()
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

