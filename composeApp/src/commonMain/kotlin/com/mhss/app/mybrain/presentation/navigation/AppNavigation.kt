package com.mhss.app.mybrain.presentation.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.mhss.app.ui.Res
import com.mhss.app.ui.navigation.Screen
import com.mhss.app.ui.navigation.rememberNavigator
import com.mhss.app.ui.select_diary_entry_to_open
import com.mhss.app.ui.select_event_to_open
import com.mhss.app.ui.select_note_to_open
import com.mhss.app.ui.select_task_to_open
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
    val listDetailStrategy = rememberListDetailStrategy()
    val openNote = navigator.backStack.lastOrNull() as? Screen.NoteDetailsScreen
    var noteSelection by remember { mutableStateOf<OpenNoteSelection?>(null) }
    LaunchedEffect(openNote) {
        if (noteSelection?.route != openNote) noteSelection = null
    }
    val selectedNoteId = {
        val currentNote = navigator.backStack.lastOrNull() as? Screen.NoteDetailsScreen
        val selection = noteSelection?.takeIf { it.route == currentNote }
        if (selection != null) selection.currentNoteId() else currentNote?.noteId
    }
    NavDisplay(
        backStack = navigator.backStack,
        onBack = navigator::goBack,
        sceneStrategies = listOf(listDetailStrategy),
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
            entry<Screen.TasksScreen>(metadata = listPane(Res.string.select_task_to_open)) { args ->
                val openTask = navigator.backStack.lastOrNull() as? Screen.TaskDetailScreen
                TasksScreen(
                    navigator = navigator,
                    addTask = args.addTask,
                    selectedTaskId = openTask?.taskId
                )
            }
            entry<Screen.TaskDetailScreen>(metadata = detailPane()) { args ->
                TaskDetailScreen(
                    navigator = navigator,
                    taskId = args.taskId,
                    showBackButton = !isShownInPanes()
                )
            }
            entry<Screen.TaskSearchScreen>(metadata = searchTransitions) {
                TasksSearchScreen(navigator = navigator)
            }
            entry<Screen.NotesScreen>(metadata = listPane(Res.string.select_note_to_open)) {
                NotesScreen(
                    navigator = navigator,
                    selectedNoteId = selectedNoteId
                )
            }
            entry<Screen.NoteDetailsScreen>(metadata = detailPane()) { args ->
                var savedNoteId by rememberSaveable { mutableStateOf(args.noteId) }
                NoteDetailsScreen(
                    navigator = navigator,
                    noteId = savedNoteId,
                    folderId = args.folderId,
                    showBackButton = !isShownInPanes(),
                    onCurrentNoteIdAvailable = { currentNoteId ->
                        val noteId = currentNoteId()
                        if (noteId != null) savedNoteId = noteId
                        if (navigator.backStack.lastOrNull() == args) {
                            noteSelection = OpenNoteSelection(
                                route = args,
                                currentNoteId = currentNoteId,
                                reportedNoteId = noteId
                            )
                        }
                    }
                )
            }
            entry<Screen.NoteSearchScreen>(metadata = searchTransitions) {
                NotesSearchScreen(navigator = navigator)
            }
            entry<Screen.DiaryScreen>(metadata = listPane(Res.string.select_diary_entry_to_open)) {
                val openEntry = navigator.backStack.lastOrNull() as? Screen.DiaryDetailScreen
                DiaryScreen(
                    navigator = navigator,
                    selectedEntryId = openEntry?.entryId ?: openEntry?.newEntryKey
                )
            }
            entry<Screen.DiaryChartScreen> {
                DiaryChartScreen()
            }
            entry<Screen.DiarySearchScreen>(metadata = searchTransitions) {
                DiarySearchScreen(navigator = navigator)
            }
            entry<Screen.DiaryDetailScreen>(metadata = detailPane()) { args ->
                DiaryEntryDetailsScreen(
                    navigator = navigator,
                    entryId = args.entryId,
                    newEntryKey = args.newEntryKey,
                    showBackButton = !isShownInPanes()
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
            entry<Screen.CalendarScreen>(metadata = listPane(Res.string.select_event_to_open)) {
                val openEvent = navigator.backStack.lastOrNull() as? Screen.CalendarEventDetailsScreen
                CalendarScreen(
                    navigator = navigator,
                    selectedEventId = openEvent?.eventId
                )
            }
            entry<Screen.CalendarEventDetailsScreen>(metadata = detailPane()) { args ->
                CalendarEventDetailsScreen(
                    navigator = navigator,
                    eventId = args.eventId,
                    initialStartMillis = args.initialStartMillis,
                    showBackButton = !isShownInPanes(),
                    onNavigateUp = {
                        if (navigator.backStack.lastOrNull() == args) navigator.goBack()
                    }
                )
            }
            entry<Screen.NoteFolderDetailsScreen>(metadata = listPane(Res.string.select_note_to_open)) { args ->
                NoteFolderDetailsScreen(
                    navigator = navigator,
                    id = args.folderId,
                    selectedNoteId = selectedNoteId,
                    isNoteOpen = openNote != null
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

private data class OpenNoteSelection(
    val route: Screen.NoteDetailsScreen,
    val currentNoteId: () -> String?,
    val reportedNoteId: String?
)
