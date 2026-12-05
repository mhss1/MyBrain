package com.mhss.app.presentation

import com.mhss.app.datetime.LocalDateTimeFormatter

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mhss.app.domain.MONTH_GRID_CELL_COUNT
import com.mhss.app.domain.model.CalendarDay
import com.mhss.app.presentation.model.CalendarMonth
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.datetime.yearMonth

private val ALL_WEEK_DAYS = listOf(
    DayOfWeek.SUNDAY,
    DayOfWeek.MONDAY,
    DayOfWeek.TUESDAY,
    DayOfWeek.WEDNESDAY,
    DayOfWeek.THURSDAY,
    DayOfWeek.FRIDAY,
    DayOfWeek.SATURDAY
)

fun getOrderedWeekDays(firstDayOfWeek: DayOfWeek): List<DayOfWeek> {
    val startIndex = ALL_WEEK_DAYS.indexOf(firstDayOfWeek)
    return if (startIndex <= 0) ALL_WEEK_DAYS
    else ALL_WEEK_DAYS.drop(startIndex) + ALL_WEEK_DAYS.take(startIndex)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MonthlyCalendar(
    modifier: Modifier = Modifier,
    loadedMonths: SnapshotStateMap<Int, CalendarMonth>,
    onLoadMonth: (YearMonth) -> Unit,
    initialMonth: LocalDate,
    selectedDate: LocalDate,
    today: LocalDate,
    firstDayOfWeek: DayOfWeek = DayOfWeek.SUNDAY,
    onDaySelected: (LocalDate) -> Unit,
    onMonthChanged: (LocalDate) -> Unit
) {
    val weekDays = remember(firstDayOfWeek) { getOrderedWeekDays(firstDayOfWeek) }
    val anchorMonth = remember { initialMonth }
    val initialPage = remember(anchorMonth, today) {
        CALENDAR_START_PAGE + ((anchorMonth.year - today.year) * 12 + (anchorMonth.month.number - today.month.number))
    }
    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { CALENDAR_TOTAL_PAGES }
    )
    val scope = rememberCoroutineScope()

    LaunchedEffect(pagerState.settledPage) {
        val offset = pagerState.settledPage - initialPage
        val month = anchorMonth.yearMonth.plus(offset, DateTimeUnit.MONTH)
        onLoadMonth(month)
    }

    LaunchedEffect(pagerState.currentPage) {
        val offset = pagerState.currentPage - initialPage
        val month = anchorMonth.plus(offset, DateTimeUnit.MONTH)
        onMonthChanged(month)
    }

    Column(modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            weekDays.forEach { day ->
                Text(
                    text = LocalDateTimeFormatter.current.getDisplayName(day),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
            }
        }
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
        ) { page ->
            val offset = page - initialPage
            val month = remember(offset) { anchorMonth.yearMonth.plus(offset, DateTimeUnit.MONTH) }

            val monthData = loadedMonths[month.month.number]

            LaunchedEffect(monthData, pagerState.settledPage, selectedDate) {
                val data = monthData ?: return@LaunchedEffect
                if (pagerState.settledPage == page) {
                    if (data.days.any { it.date == selectedDate }) return@LaunchedEffect

                    if (month.month == today.month && month.year == today.year) {
                        data.days.firstOrNull { it.date == today }?.let { onDaySelected(it.date) }
                    } else {
                        data.days.firstOrNull { it.isCurrentMonth }?.let { onDaySelected(it.date) }
                    }
                }
            }

            MonthDaysGrid(
                days = monthData?.days.orEmpty(),
                selectedDate = selectedDate,
                today = today,
                onDaySelected = { day ->
                    onDaySelected(day.date)
                    if (!day.isCurrentMonth) {
                        scope.launch {
                            if (day.date.yearMonth < month) pagerState.animateScrollToPage(page - 1)
                            else pagerState.animateScrollToPage(page + 1)
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun MonthDaysGrid(
    days: List<CalendarDay>,
    selectedDate: LocalDate,
    today: LocalDate,
    onDaySelected: (CalendarDay) -> Unit
) {
    val daysPerWeek = ALL_WEEK_DAYS.size
    Column(Modifier.fillMaxWidth().padding(2.dp)) {
        repeat(MONTH_GRID_CELL_COUNT / daysPerWeek) { row ->
            Row(Modifier.fillMaxWidth()) {
                repeat(daysPerWeek) { column ->
                    val day = days.getOrNull(row * daysPerWeek + column)
                    Box(Modifier.weight(1f)) {
                        if (day == null) {
                            EmptyCalendarDayCell()
                        } else {
                            CalendarDayCell(
                                day = day,
                                isSelected = day.date == selectedDate,
                                isToday = day.date == today,
                                onDaySelected = onDaySelected
                            )
                        }
                    }
                }
            }
        }
    }
}
