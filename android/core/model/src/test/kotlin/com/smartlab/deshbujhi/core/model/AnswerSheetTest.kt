package com.smartlab.deshbujhi.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AnswerSheetTest {

    private fun question(type: QuestionType, vararg items: AnswerItem) = Question("q", type, "?", items.toList())

    private fun option(id: String) = AnswerItem(id, id, null)

    private val match = question(
        QuestionType.MATCH,
        AnswerItem("l1", "l1", PairSide.LEFT), AnswerItem("r1", "r1", PairSide.RIGHT),
        AnswerItem("l2", "l2", PairSide.LEFT), AnswerItem("r2", "r2", PairSide.RIGHT),
    )

    @Test
    fun `a single choice needs exactly one option`() {
        val mcq = question(QuestionType.MCQ, option("a"), option("b"))
        assertFalse(mcq.isAnsweredBy(null))
        assertFalse(mcq.isAnsweredBy(emptyList()))
        assertTrue(mcq.isAnsweredBy(listOf("a")))
        assertFalse(mcq.isAnsweredBy(listOf("a", "b")))
    }

    @Test
    fun `an ordering answer needs every step`() {
        val order = question(QuestionType.ORDER, option("a"), option("b"), option("c"))
        assertFalse(order.isAnsweredBy(listOf("a", "b")))
        assertTrue(order.isAnsweredBy(listOf("c", "a", "b")))
    }

    @Test
    fun `a match answer needs every pair`() {
        assertFalse(match.isAnsweredBy(listOf("l1", "r2")))
        assertTrue(match.isAnsweredBy(listOf("l1", "r2", "l2", "r1")))
    }

    @Test
    fun `pairing an item again moves it to the new partner`() {
        var selected = pair(emptyList(), "l1", "r1")
        selected = pair(selected, "l2", "r2")
        assertEquals("r1", pairedWith(selected, "l1"))
        assertEquals("l2", pairedWith(selected, "r2"))

        // l1 takes r2: both old pairs break, only the new pair is left.
        selected = pair(selected, "l1", "r2")
        assertEquals(listOf("l1", "r2"), selected)
        assertNull(pairedWith(selected, "l2"))
    }

    @Test
    fun `unpairing removes both halves`() {
        val selected = pair(pair(emptyList(), "l1", "r1"), "l2", "r2")
        assertEquals(listOf("l2", "r2"), unpair(selected, "r1"))
        assertEquals(selected, unpair(selected, "unknown"))
    }

    @Test
    fun `moving a step keeps the others in order`() {
        val steps = listOf("a", "b", "c", "d")
        assertEquals(listOf("b", "c", "a", "d"), moveStep(steps, 0, 2))
        assertEquals(listOf("d", "a", "b", "c"), moveStep(steps, 3, 0))
        assertEquals(steps, moveStep(steps, 1, 9))
    }

    @Test
    fun `answered count ignores half finished answers`() {
        val mcq = Question("m", QuestionType.MCQ, "?", listOf(option("a")))
        val sheet = mapOf("m" to listOf("a"), "q" to listOf("l1", "r1"))
        assertEquals(1, sheet.answeredCount(listOf(mcq, match)))
    }
}
