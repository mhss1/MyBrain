package com.mhss.app.mybrain.presentation.main

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mhss.app.mybrain.presentation.app_lock.AppLockManager
import com.mhss.app.mybrain.presentation.main.components.BottomNavItem
import com.mhss.app.mybrain.presentation.main.components.MainBottomBar
import com.mhss.app.mybrain.presentation.navigation.MainNavigation
import com.mhss.app.mybrain.presentation.navigation.rememberTabNavigationState
import com.mhss.app.ui.navigation.Navigator
import com.mhss.app.ui.navigation.Screen
import io.github.fletchmckee.liquid.liquefiable
import io.github.fletchmckee.liquid.rememberLiquidState

private val bottomNavItems = listOf(BottomNavItem.Dashboard, BottomNavItem.Spaces, BottomNavItem.Settings)
private val mainTabs = bottomNavItems.map { it.screen }

@Composable
fun MainScreen(
    startUpScreen: Screen,
    mainNavigator: Navigator,
    appLockManager: AppLockManager,
    modifier: Modifier = Modifier
) {
    val liquidState = rememberLiquidState()
    val tabState = rememberTabNavigationState(startTab = startUpScreen)
    Scaffold(
        modifier = modifier,
        bottomBar = {
            MainBottomBar(
                selectedScreen = tabState.selectedTab,
                onNavigate = tabState::select,
                items = bottomNavItems,
                liquidState = liquidState,
            )
        },
        contentWindowInsets = WindowInsets(0.dp)
    ) {  paddingValues ->
        MainNavigation(
            modifier = Modifier.fillMaxSize().liquefiable(liquidState),
            tabState = tabState,
            tabs = mainTabs,
            mainNavigator = mainNavigator,
            appLockManager = appLockManager,
            bottomContentPadding = paddingValues.calculateBottomPadding()
        )
    }
}
