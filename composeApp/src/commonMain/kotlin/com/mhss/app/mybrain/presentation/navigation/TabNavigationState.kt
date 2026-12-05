package com.mhss.app.mybrain.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.savedstate.compose.serialization.serializers.MutableStateSerializer
import com.mhss.app.ui.navigation.Screen

@Composable
fun rememberTabNavigationState(startTab: Screen): TabNavigationState {
    val selectedTab = rememberSerializable(serializer = MutableStateSerializer(Screen.serializer())) {
        mutableStateOf(startTab)
    }
    return remember(startTab) { TabNavigationState(startTab, selectedTab) }
}

class TabNavigationState(
    private val startTab: Screen,
    selectedTab: MutableState<Screen>,
) {
    var selectedTab: Screen by selectedTab
        private set

    fun select(tab: Screen) {
        selectedTab = tab
    }

    fun goBack() {
        selectedTab = startTab
    }

    @Composable
    fun toEntries(
        tabs: List<Screen>,
        entryProvider: (Screen) -> NavEntry<Screen>,
    ): List<NavEntry<Screen>> {
        val entries = tabs.associateWith { tab ->
            key(tab) {
                rememberDecoratedNavEntries(
                    backStack = remember { listOf(tab) },
                    entryDecorators = listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        rememberViewModelStoreNavEntryDecorator(),
                    ),
                    entryProvider = entryProvider,
                )
            }
        }
        val startEntries = entries.getValue(startTab)
        return if (selectedTab == startTab) startEntries else startEntries + entries.getValue(selectedTab)
    }
}
