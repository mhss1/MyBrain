package com.mhss.app.mybrain.presentation.main

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.mhss.app.mybrain.presentation.app_lock.AppLockManager
import com.mhss.app.mybrain.presentation.main.components.BottomNavItem
import com.mhss.app.mybrain.presentation.main.components.MainBottomBar
import com.mhss.app.mybrain.presentation.main.components.NavigationGraph
import com.mhss.app.ui.navigation.Screen
import io.github.fletchmckee.liquid.liquefiable
import io.github.fletchmckee.liquid.rememberLiquidState

@Composable
fun MainScreen(
    startUpScreen: Screen,
    mainNavController: NavHostController,
    appLockManager: AppLockManager,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val liquidState = rememberLiquidState()
    val bottomNavItems =
        listOf(BottomNavItem.Dashboard, BottomNavItem.Spaces, BottomNavItem.Settings)
    Scaffold(
        modifier = modifier,
        bottomBar = {
            MainBottomBar(navController = navController, items = bottomNavItems, liquidState = liquidState)
        },
        contentWindowInsets = WindowInsets(0.dp)
    ) {  paddingValues ->
        NavigationGraph(
            modifier = Modifier.fillMaxSize().liquefiable(liquidState),
            navController = navController,
            mainNavController = mainNavController,
            startUpScreen = startUpScreen,
            appLockManager = appLockManager,
            bottomContentPadding = paddingValues.calculateBottomPadding()
        )
    }
}