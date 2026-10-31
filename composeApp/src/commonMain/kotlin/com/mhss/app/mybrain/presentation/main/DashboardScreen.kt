package com.mhss.app.mybrain.presentation.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.paging.compose.collectAsLazyPagingItems
import com.mhss.app.domain.model.DashboardWidget
import com.mhss.app.domain.model.DashboardWidgetKind
import com.mhss.app.mybrain.presentation.main.DashboardViewModel.DashboardMode
import com.mhss.app.presentation.visualization.navigateVisualization
import com.mhss.app.ui.Res
import com.mhss.app.ui.components.common.MyBrainAppBar
import com.mhss.app.ui.dashboard
import com.mhss.app.ui.edit_dashboard
import com.mhss.app.ui.empty_dashboard
import com.mhss.app.ui.ic_edit
import com.mhss.app.ui.snackbar.LocalisedSnackbarHost
import com.mhss.app.ui.snackbar.showSnackbar
import com.mhss.app.ui.widget_error
import io.github.fletchmckee.liquid.LiquidState
import io.github.fletchmckee.liquid.liquefiable
import io.github.fletchmckee.liquid.rememberLiquidState
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.ReorderableLazyGridState
import sh.calvin.reorderable.rememberReorderableLazyGridState
import kotlin.math.ceil

@Composable
fun DashboardScreen(
    navController: NavHostController,
    viewModel: DashboardViewModel = koinViewModel(),
    bottomContentPadding: Dp = 0.dp
) {
    val state = viewModel.uiState
    val editing = state.mode == DashboardMode.Edit
    val liquidState = rememberLiquidState()
    val snackbarHostState = remember { SnackbarHostState() }
    val dashboardTasks = viewModel.dashboardTasks.collectAsLazyPagingItems()
    LaunchedEffect(Unit) { viewModel.onEvent(DashboardEvent.InitAll) }
    LaunchedEffect(state.storageError) {
        if (state.storageError) {
            snackbarHostState.showSnackbar(Res.string.widget_error)
            viewModel.onEvent(DashboardEvent.StorageErrorShown)
        }
    }
    Scaffold(
        topBar = {
            MyBrainAppBar(
                title = stringResource(if (editing) Res.string.edit_dashboard else Res.string.dashboard),
                actions = {
                    if (state.mode == DashboardMode.View) {
                        IconButton(onClick = { viewModel.onEvent(DashboardEvent.StartEditing) }) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_edit),
                                contentDescription = stringResource(Res.string.edit_dashboard),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            )
        },
        snackbarHost = {
            Box(Modifier.padding(bottom = bottomContentPadding)) { LocalisedSnackbarHost(snackbarHostState) }
        }
    ) { paddingValues ->
        Box(Modifier.fillMaxSize()) {
            DashboardGrid(
                widgets = state.widgets,
                loaded = state.loaded,
                editing = editing,
                contentPadding = PaddingValues(
                    top = paddingValues.calculateTopPadding(),
                    bottom = bottomContentPadding +
                        if (state.mode == DashboardMode.View) DASHBOARD_BOTTOM_SPACE.dp else DASHBOARD_OVERLAY_SPACE.dp
                ),
                modifier = Modifier.fillMaxSize().liquefiable(liquidState),
                onEvent = viewModel::onEvent
            ) { widget, fixedHeight ->
                DashboardWidgetContent(
                    widget = widget,
                    fixedHeight = fixedHeight,
                    dashboardState = viewModel.uiState,
                    dashboardTasks = dashboardTasks,
                    navController = navController,
                    onDashboardEvent = viewModel::onEvent
                )
            }
            DashboardOverlay(
                viewModel = viewModel,
                liquidState = liquidState,
                navController = navController,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.ime.union(WindowInsets(bottom = bottomContentPadding)))
            )
        }
    }
}

@Composable
private fun DashboardGrid(
    widgets: List<DashboardWidget>,
    loaded: Boolean,
    editing: Boolean,
    contentPadding: PaddingValues,
    onEvent: (DashboardEvent) -> Unit,
    modifier: Modifier = Modifier,
    widgetContent: @Composable (widget: DashboardWidget, fixedHeight: Dp?) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val gridState = rememberLazyGridState()
    val reorderState = rememberReorderableLazyGridState(gridState) { from, to ->
        val fromId = from.key as? String ?: return@rememberReorderableLazyGridState
        val toId = to.key as? String ?: return@rememberReorderableLazyGridState
        onEvent(DashboardEvent.MoveWidget(fromId, toId))
        haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
    }
    val displayedWidgets = remember(widgets, editing) {
        if (editing) widgets else widgets.filter { it.visible }
    }
    BoxWithConstraints(modifier) {
        val columns = ceil(maxWidth / DASHBOARD_MAX_COLUMN_WIDTH.dp).toInt().coerceAtLeast(DASHBOARD_MIN_COLUMNS)
        val fixedWidgetHeight = if (columns > DASHBOARD_MIN_COLUMNS) wideWidgetHeight(maxWidth / columns) else null
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize(),
            state = gridState,
            contentPadding = contentPadding
        ) {
            if (loaded && displayedWidgets.isEmpty()) emptyDashboardItem()
            items(
                items = displayedWidgets,
                key = { it.id },
                span = { GridItemSpan(it.columnSpan.coerceAtMost(maxLineSpan)) }
            ) { widget ->
                DashboardGridItem(
                    widget = widget,
                    editing = editing,
                    reorderState = reorderState,
                    onEvent = onEvent
                ) {
                    widgetContent(widget, fixedWidgetHeight)
                }
            }
        }
    }
}

private fun wideWidgetHeight(columnWidth: Dp): Dp {
    val cardWidth = columnWidth * 2 - DASHBOARD_WIDGET_PADDING.dp * 2
    return cardWidth / DASHBOARD_WIDE_ASPECT_RATIO + DASHBOARD_WIDGET_PADDING.dp * 2
}

@Composable
private fun LazyGridItemScope.DashboardGridItem(
    widget: DashboardWidget,
    editing: Boolean,
    reorderState: ReorderableLazyGridState,
    onEvent: (DashboardEvent) -> Unit,
    widgetContent: @Composable () -> Unit
) {
    ReorderableItem(reorderState, key = widget.id, enabled = editing) { isDragging ->
        if (editing) {
            EditableDashboardWidget(
                title = dashboardWidgetTitle(widget),
                visible = widget.visible,
                deletable = widget.kind == DashboardWidgetKind.Custom,
                size = widget.size,
                isDragging = isDragging,
                onVisibilityChange = { onEvent(DashboardEvent.ToggleVisibility(widget.id, it)) },
                onResize = if (widget.canResize) {
                    { size -> onEvent(DashboardEvent.ResizeWidget(widget.id, size)) }
                } else {
                    null
                },
                onDelete = { onEvent(DashboardEvent.DeleteWidget(widget.id)) },
                onDragStopped = { onEvent(DashboardEvent.SaveOrder) }
            ) {
                widgetContent()
            }
        } else {
            widgetContent()
        }
    }
}

private fun LazyGridScope.emptyDashboardItem() {
    item(key = EMPTY_DASHBOARD_KEY, span = { GridItemSpan(maxLineSpan) }) {
        Text(
            text = stringResource(Res.string.empty_dashboard),
            modifier = Modifier.fillMaxWidth().padding(32.dp),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun DashboardOverlay(
    viewModel: DashboardViewModel,
    liquidState: LiquidState,
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    val state = viewModel.uiState
    val onEvent = viewModel::onEvent
    Box(modifier.fillMaxWidth()) {
        AnimatedVisibility(
            visible = state.mode == DashboardMode.Edit,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 }
        ) {
            DashboardEditToolbar(
                liquidState = liquidState,
                onNewWidget = { onEvent(DashboardEvent.OpenCreator) },
                onDone = { onEvent(DashboardEvent.StopEditing) }
            )
        }
        AnimatedVisibility(
            visible = state.mode == DashboardMode.CreateWidget,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 }
        ) {
            DashboardWidgetCreator(
                state = state.creator,
                aiEnabled = state.aiEnabled,
                liquidState = liquidState,
                onEvent = onEvent,
                onInteraction = navController::navigateVisualization
            )
        }
    }
}

private const val DASHBOARD_MIN_COLUMNS = 2
private const val DASHBOARD_MAX_COLUMN_WIDTH = 225
private const val DASHBOARD_WIDGET_PADDING = 8
private const val DASHBOARD_WIDE_ASPECT_RATIO = 1.5f
private const val DASHBOARD_BOTTOM_SPACE = 24
private const val DASHBOARD_OVERLAY_SPACE = 96
private const val EMPTY_DASHBOARD_KEY = "empty_dashboard"
