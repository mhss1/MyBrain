package com.mhss.app.presentation.visualization

import com.mhss.app.visualization.Visualization

sealed interface VisualizationEvent {
    data class Load(val visualization: Visualization) : VisualizationEvent
    data object RetryLoading : VisualizationEvent
    data class Pin(val visualization: Visualization) : VisualizationEvent
    data class CompleteTask(val id: String, val completed: Boolean) : VisualizationEvent
}
