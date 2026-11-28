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
import com.openjarvis.intelligence.AppIntelligenceEntity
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
                        db.execSQL("CREATE TABLE app_intelligence (packageName TEXT PRIMARY KEY NOT NULL, appName TEXT NOT NULL, category TEXT NOT NULL, capabilities TEXT NOT NULL, trustScore REAL NOT NULL, lastAnalyzed INTEGER NOT NULL, isAIApp INTEGER NOT NULL, aiMeta TEXT)")
                        db.execSQL("CREATE INDEX index_app_nodes_lastUsed ON app_nodes(lastUsed)")
                        db.execSQL("CREATE INDEX index_contact_nodes_lastContacted ON contact_nodes(lastContacted)")
                        db.execSQL("CREATE INDEX index_pattern_nodes_lastSeen ON pattern_nodes(lastSeen)")
                        db.execSQL("CREATE INDEX index_provider_nodes_lastUsed ON provider_nodes(lastUsed)")
                        db.execSQL("CREATE INDEX index_app_intel_category ON app_intelligence(category)")
                        db.execSQL("CREATE INDEX index_app_intel_ai ON app_intelligence(isAIApp)")
                        db.execSQL("CREATE INDEX index_task_nodes_timestamp ON task_nodes(timestamp)")
                        db.execSQL("CREATE INDEX index_task_nodes_providerUsed ON task_nodes(providerUsed)")
                        db.execSQL("CREATE INDEX index_task_nodes_command ON task_nodes(command)")
                        db.execSQL("CREATE INDEX index_edge_entities_fromId_fromType ON edge_entities(fromId, fromType)")
                        db.execSQL("CREATE INDEX index_edge_entities_toId_toType ON edge_entities(toId, toType)")
                        db.execSQL("CREATE INDEX index_edge_entities_edgeType ON edge_entities(edgeType)")
                        db.execSQL("INSERT INTO task_nodes(command,result,timestamp,providerUsed,latencyMs) VALUES('historic task','kept',123,'local',5)")
                        db.execSQL("INSERT INTO app_nodes(packageName,label,lastUsed,useCount) VALUES('test.pkg','Test',1,1)")
                        db.execSQL("INSERT INTO contact_nodes(name,lastContacted,contactCount) VALUES('Legacy Contact',1,1)")
                        db.execSQL("INSERT INTO pattern_nodes(sequenceHash,sequenceString,occurrenceCount,lastSeen,confidence,timeOfDayMask,dayOfWeekMask) VALUES('hash','legacy pattern',1,1,0.5,0,0)")
                        db.execSQL("INSERT INTO provider_nodes(providerName,lastUsed,useCount,successCount,totalLatencyMs) VALUES('legacy provider',1,1,1,0)")
                        db.execSQL("INSERT INTO edge_entities(fromId,fromType,toId,toType,edgeType,weight,lastUpdated) VALUES(1,'TASK',1,'APP','legacy',1.0,1)")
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
                assertEquals(1, cursor.getInt(0))
            }
            db.query("SELECT COUNT(*) FROM sqlite_master WHERE type='index' AND name='index_task_nodes_profileId_timestamp'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(1, cursor.getInt(0))
            }
            val tables = listOf("app_nodes", "task_nodes", "contact_nodes", "pattern_nodes", "provider_nodes", "edge_entities")
            for (table in tables) {
                db.query("SELECT COUNT(*) FROM $table WHERE profileId = 'legacy-local'").use { cursor ->
                    assertTrue("Expected migrated row in $table", cursor.moveToFirst())
                    assertEquals("Migration must preserve existing rows in $table", 1, cursor.getInt(0))
                }
            }
            val expectedIndexes = listOf(
                "index_app_nodes_profileId_lastUsed",
                "index_task_nodes_profileId_timestamp",
                "index_task_nodes_profileId_providerUsed",
                "index_task_nodes_profileId_command",
                "index_contact_nodes_profileId_lastContacted",
                "index_pattern_nodes_profileId_lastSeen",
                "index_provider_nodes_profileId_lastUsed",
                "index_edge_entities_profileId_fromId_fromType",
                "index_edge_entities_profileId_toId_toType",
                "index_edge_entities_profileId_edgeType"
            )
            for (index in expectedIndexes) {
                db.query("SELECT COUNT(*) FROM sqlite_master WHERE type='index' AND name=?", arrayOf(index)).use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals("Missing migrated index $index", 1, cursor.getInt(0))
                }
            }

            // Mark the manually migrated fixture as v4, then let Room validate
            // the complete entity/index schema and execute real DAO queries.
            db.version = 4
            helper.close()
            val roomDb = Room.databaseBuilder(context, GraphifyDB::class.java, name).build()
            try {
                assertEquals(
                    listOf("historic task"),
                    roomDb.taskNodeDao().getRecentTasks("legacy-local", 10).map { it.command }
                )
                assertEquals(
                    listOf("Legacy Contact"),
                    roomDb.contactNodeDao().getRecentContacts("legacy-local", 10).map { it.name }
                )
            } finally {
                roomDb.close()
            }
        } finally {
            helper.close()
            context.deleteDatabase(name)
        }
    }

    @Test
    fun appCapabilityLookupMatchesWholeTokensOnly() = runBlocking {
        db.appIntelligenceDao().insertAll(
            listOf(
                AppIntelligenceEntity(
                    packageName = "com.test.reasoning",
                    appName = "Reasoning app",
                    category = "PRODUCTIVITY",
                    capabilities = "AI_REASONING"
                ),
                AppIntelligenceEntity(
                    packageName = "com.test.search",
                    appName = "Search app",
                    category = "UTILITIES",
                    capabilities = "SEARCH"
                )
            )
        )

        assertEquals(
            listOf("com.test.reasoning"),
            db.appIntelligenceDao().getByCapability("AI_REASONING").map { it.packageName }
        )
        // A substring is not a capability token and must not match AI_REASONING.
        assertTrue(db.appIntelligenceDao().getByCapability("AI").isEmpty())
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
        assertTrue(db.edgeDao().getOutgoingEdges(alphaTaskId, "task", "alpha").isEmpty())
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
    @Test
    fun taskStatsAggregateFullProfileHistoryBeyondRecentLimit() = runBlocking {
        val now = System.currentTimeMillis()
        val rows = (0 until 1005).map { index ->
            TaskNode(
                profileId = if (index == 1004) "beta" else "alpha",
                command = "task $index",
                result = when (index) {
                    0 -> "Error: old failure"
                    1 -> "Failed: old failure"
                    else -> "ok"
                },
                timestamp = if (index < 2) 1L else now
            )
        }
        db.taskNodeDao().insertAll(rows)

        val stats = db.taskNodeDao().getTaskStats("alpha", now - 24 * 60 * 60 * 1000)
        assertEquals(1004, stats.totalTasks)
        assertEquals(1002, stats.tasksToday)
        assertEquals(2, stats.failedTasks)

        val repository = GraphifyRepository(
            InstrumentationRegistry.getInstrumentation().targetContext,
            "alpha",
            db
        )
        val repositoryStats = repository.getTaskStats()
        assertEquals(1004, repositoryStats.totalTasks)
        assertEquals(2f / 1004f, repositoryStats.failRate, 0.000001f)
    }

}
