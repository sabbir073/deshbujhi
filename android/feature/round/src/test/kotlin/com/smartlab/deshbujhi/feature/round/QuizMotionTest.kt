package com.smartlab.deshbujhi.feature.round

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizMotionTest {
    private fun clock(left: Long) = QuizClock(left, limitSeconds = 600, alarmSeconds = 60)

    @Test
    fun `the clock pulses every ten seconds of the last minute only`() {
        assertEquals(listOf(10L, 20L, 30L, 40L, 50L, 60L), (0L..600L).filter { clockPulses(clock(it)) })
    }

    @Test
    fun `the sun glides in a short quiz and steps in a long round`() {
        assertTrue(sunGlides(120))
        assertFalse(sunGlides(600))
        assertFalse("a quiz without a clock has no sun to move", sunGlides(0))
    }

    @Test
    fun `the score counts up and ends at the score`() {
        assertEquals(0, countedScore(9, 0f))
        assertEquals(4, countedScore(9, 0.5f))
        assertEquals(9, countedScore(9, 1f))
    }

    @Test
    fun `a burst of confetti is gone at its end`() {
        assertEquals(0f, burstAlpha(0f), 0f)
        assertEquals(1f, burstAlpha(0.5f), 0f)
        assertEquals(0f, burstAlpha(1f), 0f)
    }
}
