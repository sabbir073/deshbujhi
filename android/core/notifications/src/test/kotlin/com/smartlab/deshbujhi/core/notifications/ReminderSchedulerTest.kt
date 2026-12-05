package com.smartlab.deshbujhi.core.notifications

import java.time.Duration
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderSchedulerTest {

    private val eightInTheEvening = 20 * 60

    @Test
    fun `a time later today is reached today`() {
        val now = LocalDateTime.of(2026, 12, 5, 18, 30)
        assertEquals(Duration.ofMinutes(90), untilNext(eightInTheEvening, now))
    }

    @Test
    fun `a time already past waits for tomorrow`() {
        val now = LocalDateTime.of(2026, 12, 5, 21, 0)
        assertEquals(Duration.ofHours(23), untilNext(eightInTheEvening, now))
    }

    @Test
    fun `the exact minute waits a full day, so the reminder never fires twice`() {
        val now = LocalDateTime.of(2026, 12, 5, 20, 0)
        assertEquals(Duration.ofDays(1), untilNext(eightInTheEvening, now))
    }
}
