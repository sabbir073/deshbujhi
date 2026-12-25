package com.smartlab.deshbujhi.feature.home

import com.smartlab.deshbujhi.core.designsystem.hopAt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeOpeningTest {
    private val end = OPENING_MILLIS.toFloat()

    @Test
    fun `the rings grow one after the other, the inner one first`() {
        assertEquals(listOf(0.9f, 0.9f, 0.9f), (0..2).map { openingRing(it, 0f) })
        val (outer, middle, inner) = (0..2).map { openingRing(it, 200f) }
        assertTrue(inner > middle && middle > outer)
    }

    @Test
    fun `at the end everything stands in its place`() {
        (0..2).forEach { assertEquals(1f, openingRing(it, end), 0.0001f) }
        assertEquals(1f, openingWalk(end), 0f)
        assertEquals(0f, hopAt(openingHop(end)).lift, 0f)
    }

    @Test
    fun `the doyel starts at the last stop`() = assertEquals(0f, openingWalk(100f), 0f)
}
