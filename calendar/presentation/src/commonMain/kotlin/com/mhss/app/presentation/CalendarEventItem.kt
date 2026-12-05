package com.mhss.app.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mhss.app.datetime.LocalDateTimeFormatter
import com.mhss.app.domain.model.CalendarEvent
import com.mhss.app.ui.Res
import com.mhss.app.ui.all_day
import com.mhss.app.ui.event_time
import com.mhss.app.ui.event_time_at
import com.mhss.app.ui.preview.BasePreview
import org.jetbrains.compose.resources.stringResource

@Composable
fun LazyItemScope.CalendarEventItem(
    event: CalendarEvent,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (CalendarEvent) -> Unit
) {
    Card(
        modifier = modifier
            .animateItem()
            .semantics { this.selected = selected },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.surfaceContainerHighest
        ),
        elevation = CardDefaults.elevatedCardElevation(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(8.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(event.color)),
            )
            Column(
                modifier = Modifier
                    .clickable { onClick(event) }
                    .padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 6.dp)
                    .fillMaxWidth()
            ) {
                Text(
                    event.title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    LocalDateTimeFormatter.current.formatEventStartEnd(
                        start = event.start,
                        end = event.end,
                        allDayString = stringResource(Res.string.all_day),
                        eventTimeAt = stringResource(Res.string.event_time_at),
                        eventTime = stringResource(Res.string.event_time),
                        location = event.location,
                        allDay = event.allDay,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

            }
        }
    }
}

private val calendarEventItemPreviewSample = CalendarEvent(
    title = "Sample Event",
    start = System.currentTimeMillis(),
    end = System.currentTimeMillis() + 60 * 60 * 1000L,
    color = Color.Red.toArgb(),
    location = "Office",
    allDay = false,
    id = 2,
    calendarId = 1
)

@Preview
@Composable
fun CalendarEventItemPreview() {
    BasePreview {
        LazyColumn(
            contentPadding = PaddingValues(8.dp)
        ) {
            item {
                CalendarEventItem(
                    event = calendarEventItemPreviewSample,
                    onClick = {}
                )
            }
        }
    }
}

@Preview
@Composable
fun CalendarEventItemPreviewDark() {
    BasePreview(darkTheme = true) {
        LazyColumn(
            contentPadding = PaddingValues(8.dp)
        ) {
            item {
                CalendarEventItem(
                    event = calendarEventItemPreviewSample,
                    onClick = {}
                )
            }
        }
    }
}
