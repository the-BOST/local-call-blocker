package com.localcallblocker.core.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "profiles",
    indices = [Index(value = ["name"], unique = true)],
)
data class ProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val defaultAction: String,
    val isManualOverride: Boolean = false,
)

@Entity(
    tableName = "rules",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("profileId"), Index("priority")],
)
data class RuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val matchType: String,
    val pattern: String,
    val action: String,
    val channel: String,
    val priority: Int,
    val enabled: Boolean,
    val profileId: Long?,
    val matchBody: Boolean = false,
)

@Entity(
    tableName = "schedules",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("profileId")],
)
data class ScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Long,
    /** Bitmask of DayOfWeek values (bit 0 = MONDAY .. bit 6 = SUNDAY). */
    val daysMask: Int,
    /** Start time as second-of-day. */
    val startSecond: Int,
    /** End time as second-of-day. May be < start when the window crosses midnight. */
    val endSecond: Int,
    val enabled: Boolean,
)

@Entity(
    tableName = "block_events",
    indices = [Index("timestampMillis"), Index("channel"), Index("verdict")],
)
data class BlockEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long,
    val channel: String,
    val normalizedNumber: String?,
    val rawNumber: String?,
    val verdict: String,
    val matchedRuleId: Long?,
    val matchedRuleLabel: String?,
    val evalMicros: Long,
    val profileId: Long?,
    val profileName: String?,
    val failureMarker: Boolean = false,
)
