package com.openjarvis.graphify

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.openjarvis.graphify.nodes.*
import com.openjarvis.intelligence.AppIntelligenceEntity
import com.openjarvis.intelligence.AppIntelligenceDao

@Database(
    entities = [
        AppNode::class,
        TaskNode::class,
        ContactNode::class,
        PatternNode::class,
        ProviderNode::class,
        EdgeEntity::class,
        AppIntelligenceEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class GraphifyDB : RoomDatabase() {
    abstract fun appNodeDao(): AppNodeDao
    abstract fun taskNodeDao(): TaskNodeDao
    abstract fun contactNodeDao(): ContactNodeDao
    abstract fun patternNodeDao(): PatternNodeDao
    abstract fun providerNodeDao(): ProviderNodeDao
    abstract fun edgeDao(): EdgeDao
    abstract fun appIntelligenceDao(): AppIntelligenceDao
    
    companion object {
        @Volatile
        private var INSTANCE: GraphifyDB? = null
        
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS app_intelligence (
                        packageName TEXT PRIMARY KEY NOT NULL,
                        appName TEXT NOT NULL,
                        category TEXT NOT NULL,
                        capabilities TEXT NOT NULL,
                        trustScore REAL NOT NULL DEFAULT 0.5,
                        lastAnalyzed INTEGER NOT NULL,
                        isAIApp INTEGER NOT NULL DEFAULT 0,
                        aiMeta TEXT
                    )
                """.trimIndent())
                
                db.execSQL("CREATE INDEX IF NOT EXISTS index_app_intel_category ON app_intelligence(category)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_app_intel_ai ON app_intelligence(isAIApp)")
            }
        }
        
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Remove pre-profile indexes whose definitions changed in v4.
                db.execSQL("DROP INDEX IF EXISTS index_app_nodes_lastUsed")
                db.execSQL("DROP INDEX IF EXISTS index_contact_nodes_lastContacted")
                db.execSQL("DROP INDEX IF EXISTS index_pattern_nodes_lastSeen")
                db.execSQL("DROP INDEX IF EXISTS index_provider_nodes_lastUsed")
                db.execSQL("DROP INDEX IF EXISTS index_task_nodes_timestamp")
                db.execSQL("DROP INDEX IF EXISTS index_task_nodes_providerUsed")
                db.execSQL("DROP INDEX IF EXISTS index_task_nodes_command")
                db.execSQL("DROP INDEX IF EXISTS index_edge_entities_fromId_fromType")
                db.execSQL("DROP INDEX IF EXISTS index_edge_entities_toId_toType")
                db.execSQL("DROP INDEX IF EXISTS index_edge_entities_edgeType")
                listOf("app_nodes", "task_nodes", "contact_nodes", "pattern_nodes", "provider_nodes", "edge_entities")
                    .forEach { db.execSQL("ALTER TABLE $it ADD COLUMN profileId TEXT NOT NULL DEFAULT 'legacy-local'") }
                db.execSQL("CREATE INDEX IF NOT EXISTS index_app_nodes_profileId_lastUsed ON app_nodes(profileId, lastUsed)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_task_nodes_profileId_timestamp ON task_nodes(profileId, timestamp)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_task_nodes_profileId_providerUsed ON task_nodes(profileId, providerUsed)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_task_nodes_profileId_command ON task_nodes(profileId, command)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_contact_nodes_profileId_lastContacted ON contact_nodes(profileId, lastContacted)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_pattern_nodes_profileId_lastSeen ON pattern_nodes(profileId, lastSeen)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_provider_nodes_profileId_lastUsed ON provider_nodes(profileId, lastUsed)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_edge_entities_profileId_fromId_fromType ON edge_entities(profileId, fromId, fromType)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_edge_entities_profileId_toId_toType ON edge_entities(profileId, toId, toType)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_edge_entities_profileId_edgeType ON edge_entities(profileId, edgeType)")
            }
        }

        fun getInstance(context: Context): GraphifyDB {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    GraphifyDB::class.java,
                    "graphify.db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                INSTANCE = instance
                instance
            }
        }
        
        fun resetForTesting() {
            synchronized(this) {
                INSTANCE?.close()
                INSTANCE = null
            }
        }
    }
}