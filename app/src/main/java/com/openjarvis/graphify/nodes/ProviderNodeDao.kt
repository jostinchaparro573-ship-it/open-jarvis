package com.openjarvis.graphify.nodes

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ProviderNodeDao {
    @Query("SELECT * FROM provider_nodes WHERE profileId = :profileId ORDER BY useCount DESC LIMIT :limit")
    fun observeTopProviders(profileId: String, limit: Int): Flow<List<ProviderNode>>
    
    @Query("SELECT * FROM provider_nodes WHERE profileId = :profileId ORDER BY useCount DESC LIMIT :limit")
    suspend fun getTopProviders(profileId: String, limit: Int): List<ProviderNode>
    
    @Query("SELECT * FROM provider_nodes WHERE providerName = :name AND profileId = :profileId LIMIT 1")
    suspend fun getByName(name: String, profileId: String): ProviderNode?
    
    @Query("SELECT * FROM provider_nodes WHERE id = :id AND profileId = :profileId")
    suspend fun getById(id: Long, profileId: String): ProviderNode?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(providerNode: ProviderNode): Long
    
    @Query("UPDATE provider_nodes SET modelName = :modelName, lastUsed = :lastUsed, useCount = :useCount, successCount = :successCount, totalLatencyMs = :totalLatencyMs WHERE id = :id AND profileId = :profileId")
    suspend fun update(id: Long, profileId: String, modelName: String?, lastUsed: Long, useCount: Int, successCount: Int, totalLatencyMs: Long)
    
    @Query("UPDATE provider_nodes SET lastUsed = :timestamp, useCount = useCount + 1 WHERE id = :id AND profileId = :profileId")
    suspend fun incrementUse(id: Long, profileId: String, timestamp: Long = System.currentTimeMillis())
    
    @Query("UPDATE provider_nodes SET successCount = successCount + 1, totalLatencyMs = totalLatencyMs + :latency WHERE id = :id AND profileId = :profileId")
    suspend fun recordSuccess(id: Long, profileId: String, latency: Long)
}