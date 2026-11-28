package com.openjarvis.graphify.nodes

import androidx.room.Entity
import androidx.room.Index
import com.openjarvis.profile.ProfileSession
import androidx.room.PrimaryKey

@Entity(
    tableName = "task_nodes",
    indices = [
        Index(value = ["profileId", "timestamp"]),
        Index(value = ["profileId", "providerUsed"]),
        Index(value = ["profileId", "command"])
    ]
)
data class TaskNode(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val profileId: String = ProfileSession.LOCAL_PROFILE_ID,
    val command: String,
    val result: String,
    val timestamp: Long = System.currentTimeMillis(),
    val providerUsed: String? = null,
    val latencyMs: Long = 0L
)