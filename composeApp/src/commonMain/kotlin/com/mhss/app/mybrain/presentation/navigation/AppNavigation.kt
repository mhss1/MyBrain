package com.mhss.app.mybrain.presentation.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.mhss.app.mybrain.presentation.app_lock.AppLockManager
import com.mhss.app.mybrain.presentation.localsync.LocalSyncScreen
import com.mhss.app.mybrain.presentation.main.MainScreen
import com.mhss.app.presentation.AssistantScreen
import com.mhss.app.presentation.BookmarkDetailsScreen
import com.mhss.app.presentation.BookmarkSearchScreen
import com.mhss.app.presentation.BookmarksScreen
import com.mhss.app.presentation.CalendarEventDetailsScreen
import com.mhss.app.presentation.CalendarScreen
import com.mhss.app.presentation.DiaryChartScreen
import com.mhss.app.presentation.DiaryEntryDetailsScreen
import com.mhss.app.presentation.DiaryScreen
import com.mhss.app.presentation.DiarySearchScreen
import com.mhss.app.presentation.NoteDetailsScreen
import com.mhss.app.presentation.NoteFolderDetailsScreen
import com.mhss.app.presentation.NotesScreen
import com.mhss.app.presentation.NotesSearchScreen
import com.mhss.app.presentation.TaskDetailScreen
import com.mhss.app.presentation.TasksScreen
import com.mhss.app.presentation.TasksSearchScreen
import com.mhss.app.presentation.backup.ImportExportScreen
import com.mhss.app.presentation.integrations.IntegrationsScreen
import com.mhss.app.ui.navigation.Screen
import com.mhss.app.ui.navigation.rememberNavigator
import kotlinx.coroutines.flow.Flow

@Composable
fun AppNavigation(
    startUpScreen: Screen,
    appLockManager: AppLockManager,
    initialDestination: Screen?,
    contentPadding: PaddingValues,
    navigationRequests: Flow<Screen>,
) {
    val mainStartRoute = when (startUpScreen) {
        Screen.DashboardScreen -> Screen.DashboardScreen
        else -> Screen.SpacesScreen
    }
    val navigator = rememberNavigator(
        initialDestination = initialDestination ?: startUpScreen.takeUnless {
            it == Screen.DashboardScreen || it == Screen.SpacesScreen
        },
    )
    LaunchedEffect(navigator, navigationRequests) {
        navigationRequests.collect(navigator::handleDeepLink)
    }
    NavDisplay(
        backStack = navigator.backStack,
        onBack = navigator::goBack,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<Screen.Main>(metadata = mainTransitions) {
                MainScreen(
                    startUpScreen = mainStartRoute,
                    mainNavigator = navigator,
                    appLockManager = appLockManager,
                    modifier = Modifier
                        .consumeWindowInsets(WindowInsets.systemBars)
                        .padding(contentPadding)
                )
            }
            entry<Screen.TasksScreen> { args ->
                TasksScreen(
                    navigator = navigator,
                    addTask = args.addTask
                )
            }
            entry<Screen.TaskDetailScreen> { args ->
                TaskDetailScreen(
                    navigator = navigator,
                    taskId = args.taskId
                )
            }
            entry<Screen.TaskSearchScreen>(metadata = searchTransitions) {
                TasksSearchScreen(navigator = navigator)
            }
            entry<Screen.NotesScreen> {
                NotesScreen(navigator = navigator)
            }
            entry<Screen.NoteDetailsScreen> { args ->
                NoteDetailsScreen(
                    navigator = navigator,
                    noteId = args.noteId,
                    folderId = args.folderId
                )
            }
            entry<Screen.NoteSearchScreen>(metadata = searchTransitions) {
                NotesSearchScreen(navigator = navigator)
            }
            entry<Screen.DiaryScreen> {
                DiaryScreen(navigator = navigator)
            }
            entry<Screen.DiaryChartScreen> {
                DiaryChartScreen()
            }
            entry<Screen.DiarySearchScreen>(metadata = searchTransitions) {
                DiarySearchScreen(navigator = navigator)
            }
            entry<Screen.DiaryDetailScreen> { args ->
                DiaryEntryDetailsScreen(
                    navigator = navigator,
                    entryId = args.entryId
                )
            }
            entry<Screen.BookmarksScreen> {
                BookmarksScreen(navigator = navigator)
            }
            entry<Screen.BookmarkDetailScreen> { args ->
                BookmarkDetailsScreen(
                    navigator = navigator,
                    bookmarkId = args.bookmarkId
                )
            }
            entry<Screen.BookmarkSearchScreen> {
                BookmarkSearchScreen(navigator = navigator)
            }
            entry<Screen.CalendarScreen> {
                CalendarScreen(navigator = navigator)
            }
            entry<Screen.CalendarEventDetailsScreen> { args ->
                CalendarEventDetailsScreen(
                    navigator = navigator,
                    eventId = args.eventId,
                    initialStartMillis = args.initialStartMillis
                )
            }
            entry<Screen.NoteFolderDetailsScreen> { args ->
                NoteFolderDetailsScreen(
                    navigator = navigator,
                    id = args.folderId
                )
            }
            entry<Screen.ImportExportScreen> {
                ImportExportScreen()
            }
            entry<Screen.IntegrationsScreen> {
                IntegrationsScreen()
            }
            entry<Screen.LocalSyncScreen> { args ->
                LocalSyncScreen(navigator = navigator, pairArgs = args)
            }
            entry<Screen.AssistantScreen> {
                AssistantScreen(navigator = navigator)
            }
        },
        transitionSpec = { navigationTransition() },
        popTransitionSpec = { navigationTransition() },
        predictivePopTransitionSpec = { navigationTransition() },
    )
}
