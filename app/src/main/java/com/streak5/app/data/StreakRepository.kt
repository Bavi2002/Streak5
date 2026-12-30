package com.streak5.app.data

import com.streak5.app.domain.TaskSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.time.ZoneId

class StreakRepository(
    private val dao: Streak5Dao
) {
    companion object {
        const val MAX_ACTIVE_TASKS = 5
        const val MAX_TITLE_LENGTH = 30
    }

    val taskSnapshotsFlow: Flow<List<TaskSnapshot>> = combine(
        dao.observeActiveTasks(),
        dao.observeAllCompletions()
    ) { tasks, completions ->
        toSnapshots(tasks, completions)
    }

    suspend fun getActiveSnapshots(): List<TaskSnapshot> {
        val tasks = dao.getActiveTasks()
        val completions = dao.getAllCompletions()
        return toSnapshots(tasks, completions)
    }

    suspend fun getActiveTaskCount(): Int = dao.countActiveTasks()

    suspend fun addTask(rawTitle: String, today: LocalDate = LocalDate.now(ZoneId.systemDefault())): AddTaskResult {
        val title = sanitizeTitle(rawTitle)
        if (title.isEmpty()) return AddTaskResult.BlankTitle
        val existing = dao.getActiveTasks()
        if (existing.size >= MAX_ACTIVE_TASKS) return AddTaskResult.LimitReached
        val nextOrder = existing.size
        val id = dao.insertTask(
            TaskEntity(
                title = title,
                sortOrder = nextOrder,
                createdAtEpochDay = today.toEpochDay(),
                isActive = true
            )
        )
        return AddTaskResult.Added(id)
    }

    suspend fun renameTask(taskId: Long, rawTitle: String): Boolean {
        val title = sanitizeTitle(rawTitle)
        if (title.isEmpty()) return false
        dao.renameTask(taskId, title)
        return true
    }

    suspend fun deleteTask(taskId: Long) {
        dao.deleteTaskById(taskId)
        val remaining = dao.getActiveTasks()
        dao.normalizeAndSwapOrder(remaining.map { it.id })
    }

    suspend fun moveTaskUp(taskId: Long): Boolean {
        val tasks = dao.getActiveTasks().map { it.id }.toMutableList()
        val idx = tasks.indexOf(taskId)
        if (idx <= 0) return false
        val tmp = tasks[idx - 1]
        tasks[idx - 1] = tasks[idx]
        tasks[idx] = tmp
        dao.normalizeAndSwapOrder(tasks)
        return true
    }

    suspend fun moveTaskDown(taskId: Long): Boolean {
        val tasks = dao.getActiveTasks().map { it.id }.toMutableList()
        val idx = tasks.indexOf(taskId)
        if (idx == -1 || idx >= tasks.lastIndex) return false
        val tmp = tasks[idx + 1]
        tasks[idx + 1] = tasks[idx]
        tasks[idx] = tmp
        dao.normalizeAndSwapOrder(tasks)
        return true
    }

    suspend fun toggleCompletion(
        taskId: Long,
        date: LocalDate = LocalDate.now(ZoneId.systemDefault())
    ): Boolean {
        return dao.toggleCompletion(
            taskId = taskId,
            epochDay = date.toEpochDay(),
            nowMillis = System.currentTimeMillis()
        )
    }

    suspend fun markCompleted(
        taskId: Long,
        date: LocalDate = LocalDate.now(ZoneId.systemDefault())
    ): Boolean {
        return dao.markCompleted(
            taskId = taskId,
            epochDay = date.toEpochDay(),
            nowMillis = System.currentTimeMillis()
        )
    }

    private fun sanitizeTitle(raw: String): String {
        return raw.trim()
            .replace(Regex("\\s+"), " ")
            .take(MAX_TITLE_LENGTH)
    }

    private fun toSnapshots(
        tasks: List<TaskEntity>,
        completions: List<CompletionLogEntity>
    ): List<TaskSnapshot> {
        val byTask = completions.groupBy { it.taskId }
            .mapValues { (_, logs) -> logs.map { LocalDate.ofEpochDay(it.epochDay) }.toSet() }
        return tasks.sortedWith(compareBy({ it.sortOrder }, { it.id })).map { task ->
            TaskSnapshot(
                id = task.id,
                title = task.title,
                sortOrder = task.sortOrder,
                createdAt = LocalDate.ofEpochDay(task.createdAtEpochDay),
                isActive = task.isActive,
                completedDays = byTask[task.id].orEmpty()
            )
        }
    }
}

sealed interface AddTaskResult {
    data class Added(val taskId: Long) : AddTaskResult
    data object BlankTitle : AddTaskResult
    data object LimitReached : AddTaskResult
}
