package com.openjarvis.graphify.nodes

import androidx.room.*

@Dao
interface EdgeDao {
    @Query("SELECT * FROM edge_entities WHERE profileId = :profileId AND fromId = :fromId AND fromType = :fromType")
    suspend fun getOutgoingEdges(fromId: Long, fromType: String, profileId: String): List<EdgeEntity>
    
    @Query("SELECT * FROM edge_entities WHERE profileId = :profileId AND toId = :toId AND toType = :toType")
    suspend fun getIncomingEdges(toId: Long, toType: String, profileId: String): List<EdgeEntity>
    
    @Query("SELECT * FROM edge_entities WHERE fromId = :fromId AND fromType = :fromType AND profileId = :profileId AND edgeType = :type")
    suspend fun getEdgesByType(fromId: Long, fromType: String, type: String, profileId: String): List<EdgeEntity>
    
    @Query("""
        SELECT * FROM edge_entities 
        WHERE profileId = :profileId AND fromId IN (SELECT id FROM task_nodes WHERE profileId = :profileId AND timestamp > :since)
        AND (edgeType = :type OR :type = '')
        ORDER BY lastUpdated DESC
        LIMIT :limit
    """)
    suspend fun getRecentEdges(since: Long, type: String, profileId: String, limit: Int = 50): List<EdgeEntity>
    
    @Insert
    suspend fun insert(edge: EdgeEntity): Long
    
    @Query("DELETE FROM edge_entities WHERE id = :id AND profileId = :profileId")
    suspend fun delete(id: Long, profileId: String)
    
    @Query("DELETE FROM edge_entities WHERE profileId = :profileId AND lastUpdated < :cutoff")
    suspend fun deleteOld(cutoff: Long, profileId: String)
}