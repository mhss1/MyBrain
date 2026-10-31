package com.mhss.app.presentation

import com.mhss.app.domain.model.Priority
import com.mhss.app.domain.model.SubTask
import com.mhss.app.domain.model.TaskFrequency

sealed class TaskDetailsEvent {
    data class UpdateTitle(val title: String) : TaskDetailsEvent()
    data class UpdateDescription(val description: String) : TaskDetailsEvent()
    data class UpdatePriority(val priority: Priority) : TaskDetailsEvent()
    data class UpdateCompleted(val completed: Boolean) : TaskDetailsEvent()
    data class UpdateDueDate(val dueDate: Long) : TaskDetailsEvent()
    data class UpdateDueDateEnabled(val enabled: Boolean) : TaskDetailsEvent()
    data class UpdateRecurring(val recurring: Boolean) : TaskDetailsEvent()
    data class UpdateFrequency(val frequency: TaskFrequency) : TaskDetailsEvent()
    data class UpdateFrequencyAmount(val amount: Int) : TaskDetailsEvent()
    data class UpdateSubTasks(val subTasks: List<SubTask>) : TaskDetailsEvent()
    data class DeleteSubTask(val subTask: SubTask) : TaskDetailsEvent()
    data class RestoreSubTask(val subTask: SubTask, val index: Int) : TaskDetailsEvent()
    data object ScreenOnStop : TaskDetailsEvent()
    data object DeleteTask : TaskDetailsEvent()
    data object ErrorDisplayed : TaskDetailsEvent()
}
