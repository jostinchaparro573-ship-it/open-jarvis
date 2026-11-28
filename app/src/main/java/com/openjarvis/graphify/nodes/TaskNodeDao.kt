package com.openjarvis.graphify.nodes

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskNodeDao {
    @Query("SELECT * FROM task_nodes WHERE profileId = :profileId ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecentTasks(profileId: String, limit: Int): Flow<List<TaskNode>>
    
    @Query("SELECT COUNT(*) AS totalTasks, " +
        "COALESCE(SUM(CASE WHEN timestamp > :cutoff THEN 1 ELSE 0 END), 0) AS tasksToday, " +
        "COALESCE(SUM(CASE WHEN result LIKE '%Error%' OR result LIKE '%Failed%' THEN 1 ELSE 0 END), 0) AS failedTasks " +
        "FROM task_nodes WHERE profileId = :profileId")
    suspend fun getTaskStats(profileId: String, cutoff: Long): TaskNodeStats

    @Query("SELECT * FROM task_nodes WHERE profileId = :profileId ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentTasks(profileId: String, limit: Int): List<TaskNode>
    
    @Query("SELECT * FROM task_nodes WHERE profileId = :profileId AND command LIKE '%' || :command || '%' ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getTasksByCommand(command: String, profileId: String, limit: Int = 10): List<TaskNode>
    
    @Query("SELECT * FROM task_nodes WHERE id = :id AND profileId = :profileId")
    suspend fun getById(id: Long, profileId: String): TaskNode?

    @Insert
    suspend fun insert(taskNode: TaskNode): Long

    @Insert
    suspend fun insertAll(taskNodes: List<TaskNode>): List<Long>
    
    @Query("DELETE FROM task_nodes WHERE profileId = :profileId AND timestamp < :cutoff")
    suspend fun deleteOld(cutoff: Long, profileId: String)
}

data class TaskNodeStats(
    val totalTasks: Int,
    val tasksToday: Int,
    val failedTasks: Int
)
