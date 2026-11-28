package com.openjarvis.graphify.nodes

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskNodeDao {
    @Query("SELECT * FROM task_nodes WHERE profileId = :profileId ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecentTasks(profileId: String, limit: Int): Flow<List<TaskNode>>
    
    @Query("SELECT * FROM task_nodes WHERE profileId = :profileId ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentTasks(profileId: String, limit: Int): List<TaskNode>
    
    @Query("SELECT * FROM task_nodes WHERE profileId = :profileId AND command LIKE '%' || :command || '%' ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getTasksByCommand(command: String, profileId: String, limit: Int = 10): List<TaskNode>
    
    @Query("SELECT * FROM task_nodes WHERE id = :id AND profileId = :profileId")
    suspend fun getById(id: Long, profileId: String): TaskNode?

    @Insert
    suspend fun insert(taskNode: TaskNode): Long
    
    @Query("DELETE FROM task_nodes WHERE profileId = :profileId AND timestamp < :cutoff")
    suspend fun deleteOld(cutoff: Long, profileId: String)
}