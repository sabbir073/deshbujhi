package com.smartlab.deshbujhi.feature.round

import androidx.lifecycle.ViewModelStore
import com.smartlab.deshbujhi.core.data.RoundCalls
import com.smartlab.deshbujhi.core.model.AnswerItem
import com.smartlab.deshbujhi.core.model.AnswerSheet
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.ErrorCodes
import com.smartlab.deshbujhi.core.model.Question
import com.smartlab.deshbujhi.core.model.QuestionType
import com.smartlab.deshbujhi.core.model.RoundAttempt
import com.smartlab.deshbujhi.core.model.RoundOpening
import com.smartlab.deshbujhi.core.model.RoundOutcome
import com.smartlab.deshbujhi.core.model.RoundResult
import com.smartlab.deshbujhi.core.notifications.OutsideClock
import com.smartlab.deshbujhi.core.notifications.RunningRound
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RoundViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val store = ViewModelStore()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private inner class FakeCalls(private val scope: TestScope) : RoundCalls {
        var offline = false
        var connected = true

        /** How long the server takes for a submit. */
        var slowMillis = 0L
        var refusal: AppError? = null

        /** The server ended the round: it takes no more answers, and a submit brings the result. */
        var closed = false
        val kept = mutableListOf<Pair<Int, AnswerSheet>>()
        val saved = mutableListOf<Pair<Int, AnswerSheet>>()
        val submits = mutableListOf<Pair<Int, AnswerSheet>>()
        var sentLater = 0

        override suspend fun openRound(level: Int, round: Int, launchId: String) = RoundOpening.Running(attempt)

        override fun keepAnswers(attemptId: String, seq: Int, answers: AnswerSheet) {
            kept += seq to answers
        }

        override suspend fun saveAnswers(attemptId: String, seq: Int, answers: AnswerSheet) {
            fail()
            if (closed) throw AppError.Server(409, ErrorCodes.ATTEMPT_SUBMITTED)
            saved += seq to answers
        }

        override suspend fun submit(attemptId: String, seq: Int, answers: AnswerSheet): RoundOutcome {
            submits += seq to answers
            delay(slowMillis)
            fail()
            return outcome
        }

        override fun sendKeptLater() {
            sentLater++
        }

        override fun online() = connected

        override fun millisUntil(deadlineEpochMillis: Long) = deadlineEpochMillis - scope.currentTime

        private fun fail() {
            if (offline) throw AppError.Offline(IOException())
            refusal?.let { throw it }
        }
    }

    private class FakeClock : OutsideClock {
        val finished = mutableListOf<Boolean>()
        override fun running(round: RunningRound) = Unit
        override fun finished(timeUp: Boolean) {
            finished += timeUp
        }
    }

    private val clock = FakeClock()

    /** Runs [body] with an open round, and closes the round after it: its clock would tick for ever. */
    private fun round(body: suspend TestScope.(RoundViewModel, FakeCalls) -> Unit) = runTest(dispatcher) {
        val calls = FakeCalls(this)
        val viewModel = RoundViewModel(1, 2, "launch", calls, clock, flowOf(true), {}, {})
        store.put("round", viewModel)
        runCurrent()
        try {
            body(viewModel, calls)
        } finally {
            store.clear()
        }
    }

    private fun RoundViewModel.playing() = state.value as RoundUiState.Playing

    @Test
    fun `an answer is on the phone at once and on the server a moment later`() = round { viewModel, calls ->
        viewModel.selectOption("a")
        assertEquals(listOf(4 to mapOf("q1" to listOf("a"))), calls.kept)
        assertTrue(calls.saved.isEmpty())

        advanceTimeBy(700)
        assertEquals(calls.kept, calls.saved)
    }

    @Test
    fun `leaving before the answer is sent hands it to the background`() = round { viewModel, calls ->
        viewModel.selectOption("a")
        store.clear()
        assertEquals(1, calls.sentLater)
    }

    @Test
    fun `leaving with everything sent asks for nothing`() = round { viewModel, calls ->
        viewModel.selectOption("a")
        advanceTimeBy(700)
        store.clear()
        assertEquals(0, calls.sentLater)
    }

    @Test
    fun `a submit without a network locks the answers and goes out when it is back`() = round { viewModel, calls ->
        viewModel.selectOption("a")
        calls.offline = true
        viewModel.submit()
        runCurrent()
        assertTrue(viewModel.playing().waitingForNetwork)
        assertFalse(viewModel.playing().submitFailed)
        assertEquals("no clock runs for a round that is handed in", listOf(false), clock.finished)

        viewModel.selectOption("b")
        assertEquals(listOf("a"), viewModel.playing().answers["q1"])

        calls.offline = false
        advanceTimeBy(5100)
        assertEquals(RoundUiState.Finished("attempt"), viewModel.state.value)
        assertEquals(listOf("a"), calls.submits.last().second["q1"])
        assertTrue("every try is newer than the one before", calls.submits[0].first < calls.submits[1].first)
    }

    @Test
    fun `without any network the player hears so at once`() = round { viewModel, calls ->
        calls.connected = false
        calls.offline = true
        calls.slowMillis = 7000
        viewModel.submit()
        runCurrent()
        assertEquals(SubmitWait.NO_NETWORK, viewModel.playing().wait)
        assertTrue("still trying", viewModel.playing().submitting)
    }

    @Test
    fun `a slow submit is explained after two seconds`() = round { viewModel, calls ->
        calls.slowMillis = 4000
        viewModel.submit()
        advanceTimeBy(1900)
        assertEquals(null, viewModel.playing().wait)
        advanceTimeBy(200)
        assertEquals(SubmitWait.SLOW, viewModel.playing().wait)
        advanceTimeBy(2000)
        assertEquals(RoundUiState.Finished("attempt"), viewModel.state.value)
    }

    @Test
    fun `a slow submit the server refuses gives the round back`() = round { viewModel, calls ->
        calls.slowMillis = 4000
        calls.refusal = AppError.Server(500, "internal")
        viewModel.submit()
        advanceTimeBy(4100)
        assertEquals(null, viewModel.playing().wait)
        assertTrue(viewModel.playing().submitFailed)
    }

    @Test
    fun `leaving a round that waits for a network leaves it to the submit`() = round { viewModel, calls ->
        viewModel.selectOption("a")
        calls.offline = true
        viewModel.submit()
        runCurrent()
        store.clear()
        assertEquals(0, calls.sentLater)
    }

    @Test
    fun `an error of the server is told and the round stays open`() = round { viewModel, calls ->
        calls.refusal = AppError.Server(500, "internal")
        viewModel.submit()
        runCurrent()
        assertTrue(viewModel.playing().submitFailed)
        assertFalse(viewModel.playing().waitingForNetwork)
    }

    @Test
    fun `a round the server has closed goes to its result`() = round { viewModel, calls ->
        calls.closed = true
        viewModel.selectOption("a")
        advanceTimeBy(700)
        assertEquals(RoundUiState.Finished("attempt"), viewModel.state.value)
    }

    @Test
    fun `the round is handed in when its time is over`() = round { viewModel, calls ->
        viewModel.selectOption("a")
        advanceTimeBy(60_500)
        assertEquals(RoundUiState.Finished("attempt"), viewModel.state.value)
        assertEquals(1, calls.submits.size)
        assertEquals(listOf(true), clock.finished)
    }

    private companion object {
        val attempt = RoundAttempt(
            id = "attempt",
            levelNumber = 1,
            roundNumber = 2,
            deadlineEpochMillis = 60_000,
            timeLimitSeconds = 60,
            questions = listOf(
                Question("q1", QuestionType.MCQ, "?", listOf(AnswerItem("a", "A", null), AnswerItem("b", "B", null))),
            ),
            answers = emptyMap(),
            answersSeq = 3,
        )
        val outcome = RoundOutcome(
            RoundResult("attempt", 1, 2, 1, 1, true, 3, 10, false, 10, 0), null, false, null, null, 1,
        )
    }
}
