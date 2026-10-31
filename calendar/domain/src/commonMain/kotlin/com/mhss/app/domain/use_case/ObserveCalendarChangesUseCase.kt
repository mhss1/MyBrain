package com.mhss.app.domain.use_case

import com.mhss.app.domain.repository.CalendarRepository
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Single

@Single
class ObserveCalendarChangesUseCase(
    private val calendarRepository: CalendarRepository
) {
    operator fun invoke(): Flow<Unit> = calendarRepository.observeChanges()
}
