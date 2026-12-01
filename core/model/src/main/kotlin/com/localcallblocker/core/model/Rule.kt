package com.localcallblocker.core.model

/**
 * A single filtering rule. Rules are evaluated in ascending [priority] (then by
 * [id]); the first enabled rule that matches wins and evaluation stops.
 *
 * @property pattern empty for [MatchType.CONTACT], [MatchType.ANONYMOUS] and
 *   [MatchType.ANY].
 * @property priority lower = evaluated first. Priority 0 is used for the
 *   address-book whitelist (CONTACT/ALLOW) by default.
 * @property profileId null = active in every profile; otherwise only active
 *   when that profile is current.
 * @property matchBody SMS only — when true and [matchType] is [MatchType.REGEX],
 *   the pattern is also tested against the message body.
 */
data class Rule(
    val id: Long,
    val label: String,
    val matchType: MatchType,
    val pattern: String,
    val action: Action,
    val channel: Channel,
    val priority: Int,
    val enabled: Boolean,
    val profileId: Long?,
    val matchBody: Boolean = false,
) {
    companion object {
        /** Sentinel id for rules not yet persisted. */
        const val UNSAVED_ID: Long = 0L

        /** Maximum accepted length of a user regex pattern (ReDoS guard). */
        const val MAX_REGEX_LENGTH: Int = 200
    }
}
