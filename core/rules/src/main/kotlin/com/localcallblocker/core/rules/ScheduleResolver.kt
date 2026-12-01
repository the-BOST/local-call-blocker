package com.localcallblocker.core.rules

import com.localcallblocker.core.model.Schedule
import java.time.LocalDateTime

/**
 * Resolves which profile a set of [Schedule]s makes active at a given wall-clock
 * time. All comparisons are wall-clock (LocalDateTime/LocalTime), so DST shifts
 * are handled naturally: a 22:00 window is "22:00 on the clock", whatever the
 * offset. Converting a boundary to an instant for AlarmManager is the caller's
 * job (via ZonedDateTime, which resolves spring-forward gaps).
 */
object ScheduleResolver {

    /**
     * A schedule's day-of-week set refers to the day the window STARTS. A window
     * that crosses midnight (start > end) stays active into the following day.
     */
    fun isActive(schedule: Schedule, now: LocalDateTime): Boolean {
        if (!schedule.enabled) return false
        val time = now.toLocalTime()
        val today = now.dayOfWeek
        return if (!schedule.crossesMidnight) {
            today in schedule.daysOfWeek && time >= schedule.start && time < schedule.end
        } else {
            (today in schedule.daysOfWeek && time >= schedule.start) ||
                (now.minusDays(1).dayOfWeek in schedule.daysOfWeek && time < schedule.end)
        }
    }

    /** The active profile at [now]: the lowest-id matching schedule wins. */
    fun activeProfileId(schedules: List<Schedule>, now: LocalDateTime): Long? =
        schedules.filter { isActive(it, now) }.minByOrNull { it.id }?.profileId

    /**
     * The next wall-clock boundary strictly after [now] at which the active
     * profile could change (used to program the next AlarmManager alarm). Scans
     * each enabled schedule's start/end over the next [horizonDays] days.
     */
    fun nextTransition(
        schedules: List<Schedule>,
        now: LocalDateTime,
        horizonDays: Int = 8,
    ): LocalDateTime? {
        var best: LocalDateTime? = null
        for (schedule in schedules.filter { it.enabled && it.daysOfWeek.isNotEmpty() }) {
            for (dayOffset in 0..horizonDays) {
                val date = now.toLocalDate().plusDays(dayOffset.toLong())
                if (date.dayOfWeek !in schedule.daysOfWeek) continue
                val startAt = LocalDateTime.of(date, schedule.start)
                // End is on the same day, or next day when the window wraps.
                val endDate = if (schedule.crossesMidnight) date.plusDays(1) else date
                val endAt = LocalDateTime.of(endDate, schedule.end)
                for (boundary in listOf(startAt, endAt)) {
                    if (boundary.isAfter(now)) {
                        if (best == null || boundary.isBefore(best)) best = boundary
                    }
                }
            }
        }
        return best
    }
}
