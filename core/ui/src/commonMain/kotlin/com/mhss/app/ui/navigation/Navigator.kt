package com.mhss.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.serialization.NavBackStackSerializer

@Composable
fun rememberNavigator(initialDestination: Screen? = null): Navigator {
    val backStack = rememberSerializable(serializer = NavBackStackSerializer(Screen.serializer())) {
        NavBackStack<Screen>(Screen.Main).apply { initialDestination?.let(::add) }
    }
    return remember(backStack) { Navigator(backStack) }
}

class Navigator(private val stack: NavBackStack<Screen>) {
    val backStack: List<Screen> get() = stack

    fun navigate(screen: Screen) {
        stack.add(screen)
    }

    fun navigateFromList(list: Screen, screen: Screen) {
        val listIndex = stack.lastIndexOf(list)
        if (listIndex >= 0) popAbove(listIndex)
        stack.add(screen)
    }

    fun goBack() {
        if (stack.size > 1) stack.removeLastOrNull()
    }

    fun goBackFrom(screen: Screen) {
        val screenIndex = stack.lastIndexOf(screen)
        if (screenIndex > 0) popAbove(screenIndex - 1)
    }

    private fun popAbove(index: Int) {
        while (stack.lastIndex > index) stack.removeLastOrNull()
    }

    fun handleDeepLink(screen: Screen) {
        stack.clear()
        stack.add(Screen.Main)
        stack.add(screen)
    }
}
