package com.mhss.app.presentation.visualization

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.mhss.app.presentation.visualization.VisualizationViewModel.PinState
import com.mhss.app.presentation.visualization.VisualizationViewModel.VisualDataState
import com.mhss.app.ui.Res
import com.mhss.app.ui.add_to_dashboard
import com.mhss.app.ui.go_to_settings
import com.mhss.app.ui.grant_permission
import com.mhss.app.ui.ic_pin
import com.mhss.app.ui.ic_pin_filled
import com.mhss.app.ui.navigation.Screen
import com.mhss.app.ui.no_read_calendar_permission_message
import com.mhss.app.ui.visualization.VisualizationSurface
import com.mhss.app.ui.visualization_action_error
import com.mhss.app.ui.visualization_load_error
import com.mhss.app.ui.visualization_retry
import com.mhss.app.ui.widget_saved
import com.mhss.app.util.permissions.Permission
import com.mhss.app.util.permissions.rememberPermissionState
import com.mhss.app.visualization.VisualAction
import com.mhss.app.visualization.VisualInteraction
import com.mhss.app.visualization.VisualItemKind
import com.mhss.app.visualization.Visualization
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun VisualizationCard(
    visualization: Visualization,
    instanceId: String,
    modifier: Modifier = Modifier,
    pinnable: Boolean = false,
    scrollContent: Boolean = false,
    onInteraction: (VisualInteraction) -> Unit = {},
    viewModel: VisualizationViewModel = koinViewModel(key = instanceId)
) {
    LaunchedEffect(visualization) { viewModel.onEvent(VisualizationEvent.Load(visualization)) }
    val uiState = viewModel.uiState
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(8.dp),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.elevatedCardElevation(8.dp)
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = visualization.title,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
            )
            val body: @Composable () -> Unit = {
                if (visualization.usesCalendar) {
                    CalendarPermissionGate {
                        VisualizationBody(visualization, viewModel, onInteraction)
                    }
                } else {
                    VisualizationBody(visualization, viewModel, onInteraction)
                }
            }
            if (scrollContent) {
                ScrollableBody(Modifier.weight(1f), body)
            } else {
                body()
            }
            if (pinnable) {
                AddToDashboardButton(
                    pinState = uiState.pinState,
                    onClick = { viewModel.onEvent(VisualizationEvent.Pin(visualization)) }
                )
            }
            AnimatedVisibility(uiState.actionFailed) {
                Text(
                    text = stringResource(Res.string.visualization_action_error),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun ScrollableBody(modifier: Modifier, content: @Composable () -> Unit) {
    val scrollState = rememberScrollState()
    val fadeColor = CardDefaults.cardColors().containerColor
    Box(modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxSize().verticalScroll(scrollState)) { content() }
        AnimatedVisibility(
            visible = scrollState.canScrollForward,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(SCROLL_FADE_HEIGHT.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, fadeColor)))
            )
        }
    }
}

@Composable
private fun AddToDashboardButton(pinState: PinState, onClick: () -> Unit) {
    val pinned = pinState == PinState.Pinned
    Surface(
        onClick = onClick,
        enabled = pinState == PinState.Idle,
        modifier = Modifier.fillMaxWidth(),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary.copy(alpha = if (pinned) 0.08f else 0.14f),
        contentColor = MaterialTheme.colorScheme.primary
    ) {
        Row(
            Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (pinState == PinState.Pinning) {
                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
                Icon(
                    painter = painterResource(if (pinned) Res.drawable.ic_pin_filled else Res.drawable.ic_pin),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = stringResource(if (pinned) Res.string.widget_saved else Res.string.add_to_dashboard),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        }
    }
}

@Composable
private fun VisualizationBody(
    visualization: Visualization,
    viewModel: VisualizationViewModel,
    onInteraction: (VisualInteraction) -> Unit
) {
    val dataState by viewModel.dataState.collectAsStateWithLifecycle()
    Crossfade(dataState is VisualDataState.Failed, label = "visualizationBody") { failed ->
        val state = dataState
        when {
            failed -> VisualizationMessage(
                message = stringResource(Res.string.visualization_load_error),
                action = stringResource(Res.string.visualization_retry),
                onAction = { viewModel.onEvent(VisualizationEvent.RetryLoading) }
            )
            state is VisualDataState.Loading && visualization.hasLiveSources -> VisualizationLoader()
            else -> VisualizationSurface(
                visualization = visualization,
                controls = viewModel.controls,
                data = (state as? VisualDataState.Ready)?.data.orEmpty(),
                onInteraction = { interaction ->
                    if (interaction is VisualInteraction.CompleteTask) {
                        viewModel.onEvent(VisualizationEvent.CompleteTask(interaction.id, interaction.completed))
                    } else {
                        onInteraction(interaction)
                    }
                }
            )
        }
    }
}

@Composable
private fun CalendarPermissionGate(content: @Composable () -> Unit) {
    val permissionState = rememberPermissionState(Permission.READ_CALENDAR)
    if (permissionState.isGranted) {
        content()
    } else {
        VisualizationMessage(
            message = stringResource(Res.string.no_read_calendar_permission_message),
            action = stringResource(
                if (permissionState.shouldShowRationale) Res.string.go_to_settings else Res.string.grant_permission
            ),
            onAction = {
                if (permissionState.shouldShowRationale) permissionState.openAppSettings() else permissionState.launchRequest()
            }
        )
    }
}

@Composable
private fun VisualizationLoader() {
    Box(Modifier.fillMaxWidth().height(96.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 2.5.dp)
    }
}

@Composable
private fun VisualizationMessage(message: String, action: String, onAction: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Surface(
            onClick = onAction,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Text(
                text = action,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
            )
        }
    }
}

fun NavHostController.navigateVisualization(interaction: VisualInteraction) {
    when (interaction) {
        is VisualInteraction.Navigate -> navigate(interaction.action.destination())
        is VisualInteraction.OpenItem -> when (interaction.kind) {
            VisualItemKind.Task -> navigate(Screen.TaskDetailScreen(interaction.id))
            VisualItemKind.Note -> navigate(Screen.NoteDetailsScreen(noteId = interaction.id))
            VisualItemKind.Event -> interaction.id.toLongOrNull()?.let { navigate(Screen.CalendarEventDetailsScreen(it)) }
            VisualItemKind.Bookmark -> navigate(Screen.BookmarkDetailScreen(interaction.id))
        }
        is VisualInteraction.CompleteTask -> Unit
    }
}

private fun VisualAction.destination(): Screen = when (this) {
    VisualAction.OpenTasks -> Screen.TasksScreen()
    VisualAction.AddTask -> Screen.TasksScreen(addTask = true)
    VisualAction.OpenNotes -> Screen.NotesScreen
    VisualAction.AddNote -> Screen.NoteDetailsScreen()
    VisualAction.OpenCalendar -> Screen.CalendarScreen
    VisualAction.AddEvent -> Screen.CalendarEventDetailsScreen()
}

private const val SCROLL_FADE_HEIGHT = 24
