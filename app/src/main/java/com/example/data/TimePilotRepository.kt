package com.example.data

import kotlinx.coroutines.flow.Flow

class TimePilotRepository(private val db: AppDatabase) {
    val allTasksFlow: Flow<List<Task>> = db.taskDao().getAllTasksFlow()
    val allGoalsFlow: Flow<List<Goal>> = db.goalDao().getAllGoalsFlow()
    val allLogsFlow: Flow<List<AgentLogEntry>> = db.agentLogDao().getAllLogsFlow()

    suspend fun getAllTasks(): List<Task> = db.taskDao().getAllTasks()
    suspend fun getTaskById(id: Int): Task? = db.taskDao().getTaskById(id)
    suspend fun insertTask(task: Task): Long = db.taskDao().insertTask(task)
    suspend fun updateTask(task: Task) = db.taskDao().updateTask(task)
    suspend fun deleteTask(task: Task) = db.taskDao().deleteTask(task)
    suspend fun deleteAllTasks() = db.taskDao().deleteAllTasks()

    suspend fun insertGoal(goal: Goal): Long = db.goalDao().insertGoal(goal)
    suspend fun updateGoal(goal: Goal) = db.goalDao().updateGoal(goal)
    suspend fun deleteGoal(goal: Goal) = db.goalDao().deleteGoal(goal)
    suspend fun deleteAllGoals() = db.goalDao().deleteAllGoals()

    suspend fun insertLog(log: AgentLogEntry): Long = db.agentLogDao().insertLog(log)
    suspend fun deleteAllLogs() = db.agentLogDao().deleteAllLogs()
}
