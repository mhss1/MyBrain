package com.mhss.app.presentation

import com.mhss.app.datetime.LocalDateTimeFormatter

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import com.mhss.app.domain.model.CalendarDay
import com.mhss.app.domain.model.CalendarEvent
import com.mhss.app.ui.Res
import com.mhss.app.ui.no_events


@Composable
fun DayEventsList(
    modifier: Modifier = Modifier,
    state: LazyListState,
    selectedDate: CalendarDay,
    selectedEventId: Long? = null,
    header: @Composable () -> Unit,
    onEventClick: (CalendarEvent) -> Unit
) {
    LazyColumn(
        modifier = modifier,
        state = state,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { header() }
        item {
            AnimatedContent(
                targetState = selectedDate.date,
                transitionSpec = {
                    if (targetState < initialState) {
                        slideInHorizontally { -it } + fadeIn() togetherWith slideOutHorizontally { it } + fadeOut()
                    } else {
                        slideInHorizontally { it } + fadeIn() togetherWith slideOutHorizontally { -it } + fadeOut()
                    }
                }
            ) { date ->
                Text(
                    text = LocalDateTimeFormatter.current.formatEventsDayName(date),
                    style = MaterialTheme.typography.headlineSmall
                )
            }
        }
        if (selectedDate.events.isEmpty()) {
            item {
                Text(
                    text = stringResource(Res.string.no_events),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(
                items = selectedDate.events,
                key = { it.id }
            ) { event ->
                CalendarEventItem(
                    event = event,
                    selected = event.id == selectedEventId,
                    onClick = onEventClick
                )
            }
        }
    }
}
