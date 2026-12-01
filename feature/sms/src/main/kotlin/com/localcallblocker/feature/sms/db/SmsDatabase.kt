package com.localcallblocker.feature.sms.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/**
 * A quarantined (REJECTed) message. Kept in a dedicated database so the optional
 * SMS module is self-contained. Never written to the system inbox, never
 * auto-deleted.
 */
@Entity(tableName = "sms_quarantine")
data class QuarantinedSmsEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val address: String?,
    val body: String,
    val timestampMillis: Long,
    val matchedRuleLabel: String?,
    val isMms: Boolean = false,
)

@Dao
interface QuarantineDao {
    @Query("SELECT * FROM sms_quarantine ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<QuarantinedSmsEntity>>

    @Insert
    suspend fun insert(entity: QuarantinedSmsEntity): Long

    @Query("DELETE FROM sms_quarantine WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM sms_quarantine")
    suspend fun clear()
}

@Database(entities = [QuarantinedSmsEntity::class], version = 1, exportSchema = true)
abstract class SmsDatabase : RoomDatabase() {
    abstract fun quarantineDao(): QuarantineDao

    companion object {
        const val NAME = "localcallblocker_sms.db"
    }
}
