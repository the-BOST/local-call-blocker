package com.localcallblocker.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Room database. Schema is exported to core/data/schemas and versioned in the
 * repository so migrations can be tested with MigrationTestHelper.
 *
 * v1: initial schema (profiles, rules, schedules, block_events).
 */
@Database(
    entities = [
        ProfileEntity::class,
        RuleEntity::class,
        ScheduleEntity::class,
        BlockEventEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class BlockerDatabase : RoomDatabase() {
    abstract fun ruleDao(): RuleDao
    abstract fun profileDao(): ProfileDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun blockEventDao(): BlockEventDao

    companion object {
        const val NAME = "localcallblocker.db"
    }
}
