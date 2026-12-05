package com.mhss.app.visualization

sealed interface VisualInteraction {
    data class Navigate(val action: VisualAction) : VisualInteraction
    data class OpenItem(val kind: VisualItemKind, val id: String) : VisualInteraction
    data class CompleteTask(val id: String, val completed: Boolean) : VisualInteraction
}
