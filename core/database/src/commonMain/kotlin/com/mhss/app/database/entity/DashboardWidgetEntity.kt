package com.mhss.app.database.entity

import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "dashboard_widgets")
data class DashboardWidgetEntity(
    @PrimaryKey val id: String,
    val kind: Int,
    val position: Int,
    val visible: Boolean = true,
    val size: String,
    val definition: String? = null
)
