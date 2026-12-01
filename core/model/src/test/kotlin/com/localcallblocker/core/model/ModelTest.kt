package com.localcallblocker.core.model

import java.time.DayOfWeek
import java.time.LocalTime
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ModelTest {

    @Test
    fun `channel BOTH applies to CALL and SMS`() {
        assertTrue(Channel.BOTH.appliesTo(Channel.CALL))
        assertTrue(Channel.BOTH.appliesTo(Channel.SMS))
    }

    @Test
    fun `channel CALL does not apply to SMS`() {
        assertTrue(Channel.CALL.appliesTo(Channel.CALL))
        assertFalse(Channel.CALL.appliesTo(Channel.SMS))
    }

    @Test
    fun `schedule wrapping past midnight is flagged`() {
        val night = Schedule(
            id = 1,
            profileId = 1,
            daysOfWeek = DayOfWeek.entries.toSet(),
            start = LocalTime.of(22, 0),
            end = LocalTime.of(7, 0),
            enabled = true,
        )
        assertTrue(night.crossesMidnight)
    }

    @Test
    fun `daytime schedule does not cross midnight`() {
        val day = Schedule(
            id = 2,
            profileId = 1,
            daysOfWeek = setOf(DayOfWeek.MONDAY),
            start = LocalTime.of(8, 0),
            end = LocalTime.of(18, 0),
            enabled = true,
        )
        assertFalse(day.crossesMidnight)
    }
}
