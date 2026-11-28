package com.openjarvis.graphify.nodes

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PatternNodeDao {
    @Query("SELECT * FROM pattern_nodes WHERE profileId = :profileId ORDER BY confidence DESC LIMIT :limit")
    suspend fun getTopPatterns(profileId: String, limit: Int): List<PatternNode>
    
    @Query("SELECT * FROM pattern_nodes WHERE sequenceHash = :hash AND profileId = :profileId LIMIT 1")
    suspend fun getByHash(hash: String, profileId: String): PatternNode?
    
    @Query("SELECT * FROM pattern_nodes WHERE profileId = :profileId AND lastSeen > :since AND confidence > :minConfidence ORDER BY confidence DESC")
    fun observeActivePatterns(profileId: String, since: Long, minConfidence: Float = 0.3f): Flow<List<PatternNode>>
    
    @Query("SELECT * FROM pattern_nodes WHERE profileId = :profileId AND lastSeen > :since AND confidence > :minConfidence ORDER BY confidence DESC")
    suspend fun getActivePatterns(profileId: String, since: Long, minConfidence: Float = 0.3f): List<PatternNode>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(patternNode: PatternNode): Long
    
    @Query("UPDATE pattern_nodes SET sequenceString = :sequenceString, occurrenceCount = :occurrenceCount, lastSeen = :lastSeen, confidence = :confidence, timeOfDayMask = :timeOfDayMask, dayOfWeekMask = :dayOfWeekMask WHERE id = :id AND profileId = :profileId")
    suspend fun update(id: Long, profileId: String, sequenceString: String, occurrenceCount: Int, lastSeen: Long, confidence: Float, timeOfDayMask: Int, dayOfWeekMask: Int)
    
    @Query("UPDATE pattern_nodes SET confidence = :confidence, lastSeen = :timestamp WHERE id = :id AND profileId = :profileId")
    suspend fun updateConfidence(id: Long, profileId: String, confidence: Float, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE pattern_nodes SET timeOfDayMask = :timeMask WHERE id = :id AND profileId = :profileId")
    suspend fun updateTimeMask(id: Long, profileId: String, timeMask: Int)
    
    @Query("UPDATE pattern_nodes SET occurrenceCount = occurrenceCount + 1, lastSeen = :timestamp WHERE id = :id AND profileId = :profileId")
    suspend fun incrementOccurrence(id: Long, profileId: String, timestamp: Long = System.currentTimeMillis())
    
    @Query("UPDATE pattern_nodes SET confidence = confidence * :decayFactor WHERE profileId = :profileId AND confidence > 0.1")
    suspend fun decayAll(decayFactor: Float, profileId: String)
    
    @Query("SELECT * FROM pattern_nodes WHERE id = :id AND profileId = :profileId")
    suspend fun getById(id: Long, profileId: String): PatternNode?
}