package com.mhss.app.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable
import kotlin.uuid.Uuid

@Serializable
sealed class Screen : NavKey {
    @Serializable
    data object Main : Screen()

    @Serializable
    data object SpacesScreen : Screen()

    @Serializable
    data object DashboardScreen : Screen()

    @Serializable
    data object SettingsScreen : Screen()

    @Serializable
    data class TasksScreen(
        val addTask: Boolean = false
    ): Screen()

    @Serializable
    data class TaskDetailScreen(
        val taskId: String
    ): Screen()

    @Serializable
    data object TaskSearchScreen : Screen()

    @Serializable
    data object NotesScreen : Screen()

    @Serializable
    data class NoteDetailsScreen(
        val noteId: String? = null,
        val folderId: String? = null,
        val newNoteKey: String? = if (noteId == null) Uuid.random().toString() else null
    ): Screen()

    @Serializable
    data object NoteSearchScreen : Screen()

    @Serializable
    data object DiaryScreen : Screen()

    @Serializable
    data class DiaryDetailScreen(
        val entryId: String? = null,
        val newEntryKey: String? = if (entryId == null) Uuid.random().toString() else null
    ): Screen()

    @Serializable
    data object DiarySearchScreen : Screen()

    @Serializable
    data object DiaryChartScreen : Screen()

    @Serializable
    data object BookmarksScreen : Screen()

    @Serializable
    data class BookmarkDetailScreen(
        val bookmarkId: String? = null,
    ): Screen()

    @Serializable
    data object BookmarkSearchScreen : Screen()

    @Serializable
    data object CalendarScreen : Screen()
    @Serializable
    data class CalendarEventDetailsScreen(
        val eventId: Long? = null,
        val initialStartMillis: Long? = null,
        val newEventKey: String? = if (eventId == null) Uuid.random().toString() else null
    ) : Screen()
    @Serializable
    data class NoteFolderDetailsScreen(
        val folderId: String
    ): Screen()
    @Serializable
    data object ImportExportScreen : Screen()

    @Serializable
    data object IntegrationsScreen : Screen()

    @Serializable
    data class LocalSyncScreen(
        val deviceId: String? = null,
        val ips: String? = null,
        val port: Int? = null,
        val inviteId: String? = null,
        val inviteSecret: String? = null
    ) : Screen()

    @Serializable
    data object AssistantScreen : Screen()
}
