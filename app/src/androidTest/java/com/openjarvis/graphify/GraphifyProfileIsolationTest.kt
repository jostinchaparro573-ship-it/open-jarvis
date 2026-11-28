package com.openjarvis.graphify

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.openjarvis.graphify.nodes.ContactNode
import com.openjarvis.graphify.nodes.EdgeEntity
import com.openjarvis.graphify.nodes.ProviderNode
import com.openjarvis.graphify.nodes.TaskNode
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GraphifyProfileIsolationTest {
    private lateinit var db: GraphifyDB

    @Before
    fun createDatabase() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, GraphifyDB::class.java).build()
    }

    @After
    fun closeDatabase() {
        db.close()
    }

    @Test
    fun taskHistoryIsFilteredByProfile() = runBlocking {
        db.taskNodeDao().insert(TaskNode(profileId = "alpha", command = "alpha task", result = "ok"))
        db.taskNodeDao().insert(TaskNode(profileId = "beta", command = "beta task", result = "ok"))

        assertEquals(listOf("alpha task"), db.taskNodeDao().getRecentTasks("alpha", 10).map { it.command })
        assertEquals(listOf("beta task"), db.taskNodeDao().getRecentTasks("beta", 10).map { it.command })
    }

    @Test
    fun contactsAreFilteredByProfile() = runBlocking {
        db.contactNodeDao().insert(ContactNode(profileId = "alpha", name = "Alice"))
        db.contactNodeDao().insert(ContactNode(profileId = "beta", name = "Bob"))

        assertEquals(listOf("Alice"), db.contactNodeDao().getRecentContacts("alpha", 10).map { it.name })
        assertEquals(listOf("Bob"), db.contactNodeDao().getRecentContacts("beta", 10).map { it.name })
    }

    @Test
    fun repositoryRejectsAnEdgeAcrossProfiles() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = GraphifyRepository(context, "alpha", db)
        val alphaTaskId = db.taskNodeDao().insert(
            TaskNode(profileId = "alpha", command = "private task", result = "ok")
        )
        val betaContactId = db.contactNodeDao().insert(
            ContactNode(profileId = "beta", name = "Other profile contact")
        )

        try {
            repository.insertEdge(
                EdgeEntity(
                    fromId = alphaTaskId,
                    fromType = "task",
                    toId = betaContactId,
                    toType = "contact",
                    edgeType = "task_to_contact"
                )
            )
            throw AssertionError("Cross-profile graph edge should be rejected")
        } catch (expected: IllegalArgumentException) {
            assertEquals("Graph edge target is not owned by this profile", expected.message)
        }
    }

    @Test
    fun graphEdgesAreFilteredByProfileAndUpdatesRespectOwnership() = runBlocking {
        val alphaId = db.providerNodeDao().insert(ProviderNode(profileId = "alpha", providerName = "Local"))
        val betaId = db.providerNodeDao().insert(ProviderNode(profileId = "beta", providerName = "Cloud"))
        assertNotEquals(alphaId, betaId)

        db.edgeDao().insert(EdgeEntity(
            profileId = "alpha", fromId = 7, fromType = "TASK",
            toId = alphaId, toType = "PROVIDER", edgeType = "task_to_provider"
        ))
        db.edgeDao().insert(EdgeEntity(
            profileId = "beta", fromId = 7, fromType = "TASK",
            toId = betaId, toType = "PROVIDER", edgeType = "task_to_provider"
        ))

        assertEquals(1, db.edgeDao().getOutgoingEdges(7, "TASK", "alpha").size)
        assertEquals(1, db.edgeDao().getOutgoingEdges(7, "TASK", "beta").size)

        db.providerNodeDao().incrementUse(alphaId, "beta")
        assertEquals(1, db.providerNodeDao().getTopProviders("alpha", 10).single().useCount)
        assertEquals(1, db.providerNodeDao().getTopProviders("beta", 10).single().useCount)
    }
}
