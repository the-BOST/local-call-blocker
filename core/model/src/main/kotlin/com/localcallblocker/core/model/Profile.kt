package com.localcallblocker.core.model

import java.time.DayOfWeek
import java.time.LocalTime

/**
 * A named filtering profile. [defaultAction] is applied when no rule matches.
 * The built-in "Paranoïa" profile uses [Action.REJECT] as its default but is
 * never activated automatically without an explicit user action.
 */
data class Profile(
    val id: Long,
    val name: String,
    val defaultAction: Action,
    val isManualOverride: Boolean = false,
) {
    companion object {
        const val UNSAVED_ID: Long = 0L
    }
}

/**
 * A time window during which [profileId] becomes the active profile. Supports
 * windows crossing midnight (e.g. 22:00 → 07:00, where [start] > [end]).
 */
data class Schedule(
    val id: Long,
    val profileId: Long,
    val daysOfWeek: Set<DayOfWeek>,
    val start: LocalTime,
    val end: LocalTime,
    val enabled: Boolean,
) {
    /** True when [start] is later than [end], i.e. the window wraps past midnight. */
    val crossesMidnight: Boolean get() = start > end

    companion object {
        const val UNSAVED_ID: Long = 0L
    }
}
