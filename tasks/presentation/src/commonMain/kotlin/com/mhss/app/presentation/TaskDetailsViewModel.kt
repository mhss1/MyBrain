package com.mhss.app.presentation

import androidx.compose.material3.SnackbarHostState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mhss.app.datetime.now
import com.mhss.app.domain.model.SubTask
import com.mhss.app.domain.model.Task
import com.mhss.app.domain.use_case.CanScheduleAlarmsUseCase
import com.mhss.app.domain.use_case.DeleteTaskUseCase
import com.mhss.app.domain.use_case.ObserveTaskByIdUseCase
import com.mhss.app.domain.use_case.UpsertTaskUseCase
import com.mhss.app.ui.Res
import com.mhss.app.ui.error_item_not_found
import com.mhss.app.ui.snackbar.showSnackbar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Named
import org.koin.core.annotation.Provided

@KoinViewModel
class TaskDetailsViewModel(
    private val observeTask: ObserveTaskByIdUseCase,
    private val upsertTask: UpsertTaskUseCase,
    private val deleteTask: DeleteTaskUseCase,
    private val canScheduleAlarms: CanScheduleAlarmsUseCase,
    @Named("applicationScope") private val applicationScope: CoroutineScope,
    @Provided private val taskId: String
) : ViewModel() {

    private val _taskDetailsUiState = MutableStateFlow(TaskDetailsUiState())
    val taskDetailsUiState = _taskDetailsUiState.asStateFlow()

    private var taskLoaded = false
    private var savedTask: Task? = null
    private var autoSaveJob: Job? = null
    private val saveMutex = Mutex()

    init {
        viewModelScope.launch {
            observeTask(taskId).collect { storedTask ->
                saveMutex.withLock { applyStoredTask(storedTask) }
            }
        }
    }

    private fun applyStoredTask(storedTask: Task?) {
        if (!taskLoaded) {
            taskLoaded = true
            loadInitialTask(storedTask)
            return
        }
        val previousTask = savedTask ?: return
        if (storedTask == null) {
            closeDeletedTask()
            return
        }
        applyExternalCompletionChanges(previousTask, storedTask)
    }

    private fun loadInitialTask(task: Task?) {
        if (taskId.isNotBlank() && task == null) {
            viewModelScope.launch {
                taskDetailsUiState.value.snackbarHostState.showSnackbar(Res.string.error_item_not_found)
            }
        }
        savedTask = task
        _taskDetailsUiState.update { it.copy(task = task) }
    }

    private fun closeDeletedTask() {
        autoSaveJob?.cancel()
        savedTask = null
        _taskDetailsUiState.update { it.copy(navigateUp = true) }
    }

    private fun applyExternalCompletionChanges(previousTask: Task, storedTask: Task) {
        if (storedTask.updatedDate < previousTask.updatedDate) return
        val completionStateChanged = storedTask.isCompleted != previousTask.isCompleted ||
                storedTask.dueDate != previousTask.dueDate ||
                storedTask.alarmId != previousTask.alarmId
        if (!completionStateChanged) return

        _taskDetailsUiState.update { state ->
            val currentTask = state.task ?: return@update state
            val completedEditedLocally = currentTask.isCompleted != previousTask.isCompleted
            val dueDateEditedLocally = currentTask.dueDate != previousTask.dueDate
            state.copy(
                task = currentTask.copy(
                    isCompleted = if (completedEditedLocally) currentTask.isCompleted else storedTask.isCompleted,
                    dueDate = if (dueDateEditedLocally) currentTask.dueDate else storedTask.dueDate,
                    alarmId = storedTask.alarmId
                )
            )
        }
        savedTask = previousTask.copy(
            isCompleted = storedTask.isCompleted,
            dueDate = storedTask.dueDate,
            alarmId = storedTask.alarmId
        )
    }

    fun onEvent(event: TaskDetailsEvent) {
        when (event) {
            is TaskDetailsEvent.UpdateTitle -> editTask(TEXT_AUTO_SAVE_DELAY_MILLIS) { copy(title = event.title) }
            is TaskDetailsEvent.UpdateDescription -> editTask(TEXT_AUTO_SAVE_DELAY_MILLIS) { copy(description = event.description) }
            is TaskDetailsEvent.UpdatePriority -> editTask { copy(priority = event.priority) }
            is TaskDetailsEvent.UpdateCompleted -> editTask { copy(isCompleted = event.completed) }
            is TaskDetailsEvent.UpdateDueDate -> editTask { copy(dueDate = event.dueDate) }
            is TaskDetailsEvent.UpdateRecurring -> editTask { copy(recurring = event.recurring) }
            is TaskDetailsEvent.UpdateFrequency -> editTask { copy(frequency = event.frequency) }
            is TaskDetailsEvent.UpdateFrequencyAmount -> editTask { copy(frequencyAmount = event.amount) }
            is TaskDetailsEvent.UpdateSubTasks -> editTask(TEXT_AUTO_SAVE_DELAY_MILLIS) { copy(subTasks = event.subTasks) }
            is TaskDetailsEvent.DeleteSubTask -> editTask { copy(subTasks = subTasks - event.subTask) }
            is TaskDetailsEvent.RestoreSubTask -> editTask { withRestoredSubTask(event.subTask, event.index) }
            is TaskDetailsEvent.UpdateDueDateEnabled -> updateDueDateEnabled(event.enabled)
            TaskDetailsEvent.ScreenOnStop -> applicationScope.launch { saveNow() }
            TaskDetailsEvent.DeleteTask -> deleteCurrentTask()
            TaskDetailsEvent.ErrorDisplayed -> _taskDetailsUiState.update { it.copy(alarmError = false) }
        }
    }

    private fun updateDueDateEnabled(enabled: Boolean) {
        if (enabled && !canScheduleAlarms()) {
            _taskDetailsUiState.update { it.copy(alarmError = true) }
            return
        }
        editTask { copy(dueDate = if (enabled) now() else null) }
    }

    private fun Task.withRestoredSubTask(subTask: SubTask, index: Int): Task {
        if (subTask in subTasks) return this
        val restoredSubTasks = subTasks.toMutableList().apply { add(index.coerceAtMost(size), subTask) }
        return copy(subTasks = restoredSubTasks)
    }

    private fun editTask(
        autoSaveDelayMillis: Long = IMMEDIATE_AUTO_SAVE_DELAY_MILLIS,
        edit: Task.() -> Task
    ) {
        _taskDetailsUiState.update { state ->
            val task = state.task ?: return@update state
            state.copy(task = task.edit())
        }
        scheduleAutoSave(autoSaveDelayMillis)
    }

    private fun scheduleAutoSave(delayMillis: Long) {
        autoSaveJob?.cancel()
        autoSaveJob = applicationScope.launch {
            delay(delayMillis)
            saveMutex.withLock { saveTask() }
        }
    }

    private suspend fun saveNow() {
        autoSaveJob?.cancel()
        saveMutex.withLock { saveTask() }
    }

    private suspend fun saveTask() = withContext(NonCancellable) {
        if (taskDetailsUiState.value.navigateUp) return@withContext
        val editedTask = taskDetailsUiState.value.task ?: return@withContext
        val previousTask = savedTask ?: return@withContext
        if (!taskChanged(previousTask, editedTask)) return@withContext

        val taskToSave = editedTask.copy(
            title = editedTask.title.ifBlank { "Untitled" },
            updatedDate = now()
        )
        val result = upsertTask(task = taskToSave, previousTask = previousTask)
        val storedTask = result.task
        savedTask = storedTask
        _taskDetailsUiState.update { state ->
            state.copy(task = state.task?.withChangesFromSave(taskToSave, storedTask))
        }
    }

    private fun Task.withChangesFromSave(taskToSave: Task, storedTask: Task): Task {
        val recurrenceRolled = storedTask.dueDate != taskToSave.dueDate
        val applySavedDueDate = recurrenceRolled && dueDate == taskToSave.dueDate
        val applySavedCompletion = recurrenceRolled && isCompleted == taskToSave.isCompleted
        return copy(
            alarmId = storedTask.alarmId,
            dueDate = if (applySavedDueDate) storedTask.dueDate else dueDate,
            isCompleted = if (applySavedCompletion) storedTask.isCompleted else isCompleted
        )
    }

    private fun deleteCurrentTask() {
        autoSaveJob?.cancel()
        viewModelScope.launch {
            saveMutex.withLock {
                val task = savedTask ?: return@withLock
                deleteTask(task)
                _taskDetailsUiState.update { it.copy(navigateUp = true) }
            }
        }
    }

    private fun taskChanged(
        task: Task,
        newTask: Task
    ): Boolean {
        return task.title != newTask.title ||
                task.description != newTask.description ||
                task.dueDate != newTask.dueDate ||
                task.isCompleted != newTask.isCompleted ||
                task.priority != newTask.priority ||
                task.subTasks != newTask.subTasks ||
                task.recurring != newTask.recurring ||
                task.frequency != newTask.frequency ||
                task.frequencyAmount != newTask.frequencyAmount
    }

    data class TaskDetailsUiState(
        val task: Task? = null,
        val navigateUp: Boolean = false,
        val alarmError: Boolean = false,
        val snackbarHostState: SnackbarHostState = SnackbarHostState()
    )
}
