package com.mhss.app.domain.use_case

import com.mhss.app.datetime.DateTimeFormatter
import com.mhss.app.datetime.currentLocalDate
import com.mhss.app.datetime.now
import com.mhss.app.domain.LIVE_ITEM_DETAIL_LENGTH
import com.mhss.app.domain.MAX_STREAK_DAYS
import com.mhss.app.domain.MIN_DAY_CHANGE_DELAY_MILLIS
import com.mhss.app.domain.MIN_EVENT_REFRESH_DELAY_MILLIS
import com.mhss.app.domain.model.Bookmark
import com.mhss.app.domain.model.CalendarEvent
import com.mhss.app.domain.model.Mood
import com.mhss.app.domain.model.Note
import com.mhss.app.domain.model.Priority
import com.mhss.app.domain.model.Task
import com.mhss.app.domain.model.effectiveDateRange
import com.mhss.app.domain.model.effectiveEndMillis
import com.mhss.app.domain.repository.BookmarkRepository
import com.mhss.app.domain.repository.CalendarRepository
import com.mhss.app.domain.repository.DiaryRepository
import com.mhss.app.domain.repository.NoteRepository
import com.mhss.app.domain.repository.TaskRepository
import com.mhss.app.preferences.PrefsConstants
import com.mhss.app.preferences.domain.model.SortOrder
import com.mhss.app.preferences.domain.model.SortType
import com.mhss.app.preferences.domain.model.stringSetPreferencesKey
import com.mhss.app.preferences.domain.use_case.GetPreferenceUseCase
import com.mhss.app.visualization.MOOD_DISTRIBUTION_DAYS
import com.mhss.app.visualization.TREND_DAYS
import com.mhss.app.visualization.VisualComponent
import com.mhss.app.visualization.VisualData
import com.mhss.app.visualization.VisualItem
import com.mhss.app.visualization.VisualSource
import com.mhss.app.visualization.Visualization
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.koin.core.annotation.Factory
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

@Factory
class ObserveVisualizationDataUseCase(
    private val tasks: TaskRepository,
    private val notes: NoteRepository,
    private val bookmarks: BookmarkRepository,
    private val calendar: CalendarRepository,
    private val diary: DiaryRepository,
    private val getPreference: GetPreferenceUseCase,
    private val dateTimeFormatter: DateTimeFormatter
) {
    operator fun invoke(visualization: Visualization): Flow<Map<String, VisualData>> {
        val componentsBySource = visualization.components
            .filter { it.source != null }
            .groupBy { checkNotNull(it.source) }
        if (componentsBySource.isEmpty()) return flowOf(emptyMap())

        val sourceFlows = componentsBySource.map { (source, components) ->
            observeSource(source, limit = components.maxOf { it.limit })
                .map { data -> components.associate { it.id to data.limitedTo(it) } }
        }
        return combine(sourceFlows) { results -> results.reduce { all, result -> all + result } }
    }

    private fun observeSource(source: VisualSource, limit: Int): Flow<VisualData> = when (source) {
        VisualSource.Tasks -> tasks
            .getLimitedTasks(SortOrder.DueDate(SortType.ASC), showCompleted = false, limit = limit)
            .map { VisualData(items = it.map { task -> task.toVisualItem() }) }
        VisualSource.TodayTasks -> onEachDay { today ->
            observeTasksDue(today.startMillis(), today.plusDays(1).startMillis(), limit)
        }
        VisualSource.OverdueTasks -> onEachDay { today -> observeTasksDue(Long.MIN_VALUE, today.startMillis(), limit) }
        VisualSource.TaskSummary -> observeTaskSummary()
        VisualSource.TasksByPriority -> tasks.countIncompleteTasksByPriority().map { counts ->
            VisualData(values = Priority.entries.map { (counts[it] ?: 0).toDouble() })
        }
        VisualSource.TaskCompletionTrend -> onEachDay(::observeTaskCompletionTrend)
        VisualSource.Notes -> notes.getRecentNotes(limit).map { items ->
            VisualData(items = items.map { it.toVisualItem() })
        }
        VisualSource.PinnedNotes -> notes
            .getLimitedNotes(SortOrder.DateModified(SortType.DESC), showAllNotes = true, limit = limit)
            .map { items -> VisualData(items = items.filter { it.pinned }.map { it.toVisualItem() }) }
        VisualSource.Bookmarks -> bookmarks.getRecentBookmarks(limit).map { items ->
            VisualData(items = items.map { it.toVisualItem() })
        }
        VisualSource.Events -> onEachDay { observeUpcomingEvents(limit) }
        VisualSource.TodayEvents -> onEachDay { today -> observeTodayEvents(today, limit) }
        VisualSource.NextEvent -> onEachDay { observeUpcomingEvents(limit = 1) }
        VisualSource.EventsThisWeek -> onEachDay(::observeEventsThisWeek)
        VisualSource.MoodTrend -> onEachDay(::observeMoodTrend)
        VisualSource.MoodDistribution -> onEachDay(::observeMoodDistribution)
        VisualSource.DiaryStreak -> onEachDay(::observeDiaryStreak)
    }

    private fun observeTasksDue(start: Long, end: Long, limit: Int): Flow<VisualData> = combine(
        tasks.getIncompleteTasksDueBetween(start, end, limit),
        tasks.countIncompleteTasksDueBetween(start, end)
    ) { items, count ->
        VisualData(items = items.map { it.toVisualItem() }, value = count.toDouble())
    }

    private fun observeTaskSummary() = tasks.getTaskSummary(Long.MIN_VALUE).map { summary ->
        val remaining = (summary.total - summary.completed).coerceAtLeast(0)
        VisualData(
            values = listOf(summary.completed.toDouble(), remaining.toDouble()),
            value = summary.completed.toDouble(),
            max = summary.total.toDouble()
        )
    }

    private fun observeTaskCompletionTrend(today: LocalDate): Flow<VisualData> {
        val days = lastDays(today, TREND_DAYS)
        return tasks.getCompletedTaskDates(days.first().startMillis()).map { dates ->
            val countsByDay = dates.groupingBy { it.toLocalDate() }.eachCount()
            days.toDailySeries { countsByDay[it]?.toDouble() ?: 0.0 }
        }
    }

    private fun observeTodayEvents(today: LocalDate, limit: Int): Flow<VisualData> = observeCalendar { excluded ->
        calendar.getEvents(today.startMillis(), today.plusDays(1).startMillis(), excluded)
    }.map { events ->
        val zone = TimeZone.currentSystemDefault()
        val todayEvents = events.filter { event ->
            val (firstDate, lastDate) = event.effectiveDateRange(zone)
            today >= firstDate && today <= lastDate
        }
        VisualData(items = todayEvents.take(limit).map { it.toVisualItem() }, value = todayEvents.size.toDouble())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeUpcomingEvents(limit: Int): Flow<VisualData> = calendarRefreshes()
        .flatMapLatest { excluded ->
            flow {
                while (true) {
                    val events = calendar.getEvents(excludedCalendars = excluded, limit = limit, endsAfter = now())
                    emit(VisualData(items = events.map { it.toVisualItem() }))
                    val zone = TimeZone.currentSystemDefault()
                    val nextExpiry = events.minOfOrNull { it.effectiveEndMillis(zone) } ?: return@flow
                    delay((nextExpiry - now()).coerceAtLeast(MIN_EVENT_REFRESH_DELAY_MILLIS).milliseconds)
                }
            }
        }

    private fun observeEventsThisWeek(today: LocalDate): Flow<VisualData> {
        val days = nextDays(today, TREND_DAYS)
        return observeCalendar { excluded ->
            calendar.getEvents(days.first().startMillis(), days.last().plusDays(1).startMillis(), excluded)
        }.map { events ->
            val zone = TimeZone.currentSystemDefault()
            val countsByDay = HashMap<LocalDate, Int>(days.size)
            for (event in events) {
                val (firstDate, lastDate) = event.effectiveDateRange(zone)
                for (day in days) {
                    if (day >= firstDate && day <= lastDate) {
                        countsByDay[day] = (countsByDay[day] ?: 0) + 1
                    }
                }
            }
            days.toDailySeries { countsByDay[it]?.toDouble() ?: 0.0 }
        }
    }

    private fun observeMoodTrend(today: LocalDate): Flow<VisualData> {
        val days = lastDays(today, TREND_DAYS)
        return diary.getChartPoints(days.first().startMillis(), today.endMillis()).map { points ->
            val averageByDay = points
                .groupBy { it.createdDate.toLocalDate() }
                .mapValues { (_, dayPoints) -> dayPoints.map { it.mood.value }.average() }
            val loggedDays = days.filter { it in averageByDay }
            loggedDays.toDailySeries { averageByDay.getValue(it) }
        }
    }

    private fun observeMoodDistribution(today: LocalDate): Flow<VisualData> {
        val from = today.minus(MOOD_DISTRIBUTION_DAYS - 1, DateTimeUnit.DAY).startMillis()
        return diary.getChartPoints(from, today.endMillis()).map { points ->
            val countsByMood = points.groupingBy { it.mood }.eachCount()
            VisualData(values = Mood.entries.map { (countsByMood[it] ?: 0).toDouble() })
        }
    }

    private fun observeDiaryStreak(today: LocalDate): Flow<VisualData> {
        val from = today.minus(MAX_STREAK_DAYS, DateTimeUnit.DAY).startMillis()
        return diary.getChartPoints(from, today.endMillis()).map { points ->
            val loggedDays = points.mapTo(HashSet()) { it.createdDate.toLocalDate() }
            var day = if (today in loggedDays) today else today.minus(1, DateTimeUnit.DAY)
            var streak = 0
            while (day in loggedDays) {
                streak++
                day = day.minus(1, DateTimeUnit.DAY)
            }
            VisualData(value = streak.toDouble())
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun <T> onEachDay(observe: (today: LocalDate) -> Flow<T>): Flow<T> = flow {
        while (true) {
            val today = currentLocalDate()
            emit(today)
            delay((today.plusDays(1).startMillis() - now()).coerceAtLeast(MIN_DAY_CHANGE_DELAY_MILLIS).milliseconds)
        }
    }.distinctUntilChanged().flatMapLatest(observe)

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun <T> observeCalendar(load: suspend (excludedCalendars: List<Int>) -> T): Flow<T> =
        calendarRefreshes().mapLatest { excluded -> load(excluded) }

    private fun calendarRefreshes(): Flow<List<Int>> = combine(
        calendar.observeChanges().onStart { emit(Unit) },
        getPreference(stringSetPreferencesKey(PrefsConstants.EXCLUDED_CALENDARS_KEY), emptySet())
    ) { _, excluded -> excluded.mapNotNull(String::toIntOrNull) }

    private fun List<LocalDate>.toDailySeries(valueOf: (LocalDate) -> Double) = VisualData(
        labels = map { dateTimeFormatter.getDisplayName(it.dayOfWeek) },
        values = map(valueOf)
    )

    private fun Task.toVisualItem() = VisualItem(
        id = id,
        title = title,
        detail = dueDate?.let(dateTimeFormatter::formatDateDependingOnDay).orEmpty(),
        checked = isCompleted
    )

    private fun Note.toVisualItem() = VisualItem(id, title, content.take(LIVE_ITEM_DETAIL_LENGTH))

    private fun Bookmark.toVisualItem() = VisualItem(id = id, title = title.ifBlank { url }, detail = url)

    private fun CalendarEvent.toVisualItem(): VisualItem {
        val displayDate = effectiveDateRange(TimeZone.currentSystemDefault()).first
        val detail = listOfNotNull(
            dateTimeFormatter.formatDate(displayDate.startMillis()),
            dateTimeFormatter.formatTime(start).takeUnless { allDay },
            location
        ).filter { it.isNotBlank() }.joinToString(" · ")
        return VisualItem(id.toString(), title, detail)
    }

    private fun VisualData.limitedTo(component: VisualComponent) =
        if (items.size <= component.limit) this else copy(items = items.take(component.limit))

    private fun lastDays(today: LocalDate, count: Int): List<LocalDate> =
        (count - 1 downTo 0).map { today.minus(it, DateTimeUnit.DAY) }

    private fun nextDays(today: LocalDate, count: Int): List<LocalDate> =
        (0 until count).map { today.plusDays(it) }

    private fun LocalDate.plusDays(days: Int) = plus(days, DateTimeUnit.DAY)

    private fun LocalDate.startMillis() = atStartOfDayIn(TimeZone.currentSystemDefault()).toEpochMilliseconds()

    private fun LocalDate.endMillis() = plusDays(1).startMillis() - 1

    private fun Long.toLocalDate() =
        Instant.fromEpochMilliseconds(this).toLocalDateTime(TimeZone.currentSystemDefault()).date
}
