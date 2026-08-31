package com.coupleworld.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.coupleworld.app.core.ui.WorldBottomBar
import com.coupleworld.app.core.ui.WorldColors
import com.coupleworld.app.data.DemoStateStore
import com.coupleworld.app.data.model.MainTab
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

sealed class AppRoute(val route: String) {
    data object Welcome : AppRoute("welcome")
    data object Pairing : AppRoute("pairing")
    data object Permissions : AppRoute("permissions")
    data object Main : AppRoute("main")
    data object Trends : AppRoute("trends")
    data object Notifications : AppRoute("notifications")
}

@Composable
fun LittleWorldApp(store: DemoStateStore = viewModel()) {
    val navController = rememberNavController()
    val state by store.state.collectAsStateWithLifecycle()
    NavHost(
        navController = navController,
        startDestination = AppRoute.Welcome.route,
        modifier = Modifier.fillMaxSize().background(WorldColors.Canvas),
        enterTransition = { fadeIn(tween(220)) + slideInVertically(tween(220, easing = FastOutSlowInEasing)) { 12 } },
        exitTransition = { fadeOut(tween(150)) },
        popEnterTransition = { fadeIn(tween(200)) },
        popExitTransition = { fadeOut(tween(180)) + slideOutVertically(tween(180)) { 8 } },
    ) {
        composable(AppRoute.Welcome.route) {
            WelcomeScreen(
                onStart = { navController.navigate(AppRoute.Pairing.route) },
                onExplore = { navController.navigate(AppRoute.Main.route) },
            )
        }
        composable(AppRoute.Pairing.route) {
            PairingScreen(
                inviteCode = state.inviteCode,
                remainingSeconds = state.inviteRemainingSeconds,
                onRegenerate = store::regenerateInvite,
                onConnected = { store.completePairing(); navController.navigate(AppRoute.Permissions.route) },
                onSkip = { navController.navigate(AppRoute.Permissions.route) },
            )
        }
        composable(AppRoute.Permissions.route) {
            PermissionsScreen {
                navController.navigate(AppRoute.Main.route) {
                    popUpTo(AppRoute.Welcome.route) { inclusive = true }
                }
            }
        }
        composable(AppRoute.Main.route) {
            MainScaffold(
                state = state,
                store = store,
                onTrends = { navController.navigate(AppRoute.Trends.route) },
                onNotifications = { navController.navigate(AppRoute.Notifications.route) },
            )
        }
        composable(AppRoute.Trends.route) {
            Box(Modifier.fillMaxSize().background(WorldColors.Canvas).statusBarsPadding()) {
                TrendsScreen { navController.popBackStack() }
            }
        }
        composable(AppRoute.Notifications.route) {
            Box(Modifier.fillMaxSize().background(WorldColors.Canvas).statusBarsPadding()) {
                NotificationsScreen(state, store::selectNoticeFilter) { navController.popBackStack() }
            }
        }
    }
}

@Composable
private fun MainScaffold(
    state: com.coupleworld.app.data.model.WorldUiState,
    store: DemoStateStore,
    onTrends: () -> Unit,
    onNotifications: () -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        containerColor = WorldColors.Canvas,
        bottomBar = { WorldBottomBar(state.selectedTab, store::selectTab) },
    ) { padding ->
        AnimatedContent(
            targetState = state.selectedTab,
            transitionSpec = {
                (fadeIn(tween(200)) + slideInVertically(tween(200)) { 8 }) togetherWith fadeOut(tween(150))
            },
            modifier = Modifier.fillMaxSize().padding(padding),
            label = "mainTab",
        ) { tab ->
            when (tab) {
                MainTab.HOME -> HomeScreen(state, store::selectMood, store::refreshPartner, onTrends, onNotifications, store::sendLove)
                MainTab.FOOTPRINT -> FootprintScreen(state, store::selectTimelineFilter, onNotifications, store::sendLove)
                MainTab.MAP -> MapScreen(state, onNotifications, store::sendLove)
                MainTab.DIARY -> DiaryScreen(state, store::publishDiary)
                MainTab.SETTINGS -> SettingsScreen(state, store::toggleSharing, onTrends, onNotifications, store::sendLove)
            }
        }
    }
}

