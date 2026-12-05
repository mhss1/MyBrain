package com.mhss.app.mybrain.presentation.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.mhss.app.mybrain.presentation.app_lock.AppLockManager
import com.mhss.app.mybrain.presentation.main.DashboardScreen
import com.mhss.app.mybrain.presentation.main.SettingsScreen
import com.mhss.app.mybrain.presentation.main.SpacesScreen
import com.mhss.app.mybrain.presentation.main.SpacesViewModel
import com.mhss.app.ui.navigation.Navigator
import com.mhss.app.ui.navigation.Screen
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun MainNavigation(
    modifier: Modifier = Modifier,
    tabState: TabNavigationState,
    tabs: List<Screen>,
    mainNavigator: Navigator,
    appLockManager: AppLockManager,
    bottomContentPadding: Dp = 0.dp
) {
    NavDisplay(
        modifier = modifier,
        entries = tabState.toEntries(tabs, entryProvider {
            entry<Screen.DashboardScreen> {
                DashboardScreen(mainNavigator, bottomContentPadding = bottomContentPadding)
            }
            entry<Screen.SpacesScreen> {
                val viewModel: SpacesViewModel = koinViewModel()
                val pairedDevices by viewModel.pairedDevices.collectAsStateWithLifecycle()
                SpacesScreen(mainNavigator, pairedDevices, bottomContentPadding = bottomContentPadding)
            }
            entry<Screen.SettingsScreen> {
                SettingsScreen(mainNavigator, appLockManager, bottomContentPadding = bottomContentPadding)
            }
        }),
        onBack = tabState::goBack,
        transitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
        popTransitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
        predictivePopTransitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
    )
}
