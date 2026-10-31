package com.mhss.app.mybrain.presentation.main

import com.mhss.app.domain.model.DashboardWidgetSize
import com.mhss.app.domain.model.Task

sealed interface DashboardEvent {
    data class ReadPermissionChanged(val hasPermission: Boolean) : DashboardEvent
    data class CompleteTask(val task: Task, val isCompleted: Boolean) : DashboardEvent
    data object InitAll : DashboardEvent

    data object StartEditing : DashboardEvent
    data object StopEditing : DashboardEvent
    data class ToggleVisibility(val id: String, val visible: Boolean) : DashboardEvent
    data class ResizeWidget(val id: String, val size: DashboardWidgetSize) : DashboardEvent
    data class MoveWidget(val fromId: String, val toId: String) : DashboardEvent
    data object SaveOrder : DashboardEvent
    data class DeleteWidget(val id: String) : DashboardEvent

    data object OpenCreator : DashboardEvent
    data object CloseCreator : DashboardEvent
    data class PromptChanged(val prompt: String) : DashboardEvent
    data object Generate : DashboardEvent
    data object StopGeneration : DashboardEvent
    data object SaveWidget : DashboardEvent

    data object StorageErrorShown : DashboardEvent
}
