package com.smartlab.deshbujhi.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import com.smartlab.deshbujhi.core.designsystem.component.EventArt
import com.smartlab.deshbujhi.core.designsystem.component.FocusPoint
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.contrast
import com.smartlab.deshbujhi.core.model.Badge
import com.smartlab.deshbujhi.core.model.Event
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EventArtTest {
    private val day = Event(
        key = "k", theme = "custom", imageUrl = "/v1/images/day", accent = "#006a4e", titleBn = "", titleEn = "", introBn = "",
        introEn = "", greetingBn = "", greetingEn = "", themedHome = true, date = LocalDate.of(2026, 12, 16), endsAtEpochMillis = 0,
        questionCount = 10, timeLimitSeconds = 300, badgeScore = 8, players = 0,
        badge = Badge("b", "", "", "", "", "star", "gold", false, null, 0), leaders = emptyList(), me = null,
    )

    @Test
    fun `the mood of the server decides, and only without one the theme`() {
        assertFalse(EventArt.of(day).calm)
        assertTrue(EventArt.of(day.copy(theme = "ekushe")).calm)
        assertTrue(EventArt.of(day.copy(mood = "calm")).calm)
        assertFalse(EventArt.of(day.copy(theme = "ekushe", mood = "festive")).calm)
    }

    @Test
    fun `the doyel stays away from a calm day and makes room for a front picture`() {
        assertEquals(MascotPose.Wave, EventArt.of(day).mascot)
        assertNull(EventArt.of(day.copy(mood = "calm")).mascot)
        assertNull(EventArt.of(day.copy(frontImageUrl = "/v1/images/front")).mascot)
    }

    @Test
    fun `texts can be read on every shade and every main colour`() {
        for (hex in listOf("", "#ffffff", "#000000", "#ffd84d", "#7f7f7f", "#b3142e", "not a colour")) {
            for (text in listOf("light", "dark")) {
                val art = EventArt.of(day.copy(accent = hex, shadeColor = hex, textOnImage = text))
                assertTrue("$text on $hex", contrast(art.onImage, art.shade) >= 4.5f)
            }
        }
        assertEquals(Color.White, EventArt.of(day).onAccent)
        assertEquals(Ink, EventArt.of(day.copy(accent = "#ffd84d")).onAccent)
    }

    @Test
    fun `a readable shade is taken as it is`() {
        assertEquals(Color(0xFF003A2A), EventArt.of(day.copy(shadeColor = "#003a2a")).shade)
    }

    @Test
    fun `without a picture the text is light, as the drawn sky is dark`() {
        assertTrue(EventArt.of(day.copy(textOnImage = "dark")).darkText)
        assertFalse(EventArt.of(day.copy(textOnImage = "dark", imageUrl = null)).darkText)
    }

    @Test
    fun `the focus point is in the middle where the picture allows it`() {
        fun at(x: Float, y: Float, width: Int, height: Int) =
            FocusPoint(x, y).align(IntSize(width, height), IntSize(400, 500), LayoutDirection.Ltr)
        assertEquals(IntOffset(-200, 0), at(0.5f, 0.5f, 800, 500))
        assertEquals("no gap on the left", IntOffset(0, 0), at(0f, 0.5f, 800, 500))
        assertEquals("no gap on the right", IntOffset(-400, 0), at(1f, 0.5f, 800, 500))
        assertEquals(IntOffset(0, -350), at(0.5f, 0.6f, 400, 1000))
    }

    @Test
    fun `a focus point outside the picture is brought back`() {
        assertEquals(FocusPoint(1f, 0f), EventArt.of(day.copy(focusX = 3f, focusY = -1f)).focus)
    }
}
