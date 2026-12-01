package com.coupleworld.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.coupleworld.app.core.ui.WorldBackdrop
import com.coupleworld.app.core.ui.WorldBottomBar
import com.coupleworld.app.core.ui.WorldColors
import com.coupleworld.app.data.DemoStateStore
import com.coupleworld.app.data.model.MainTab
import com.coupleworld.app.feature.main.DiaryRoute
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
        enterTransition = { androidx.compose.animation.EnterTransition.None },
        exitTransition = { androidx.compose.animation.ExitTransition.None },
        popEnterTransition = { androidx.compose.animation.EnterTransition.None },
        popExitTransition = { androidx.compose.animation.ExitTransition.None },
    ) {
        composable(AppRoute.Welcome.route) {
            Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                WelcomeScreen(
                    onStart = { navController.navigate(AppRoute.Pairing.route) },
                    onExplore = { navController.navigate(AppRoute.Main.route) },
                )
            }
        }
        composable(AppRoute.Pairing.route) {
            Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                PairingScreen(
                    inviteCode = state.inviteCode,
                    remainingSeconds = state.inviteRemainingSeconds,
                    onRegenerate = store::regenerateInvite,
                    onConnected = { store.completePairing(); navController.navigate(AppRoute.Permissions.route) },
                    onSkip = { navController.navigate(AppRoute.Permissions.route) },
                )
            }
        }
        composable(AppRoute.Permissions.route) {
            Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                PermissionsScreen {
                    navController.navigate(AppRoute.Main.route) {
                        popUpTo(AppRoute.Welcome.route) { inclusive = true }
                    }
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
            WorldBackdrop {
                Scaffold(modifier = Modifier.fillMaxSize().statusBarsPadding(), containerColor = Color.Transparent,
                    bottomBar = { WorldBottomBar(MainTab.SETTINGS) { tab ->
                        store.selectTab(tab)
                        navController.popBackStack(AppRoute.Main.route, false)
                    } }) { padding ->
                    Box(Modifier.fillMaxSize().padding(padding)) { TrendsScreen(state) { navController.popBackStack() } }
                }
            }
        }
        composable(AppRoute.Notifications.route) {
            WorldBackdrop {
                Scaffold(modifier = Modifier.fillMaxSize().statusBarsPadding(), containerColor = Color.Transparent,
                    bottomBar = { WorldBottomBar(MainTab.SETTINGS) { tab ->
                        store.selectTab(tab)
                        navController.popBackStack(AppRoute.Main.route, false)
                    } }) { padding ->
                    Box(Modifier.fillMaxSize().padding(padding)) { NotificationsScreen(state, store::selectNoticeFilter) { navController.popBackStack() } }
                }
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
    WorldBackdrop {
        Scaffold(
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            containerColor = Color.Transparent,
            bottomBar = { WorldBottomBar(state.selectedTab, store::selectTab) },
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                val tab = state.selectedTab
                when (tab) {
                    MainTab.HOME -> HomeScreen(state, store::selectMood, store::refreshPartner, onTrends, onNotifications, store::sendLove)
                    MainTab.FOOTPRINT -> FootprintScreen(state, store::selectTimelineFilter, onNotifications, store::sendLove)
                    MainTab.MAP -> MapScreen(state, onNotifications, store::sendLove)
                    MainTab.DIARY -> DiaryRoute()
                    MainTab.SETTINGS -> SettingsScreen(state, store::toggleSharing, onTrends, onNotifications, store::sendLove)
                }
            }
        }
    }
}

