package com.localcallblocker.core.model

/**
 * How a rule decides whether an incoming call/SMS matches.
 *
 * - [EXACT], [PREFIX] compare against the E.164-normalized number.
 * - [REGEX] is tested against BOTH the normalized and the raw number (match if
 *   either matches); for SMS it may additionally be tested against the message
 *   body when the rule's `matchBody` is set.
 * - [CONTACT] matches when the number is present in the device address book.
 * - [ANONYMOUS] matches when no number was transmitted (withheld/private).
 * - [ANY] matches everything (catch-all, typically low priority).
 */
enum class MatchType {
    EXACT,
    PREFIX,
    REGEX,
    CONTACT,
    ANONYMOUS,
    ANY,
}

/**
 * What to do with a matched call/SMS.
 *
 * - [ALLOW] lets it through normally.
 * - [SILENCE] lets it through but with no ring/vibration (calls) — the whole
 *   point of the app: an unknown caller stays reachable without noise.
 * - [REJECT] hangs up / quarantines before any audio focus is requested.
 */
enum class Action {
    ALLOW,
    SILENCE,
    REJECT,
}

/** Which communication channel a rule applies to. */
enum class Channel {
    CALL,
    SMS,
    BOTH,
    ;

    /** True if this rule's channel is relevant to the given [other] channel. */
    fun appliesTo(other: Channel): Boolean =
        this == BOTH || this == other
}
