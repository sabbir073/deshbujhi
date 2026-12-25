package com.smartlab.deshbujhi.core.designsystem

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HopTest {
    @Test
    fun `stands still before and after the hop`() {
        assertEquals(Hop(0f, 1f), hopAt(0f))
        assertEquals(Hop(0f, 1f), hopAt(-50f))
        assertEquals(Hop(0f, 1f), hopAt((HOP_MILLIS + LANDING_MILLIS).toFloat()))
    }

    @Test
    fun `is highest halfway through the air`() {
        assertEquals(28f, hopAt(HOP_MILLIS / 2f).lift, 0.01f)
        assertTrue(hopAt(HOP_MILLIS / 4f).lift < 28f)
    }

    @Test
    fun `is pressed flat on the ground where it lands`() {
        val landing = hopAt(HOP_MILLIS + LANDING_MILLIS / 2f)
        assertEquals(0f, landing.lift, 0f)
        assertEquals(0.92f, landing.stretch, 0.001f)
    }
}
