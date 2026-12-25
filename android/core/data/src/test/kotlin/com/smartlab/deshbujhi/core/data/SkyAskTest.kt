package com.smartlab.deshbujhi.core.data

import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SkyAskTest {
    @Test
    fun `real weather counts for half an hour`() {
        assertEquals(Duration.ofMinutes(30), askAgainAfter(weatherKnown = true, enabled = true))
    }

    @Test
    fun `without weather yet it is asked again after about five minutes`() {
        val wait = askAgainAfter(weatherKnown = false, enabled = true)
        assertTrue(wait > Duration.ofMinutes(4) && wait <= Duration.ofMinutes(5))
    }

    @Test
    fun `a sky the team switched off is not asked for more often`() {
        assertEquals(Duration.ofMinutes(30), askAgainAfter(weatherKnown = false, enabled = false))
    }
}
