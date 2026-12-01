package com.localcallblocker.core.data.transfer

import androidx.room.withTransaction
import com.localcallblocker.core.data.db.BlockerDatabase
import com.localcallblocker.core.data.db.toEntity
import com.localcallblocker.core.data.db.toModel
import java.time.Instant

/** How to reconcile imported rules with the existing database. */
enum class ImportStrategy {
    /** Wipe existing rules/profiles/schedules, then insert the imported set. */
    REPLACE,

    /** Insert imported items; for conflicts, overwrite the existing rule. */
    MERGE,

    /** Insert only non-conflicting items; skip conflicts. */
    SKIP_CONFLICTS,
}

/** Preview shown to the user before applying an import. */
data class ImportPreview(
    val rulesToAdd: Int,
    val rulesInConflict: Int,
    val profilesToAdd: Int,
    val schedulesToAdd: Int,
    val errors: List<String> = emptyList(),
) {
    val hasErrors: Boolean get() = errors.isNotEmpty()
}

/**
 * Import/export of rules, profiles and schedules. Every mutating import runs
 * inside a single Room transaction so a malformed or partial import can never
 * corrupt the existing database.
 */
class DataTransferService(private val db: BlockerDatabase) {

    suspend fun exportAll(): ExportDocument {
        val rules = db.ruleDao().getAll().map { it.toModel() }.map(RuleDto::from)
        val profiles = db.profileDao().getAll().map { it.toModel() }.map(ProfileDto::from)
        val schedules = db.scheduleDao().getAll().map { it.toModel() }.map(ScheduleDto::from)
        return ExportDocument(
            exportedAt = Instant.now().toString(),
            profiles = profiles,
            schedules = schedules,
            rules = rules,
        )
    }

    suspend fun exportRulesCsv(): String =
        TransferCodec.encodeCsv(db.ruleDao().getAll().map { it.toModel() }.map(RuleDto::from))

    suspend fun preview(document: ExportDocument): ImportPreview {
        val existingKeys = db.ruleDao().getAll().map { it.toModel().conflictKey() }.toHashSet()
        val conflicts = document.rules.count { it.conflictKey() in existingKeys }
        return ImportPreview(
            rulesToAdd = document.rules.size - conflicts,
            rulesInConflict = conflicts,
            profilesToAdd = document.profiles.size,
            schedulesToAdd = document.schedules.size,
        )
    }

    suspend fun apply(document: ExportDocument, strategy: ImportStrategy) {
        db.withTransaction {
            when (strategy) {
                ImportStrategy.REPLACE -> applyReplace(document)
                ImportStrategy.MERGE -> applyMerge(document, overwriteConflicts = true)
                ImportStrategy.SKIP_CONFLICTS -> applyMerge(document, overwriteConflicts = false)
            }
        }
    }

    private suspend fun applyReplace(document: ExportDocument) {
        db.ruleDao().clear()
        // Profiles/schedules only replaced when the document carries them.
        if (document.profiles.isNotEmpty()) {
            db.profileDao().insertAll(document.profiles.map { it.toModel().toEntity() })
        }
        if (document.schedules.isNotEmpty()) {
            db.scheduleDao().insertAll(document.schedules.map { it.toModel().toEntity() })
        }
        // Insert with id = 0 so Room autogenerates fresh ids.
        db.ruleDao().insertAll(document.rules.map { it.toModel().copy(id = 0).toEntity() })
    }

    private suspend fun applyMerge(document: ExportDocument, overwriteConflicts: Boolean) {
        val existing = db.ruleDao().getAll().map { it.toModel() }
        val byKey = existing.associateBy { it.conflictKey() }

        if (document.profiles.isNotEmpty()) {
            db.profileDao().insertAll(document.profiles.map { it.toModel().toEntity() })
        }
        if (document.schedules.isNotEmpty()) {
            db.scheduleDao().insertAll(document.schedules.map { it.toModel().toEntity() })
        }

        for (dto in document.rules) {
            val conflict = byKey[dto.conflictKey()]
            when {
                conflict == null ->
                    db.ruleDao().insert(dto.toModel().copy(id = 0).toEntity())
                overwriteConflicts ->
                    db.ruleDao().insert(dto.toModel().copy(id = conflict.id).toEntity())
                else -> Unit // skip conflict
            }
        }
    }
}
