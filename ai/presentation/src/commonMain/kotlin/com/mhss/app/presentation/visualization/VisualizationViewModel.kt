package com.mhss.app.presentation.visualization

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mhss.app.domain.use_case.AddDashboardWidgetUseCase
import com.mhss.app.domain.use_case.GetTaskByIdUseCase
import com.mhss.app.domain.use_case.ObserveVisualizationDataUseCase
import com.mhss.app.domain.use_case.UpdateTaskCompletedUseCase
import com.mhss.app.visualization.VisualData
import com.mhss.app.visualization.Visualization
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.KoinViewModel

@KoinViewModel
class VisualizationViewModel(
    private val observeData: ObserveVisualizationDataUseCase,
    private val addDashboardWidget: AddDashboardWidgetUseCase,
    private val getTask: GetTaskByIdUseCase,
    private val updateTaskCompleted: UpdateTaskCompletedUseCase
) : ViewModel() {

    private val dataRequest = MutableStateFlow<DataRequest?>(null)

    val controls = mutableStateMapOf<String, Double>()

    @OptIn(ExperimentalCoroutinesApi::class)
    val dataState: StateFlow<VisualDataState> = dataRequest
        .filterNotNull()
        .flatMapLatest { observe(it.visualization) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(DATA_STOP_TIMEOUT_MILLIS), VisualDataState.Loading)

    var uiState by mutableStateOf(UiState())
        private set

    fun onEvent(event: VisualizationEvent) {
        when (event) {
            is VisualizationEvent.Load -> load(event.visualization)
            VisualizationEvent.RetryLoading -> dataRequest.update { it?.copy(attempt = it.attempt + 1) }
            is VisualizationEvent.Pin -> pin(event.visualization)
            is VisualizationEvent.CompleteTask -> completeTask(event.id, event.completed)
        }
    }

    private fun load(visualization: Visualization) {
        if (dataRequest.value?.visualization == visualization) return
        controls.clear()
        for (component in visualization.components) {
            if (component.type.isControl) controls[component.id] = component.value
        }
        dataRequest.value = DataRequest(visualization)
    }

    private fun observe(visualization: Visualization): Flow<VisualDataState> = observeData(visualization)
        .map<Map<String, VisualData>, VisualDataState> { VisualDataState.Ready(it) }
        .onStart { emit(VisualDataState.Loading) }
        .catch { emit(VisualDataState.Failed) }

    private fun pin(visualization: Visualization) {
        if (uiState.pinState != PinState.Idle) return
        uiState = uiState.copy(pinState = PinState.Pinning, actionFailed = false)
        viewModelScope.launch {
            val pinned = runAction { addDashboardWidget(visualization) }
            uiState = uiState.copy(pinState = if (pinned) PinState.Pinned else PinState.Idle)
        }
    }

    private fun completeTask(id: String, completed: Boolean) {
        uiState = uiState.copy(actionFailed = false)
        viewModelScope.launch {
            runAction { getTask(id)?.let { updateTaskCompleted(it, completed) } }
        }
    }

    private suspend fun runAction(action: suspend () -> Unit): Boolean = try {
        action()
        true
    } catch (exception: CancellationException) {
        throw exception
    } catch (_: Exception) {
        uiState = uiState.copy(actionFailed = true)
        false
    }

    private data class DataRequest(val visualization: Visualization, val attempt: Int = 0)

    data class UiState(
        val pinState: PinState = PinState.Idle,
        val actionFailed: Boolean = false
    )

    enum class PinState { Idle, Pinning, Pinned }

    sealed interface VisualDataState {
        data object Loading : VisualDataState
        data object Failed : VisualDataState
        data class Ready(val data: Map<String, VisualData>) : VisualDataState
    }

    private companion object {
        const val DATA_STOP_TIMEOUT_MILLIS = 5_000L
    }
}
