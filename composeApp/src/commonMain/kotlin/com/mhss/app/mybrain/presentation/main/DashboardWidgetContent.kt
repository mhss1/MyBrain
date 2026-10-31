package com.mhss.app.mybrain.presentation.main

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.paging.compose.LazyPagingItems
import com.mhss.app.domain.model.DashboardWidget
import com.mhss.app.domain.model.DashboardWidgetKind
import com.mhss.app.domain.model.DashboardWidgetSize
import com.mhss.app.domain.model.Task
import com.mhss.app.presentation.CalendarDashboardWidget
import com.mhss.app.presentation.MoodCircularBar
import com.mhss.app.presentation.TasksDashboardWidget
import com.mhss.app.presentation.visualization.VisualizationCard
import com.mhss.app.presentation.visualization.navigateVisualization
import com.mhss.app.ui.Res
import com.mhss.app.ui.calendar
import com.mhss.app.ui.mood
import com.mhss.app.ui.navigation.Screen
import com.mhss.app.ui.tasks
import com.mhss.app.ui.tasks_summary
import com.mhss.app.ui.visualization_error
import org.jetbrains.compose.resources.stringResource

val DashboardWidget.columnSpan: Int
    get() = when (size) {
        DashboardWidgetSize.Compact -> 1
        DashboardWidgetSize.Wide -> 2
    }

@Composable
fun DashboardWidgetContent(
    widget: DashboardWidget,
    fixedHeight: Dp?,
    dashboardState: DashboardViewModel.UiState,
    dashboardTasks: LazyPagingItems<Task>,
    navController: NavHostController,
    onDashboardEvent: (DashboardEvent) -> Unit
) {
    when (widget.kind) {
        DashboardWidgetKind.Calendar -> CalendarDashboardWidget(
            modifier = Modifier.fillMaxWidth().aspectRatio(1.5f),
            events = dashboardState.dashboardEvents,
            onClick = { navController.navigate(Screen.CalendarScreen) },
            onPermission = { onDashboardEvent(DashboardEvent.ReadPermissionChanged(it)) },
            onAddEventClicked = { navController.navigate(Screen.CalendarEventDetailsScreen()) },
            onEventClicked = { navController.navigate(Screen.CalendarEventDetailsScreen(it.id)) }
        )
        DashboardWidgetKind.Tasks -> TasksDashboardWidget(
            modifier = Modifier.fillMaxWidth().aspectRatio(1.5f),
            tasks = dashboardTasks,
            onCheck = { task, completed -> onDashboardEvent(DashboardEvent.CompleteTask(task, completed)) },
            onTaskClick = { navController.navigate(Screen.TaskDetailScreen(it.id)) },
            onAddClick = { navController.navigate(Screen.TasksScreen(addTask = true)) },
            onClick = { navController.navigate(Screen.TasksScreen()) }
        )
        DashboardWidgetKind.Mood -> MoodCircularBar(
            entries = dashboardState.dashBoardEntries,
            showPercentage = false,
            modifier = Modifier.fillMaxWidth(),
            onClick = { navController.navigate(Screen.DiaryChartScreen) }
        )
        DashboardWidgetKind.Summary -> TasksSummaryCard(
            summary = dashboardState.taskSummary,
            modifier = Modifier.fillMaxWidth()
        )
        DashboardWidgetKind.Custom -> widget.visualization?.let { visualization ->
            VisualizationCard(
                visualization = visualization,
                instanceId = "dashboard-${widget.id}",
                modifier = if (fixedHeight != null) Modifier.height(fixedHeight) else Modifier,
                scrollContent = fixedHeight != null,
                onInteraction = navController::navigateVisualization
            )
        } ?: InvalidWidgetCard()
    }
}

@Composable
fun dashboardWidgetTitle(widget: DashboardWidget): String = when (widget.kind) {
    DashboardWidgetKind.Calendar -> stringResource(Res.string.calendar)
    DashboardWidgetKind.Tasks -> stringResource(Res.string.tasks)
    DashboardWidgetKind.Mood -> stringResource(Res.string.mood)
    DashboardWidgetKind.Summary -> stringResource(Res.string.tasks_summary)
    DashboardWidgetKind.Custom -> widget.visualization?.title ?: stringResource(Res.string.visualization_error)
}

@Composable
private fun InvalidWidgetCard() {
    Card(
        modifier = Modifier.fillMaxWidth().padding(8.dp),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.elevatedCardElevation(8.dp)
    ) {
        Text(
            text = stringResource(Res.string.visualization_error),
            modifier = Modifier.padding(20.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
