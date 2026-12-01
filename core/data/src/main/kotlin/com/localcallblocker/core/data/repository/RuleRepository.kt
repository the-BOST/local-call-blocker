package com.localcallblocker.core.data.repository

import com.localcallblocker.core.data.db.RuleDao
import com.localcallblocker.core.data.db.toEntity
import com.localcallblocker.core.data.db.toModel
import com.localcallblocker.core.model.Rule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RuleRepository(private val dao: RuleDao) {

    fun observeRules(): Flow<List<Rule>> = dao.observeAll().map { list -> list.map { it.toModel() } }

    suspend fun getRules(): List<Rule> = dao.getAll().map { it.toModel() }

    suspend fun getRule(id: Long): Rule? = dao.getById(id)?.toModel()

    /** Inserts or updates; returns the row id (new id for inserts). */
    suspend fun upsert(rule: Rule): Long = dao.insert(rule.toEntity())

    suspend fun setEnabled(id: Long, enabled: Boolean) = dao.setEnabled(id, enabled)

    suspend fun delete(rule: Rule) = dao.delete(rule.toEntity())

    suspend fun deleteById(id: Long) = dao.deleteById(id)

    /** Persists a new priority ordering (index in [orderedIds] becomes priority). */
    suspend fun reorder(orderedIds: List<Long>) {
        orderedIds.forEachIndexed { index, id ->
            dao.getById(id)?.let { dao.update(it.copy(priority = index)) }
        }
    }

    suspend fun count(): Int = dao.count()
}
