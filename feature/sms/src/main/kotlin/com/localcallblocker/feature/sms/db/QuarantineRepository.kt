package com.localcallblocker.feature.sms.db

import kotlinx.coroutines.flow.Flow

class QuarantineRepository(private val dao: QuarantineDao) {

    fun observeAll(): Flow<List<QuarantinedSmsEntity>> = dao.observeAll()

    suspend fun quarantine(
        address: String?,
        body: String,
        matchedRuleLabel: String?,
        isMms: Boolean = false,
        timestampMillis: Long = System.currentTimeMillis(),
    ): Long = dao.insert(
        QuarantinedSmsEntity(
            address = address,
            body = body,
            timestampMillis = timestampMillis,
            matchedRuleLabel = matchedRuleLabel,
            isMms = isMms,
        ),
    )

    suspend fun delete(id: Long) = dao.deleteById(id)

    suspend fun clear() = dao.clear()
}
