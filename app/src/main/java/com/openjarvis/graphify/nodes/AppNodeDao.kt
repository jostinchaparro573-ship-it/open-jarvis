package com.openjarvis.graphify.nodes

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AppNodeDao {
    @Query("SELECT * FROM app_nodes WHERE profileId = :profileId ORDER BY lastUsed DESC LIMIT :limit")
    suspend fun getRecentApps(profileId: String, limit: Int): List<AppNode>
    
    @Query("SELECT * FROM app_nodes WHERE profileId = :profileId ORDER BY useCount DESC LIMIT :limit")
    fun observeMostUsedApps(profileId: String, limit: Int): Flow<List<AppNode>>
    
    @Query("SELECT * FROM app_nodes WHERE profileId = :profileId ORDER BY useCount DESC LIMIT :limit")
    suspend fun getMostUsedApps(profileId: String, limit: Int): List<AppNode>
    
    @Query("SELECT * FROM app_nodes WHERE packageName = :packageName AND profileId = :profileId LIMIT 1")
    suspend fun getByPackage(packageName: String, profileId: String): AppNode?
    
    @Query("SELECT * FROM app_nodes WHERE id = :id AND profileId = :profileId")
    suspend fun getById(id: Long, profileId: String): AppNode?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(appNode: AppNode): Long
    
    @Query("UPDATE app_nodes SET label = :label, lastUsed = :lastUsed, useCount = :useCount WHERE id = :id AND profileId = :profileId")
    suspend fun update(id: Long, profileId: String, label: String, lastUsed: Long, useCount: Int)
    
    @Query("UPDATE app_nodes SET lastUsed = :timestamp, useCount = useCount + 1 WHERE id = :id AND profileId = :profileId")
    suspend fun incrementUse(id: Long, profileId: String, timestamp: Long = System.currentTimeMillis())
}