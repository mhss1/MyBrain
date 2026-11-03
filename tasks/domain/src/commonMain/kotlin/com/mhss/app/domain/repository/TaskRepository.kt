package com.mhss.app.domain.repository

import androidx.paging.PagingData
import com.mhss.app.domain.model.Priority
import com.mhss.app.domain.model.Task
import com.mhss.app.domain.model.TaskSummary
import com.mhss.app.preferences.domain.model.SortOrder
import com.mhss.app.preferences.domain.model.SortType
import kotlinx.coroutines.flow.Flow

interface TaskRepository {

    fun getPagedTasks(sortOrder: SortOrder, showCompleted: Boolean): Flow<PagingData<Task>>

    fun searchPagedTasks(query: String): Flow<PagingData<Task>>


    fun getAllTasks(
        sortOrder: SortOrder = SortOrder.DueDate(SortType.ASC),
        showCompleted: Boolean = true
    ): Flow<List<Task>>

    fun getLimitedTasks(sortOrder: SortOrder, showCompleted: Boolean, limit: Int): Flow<List<Task>>

    suspend fun getFullTasksPage(afterId: String, limit: Int): List<Task>

    fun getTaskSummary(createdAfter: Long): Flow<TaskSummary>

    fun getIncompleteTasksDueBetween(start: Long, end: Long, limit: Int): Flow<List<Task>>

    fun countIncompleteTasksDueBetween(start: Long, end: Long): Flow<Int>

    fun countIncompleteTasksByPriority(): Flow<Map<Priority, Int>>

    fun getCompletedTaskDates(since: Long): Flow<List<Long>>

    suspend fun getTaskById(id: String): Task?

    fun observeTaskById(id: String): Flow<Task?>

    suspend fun getTaskByAlarm(alarmId: Int): Task?

    fun searchTasks(title: String): Flow<List<Task>>

    suspend fun upsertTask(task: Task, notifyChange: Boolean = true)

    suspend fun upsertTasks(tasks: List<Task>, notifyChange: Boolean = true)

    suspend fun updateTask(task: Task)

    suspend fun completeTask(id: String, completed: Boolean)

    suspend fun deleteTask(task: Task)

}
