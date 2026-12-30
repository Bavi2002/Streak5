package com.streak5.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface Streak5Dao {

    @Query("SELECT * FROM tasks WHERE isActive = 1 ORDER BY sortOrder ASC, id ASC")
    fun observeActiveTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE isActive = 1 ORDER BY sortOrder ASC, id ASC")
    suspend fun getActiveTasks(): List<TaskEntity>

    @Query("SELECT COUNT(*) FROM tasks WHERE isActive = 1")
    suspend fun countActiveTasks(): Int

    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    suspend fun getTaskById(taskId: Long): TaskEntity?

    @Insert
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query("UPDATE tasks SET title = :title WHERE id = :taskId")
    suspend fun renameTask(taskId: Long, title: String)

    @Query("UPDATE tasks SET sortOrder = :sortOrder WHERE id = :taskId")
    suspend fun updateSortOrder(taskId: Long, sortOrder: Int)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: Long)

    @Query("SELECT * FROM completion_logs")
    fun observeAllCompletions(): Flow<List<CompletionLogEntity>>

    @Query("SELECT * FROM completion_logs")
    suspend fun getAllCompletions(): List<CompletionLogEntity>

    @Query("SELECT * FROM completion_logs WHERE taskId = :taskId AND epochDay = :epochDay LIMIT 1")
    suspend fun getCompletion(taskId: Long, epochDay: Long): CompletionLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompletion(log: CompletionLogEntity)

    @Query("DELETE FROM completion_logs WHERE taskId = :taskId AND epochDay = :epochDay")
    suspend fun deleteCompletion(taskId: Long, epochDay: Long)

    @Transaction
    suspend fun toggleCompletion(taskId: Long, epochDay: Long, nowMillis: Long): Boolean {
        val existing = getCompletion(taskId, epochDay)
        return if (existing == null) {
            insertCompletion(CompletionLogEntity(taskId = taskId, epochDay = epochDay, completedAtMillis = nowMillis))
            true
        } else {
            deleteCompletion(taskId, epochDay)
            false
        }
    }

    @Transaction
    suspend fun markCompleted(taskId: Long, epochDay: Long, nowMillis: Long): Boolean {
        val task = getTaskById(taskId) ?: return false
        if (!task.isActive) return false
        insertCompletion(CompletionLogEntity(taskId = taskId, epochDay = epochDay, completedAtMillis = nowMillis))
        return true
    }

    @Transaction
    suspend fun normalizeAndSwapOrder(orderedIds: List<Long>) {
        orderedIds.forEachIndexed { index, id ->
            updateSortOrder(id, index)
        }
    }
}
