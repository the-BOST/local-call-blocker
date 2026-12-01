package com.localcallblocker.core.data.repository

import com.localcallblocker.core.data.db.BlockEventDao
import com.localcallblocker.core.data.db.RuleHitCount
import com.localcallblocker.core.data.db.toEntity
import com.localcallblocker.core.data.db.toModel
import com.localcallblocker.core.model.BlockEvent
import com.localcallblocker.core.model.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class JournalRepository(private val dao: BlockEventDao) {

    fun observeAll(): Flow<List<BlockEvent>> =
        dao.observeAll().map { list -> list.map { it.toModel() } }

    fun observeFiltered(
        channel: Channel?,
        verdict: com.localcallblocker.core.model.Action?,
        query: String?,
    ): Flow<List<BlockEvent>> =
        dao.observeFiltered(channel?.name, verdict?.name, query?.takeIf { it.isNotBlank() })
            .map { list -> list.map { it.toModel() } }

    suspend fun record(event: BlockEvent): Long = dao.insert(event.toEntity())

    fun observeCountSince(sinceMillis: Long): Flow<Int> = dao.observeCountSince(sinceMillis)

    fun observeTotal(): Flow<Int> = dao.observeTotal()

    fun observeTopRules(limit: Int): Flow<List<RuleHitCount>> = dao.observeTopRules(limit)

    /** Purges events older than the retention window; no-op when unlimited. */
    suspend fun purge(retentionDays: Int, nowMillis: Long) {
        if (retentionDays <= 0) return
        val cutoff = nowMillis - retentionDays * 24L * 60 * 60 * 1000
        dao.purgeOlderThan(cutoff)
    }

    suspend fun clear() = dao.clear()
}
