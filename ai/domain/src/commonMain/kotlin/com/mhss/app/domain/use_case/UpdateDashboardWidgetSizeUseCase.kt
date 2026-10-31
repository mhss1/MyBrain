package com.mhss.app.domain.use_case

import com.mhss.app.domain.model.DashboardWidgetSize
import com.mhss.app.domain.repository.DashboardWidgetRepository
import org.koin.core.annotation.Factory

@Factory
class UpdateDashboardWidgetSizeUseCase(
    private val repository: DashboardWidgetRepository
) {
    suspend operator fun invoke(id: String, size: DashboardWidgetSize) {
        repository.setSize(id, size)
    }
}
