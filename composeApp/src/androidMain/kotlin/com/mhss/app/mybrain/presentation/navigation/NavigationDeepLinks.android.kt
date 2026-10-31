package com.mhss.app.mybrain.presentation.navigation

import android.content.Intent
import androidx.navigation3.runtime.deeplink.DeepLinkRequest
import androidx.navigation3.runtime.deeplink.DeepLinkUri
import androidx.navigation3.runtime.deeplink.UriDeepLinkMatcher
import androidx.navigation3.runtime.deeplink.invoke
import com.mhss.app.mybrain.sync.util.SYNC_DEEP_LINK_PATTERN
import com.mhss.app.ui.navigation.Screen
import com.mhss.app.util.Constants

private val deepLinkMatchers: List<UriDeepLinkMatcher<Screen>> = listOf(
    UriDeepLinkMatcher(
        DeepLinkUri(Constants.TASKS_SCREEN_URI),
        Screen.TasksScreen.serializer(),
    ),
    UriDeepLinkMatcher(
        DeepLinkUri("${Constants.TASK_DETAILS_URI}/{${Constants.TASK_ID_ARG}}"),
        Screen.TaskDetailScreen.serializer(),
    ),
    UriDeepLinkMatcher(
        DeepLinkUri(Constants.NOTES_SCREEN_URI),
        Screen.NotesScreen.serializer(),
    ),
    UriDeepLinkMatcher(
        DeepLinkUri(Constants.NOTE_DETAILS_URI),
        Screen.NoteDetailsScreen.serializer(),
    ),
    UriDeepLinkMatcher(
        DeepLinkUri("${Constants.NOTE_DETAILS_URI}/{${Constants.NOTE_ID_ARG}}"),
        Screen.NoteDetailsScreen.serializer(),
    ),
    UriDeepLinkMatcher(
        DeepLinkUri(Constants.CALENDAR_SCREEN_URI),
        Screen.CalendarScreen.serializer(),
    ),
    UriDeepLinkMatcher(
        DeepLinkUri("${Constants.CALENDAR_DETAILS_SCREEN_URI}?${Constants.CALENDAR_EVENT_ID_ARG}={${Constants.CALENDAR_EVENT_ID_ARG}}"),
        Screen.CalendarEventDetailsScreen.serializer(),
    ),
    UriDeepLinkMatcher(
        DeepLinkUri(SYNC_DEEP_LINK_PATTERN),
        Screen.LocalSyncScreen.serializer(),
    ),
)

fun Intent.navigationDestination(): Screen? {
    if (data == null) return null
    val request = DeepLinkRequest(this)
    return deepLinkMatchers.firstNotNullOfOrNull { it.match(request)?.key }
}
