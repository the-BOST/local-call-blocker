package com.localcallblocker.core.rules

import com.localcallblocker.core.model.Schedule
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ScheduleResolverTest {

    private fun schedule(
        id: Long = 1,
        profileId: Long = 100,
        days: Set<DayOfWeek>,
        start: LocalTime,
        end: LocalTime,
        enabled: Boolean = true,
    ) = Schedule(id, profileId, days, start, end, enabled)

    private fun dt(y: Int, m: Int, d: Int, h: Int, min: Int) = LocalDateTime.of(y, m, d, h, min)

    // --- Daytime window ---

    @Test
    fun `daytime window active inside, inactive outside`() {
        val s = schedule(days = setOf(DayOfWeek.MONDAY), start = LocalTime.of(8, 0), end = LocalTime.of(18, 0))
        // 2026-07-20 is a Monday.
        assertTrue(ScheduleResolver.isActive(s, dt(2026, 7, 20, 9, 0)))
        assertFalse(ScheduleResolver.isActive(s, dt(2026, 7, 20, 7, 59)))
        assertFalse(ScheduleResolver.isActive(s, dt(2026, 7, 20, 18, 0))) // end exclusive
    }

    @Test
    fun `daytime window inactive on other days`() {
        val s = schedule(days = setOf(DayOfWeek.MONDAY), start = LocalTime.of(8, 0), end = LocalTime.of(18, 0))
        assertFalse(ScheduleResolver.isActive(s, dt(2026, 7, 21, 9, 0))) // Tuesday
    }

    // --- Midnight-crossing (night mode 22:00 -> 07:00) ---

    @Test
    fun `night window active late on start day`() {
        val s = schedule(days = setOf(DayOfWeek.MONDAY), start = LocalTime.of(22, 0), end = LocalTime.of(7, 0))
        assertTrue(ScheduleResolver.isActive(s, dt(2026, 7, 20, 23, 30))) // Monday 23:30
    }

    @Test
    fun `night window active early next morning`() {
        val s = schedule(days = setOf(DayOfWeek.MONDAY), start = LocalTime.of(22, 0), end = LocalTime.of(7, 0))
        // Tuesday 06:00 belongs to Monday's night window.
        assertTrue(ScheduleResolver.isActive(s, dt(2026, 7, 21, 6, 0)))
        assertFalse(ScheduleResolver.isActive(s, dt(2026, 7, 21, 7, 0))) // end exclusive
    }

    @Test
    fun `night window inactive in the afternoon`() {
        val s = schedule(days = setOf(DayOfWeek.MONDAY), start = LocalTime.of(22, 0), end = LocalTime.of(7, 0))
        assertFalse(ScheduleResolver.isActive(s, dt(2026, 7, 20, 15, 0)))
    }

    // --- Precedence ---

    @Test
    fun `lowest schedule id wins when several match`() {
        val a = schedule(id = 5, profileId = 500, days = setOf(DayOfWeek.MONDAY), start = LocalTime.of(0, 0), end = LocalTime.of(23, 59))
        val b = schedule(id = 2, profileId = 200, days = setOf(DayOfWeek.MONDAY), start = LocalTime.of(8, 0), end = LocalTime.of(18, 0))
        val active = ScheduleResolver.activeProfileId(listOf(a, b), dt(2026, 7, 20, 9, 0))
        assertEquals(200L, active)
    }

    @Test
    fun `no schedule matches returns null`() {
        val s = schedule(days = setOf(DayOfWeek.SUNDAY), start = LocalTime.of(8, 0), end = LocalTime.of(18, 0))
        assertNull(ScheduleResolver.activeProfileId(listOf(s), dt(2026, 7, 20, 9, 0)))
    }

    // --- DST (Europe/Paris) ---

    @Test
    fun `active by wall-clock across spring-forward gap`() {
        // 2026-03-29: Europe/Paris springs forward 02:00 -> 03:00.
        val s = schedule(days = setOf(DayOfWeek.SUNDAY), start = LocalTime.of(1, 0), end = LocalTime.of(5, 0))
        // Wall clock 01:30 (before gap) and 03:30 (after gap) are both inside.
        assertTrue(ScheduleResolver.isActive(s, dt(2026, 3, 29, 1, 30)))
        assertTrue(ScheduleResolver.isActive(s, dt(2026, 3, 29, 3, 30)))
    }

    @Test
    fun `next transition converts to a valid instant across DST gap`() {
        // A boundary at 02:30 on the spring-forward day does not exist as wall
        // time; converting via ZonedDateTime must shift it forward, not throw.
        val s = schedule(days = setOf(DayOfWeek.SUNDAY), start = LocalTime.of(2, 30), end = LocalTime.of(6, 0))
        val now = dt(2026, 3, 29, 0, 0)
        val next = ScheduleResolver.nextTransition(listOf(s), now)
        assertEquals(dt(2026, 3, 29, 2, 30), next)
        // The Android scheduler would convert like this; assert it's resolvable.
        val zoned: ZonedDateTime = next!!.atZone(ZoneId.of("Europe/Paris"))
        // 02:30 is in the gap → Java shifts it to 03:30 (+1h offset).
        assertEquals(3, zoned.hour)
    }

    // --- nextTransition ordering ---

    @Test
    fun `next transition is the nearest future boundary`() {
        val s = schedule(days = setOf(DayOfWeek.MONDAY), start = LocalTime.of(22, 0), end = LocalTime.of(7, 0))
        val now = dt(2026, 7, 20, 20, 0) // Monday 20:00
        val next = ScheduleResolver.nextTransition(listOf(s), now)
        assertEquals(dt(2026, 7, 20, 22, 0), next) // the 22:00 start
    }
}
