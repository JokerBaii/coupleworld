package com.coupleworld.app

import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.coupleworld.app.core.ui.LittleWorldTheme
import com.coupleworld.app.core.ui.WorldBackdrop
import com.coupleworld.app.core.ui.WorldBottomBar
import com.coupleworld.app.core.ui.WorldColors
import com.coupleworld.app.data.model.WorldUiState
import com.coupleworld.app.feature.main.DiaryScreen
import com.coupleworld.app.feature.main.FootprintScreen
import com.coupleworld.app.feature.main.HomeScreen
import com.coupleworld.app.feature.main.MapScreen
import com.coupleworld.app.feature.main.NotificationsScreen
import com.coupleworld.app.feature.main.SettingsScreen
import com.coupleworld.app.feature.main.TrendsScreen
import com.coupleworld.app.feature.onboarding.PairingScreen
import com.coupleworld.app.feature.onboarding.PermissionsScreen
import com.coupleworld.app.feature.onboarding.WelcomeScreen

private val previewState = WorldUiState()

@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
@Preview(name = "Reference", widthDp = 393, heightDp = 698, showBackground = true)
@Preview(name = "Pixel9ProXL", widthDp = 448, heightDp = 997, showBackground = true)
@Preview(name = "Pixel9ProXLFont130", widthDp = 448, heightDp = 997, fontScale = 1.3f, showBackground = true)
private annotation class WorldDevicePreviews

@Composable
private fun PreviewFrame(content: @Composable () -> Unit) = LittleWorldTheme {
    WorldBackdrop {
        Column(Modifier.fillMaxSize()) {
            Spacer(Modifier.height(31.dp))
            Box(Modifier.weight(1f)) { content() }
            Spacer(Modifier.height(11.dp))
        }
    }
}

@Composable
private fun MainPreviewFrame(tab: com.coupleworld.app.data.model.MainTab, content: @Composable () -> Unit) = LittleWorldTheme {
    WorldBackdrop {
        Column(Modifier.fillMaxSize()) {
            Spacer(Modifier.height(31.dp).fillMaxWidth())
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                bottomBar = { WorldBottomBar(tab) {} },
            ) { padding ->
                Box(Modifier.fillMaxSize().padding(padding)) { content() }
            }
        }
    }
}

@PreviewTest @WorldDevicePreviews
@Composable fun WelcomePreview() = PreviewFrame { WelcomeScreen({}, {}) }

@PreviewTest @WorldDevicePreviews
@Composable fun PairingPreview() = PreviewFrame { PairingScreen("627349", 1792, {}, {}, {}) }

@PreviewTest @WorldDevicePreviews
@Composable fun PermissionsPreview() = PreviewFrame { PermissionsScreen {} }

@PreviewTest @WorldDevicePreviews
@Composable fun HomePreview() = MainPreviewFrame(com.coupleworld.app.data.model.MainTab.HOME) { HomeScreen(previewState, {}, {}, {}, {}, {}) }

@PreviewTest @WorldDevicePreviews
@Composable fun FootprintPreview() = MainPreviewFrame(com.coupleworld.app.data.model.MainTab.FOOTPRINT) { FootprintScreen(previewState, {}, {}, {}) }

@PreviewTest @WorldDevicePreviews
@Composable fun MapPreview() = MainPreviewFrame(com.coupleworld.app.data.model.MainTab.MAP) { MapScreen(previewState, {}, {}) }

@PreviewTest @WorldDevicePreviews
@Composable fun DiaryPreview() = MainPreviewFrame(com.coupleworld.app.data.model.MainTab.DIARY) {
    DiaryScreen(com.coupleworld.app.feature.diary.DiaryUiState(draftReady = true,
        entries = com.coupleworld.app.data.model.Loadable.Content(com.coupleworld.app.data.model.DemoContent.diaryEntries)))
}

@PreviewTest @WorldDevicePreviews
@Composable fun SettingsPreview() = MainPreviewFrame(com.coupleworld.app.data.model.MainTab.SETTINGS) { SettingsScreen(previewState, {}, {}, {}, {}) }

@PreviewTest @WorldDevicePreviews
@Composable fun TrendsPreview() = MainPreviewFrame(com.coupleworld.app.data.model.MainTab.SETTINGS) { TrendsScreen(previewState) {} }

@PreviewTest @WorldDevicePreviews
@Composable fun NotificationsPreview() = MainPreviewFrame(com.coupleworld.app.data.model.MainTab.SETTINGS) { NotificationsScreen(previewState, {}, {}) }
