package com.mhss.app.domain.use_case

import com.mhss.app.domain.repository.DashboardWidgetRepository
import org.koin.core.annotation.Factory

@Factory
class DeleteDashboardWidgetUseCase(
    private val repository: DashboardWidgetRepository
) {
    suspend operator fun invoke(id: String) {
        repository.deleteCustomWidget(id)
    }
}
