package com.mhss.app.domain.use_case

import com.mhss.app.domain.repository.DashboardWidgetRepository
import org.koin.core.annotation.Factory

@Factory
class UpdateDashboardWidgetVisibilityUseCase(
    private val repository: DashboardWidgetRepository
) {
    suspend operator fun invoke(id: String, visible: Boolean) {
        repository.setVisible(id, visible)
    }
}
