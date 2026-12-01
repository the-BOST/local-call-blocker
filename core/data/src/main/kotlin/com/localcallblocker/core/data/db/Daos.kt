package com.localcallblocker.core.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface RuleDao {
    @Query("SELECT * FROM rules ORDER BY priority ASC, id ASC")
    fun observeAll(): Flow<List<RuleEntity>>

    @Query("SELECT * FROM rules ORDER BY priority ASC, id ASC")
    suspend fun getAll(): List<RuleEntity>

    @Query("SELECT * FROM rules WHERE id = :id")
    suspend fun getById(id: Long): RuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: RuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rules: List<RuleEntity>): List<Long>

    @Update
    suspend fun update(rule: RuleEntity)

    @Query("UPDATE rules SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Delete
    suspend fun delete(rule: RuleEntity)

    @Query("DELETE FROM rules WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM rules")
    suspend fun clear()

    @Query("SELECT COUNT(*) FROM rules")
    suspend fun count(): Int
}

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles ORDER BY id ASC")
    fun observeAll(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles ORDER BY id ASC")
    suspend fun getAll(): List<ProfileEntity>

    @Query("SELECT * FROM profiles WHERE id = :id")
    suspend fun getById(id: Long): ProfileEntity?

    @Upsert
    suspend fun upsert(profile: ProfileEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(profiles: List<ProfileEntity>): List<Long>

    @Delete
    suspend fun delete(profile: ProfileEntity)

    @Query("SELECT COUNT(*) FROM profiles")
    suspend fun count(): Int
}

@Dao
interface ScheduleDao {
    @Query("SELECT * FROM schedules ORDER BY id ASC")
    fun observeAll(): Flow<List<ScheduleEntity>>

    @Query("SELECT * FROM schedules WHERE enabled = 1")
    suspend fun getEnabled(): List<ScheduleEntity>

    @Query("SELECT * FROM schedules")
    suspend fun getAll(): List<ScheduleEntity>

    @Upsert
    suspend fun upsert(schedule: ScheduleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(schedules: List<ScheduleEntity>): List<Long>

    @Delete
    suspend fun delete(schedule: ScheduleEntity)
}

@Dao
interface BlockEventDao {
    @Query("SELECT * FROM block_events ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<BlockEventEntity>>

    @Query(
        """
        SELECT * FROM block_events
        WHERE (:channel IS NULL OR channel = :channel)
          AND (:verdict IS NULL OR verdict = :verdict)
          AND (:query IS NULL OR normalizedNumber LIKE '%' || :query || '%'
               OR rawNumber LIKE '%' || :query || '%')
        ORDER BY timestampMillis DESC
        """,
    )
    fun observeFiltered(channel: String?, verdict: String?, query: String?): Flow<List<BlockEventEntity>>

    @Insert
    suspend fun insert(event: BlockEventEntity): Long

    @Query("SELECT COUNT(*) FROM block_events WHERE timestampMillis >= :since")
    fun observeCountSince(since: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM block_events")
    fun observeTotal(): Flow<Int>

    @Query(
        "SELECT matchedRuleId AS ruleId, COUNT(*) AS hits FROM block_events " +
            "WHERE matchedRuleId IS NOT NULL GROUP BY matchedRuleId ORDER BY hits DESC LIMIT :limit",
    )
    fun observeTopRules(limit: Int): Flow<List<RuleHitCount>>

    @Query("DELETE FROM block_events WHERE timestampMillis < :cutoff")
    suspend fun purgeOlderThan(cutoff: Long): Int

    @Query("DELETE FROM block_events")
    suspend fun clear()
}

/** Projection: how many times a rule was the deciding match. */
data class RuleHitCount(val ruleId: Long, val hits: Int)
