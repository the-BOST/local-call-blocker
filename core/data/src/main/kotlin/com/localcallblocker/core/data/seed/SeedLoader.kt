package com.localcallblocker.core.data.seed

import android.content.Context
import com.localcallblocker.core.data.db.RuleDao
import com.localcallblocker.core.data.db.toEntity
import com.localcallblocker.core.model.Action
import com.localcallblocker.core.model.Channel
import com.localcallblocker.core.model.MatchType
import com.localcallblocker.core.model.Rule
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class SeedDocument(
    @SerialName("seedVersion") val seedVersion: Int = 1,
    val rules: List<SeedRule> = emptyList(),
)

@Serializable
private data class SeedRule(
    val label: String,
    val matchType: String,
    val pattern: String,
    val action: String,
    val channel: String,
    val priority: Int,
    val enabled: Boolean,
    val matchBody: Boolean = false,
) {
    fun toModel() = Rule(
        id = 0,
        label = label,
        matchType = MatchType.valueOf(matchType),
        pattern = pattern,
        action = Action.valueOf(action),
        channel = Channel.valueOf(channel),
        priority = priority,
        enabled = enabled,
        profileId = null,
        matchBody = matchBody,
    )
}

/**
 * Loads the versioned ARCEP seed rules from assets. Kept out of the engine and
 * out of code: the ranges evolve, so they live in assets/seed_rules.json with a
 * "Recharger les règles ARCEP" action in settings.
 */
class SeedLoader(
    private val context: Context,
    private val ruleDao: RuleDao,
) {
    private val json = Json { ignoreUnknownKeys = true }

    private fun readSeed(): List<Rule> {
        val text = context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() }
        return json.decodeFromString(SeedDocument.serializer(), text).rules.map { it.toModel() }
    }

    /** Inserts seed rules only when the rules table is empty (first install). */
    suspend fun seedIfEmpty() {
        if (ruleDao.count() > 0) return
        ruleDao.insertAll(readSeed().map { it.toEntity() })
    }

    /**
     * Re-adds the ARCEP seed rules on top of the user's existing rules, skipping
     * any that already exist (by matchType+pattern+channel). User edits are kept.
     */
    suspend fun reloadArcep() {
        val existing = ruleDao.getAll()
            .map { "${it.matchType}|${it.pattern}|${it.channel}" }
            .toHashSet()
        val toAdd = readSeed().filter { "${it.matchType}|${it.pattern}|${it.channel}" !in existing }
        ruleDao.insertAll(toAdd.map { it.toEntity() })
    }

    companion object {
        const val ASSET_NAME = "seed_rules.json"
    }
}
