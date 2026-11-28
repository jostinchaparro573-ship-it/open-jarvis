package com.openjarvis.graphify.nodes

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ContactNodeDao {
    @Query("SELECT * FROM contact_nodes WHERE profileId = :profileId ORDER BY lastContacted DESC LIMIT :limit")
    fun observeRecentContacts(profileId: String, limit: Int): Flow<List<ContactNode>>
    
    @Query("SELECT * FROM contact_nodes WHERE profileId = :profileId ORDER BY lastContacted DESC LIMIT :limit")
    suspend fun getRecentContacts(profileId: String, limit: Int): List<ContactNode>
    
    @Query("SELECT * FROM contact_nodes WHERE profileId = :profileId AND (name LIKE :name OR phoneNumber LIKE :phone) ORDER BY contactCount DESC LIMIT 1")
    suspend fun findByNameOrPhone(name: String, phone: String?, profileId: String): ContactNode?
    
    @Query("SELECT * FROM contact_nodes WHERE profileId = :profileId ORDER BY lastContacted DESC LIMIT 1000")
    suspend fun getAllContacts(profileId: String): List<ContactNode>

    @Query("SELECT * FROM contact_nodes WHERE id = :id AND profileId = :profileId")
    suspend fun getById(id: Long, profileId: String): ContactNode?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(contactNode: ContactNode): Long
    
    @Update
    suspend fun update(contactNode: ContactNode)
    
    @Query("UPDATE contact_nodes SET lastContacted = :timestamp, contactCount = contactCount + 1 WHERE id = :id AND profileId = :profileId")
    suspend fun incrementContact(id: Long, profileId: String, timestamp: Long = System.currentTimeMillis())
}