package com.smartlab.deshbujhi.feature.map

import com.smartlab.deshbujhi.core.designsystem.percentText
import com.smartlab.deshbujhi.core.model.LightState
import org.junit.Assert.assertEquals
import org.junit.Test

class LightWordsTest {

    @Test
    fun `small shares keep their decimals and nothing is rounded up`() {
        assertEquals("0%", percentText(0f))
        assertEquals("0.01%", percentText(0.00012f))
        assertEquals("0.29%", percentText(0.0029f))
        assertEquals("1.9%", percentText(0.0199f))
        assertEquals("99%", percentText(0.999f))
    }

    @Test
    fun `the light of a round is taken off the light it went to`() {
        val first = LightState(lights = 0, progress = 0.5f, goal = 1000, total = 500, players = 5)
        assertEquals(0.49f, first.before(10).progress, 0.0001f)
        // The second light runs from 1000 to 4000.
        val second = first.copy(lights = 1, progress = 0.5f, goal = 4000)
        assertEquals(0.4f, second.before(300).progress, 0.0001f)
        assertEquals(0f, first.copy(progress = 0f).before(10).progress, 0f)
    }
}
