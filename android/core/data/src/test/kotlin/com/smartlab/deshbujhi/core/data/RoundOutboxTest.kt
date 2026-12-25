package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.RoundAttempt
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class RoundOutboxTest {
    private class MemoryStore : SheetStore {
        var sheet: RoundSheet? = null
        override suspend fun get() = sheet
        override suspend fun save(sheet: RoundSheet) {
            this.sheet = sheet
        }
        override suspend fun clear() {
            sheet = null
        }
    }

    private val store = MemoryStore()
    private val outbox = RoundOutbox(store)

    private fun sheet(seq: Int, submit: Boolean = false, attempt: String = "one") =
        RoundSheet(attempt, seq, mapOf("q" to listOf("answer $seq")), submit)

    private suspend fun fails(sheet: RoundSheet, error: AppError) {
        val thrown = runCatching { outbox.send(sheet) { throw error } }.exceptionOrNull()
        assertSame(error, thrown)
    }

    @Test
    fun `keeps the newest sheet`() = runTest {
        outbox.keep(sheet(2))
        outbox.keep(sheet(1))
        assertEquals(2, store.sheet?.seq)
        outbox.keep(sheet(3))
        assertEquals(3, store.sheet?.seq)
    }

    @Test
    fun `an answer that comes late does not take back a submit`() = runTest {
        outbox.keep(sheet(3, submit = true))
        outbox.keep(sheet(4))
        assertEquals(sheet(3, submit = true), store.sheet)
    }

    @Test
    fun `the next round takes the place of the last one`() = runTest {
        outbox.keep(sheet(9))
        outbox.keep(sheet(1, attempt = "two"))
        assertEquals("two", store.sheet?.attemptId)
    }

    @Test
    fun `a sheet the server took is forgotten`() = runTest {
        outbox.keep(sheet(1))
        outbox.send(sheet(1)) {}
        assertNull(store.sheet)
    }

    @Test
    fun `a sheet that got newer on the way stays`() = runTest {
        outbox.keep(sheet(1))
        outbox.send(sheet(1)) { outbox.keep(sheet(2)) }
        assertEquals(2, store.sheet?.seq)
    }

    @Test
    fun `without a network the sheet waits`() = runTest {
        outbox.keep(sheet(5, submit = true))
        fails(sheet(5, submit = true), AppError.Offline(IOException()))
        assertEquals(sheet(5, submit = true), outbox.waiting())
        fails(sheet(5, submit = true), AppError.Server(503, "unavailable"))
        assertEquals(sheet(5, submit = true), outbox.waiting())
    }

    @Test
    fun `a sheet the server refuses is dropped`() = runTest {
        outbox.keep(sheet(5, submit = true))
        fails(sheet(5, submit = true), AppError.Server(404, "attempt_not_found"))
        assertNull(outbox.waiting())
    }

    @Test
    fun `a round goes on with the newer answers of the phone`() = runTest {
        val attempt = RoundAttempt("one", 1, 1, 0, 600, emptyList(), answers = mapOf("q" to listOf("old")), answersSeq = 4)
        assertSame(attempt, outbox.withKept(attempt))

        outbox.keep(sheet(4))
        assertSame("the server knows these already", attempt, outbox.withKept(attempt))

        outbox.keep(sheet(6))
        val whole = outbox.withKept(attempt)
        assertEquals(6, whole.answersSeq)
        assertEquals(listOf("answer 6"), whole.answers["q"])

        assertSame("another round", outbox.withKept(attempt.copy(id = "two")).answers, attempt.answers)
    }

    @Test
    fun `only passing troubles are tried again`() {
        assertTrue(AppError.Offline(IOException()).isPassing)
        assertTrue(AppError.Server(500, "internal").isPassing)
        assertTrue(AppError.Server(429, "slow_down").isPassing)
        assertFalse(AppError.Server(409, "attempt_submitted").isPassing)
        assertFalse(AppError.Unexpected(IllegalStateException()).isPassing)
    }
}
