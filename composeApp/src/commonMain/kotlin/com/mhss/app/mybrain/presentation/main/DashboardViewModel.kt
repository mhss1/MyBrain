package com.mhss.app.mybrain.presentation.main

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.mhss.app.domain.model.DashboardWidget
import com.mhss.app.domain.model.DiaryChartPoint
import com.mhss.app.domain.model.Task
import com.mhss.app.domain.model.TaskSummary
import com.mhss.app.domain.use_case.AddDashboardWidgetUseCase
import com.mhss.app.domain.use_case.CalendarEventsDay
import com.mhss.app.domain.use_case.DeleteDashboardWidgetUseCase
import com.mhss.app.domain.use_case.GenerateVisualizationUseCase
import com.mhss.app.domain.use_case.GetAllEventsUseCase
import com.mhss.app.domain.use_case.GetAllTasksUseCase
import com.mhss.app.domain.use_case.GetDiaryForChartUseCase
import com.mhss.app.domain.use_case.GetTaskSummaryUseCase
import com.mhss.app.domain.use_case.ObserveDashboardWidgetsUseCase
import com.mhss.app.domain.use_case.ReorderDashboardWidgetsUseCase
import com.mhss.app.domain.use_case.UpdateDashboardWidgetSizeUseCase
import com.mhss.app.domain.use_case.UpdateDashboardWidgetVisibilityUseCase
import com.mhss.app.domain.use_case.UpdateTaskCompletedUseCase
import com.mhss.app.preferences.PrefsConstants
import com.mhss.app.preferences.domain.model.AiProvider
import com.mhss.app.preferences.domain.model.SortOrder
import com.mhss.app.preferences.domain.model.SortType
import com.mhss.app.preferences.domain.model.booleanPreferencesKey
import com.mhss.app.preferences.domain.model.intPreferencesKey
import com.mhss.app.preferences.domain.model.stringSetPreferencesKey
import com.mhss.app.preferences.domain.model.toAiProvider
import com.mhss.app.preferences.domain.model.toInt
import com.mhss.app.preferences.domain.model.toSortOrder
import com.mhss.app.preferences.domain.use_case.GetPreferenceUseCase
import com.mhss.app.ui.toIntList
import com.mhss.app.visualization.MAX_TEXT_LENGTH
import com.mhss.app.visualization.Visualization
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class DashboardViewModel(
    private val observeWidgets: ObserveDashboardWidgetsUseCase,
    private val updateVisibility: Lazy<UpdateDashboardWidgetVisibilityUseCase>,
    private val updateSize: Lazy<UpdateDashboardWidgetSizeUseCase>,
    private val reorderWidgets: Lazy<ReorderDashboardWidgetsUseCase>,
    private val deleteWidget: Lazy<DeleteDashboardWidgetUseCase>,
    private val addWidget: Lazy<AddDashboardWidgetUseCase>,
    private val generateVisualization: Lazy<GenerateVisualizationUseCase>,
    private val getPreference: GetPreferenceUseCase,
    private val getAllTasks: Lazy<GetAllTasksUseCase>,
    private val getTaskSummary: Lazy<GetTaskSummaryUseCase>,
    private val getDiaryForChart: Lazy<GetDiaryForChartUseCase>,
    private val completeTask: Lazy<UpdateTaskCompletedUseCase>,
    private val getAllEventsUseCase: Lazy<GetAllEventsUseCase>
) : ViewModel() {

    var uiState by mutableStateOf(UiState())
        private set

    private var generationJob: Job? = null
    private var dashboardDataJob: Job? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    val dashboardTasks: Flow<PagingData<Task>> = combine(
        getPreference(
            intPreferencesKey(PrefsConstants.TASKS_ORDER_KEY),
            SortOrder.DueDate(SortType.ASC).toInt()
        ),
        getPreference(
            booleanPreferencesKey(PrefsConstants.SHOW_COMPLETED_TASKS_KEY),
            false
        )
    ) { order, showCompleted ->
        order.toSortOrder() to showCompleted
    }.flatMapLatest { (sortOrder, showCompleted) ->
        getAllTasks.value.paged(sortOrder, showCompleted)
    }.cachedIn(viewModelScope)

    init {
        viewModelScope.launch {
            observeWidgets()
                .catch { uiState = uiState.copy(loaded = true, storageError = true) }
                .collect { uiState = uiState.copy(widgets = it, loaded = true) }
        }
        viewModelScope.launch {
            getPreference(intPreferencesKey(PrefsConstants.AI_PROVIDER_KEY), AiProvider.None.id).collect {
                uiState = uiState.copy(aiEnabled = it.toAiProvider() != AiProvider.None)
            }
        }
    }

    fun onEvent(event: DashboardEvent) {
        when (event) {
            is DashboardEvent.ReadPermissionChanged -> {
                if (event.hasPermission) getCalendarEvents()
            }
            is DashboardEvent.CompleteTask -> viewModelScope.launch {
                completeTask.value(event.task, event.isCompleted)
            }
            DashboardEvent.InitAll -> collectDashboardData()
            DashboardEvent.StartEditing -> uiState = uiState.copy(mode = DashboardMode.Edit)
            DashboardEvent.StopEditing -> uiState = uiState.copy(mode = DashboardMode.View)
            is DashboardEvent.ToggleVisibility -> launchStorageAction { updateVisibility.value(event.id, event.visible) }
            is DashboardEvent.ResizeWidget -> launchStorageAction { updateSize.value(event.id, event.size) }
            is DashboardEvent.MoveWidget -> moveWidget(event.fromId, event.toId)
            DashboardEvent.SaveOrder -> saveOrder()
            is DashboardEvent.DeleteWidget -> launchStorageAction { deleteWidget.value(event.id) }

            DashboardEvent.OpenCreator -> uiState = uiState.copy(
                mode = DashboardMode.CreateWidget,
                creator = WidgetCreatorState()
            )
            DashboardEvent.CloseCreator -> closeCreator()
            is DashboardEvent.PromptChanged -> if (!uiState.creator.isBusy) {
                updateCreator { copy(prompt = event.prompt.take(MAX_TEXT_LENGTH)) }
            }
            DashboardEvent.Generate -> generate()
            DashboardEvent.StopGeneration -> {
                generationJob?.cancel()
                updateCreator { copy(generating = false) }
            }
            DashboardEvent.SaveWidget -> saveWidget()

            DashboardEvent.StorageErrorShown -> uiState = uiState.copy(storageError = false)
        }
    }

    private fun getCalendarEvents() = viewModelScope.launch {
        val excluded = getPreference(
            stringSetPreferencesKey(PrefsConstants.EXCLUDED_CALENDARS_KEY),
            emptySet()
        ).first()
        val events = getAllEventsUseCase.value(excluded.toIntList())
        uiState = uiState.copy(dashboardEvents = events.eventDays)
    }

    private fun collectDashboardData() {
        if (dashboardDataJob?.isActive == true) return
        dashboardDataJob = viewModelScope.launch {
            combine(
                getTaskSummary.value(),
                getDiaryForChart.value(Long.MIN_VALUE, Long.MAX_VALUE)
            ) { summary, entries ->
                uiState = uiState.copy(
                    dashBoardEntries = entries,
                    taskSummary = summary
                )
            }.collect()
        }
    }

    private fun moveWidget(fromId: String, toId: String) {
        val widgets = uiState.widgets
        val fromIndex = widgets.indexOfFirst { it.id == fromId }
        val toIndex = widgets.indexOfFirst { it.id == toId }
        if (fromIndex < 0 || toIndex < 0) return
        uiState = uiState.copy(widgets = widgets.toMutableList().apply { add(toIndex, removeAt(fromIndex)) })
    }

    private fun saveOrder() {
        val orderedIds = uiState.widgets.map { it.id }
        launchStorageAction { reorderWidgets.value(orderedIds) }
    }

    private fun closeCreator() {
        if (uiState.creator.saving) return
        generationJob?.cancel()
        uiState = uiState.copy(mode = DashboardMode.View, creator = WidgetCreatorState())
    }

    private fun generate() {
        val creator = uiState.creator
        if (!uiState.aiEnabled || creator.prompt.isBlank() || creator.isBusy) return
        updateCreator { copy(generating = true, submitted = true, generationFailed = false) }
        generationJob = viewModelScope.launch {
            val preview = try {
                generateVisualization.value(creator.prompt.trim())
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                null
            }
            updateCreator {
                copy(generating = false, preview = preview ?: this.preview, generationFailed = preview == null)
            }
        }
    }

    private fun saveWidget() {
        val preview = uiState.creator.preview ?: return
        if (uiState.creator.isBusy) return
        updateCreator { copy(saving = true) }
        viewModelScope.launch {
            val saved = runStorageAction { addWidget.value(preview) }
            uiState = if (saved) {
                uiState.copy(mode = DashboardMode.View, creator = WidgetCreatorState())
            } else {
                uiState.copy(creator = uiState.creator.copy(saving = false))
            }
        }
    }

    private fun updateCreator(update: WidgetCreatorState.() -> WidgetCreatorState) {
        uiState = uiState.copy(creator = uiState.creator.update())
    }

    private fun launchStorageAction(action: suspend () -> Unit) {
        viewModelScope.launch { runStorageAction(action) }
    }

    private suspend fun runStorageAction(action: suspend () -> Unit): Boolean = try {
        action()
        true
    } catch (exception: CancellationException) {
        throw exception
    } catch (_: Exception) {
        uiState = uiState.copy(storageError = true)
        false
    }

    enum class DashboardMode { View, Edit, CreateWidget }

    data class WidgetCreatorState(
        val prompt: String = "",
        val generating: Boolean = false,
        val saving: Boolean = false,
        val submitted: Boolean = false,
        val generationFailed: Boolean = false,
        val preview: Visualization? = null
    ) {
        val isBusy: Boolean
            get() = generating || saving
    }

    data class UiState(
        val dashboardEvents: List<CalendarEventsDay> = emptyList(),
        val taskSummary: TaskSummary = TaskSummary(0, 0),
        val dashBoardEntries: List<DiaryChartPoint> = emptyList(),
        val widgets: List<DashboardWidget> = emptyList(),
        val loaded: Boolean = false,
        val mode: DashboardMode = DashboardMode.View,
        val creator: WidgetCreatorState = WidgetCreatorState(),
        val aiEnabled: Boolean = false,
        val storageError: Boolean = false
    )
}
