package com.smartlab.deshbujhi.feature.round

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import com.smartlab.deshbujhi.core.data.DailyCalls
import com.smartlab.deshbujhi.core.data.EventCalls
import com.smartlab.deshbujhi.core.model.AnswerItem
import com.smartlab.deshbujhi.core.model.AnswerSheet
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.Badge
import com.smartlab.deshbujhi.core.model.Daily
import com.smartlab.deshbujhi.core.model.DailyAttempt
import com.smartlab.deshbujhi.core.model.DailyResult
import com.smartlab.deshbujhi.core.model.DailyState
import com.smartlab.deshbujhi.core.model.ErrorCodes
import com.smartlab.deshbujhi.core.model.Event
import com.smartlab.deshbujhi.core.model.EventResult
import com.smartlab.deshbujhi.core.model.Question
import com.smartlab.deshbujhi.core.model.QuestionType
import com.smartlab.deshbujhi.core.model.RoundAttempt
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

/** The daily challenge and the event quiz without a network. */
@OptIn(ExperimentalCoroutinesApi::class)
class QuizViewModelsTest {
    private val dispatcher = StandardTestDispatcher()
    private val store = ViewModelStore()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private var error: AppError? = null
    private val kept = mutableListOf<Pair<Int, AnswerSheet>>()
    private val submits = mutableListOf<Pair<Int, AnswerSheet>>()

    private fun hear(seq: Int, answers: AnswerSheet) {
        submits += seq to answers
        error?.let { throw it }
    }

    private inner class FakeDaily(private val scope: TestScope) : DailyCalls {
        var state = DailyState.RUNNING
        var closedOnTheWay = false
        override suspend fun today() = Daily(day, state, 2, 60, 1, 0)
        override suspend fun start(): DailyAttempt {
            if (closedOnTheWay) throw AppError.Server(409, ErrorCodes.DAILY_DONE)
            return DailyAttempt("try", 60_000, 60, questions, answers = mapOf("q1" to listOf("a")), answersSeq = 3)
        }
        override fun keepAnswers(attempt: DailyAttempt, seq: Int, answers: AnswerSheet) {
            kept += seq to answers
        }
        override suspend fun submit(attempt: DailyAttempt, seq: Int, answers: AnswerSheet): DailyResult {
            hear(seq, answers)
            return dailyResult
        }
        override suspend fun result() = dailyResult
        override fun online() = true
        override fun millisUntil(epochMillis: Long) = epochMillis - scope.currentTime
    }

    private inner class FakeEvent(private val scope: TestScope) : EventCalls {
        override suspend fun current() = event
        override suspend fun start() =
            RoundAttempt("try", 0, 0, 60_000, 60, questions, answers = mapOf("q1" to listOf("a")), answersSeq = 3)
        override fun keepAnswers(attempt: RoundAttempt, seq: Int, answers: AnswerSheet) {
            kept += seq to answers
        }
        override suspend fun submit(attempt: RoundAttempt, seq: Int, answers: AnswerSheet): EventResult {
            hear(seq, answers)
            return eventResult
        }
        override fun online() = true
        override fun millisUntil(epochMillis: Long) = epochMillis - scope.currentTime
    }

    /** Runs [body], and closes the screen after it: its clock would tick for ever. */
    private fun <T : ViewModel> screen(make: TestScope.() -> T, body: suspend TestScope.(T) -> Unit) = runTest(dispatcher) {
        val viewModel = make()
        store.put("quiz", viewModel)
        runCurrent()
        try {
            body(viewModel)
        } finally {
            store.clear()
        }
    }

    private fun daily(set: FakeDaily.() -> Unit = {}, body: suspend TestScope.(DailyViewModel) -> Unit) =
        screen({ DailyViewModel(FakeDaily(this).apply(set), { null }, {}) }, body)

    private fun event(body: suspend TestScope.(EventViewModel) -> Unit) = screen({ EventViewModel(FakeEvent(this), { null }, {}) }) {
        it.start()
        runCurrent()
        body(it)
    }

    private val DailyViewModel.playing get() = state.value as DailyUiState.Playing
    private val EventViewModel.round get() = (state.value as EventUiState.Playing).round

    @Test
    fun `a daily try picked up again goes on where it was left`() = daily { viewModel ->
        assertEquals(listOf("a"), viewModel.playing.answers["q1"])
        assertEquals(1, viewModel.playing.index)
    }

    @Test
    fun `a daily answer is on the phone at once`() = daily { viewModel ->
        viewModel.selectOption("b")
        assertEquals(listOf(4 to mapOf("q1" to listOf("a"), "q2" to listOf("b"))), kept)
    }

    @Test
    fun `a daily submit waits for the network and goes out when it is back`() = daily { viewModel ->
        error = AppError.Offline(IOException())
        viewModel.submit()
        runCurrent()
        assertEquals(SubmitWait.NO_NETWORK, viewModel.playing.wait)
        assertFalse(viewModel.playing.submitFailed)
        viewModel.selectOption("b")
        assertTrue("handed in answers stay as they are", kept.isEmpty())

        error = null
        advanceTimeBy(5100)
        assertEquals(DailyUiState.Done(dailyResult, null), viewModel.state.value)
        assertTrue(submits[0].first < submits[1].first)
    }

    @Test
    fun `a daily try the server has closed shows its result`() = daily { viewModel ->
        error = AppError.Server(409, ErrorCodes.DAILY_DONE)
        viewModel.submit()
        runCurrent()
        assertEquals(DailyUiState.Done(dailyResult, null), viewModel.state.value)
    }

    @Test
    fun `a daily try that was handed in on the way back opens its result`() = daily({ closedOnTheWay = true }) { viewModel ->
        assertEquals(DailyUiState.Done(dailyResult, null), viewModel.state.value)
    }

    @Test
    fun `an event quiz picked up again has its answers and keeps every new one`() = event { viewModel ->
        assertEquals(listOf("a"), viewModel.round.answers["q1"])
        viewModel.next()
        assertTrue("a move alone changes nothing", kept.isEmpty())
        viewModel.selectOption("b")
        assertEquals(listOf(4 to mapOf("q1" to listOf("a"), "q2" to listOf("b"))), kept)
    }

    @Test
    fun `an event submit waits for the network and goes out when it is back`() = event { viewModel ->
        error = AppError.Offline(IOException())
        viewModel.submit()
        runCurrent()
        assertTrue(viewModel.round.waitingForNetwork)
        viewModel.selectOption("b")
        assertEquals(listOf("a"), viewModel.round.answers["q1"])

        error = null
        advanceTimeBy(5100)
        assertEquals(EventUiState.Done(event, eventResult, null), viewModel.state.value)
    }

    @Test
    fun `an event try that is gone leads back to its page`() = event { viewModel ->
        error = AppError.Server(404, ErrorCodes.EVENT_NOT_STARTED)
        viewModel.submit()
        runCurrent()
        assertTrue(viewModel.state.value is EventUiState.Page)
    }

    private companion object {
        val day: LocalDate = LocalDate.of(2026, 12, 25)
        val questions = listOf("q1", "q2").map {
            Question(it, QuestionType.MCQ, "?", listOf(AnswerItem("a", "A", null), AnswerItem("b", "B", null)))
        }
        val dailyResult = DailyResult(day, 1, 2, 1, null, 0, emptyList())
        val eventResult = EventResult(1, 2, 1, 1, null, emptyList())
        val event = Event(
            key = "k", theme = "custom", imageUrl = null, accent = "", titleBn = "", titleEn = "", introBn = "", introEn = "",
            greetingBn = "", greetingEn = "", themedHome = true, date = day, endsAtEpochMillis = 1_000_000, questionCount = 2,
            timeLimitSeconds = 60, badgeScore = 1, players = 0, badge = Badge("b", "", "", "", "", "star", "gold", false, null, 0),
            leaders = emptyList(), me = null,
        )
    }
}
