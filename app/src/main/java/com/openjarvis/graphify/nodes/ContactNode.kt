package com.openjarvis.graphify.nodes

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Index
import com.openjarvis.profile.ProfileSession

@Entity(tableName = "contact_nodes", indices = [Index(value = ["profileId", "lastContacted"])])
data class ContactNode(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val profileId: String = ProfileSession.LOCAL_PROFILE_ID,
    val name: String,
    val phoneNumber: String? = null,
    val email: String? = null,
    val lastContacted: Long = System.currentTimeMillis(),
    val contactCount: Int = 1,
    val contactMethod: String? = null
)