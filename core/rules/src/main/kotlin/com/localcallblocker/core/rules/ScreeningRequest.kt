package com.localcallblocker.core.rules

import com.localcallblocker.core.model.Action
import com.localcallblocker.core.model.Channel

/**
 * Input to the engine for one incoming call or SMS.
 *
 * @property rawNumber the number as delivered, or null when withheld/anonymous.
 * @property channel [Channel.CALL] or [Channel.SMS] (never [Channel.BOTH]).
 * @property body the SMS text, or null for calls.
 */
data class ScreeningRequest(
    val rawNumber: String?,
    val channel: Channel,
    val body: String? = null,
)

/**
 * Outcome of evaluating a [ScreeningRequest] against a [RuleSnapshot].
 *
 * @property usedDefault true when no rule matched and the profile default applied.
 * @property failure true when the engine caught an internal error and fell back
 *   to [Action.ALLOW] — recorded with a visible marker in the journal.
 * @property trippedRuleIds ids of rules whose regex blew the ReDoS step budget
 *   during this evaluation; the caller should disable them and notify the user.
 */
data class Evaluation(
    val action: Action,
    val matchedRuleId: Long?,
    val matchedRuleLabel: String?,
    val evalMicros: Long,
    val usedDefault: Boolean,
    val failure: Boolean = false,
    val trippedRuleIds: List<Long> = emptyList(),
    /** E.164 form of the incoming number (null when withheld/on failure). */
    val normalizedNumber: String? = null,
)
