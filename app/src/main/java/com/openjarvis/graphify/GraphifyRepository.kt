package com.openjarvis.graphify

import android.content.Context
import com.openjarvis.graphify.nodes.*
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.Calendar

class GraphifyRepository(
    context: Context,
    private val profileId: String = "legacy-local",
    private val db: GraphifyDB = GraphifyDB.getInstance(context)
) {
    init { require(profileId.isNotBlank()) { "profileId must not be blank" } }

    private val appNodeDao: AppNodeDao = db.appNodeDao()
    private val taskNodeDao: TaskNodeDao = db.taskNodeDao()
    private val contactNodeDao: ContactNodeDao = db.contactNodeDao()
    private val patternNodeDao: PatternNodeDao = db.patternNodeDao()
    private val providerNodeDao: ProviderNodeDao = db.providerNodeDao()
    private val edgeDao: EdgeDao = db.edgeDao()

    suspend fun logAppOpened(packageName: String, label: String) = withContext(Dispatchers.IO) {
        val existing = appNodeDao.getByPackage(packageName, profileId)
        if (existing != null) {
            appNodeDao.incrementUse(existing.id, profileId)
        } else {
            appNodeDao.insert(AppNode(packageName = packageName, label = label, profileId = profileId))
        }
    }

    suspend fun logTask(
        command: String,
        result: String,
        provider: String? = null,
        latencyMs: Long = 0L
    ) = withContext(Dispatchers.IO) {
        taskNodeDao.insert(
            TaskNode(
                profileId = profileId,
                command = command,
                result = result,
                providerUsed = provider,
                latencyMs = latencyMs
            )
        )
    }

    suspend fun getRecentApps(limit: Int = 10): List<AppNode> = withContext(Dispatchers.IO) {
        appNodeDao.getRecentApps(profileId, limit)
    }

    suspend fun getMostUsedApps(limit: Int = 10): List<AppNode> = withContext(Dispatchers.IO) {
        appNodeDao.getMostUsedApps(profileId, limit)
    }

    suspend fun getRecentTasks(limit: Int = 10): List<TaskNode> = withContext(Dispatchers.IO) {
        taskNodeDao.getRecentTasks(profileId, limit)
    }

    fun getRecentTasksFlow(limit: Int = 10): Flow<List<TaskNode>> =
        taskNodeDao.observeRecentTasks(profileId, limit)

    suspend fun searchTasks(query: String): List<TaskNode> = withContext(Dispatchers.IO) {
        taskNodeDao.getTasksByCommand(query, profileId, 10)
    }

    suspend fun getTaskStats(): TaskStats = withContext(Dispatchers.IO) {
        val all = taskNodeDao.getRecentTasks(profileId, 1000)
        val total = all.size
        val today = all.filter {
            it.timestamp > System.currentTimeMillis() - 24 * 60 * 60 * 1000
        }.size
        val failed = all.count {
            it.result.contains("Error") || it.result.contains("Failed")
        }
        val failRate = if (total > 0) failed.toFloat() / total else 0f
        TaskStats(total, today, failRate)
    }

    fun getTopAppsFlow(limit: Int = 5): Flow<List<AppNode>> =
        appNodeDao.observeMostUsedApps(profileId, limit)

    fun getTopContactFlow(): Flow<List<ContactNode>> =
        contactNodeDao.observeRecentContacts(profileId, 1)

    fun getTopProviderFlow(): Flow<List<ProviderNode>> =
        providerNodeDao.observeTopProviders(profileId, 1)

    fun getActivePatternCountFlow(): Flow<Int> {
        val cutoff = System.currentTimeMillis() - 7 * 24 * 60 * 60 * 1000
        return patternNodeDao.observeActivePatterns(profileId, cutoff, 0.3f).map { it.size }
    }

    suspend fun buildMemoryContext(command: String): String = withContext(Dispatchers.IO) {
            val tasks = if (command.isBlank()) {
                taskNodeDao.getRecentTasks(profileId, 10)
            } else {
                taskNodeDao.getTasksByCommand(command.trim(), profileId, 10)
            }
            val patterns = patternNodeDao.getActivePatterns(
                profileId,
                System.currentTimeMillis() - 7 * 24 * 60 * 60 * 1000,
                0.3f
            )

            val sb = StringBuilder()
            sb.appendLine("## Recent Tasks")
            for (task in tasks.take(5)) {
                sb.appendLine("- ${task.command} → ${task.result}")
            }

            if (patterns.isNotEmpty()) {
                sb.appendLine("\n## Detected Patterns")
                for (pattern in patterns.take(3)) {
                    sb.appendLine("- ${pattern.sequenceString} (${(pattern.confidence * 100).toInt()}% confidence)")
                }
            }

            val contacts = contactNodeDao.getRecentContacts(profileId, 3)
            if (contacts.isNotEmpty()) {
                sb.appendLine("\n## Frequent Contacts")
                for (contact in contacts) {
                    sb.appendLine("- ${contact.name}: ${contact.contactCount} interactions")
                }
            }

            sb.toString().take(1500)
        }
    fun getSuggestions(): Flow<List<String>> = flow {
        val suggestions = mutableListOf<String>()
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val patterns = patternNodeDao.getActivePatterns(
            profileId,
            System.currentTimeMillis() - 7 * 24 * 60 * 60 * 1000,
            0.4f
        )

        for (pattern in patterns) {
            if (suggestions.size >= 3) break

            if (hour in 8..11 && (pattern.timeOfDayMask and (1 shl hour)) != 0) {
                val firstTask = pattern.sequenceString.split(" → ").firstOrNull() ?: continue
                if (firstTask.isNotBlank() && firstTask !in suggestions) {
                    suggestions.add(firstTask)
                }
            } else if (hour in 17..20 && (pattern.timeOfDayMask and (1 shl hour)) != 0) {
                val firstTask = pattern.sequenceString.split(" → ").firstOrNull() ?: continue
                if (firstTask.isNotBlank() && firstTask !in suggestions) {
                    suggestions.add(firstTask)
                }
            }
        }

        val contacts = contactNodeDao.getRecentContacts(profileId, 3)
        for (contact in contacts) {
            if (suggestions.size >= 3) break
            val suggestion = "call ${contact.name}"
            if (suggestion !in suggestions) {
                suggestions.add(suggestion)
            }
        }

        emit(suggestions.take(3))
    }.flowOn(Dispatchers.IO)

    suspend fun insertContact(contact: ContactNode): Long = withContext(Dispatchers.IO) {
        contactNodeDao.insert(contact.copy(profileId = profileId))
    }

    suspend fun findContactByName(name: String): ContactNode? = withContext(Dispatchers.IO) {
        val query = name.trim()
        if (query.isBlank()) return@withContext null

        contactNodeDao.findByNameOrPhone(query.lowercase(), "%$query%", profileId)
            ?: ContactNameMatcher.findBestMatch(query, contactNodeDao.getAllContacts(profileId))
    }

    suspend fun incrementContact(id: Long) = withContext(Dispatchers.IO) {
        contactNodeDao.incrementContact(id, profileId)
    }

    suspend fun insertPattern(pattern: PatternNode): Long = withContext(Dispatchers.IO) {
        patternNodeDao.insert(pattern.copy(profileId = profileId))
    }

    suspend fun getPatternByHash(hash: String): PatternNode? = withContext(Dispatchers.IO) {
        patternNodeDao.getByHash(hash, profileId)
    }

    suspend fun getActivePatterns(since: Long, minConfidence: Float = 0.3f): List<PatternNode> =
        withContext(Dispatchers.IO) {
            patternNodeDao.getActivePatterns(profileId, since, minConfidence)
        }

    suspend fun getAllPatterns(): List<PatternNode> = withContext(Dispatchers.IO) {
        patternNodeDao.getTopPatterns(profileId, 100)
    }

    suspend fun updatePatternConfidence(id: Long, confidence: Float, timestamp: Long = System.currentTimeMillis()) =
        withContext(Dispatchers.IO) {
            patternNodeDao.updateConfidence(id, profileId, confidence, timestamp)
        }

    suspend fun updatePatternTimeMask(id: Long, timeMask: Int) = withContext(Dispatchers.IO) {
        patternNodeDao.updateTimeMask(id, profileId, timeMask)
    }

    suspend fun insertProvider(provider: ProviderNode): Long = withContext(Dispatchers.IO) {
        providerNodeDao.insert(provider.copy(profileId = profileId))
    }

    suspend fun getProviderByName(name: String): ProviderNode? = withContext(Dispatchers.IO) {
        providerNodeDao.getByName(name, profileId)
    }

    suspend fun incrementProviderUse(id: Long) = withContext(Dispatchers.IO) {
        providerNodeDao.incrementUse(id, profileId)
    }

    suspend fun recordProviderSuccess(id: Long, latency: Long) = withContext(Dispatchers.IO) {
        providerNodeDao.recordSuccess(id, profileId, latency)
    }

    suspend fun insertEdge(edge: EdgeEntity): Long = withContext(Dispatchers.IO) {
        db.withTransaction {
            require(ownsNode(edge.fromId, edge.fromType)) { "Graph edge source is not owned by this profile" }
            require(ownsNode(edge.toId, edge.toType)) { "Graph edge target is not owned by this profile" }
            edgeDao.insert(edge.copy(profileId = profileId))
        }
    }

    private suspend fun ownsNode(id: Long, type: String): Boolean = when (type.lowercase()) {
        "task" -> taskNodeDao.getById(id, profileId) != null
        "app" -> appNodeDao.getById(id, profileId) != null
        "contact" -> contactNodeDao.getById(id, profileId) != null
        "pattern" -> patternNodeDao.getById(id, profileId) != null
        "provider" -> providerNodeDao.getById(id, profileId) != null
        else -> false
    }

    data class TaskStats(
        val totalTasks: Int,
        val tasksToday: Int,
        val failRate: Float
    )
    
    suspend fun getProviderStats(): List<ProviderStats> = withContext(Dispatchers.IO) {
        val providers = providerNodeDao.getTopProviders(profileId, 10)
        providers.map { p ->
            ProviderStats(
                name = p.providerName,
                useCount = p.useCount,
                successRate = if (p.useCount > 0) p.successCount.toFloat() / p.useCount else 0f
            )
        }
    }
    
    data class ProviderStats(
        val name: String,
        val useCount: Int,
        val successRate: Float
    )
}