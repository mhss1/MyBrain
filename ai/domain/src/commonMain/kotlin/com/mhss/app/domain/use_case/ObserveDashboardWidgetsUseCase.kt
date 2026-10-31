package com.mhss.app.domain.use_case

import com.mhss.app.domain.model.DashboardWidget
import com.mhss.app.domain.repository.DashboardWidgetRepository
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Factory

@Factory
class ObserveDashboardWidgetsUseCase(
    private val repository: DashboardWidgetRepository
) {
    operator fun invoke(): Flow<List<DashboardWidget>> = repository.observeWidgets()
}
