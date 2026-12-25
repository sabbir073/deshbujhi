package com.smartlab.deshbujhi.feature.round

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import com.smartlab.deshbujhi.core.data.DuelCalls
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.Duel
import com.smartlab.deshbujhi.core.model.DuelPlay
import com.smartlab.deshbujhi.core.model.DuelSide
import com.smartlab.deshbujhi.core.model.DuelSideState
import com.smartlab.deshbujhi.core.model.DuelState
import com.smartlab.deshbujhi.core.model.ErrorCodes
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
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
class DuelViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val store = ViewModelStore()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class FakeDuels(var now: Duel) : DuelCalls {
        var error: AppError? = null
        val calls = mutableListOf<String>()

        private fun hear(call: String) {
            calls += call
            error?.let { throw it }
        }

        override suspend fun duel(code: String) = now
        override suspend fun accept(code: String): Duel {
            hear("accept")
            now = now.copy(accepted = true)
            return now
        }
        override suspend fun decline(code: String) = hear("decline")
        override suspend fun start(code: String): DuelPlay {
            hear("start")
            return DuelPlay(now, 60_000, emptyList())
        }
        override suspend fun answer(code: String, questionId: String, itemIds: List<String>) = now
        override suspend fun challenge(opponentId: String, levelNumber: Int?): Duel {
            hear("challenge")
            return now.copy(code = "NEW234")
        }
        override fun millisUntil(epochMillis: Long) = epochMillis
    }

    /** Every view model is closed at the end, so no clock runs on. */
    private fun duelTest(
        duel: Duel,
        acceptAtOnce: Boolean = false,
        error: AppError? = null,
        check: suspend (DuelViewModel, FakeDuels, settle: () -> Unit) -> Unit,
    ) = runTest(dispatcher) {
        val duels = FakeDuels(duel).also { it.error = error }
        val viewModel = DuelViewModel("K7P4Q2", acceptAtOnce, duels)
        store.put("duel", viewModel as ViewModel)
        runCurrent()
        check(viewModel, duels) { runCurrent() }
        store.clear()
    }

    private val DuelViewModel.waiting get() = state.value as DuelUiState.Waiting

    @Test
    fun `the one who called waits and cannot play`() = duelTest(duel(sent = true, accepted = false)) { viewModel, duels, settle ->
        assertTrue(viewModel.waiting.duel.calling)
        viewModel.start()
        viewModel.accept()
        settle()
        assertTrue(duels.calls.isEmpty())

        duels.now = duels.now.copy(accepted = true)
        viewModel.refresh()
        settle()
        assertTrue("after the yes it is their turn", viewModel.waiting.duel.myTurn)
    }

    @Test
    fun `the called player accepts and can play`() = duelTest(duel(sent = false, accepted = false)) { viewModel, duels, settle ->
        viewModel.accept()
        viewModel.accept()
        assertTrue(viewModel.waiting.busy)
        settle()
        assertEquals("one yes for two taps", listOf("accept"), duels.calls)
        assertTrue(viewModel.waiting.duel.myTurn)
        assertFalse(viewModel.waiting.busy)
        viewModel.start()
        settle()
        assertTrue(viewModel.state.value is DuelUiState.Playing)
    }

    @Test
    fun `the button of the notification accepts by itself`() = duelTest(duel(sent = false, accepted = false), acceptAtOnce = true) { viewModel, duels, _ ->
        assertEquals(listOf("accept"), duels.calls)
        assertTrue(viewModel.waiting.duel.myTurn)
    }

    @Test
    fun `it never accepts for the one who called`() = duelTest(duel(sent = true, accepted = false), acceptAtOnce = true) { viewModel, duels, _ ->
        assertTrue(duels.calls.isEmpty())
        assertTrue(viewModel.waiting.duel.calling)
    }

    @Test
    fun `without a network the invitation stays and says so`() =
        duelTest(duel(sent = false, accepted = false), acceptAtOnce = true, error = AppError.Offline(IOException())) { viewModel, duels, settle ->
            assertEquals(DuelUiState.Waiting.Problem.OFFLINE, viewModel.waiting.problem)
            assertFalse(viewModel.waiting.busy)
            duels.error = null
            viewModel.accept()
            settle()
            assertTrue(viewModel.waiting.duel.accepted)
        }

    @Test
    fun `both can end it before the yes`() {
        for (sent in listOf(true, false)) {
            duelTest(duel(sent, accepted = false)) { viewModel, duels, settle ->
                viewModel.decline()
                settle()
                assertEquals(listOf("decline"), duels.calls)
                assertTrue(viewModel.left.value)
            }
        }
    }

    @Test
    fun `an invitation taken back meanwhile shows as over`() = duelTest(duel(sent = false, accepted = false)) { viewModel, duels, settle ->
        duels.error = AppError.Server(409, ErrorCodes.DUEL_OVER)
        duels.now = duels.now.copy(state = DuelState.EXPIRED, declined = true)
        viewModel.accept()
        settle()
        assertTrue((viewModel.state.value as DuelUiState.Over).duel.declined)
        assertFalse(viewModel.left.value)
    }

    @Test
    fun `a start before the yes goes back to waiting`() = duelTest(duel(sent = true, accepted = true)) { viewModel, duels, settle ->
        duels.error = AppError.Server(409, ErrorCodes.DUEL_NOT_ACCEPTED)
        duels.now = duels.now.copy(accepted = false)
        viewModel.start()
        settle()
        assertTrue(viewModel.waiting.duel.calling)
    }

    @Test
    fun `a look that fails on the way changes nothing`() = duelTest(duel(sent = true, accepted = true)) { viewModel, duels, settle ->
        // The part was opened on another phone, and the questions do not arrive.
        duels.now = duels.now.copy(me = duels.now.me.copy(state = DuelSideState.PLAYING))
        duels.error = AppError.Offline(IOException())
        viewModel.refresh()
        settle()
        assertTrue(viewModel.state.value is DuelUiState.Waiting)
    }

    @Test
    fun `calling again opens the new duel`() =
        duelTest(duel(sent = true, accepted = false, state = DuelState.EXPIRED)) { viewModel, duels, settle ->
            viewModel.rematch()
            settle()
            assertEquals(listOf("challenge"), duels.calls)
            assertEquals("NEW234", viewModel.rematch.value)
        }

    private fun duel(sent: Boolean, accepted: Boolean, state: DuelState = DuelState.OPEN): Duel {
        val side = DuelSide("me", "আমি", null, null, DuelSideState.WAITING, emptyList(), 0, 0, 0, 0)
        return Duel(
            "K7P4Q2", null, null, null, state, null, sent, 0, 5, 120, side, side.copy(userId = "rima", displayName = "রিমা"), 0, 0, accepted,
        )
    }
}
