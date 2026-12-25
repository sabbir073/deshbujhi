package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.model.AnswerSheet
import com.smartlab.deshbujhi.core.model.AppError
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QuizOutboxTest {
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
    private var error: AppError? = null
    private var clock = 1_000L
    private var asksForLater = 0
    private val arrived = mutableListOf<AnswerSheet>()
    private var answer: suspend () -> Unit = {}

    private val outbox = QuizOutbox(
        store,
        sendLater = { asksForLater++ },
        handIn = {
            answer()
            error?.let { e -> throw e }
            arrived += it
            "marked ${arrived.size}"
        },
        now = { clock },
    )

    private fun sheet(seq: Int, submit: Boolean = false, attempt: String = "one") =
        outbox.sheet(attempt, seq, mapOf("q" to listOf("answer $seq")), millisLeft = 60_000, submit)

    private suspend fun submitOffline() {
        error = AppError.Offline(IOException())
        assertTrue(runCatching { outbox.submit(sheet(1, submit = true)) }.exceptionOrNull() is AppError.Offline)
        error = null
    }

    @Test
    fun `a submit that arrives leaves nothing behind`() = runTest {
        assertEquals("marked 1", outbox.submit(sheet(1, submit = true)))
        assertNull(store.sheet)
        assertEquals(0, asksForLater)
    }

    @Test
    fun `a submit without a network goes out by itself and is told once`() = runTest {
        submitOffline()
        assertEquals(1, asksForLater)
        assertTrue(outbox.sendWaiting())
        assertEquals(listOf(mapOf("q" to listOf("answer 1"))), arrived)
        assertNull(store.sheet)
        assertEquals("marked 1", outbox.takeLate())
        assertNull(outbox.takeLate())
    }

    @Test
    fun `the screen gets the result of answers the background has sent`() = runTest {
        submitOffline()
        outbox.sendWaiting()
        assertEquals("marked 1", outbox.submit(sheet(2, submit = true)))
        assertEquals("not handed in a second time", 1, arrived.size)
        assertNull(store.sheet)
    }

    @Test
    fun `answers of a try that is over are never sent`() = runTest {
        submitOffline()
        clock += 60_000 + 16_000
        assertTrue(outbox.sendWaiting())
        assertTrue(arrived.isEmpty())
        assertNull(store.sheet)
    }

    @Test
    fun `it is tried again while the server cannot be reached`() = runTest {
        submitOffline()
        error = AppError.Server(503, "unavailable")
        assertFalse(outbox.sendWaiting())
        assertEquals(1, store.sheet?.seq)
    }

    @Test
    fun `answers that were not handed in stay on the phone`() = runTest {
        outbox.keep(sheet(3))
        assertTrue(outbox.sendWaiting())
        assertTrue(arrived.isEmpty())
        assertEquals(3, store.sheet?.seq)
    }

    @Test
    fun `a try picked up again brings its answers`() = runTest {
        outbox.keep(sheet(3))
        val (attempt, kept) = outbox.open({ "one" }, idOf = { it })
        assertEquals("one", attempt)
        assertEquals(listOf("answer 3"), kept?.answers?.get("q"))
    }

    @Test
    fun `a new try starts empty and forgets the old one`() = runTest {
        outbox.keep(sheet(3))
        assertNull(outbox.open({ "two" }, idOf = { it }).second)
        assertNull(store.sheet)
    }

    @Test
    fun `answers handed in go before a new try starts`() = runTest {
        submitOffline()
        outbox.open({ assertEquals("the old try is closed by now", 1, arrived.size) }, idOf = { "two" })
        outbox.takeLate()

        submitOffline()
        error = AppError.Offline(IOException())
        var started = false
        assertTrue(runCatching { outbox.open({ started = true }, idOf = { "two" }) }.isFailure)
        assertFalse(started)
    }

    @Test
    fun `leaving while the answers are on their way hands them to the background`() = runTest {
        answer = { CompletableDeferred<Unit>().await() }
        val screen = launch { outbox.submit(sheet(1, submit = true)) }
        runCurrent()
        screen.cancel()
        runCurrent()
        assertEquals(1, asksForLater)
        assertEquals(1, store.sheet?.seq)
    }
}
