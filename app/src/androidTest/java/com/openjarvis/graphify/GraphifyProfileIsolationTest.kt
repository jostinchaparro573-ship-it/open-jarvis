package com.openjarvis.graphify

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.sqlite.db.SupportSQLiteDatabase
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
import org.junit.Assert.assertTrue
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
    fun v3MigrationPreservesRowsAndAssignsLegacyProfile() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "graphify-v3-migration-test.db"
        context.deleteDatabase(name)
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(name)
                .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE app_nodes (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, packageName TEXT NOT NULL, label TEXT NOT NULL, lastUsed INTEGER NOT NULL, useCount INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE task_nodes (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, command TEXT NOT NULL, result TEXT NOT NULL, timestamp INTEGER NOT NULL, providerUsed TEXT, latencyMs INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE contact_nodes (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, phoneNumber TEXT, email TEXT, lastContacted INTEGER NOT NULL, contactCount INTEGER NOT NULL, contactMethod TEXT)")
                        db.execSQL("CREATE TABLE pattern_nodes (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, sequenceHash TEXT NOT NULL, sequenceString TEXT NOT NULL, occurrenceCount INTEGER NOT NULL, lastSeen INTEGER NOT NULL, confidence REAL NOT NULL, timeOfDayMask INTEGER NOT NULL, dayOfWeekMask INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE provider_nodes (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, providerName TEXT NOT NULL, modelName TEXT, lastUsed INTEGER NOT NULL, useCount INTEGER NOT NULL, successCount INTEGER NOT NULL, totalLatencyMs INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE edge_entities (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, fromId INTEGER NOT NULL, fromType TEXT NOT NULL, toId INTEGER NOT NULL, toType TEXT NOT NULL, edgeType TEXT NOT NULL, weight REAL NOT NULL, lastUpdated INTEGER NOT NULL)")
                        db.execSQL("CREATE INDEX index_task_nodes_timestamp ON task_nodes(timestamp)")
                        db.execSQL("CREATE INDEX index_task_nodes_providerUsed ON task_nodes(providerUsed)")
                        db.execSQL("CREATE INDEX index_task_nodes_command ON task_nodes(command)")
                        db.execSQL("CREATE INDEX index_edge_entities_fromId_fromType ON edge_entities(fromId, fromType)")
                        db.execSQL("CREATE INDEX index_edge_entities_toId_toType ON edge_entities(toId, toType)")
                        db.execSQL("CREATE INDEX index_edge_entities_edgeType ON edge_entities(edgeType)")
                        db.execSQL("INSERT INTO task_nodes(command,result,timestamp,providerUsed,latencyMs) VALUES('historic task','kept',123,'local',5)")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val db = helper.writableDatabase
        try {
            GraphifyDB.MIGRATION_3_4.migrate(db)
            db.query("SELECT profileId, command, result FROM task_nodes WHERE id = 1").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("legacy-local", cursor.getString(0))
                assertEquals("historic task", cursor.getString(1))
                assertEquals("kept", cursor.getString(2))
            }
            db.query("SELECT COUNT(*) FROM edge_entities WHERE profileId = 'legacy-local'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(0, cursor.getInt(0))
            }
            db.query("SELECT COUNT(*) FROM sqlite_master WHERE type='index' AND name='index_task_nodes_profileId_timestamp'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(1, cursor.getInt(0))
            }
        } finally {
            helper.close()
            context.deleteDatabase(name)
        }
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
