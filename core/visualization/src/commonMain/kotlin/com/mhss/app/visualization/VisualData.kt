package com.mhss.app.visualization

data class VisualData(
    val items: List<VisualItem> = emptyList(),
    val labels: List<String> = emptyList(),
    val values: List<Double> = emptyList(),
    val value: Double? = null,
    val max: Double? = null
)
