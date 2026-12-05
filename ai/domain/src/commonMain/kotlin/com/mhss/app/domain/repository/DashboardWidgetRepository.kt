package com.mhss.app.domain.repository

import com.mhss.app.domain.model.DashboardWidget
import com.mhss.app.domain.model.DashboardWidgetSize
import com.mhss.app.visualization.Visualization
import kotlinx.coroutines.flow.Flow

interface DashboardWidgetRepository {
    fun observeWidgets(): Flow<List<DashboardWidget>>
    suspend fun addCustomWidget(visualization: Visualization)
    suspend fun setVisible(id: String, visible: Boolean)
    suspend fun setSize(id: String, size: DashboardWidgetSize)
    suspend fun updateOrder(orderedIds: List<String>)
    suspend fun deleteCustomWidget(id: String)
}
