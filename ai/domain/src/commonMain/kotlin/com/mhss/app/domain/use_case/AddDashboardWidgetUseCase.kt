package com.mhss.app.domain.use_case

import com.mhss.app.domain.repository.DashboardWidgetRepository
import com.mhss.app.visualization.Visualization
import org.koin.core.annotation.Factory

@Factory
class AddDashboardWidgetUseCase(
    private val repository: DashboardWidgetRepository
) {
    suspend operator fun invoke(visualization: Visualization) {
        repository.addCustomWidget(visualization)
    }
}
