package com.smartlab.deshbujhi.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class BanglaNumbersTest {

    @Test
    fun `digits become Bangla digits`() {
        assertEquals("৯/১০", "9/10".toBanglaDigits())
        assertEquals("০", 0.toBangla())
        assertEquals("লেভেল ৪", "লেভেল 4".toBanglaDigits())
    }

    @Test
    fun `large numbers are grouped`() {
        assertEquals("১,২৫০", 1250L.toBanglaGrouped())
        assertEquals("৯৯৯", 999L.toBanglaGrouped())
        assertEquals("১২,৩৪৫,৬৭৮", 12_345_678L.toBanglaGrouped())
    }

    @Test
    fun `countdown shows minutes and seconds`() {
        assertEquals("০৭:৪২", formatCountdown(462))
        assertEquals("১০:০০", formatCountdown(600))
        assertEquals("০০:০০", formatCountdown(-5))
    }
}

class LevelTest {

    @Test
    fun `pass mark rounds up`() {
        val level = Level(1, "", "", "", 600, 10, 90, false, null, emptyList())
        assertEquals(9, level.passMark)
        assertEquals(5, level.copy(questionsPerRound = 5, passPercent = 90).passMark)
    }
}
