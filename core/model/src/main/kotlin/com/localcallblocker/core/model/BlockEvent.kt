package com.localcallblocker.core.model

/**
 * A journal entry recording one screening decision. Nothing is ever deleted
 * silently — REJECT events (and quarantined SMS) remain auditable so the user
 * can spot an over-aggressive rule.
 *
 * @property normalizedNumber E.164 form, or null when the number was withheld.
 * @property rawNumber the number as delivered by the system, or null.
 * @property matchedRuleId id of the rule that decided, or null when the
 *   profile default applied (or on engine-failure fallback).
 * @property evalMicros wall-clock evaluation time in microseconds (perf watch).
 * @property failureMarker set when the engine fell back to ALLOW after an
 *   internal error/timeout — makes the failure visible in the journal.
 */
data class BlockEvent(
    val id: Long,
    val timestampMillis: Long,
    val channel: Channel,
    val normalizedNumber: String?,
    val rawNumber: String?,
    val verdict: Action,
    val matchedRuleId: Long?,
    val matchedRuleLabel: String?,
    val evalMicros: Long,
    val profileId: Long?,
    val profileName: String?,
    val failureMarker: Boolean = false,
) {
    companion object {
        const val UNSAVED_ID: Long = 0L
    }
}
