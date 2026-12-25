package com.smartlab.deshbujhi.feature.home

import com.smartlab.deshbujhi.core.data.HomeData
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.Inbox
import com.smartlab.deshbujhi.core.model.Level
import com.smartlab.deshbujhi.core.model.NoticeList
import com.smartlab.deshbujhi.core.model.Player
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class FakeSource(var prepared: HomeData? = null) : HomeSource {
        override val inbox = MutableStateFlow<Inbox?>(null)
        override val notices = MutableStateFlow<NoticeList?>(null)
        override val waitingRequests = MutableStateFlow(0)
        override val googleClientId = "client"
        var error: AppError? = null
        var data = home(level = 2)
        var loads = 0

        override fun takePrepared() = prepared.also { prepared = null }
        override suspend fun load(): HomeData {
            loads++
            error?.let { throw it }
            return data
        }
        override suspend fun light(): HomeLight? = throw AppError.Server(500, "internal")
        override suspend fun refreshInbox() {
            inbox.value = Inbox(emptyList(), unread = 1)
        }
        override suspend fun refreshNotices() {
            notices.value = NoticeList(emptyList(), unread = 2)
        }
        override suspend fun refreshRequests() {
            waitingRequests.value = 3
        }
        override fun runningRound(level: Int) = 4.takeIf { level == 2 }
        override fun runningMinutes(level: Int) = null
    }

    private val HomeViewModel.ready get() = state.value as HomeUiState.Ready

    @Test
    fun `what the opening screen loaded stands there at once and is not loaded again`() = runTest(dispatcher) {
        val source = FakeSource(prepared = home(level = 1))
        val viewModel = HomeViewModel(source)
        assertEquals(1, viewModel.ready.level.number)

        viewModel.load()
        advanceUntilIdle()
        assertEquals(0, source.loads)

        viewModel.load()
        advanceUntilIdle()
        assertEquals("the next time it is fresh from the server", 1, source.loads)
        assertEquals(2, viewModel.ready.level.number)
    }

    @Test
    fun `loads by itself when nothing was prepared`() = runTest(dispatcher) {
        val viewModel = HomeViewModel(FakeSource())
        assertEquals(HomeUiState.Loading, viewModel.state.value)
        viewModel.load()
        advanceUntilIdle()
        assertEquals(4, viewModel.ready.runningRound)
        assertTrue(viewModel.ready.canSignIn)
        assertEquals("the bell counts messages and notices", 3, viewModel.ready.unread)
        assertEquals(3, viewModel.ready.waitingRequests)
    }

    @Test
    fun `the numbers follow what is read and answered elsewhere`() = runTest(dispatcher) {
        val source = FakeSource()
        val viewModel = HomeViewModel(source)
        viewModel.load()
        advanceUntilIdle()
        source.notices.value = NoticeList(emptyList(), unread = 0)
        source.waitingRequests.value = 0
        advanceUntilIdle()
        assertEquals(1, viewModel.ready.unread)
        assertEquals(0, viewModel.ready.waitingRequests)
    }

    @Test
    fun `keeps the screen when the network is gone`() = runTest(dispatcher) {
        val source = FakeSource(prepared = home(level = 1))
        val viewModel = HomeViewModel(source)
        viewModel.load()
        advanceUntilIdle()
        source.error = AppError.Offline(IOException())
        viewModel.load()
        advanceUntilIdle()
        assertEquals(1, viewModel.ready.level.number)
    }

    @Test
    fun `tells why it could not open`() = runTest(dispatcher) {
        val source = FakeSource().apply { error = AppError.Offline(IOException()) }
        val viewModel = HomeViewModel(source)
        viewModel.load()
        advanceUntilIdle()
        assertEquals(HomeUiState.Failed(offline = true), viewModel.state.value)

        source.error = AppError.Server(500, "internal")
        viewModel.load()
        advanceUntilIdle()
        assertEquals(HomeUiState.Failed(offline = false), viewModel.state.value)
    }

    @Test
    fun `says so when no level is published`() = runTest(dispatcher) {
        val source = FakeSource().apply { data = data.copy(level = null) }
        val viewModel = HomeViewModel(source)
        viewModel.load()
        advanceUntilIdle()
        assertEquals(HomeUiState.NoLevels, viewModel.state.value)
        assertFalse(viewModel.state.value is HomeUiState.Ready)
    }
}

private fun home(level: Int) = HomeData(
    player = Player(
        id = "me", isGuest = true, username = "me", displayName = "Me", avatar = null, avatarUrl = null, xpTotal = 0, coins = 0,
        currentLevel = level, streakCurrent = 0, streakBest = 0, shields = 0, playedToday = false, profileComplete = true,
        districtId = null, areaType = null,
    ),
    level = Level(level, "লেভেল", "Level", "", 600, 10, 90, passed = false, commentBn = null, rounds = emptyList()),
    allLevelsPassed = false,
    event = null,
    daily = null,
)
