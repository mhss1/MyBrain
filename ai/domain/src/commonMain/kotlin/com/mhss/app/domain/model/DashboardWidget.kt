package com.mhss.app.domain.model

import com.mhss.app.visualization.Visualization

enum class DashboardWidgetKind(val key: Int, val defaultSize: DashboardWidgetSize) {
    Calendar(0, DashboardWidgetSize.Wide),
    Tasks(1, DashboardWidgetSize.Wide),
    Mood(2, DashboardWidgetSize.Compact),
    Summary(3, DashboardWidgetSize.Compact),
    Custom(4, DashboardWidgetSize.Wide)
}

enum class DashboardWidgetSize { Compact, Wide }

data class DashboardWidget(
    val id: String,
    val kind: DashboardWidgetKind,
    val visualization: Visualization? = null,
    val visible: Boolean = true,
    val size: DashboardWidgetSize = kind.defaultSize
) {
    val canResize: Boolean
        get() = kind == DashboardWidgetKind.Custom && visualization?.supportsCompactSize == true
}
