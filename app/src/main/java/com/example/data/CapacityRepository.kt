package com.example.data

import kotlinx.coroutines.flow.Flow

class CapacityRepository(private val database: CapacityDatabase) {

    val taskDao = database.taskDao()
    val dailyCapacityDao = database.dailyCapacityDao()
    val eventDao = database.eventDao()

    // Tasks API
    fun getTasksFlow(): Flow<List<TaskEntity>> = taskDao.getAllTasksFlow()

    suspend fun addTask(title: String) {
        taskDao.insertTask(TaskEntity(title = title, isCompleted = false))
    }

    suspend fun toggleTask(task: TaskEntity) {
        taskDao.updateTask(task.copy(isCompleted = !task.isCompleted))
    }

    suspend fun deleteTask(task: TaskEntity) {
        taskDao.deleteTask(task)
    }

    // Capacity Hours API
    fun getCapacityFlow(dateStr: String): Flow<DailyCapacityEntity?> = 
        dailyCapacityDao.getCapacityForDateFlow(dateStr)

    suspend fun saveCapacityHours(dateStr: String, availableHours: Double, workedHours: Double) {
        val existing = dailyCapacityDao.getCapacityForDate(dateStr)
        val updated = existing?.copy(
            availableHours = availableHours,
            workedHours = workedHours
        ) ?: DailyCapacityEntity(
            dateStr = dateStr,
            availableHours = availableHours,
            workedHours = workedHours
        )
        dailyCapacityDao.insertOrUpdateCapacity(updated)
    }

    // Events API
    fun getEventsFlow(): Flow<List<EventEntity>> = eventDao.getAllEventsFlow()

    suspend fun addEvent(name: String, description: String, reward: Int, learning: Int, networking: Int) {
        eventDao.insertEvent(
            EventEntity(
                name = name,
                description = description,
                reward = reward.coerceIn(1, 10),
                learning = learning.coerceIn(1, 10),
                networking = networking.coerceIn(1, 10)
            )
        )
    }

    suspend fun toggleEventAction(event: EventEntity, skip: Boolean) {
        eventDao.updateEvent(event.copy(isSkipped = skip))
    }

    suspend fun deleteEvent(event: EventEntity) {
        eventDao.deleteEvent(event)
    }
}
