package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.datastore.SkyPrefs
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

    @Test
    fun `a new area abroad is asked for again at once, but only a few times`() {
        for (answers in 1..4) {
            assertTrue(askAgainAfter(weatherKnown = false, enabled = true, unknownAnswers = answers) < Duration.ofSeconds(15))
        }
        assertEquals(Duration.ofSeconds(290), askAgainAfter(weatherKnown = false, enabled = true, unknownAnswers = 5))
        assertFalse(soonKnown(0))
        assertTrue(soonKnown(4))
        assertFalse(soonKnown(5))
    }

    @Test
    fun `the sky follows the phone where that is allowed`() {
        assertTrue(followsPhone(saved(), allowed = true))
        assertTrue(followsPhone(saved(place = "{}", fromPhone = true), allowed = true))
    }

    @Test
    fun `a district picked by hand stays, and without permission nothing is followed`() {
        assertFalse(followsPhone(saved(place = "{}", fromPhone = false), allowed = true))
        assertFalse(followsPhone(saved(fromPhone = true), allowed = false))
    }

    private fun saved(place: String? = null, fromPhone: Boolean = false) =
        SkyPrefs(on = true, asked = place != null, fromPhone = fromPhone, place = place, report = null)
}
