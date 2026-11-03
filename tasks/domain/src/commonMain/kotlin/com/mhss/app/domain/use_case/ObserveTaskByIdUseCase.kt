package com.mhss.app.domain.use_case

import com.mhss.app.domain.model.Task
import com.mhss.app.domain.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import org.koin.core.annotation.Factory

@Factory
class ObserveTaskByIdUseCase(
    private val tasksRepository: TaskRepository
) {
    operator fun invoke(id: String): Flow<Task?> = tasksRepository.observeTaskById(id)
}
