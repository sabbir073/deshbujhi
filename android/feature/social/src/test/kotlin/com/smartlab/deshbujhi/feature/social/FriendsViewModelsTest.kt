package com.smartlab.deshbujhi.feature.social

import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.Duel
import com.smartlab.deshbujhi.core.model.DuelSide
import com.smartlab.deshbujhi.core.model.DuelSideState
import com.smartlab.deshbujhi.core.model.DuelState
import com.smartlab.deshbujhi.core.model.ErrorCodes
import com.smartlab.deshbujhi.core.model.Friend
import com.smartlab.deshbujhi.core.model.FriendList
import com.smartlab.deshbujhi.core.model.PlayerCard
import com.smartlab.deshbujhi.core.model.PlayerReportReason
import com.smartlab.deshbujhi.core.model.Relation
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FriendsViewModelsTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private class FakeFriends : FriendsSource {
        override val news = MutableStateFlow(0)
        var list = FriendList("AYSH7Q2", 200, listOf(friend("rima")), listOf(friend("tuhin")), listOf(friend("mitu")))
        var duels = listOf(duel("TURN22", sent = true, accepted = false), duel("CALL22", sent = false, accepted = false))
        var error: AppError? = null
        var duelsFail = false
        val calls = mutableListOf<String>()
        var loads = 0
        var seen = 0

        private fun hear(call: String) {
            calls += call
            error?.let { throw it }
        }

        override suspend fun friends(): FriendList {
            loads++
            return list
        }
        override suspend fun duels() = if (duelsFail) throw AppError.Server(500, "internal") else duels
        override suspend fun accept(userId: String) {
            hear("accept $userId")
            list = list.copy(requests = emptyList(), friends = list.friends + list.requests)
        }
        override suspend fun remove(userId: String) {
            hear("remove $userId")
            list = list.copy(
                requests = list.requests.filterNot { it.userId == userId },
                friends = list.friends.filterNot { it.userId == userId },
                sent = list.sent.filterNot { it.userId == userId },
            )
        }
        override suspend fun acceptDuel(code: String) = hear("accept duel $code")
        override suspend fun declineDuel(code: String) = hear("decline duel $code")
        override fun millisUntil(epochMillis: Long) = epochMillis
        override fun shown() {
            seen++
        }
    }

    private val source = FakeFriends()

    private val FriendsViewModel.ready get() = state.value as FriendsUiState.Ready

    private fun friendsTest(check: (FriendsViewModel, settle: () -> Unit) -> Unit) = runTest(dispatcher) {
        val viewModel = FriendsViewModel(source)
        viewModel.load()
        advanceUntilIdle()
        check(viewModel) { advanceUntilIdle() }
    }

    @Test
    fun `shows requests both ways and the duel that waits for the player first`() = friendsTest { viewModel, _ ->
        assertEquals(listOf("rima"), viewModel.ready.list.requests.map { it.userId })
        assertEquals(listOf("mitu"), viewModel.ready.list.sent.map { it.userId })
        assertEquals(listOf("CALL22", "TURN22"), viewModel.ready.duels.map { it.code })
        assertEquals("the shade is cleared", 1, source.seen)
    }

    @Test
    fun `accepts, removes and cancels`() = friendsTest { viewModel, settle ->
        viewModel.accept("rima")
        viewModel.accept("rima")
        settle()
        viewModel.remove("mitu")
        settle()
        assertEquals(listOf("accept rima", "remove mitu"), source.calls)
        assertEquals(listOf("tuhin", "rima"), viewModel.ready.list.friends.map { it.userId })
        assertTrue(viewModel.ready.list.sent.isEmpty())
        assertTrue(viewModel.ready.busy.isEmpty())
    }

    @Test
    fun `says why an answer did not go through`() = friendsTest { viewModel, settle ->
        source.error = AppError.Offline(IOException())
        viewModel.accept("rima")
        settle()
        assertEquals(FriendsProblem.OFFLINE, viewModel.ready.problem)
        source.error = AppError.Server(409, ErrorCodes.FRIEND_LIMIT)
        viewModel.accept("rima")
        settle()
        assertEquals(FriendsProblem.LIST_FULL, viewModel.ready.problem)
        source.error = AppError.Server(404, "request_not_found")
        viewModel.accept("rima")
        settle()
        assertNull("the fresh list tells it", viewModel.ready.problem)
    }

    @Test
    fun `a yes to a duel opens it, a no does not`() = friendsTest { viewModel, settle ->
        viewModel.declineDuel("CALL22")
        settle()
        assertNull(viewModel.opened.value)
        viewModel.acceptDuel("CALL22")
        settle()
        assertEquals("CALL22", viewModel.opened.value)
        viewModel.duelOpened()
        assertNull(viewModel.opened.value)
    }

    @Test
    fun `a new request shows up by itself`() = friendsTest { viewModel, settle ->
        source.list = source.list.copy(requests = listOf(friend("noor"), friend("rima")))
        source.news.value++
        settle()
        assertEquals(2, viewModel.ready.list.requests.size)
        assertEquals(2, source.loads)
    }

    @Test
    fun `with the list out of sight a new request keeps its notification`() = friendsTest { viewModel, settle ->
        viewModel.hidden()
        source.news.value++
        settle()
        assertEquals(1, source.loads)
        assertEquals(1, source.seen)
    }

    @Test
    fun `friends show without the duels`() {
        source.duelsFail = true
        friendsTest { viewModel, _ ->
            assertTrue(viewModel.ready.duels.isEmpty())
            assertEquals(1, viewModel.ready.list.friends.size)
        }
    }

    @Test
    fun `a long list can be searched, by name and by username`() {
        source.list = source.list.copy(friends = List(9) { friend("player$it") } + friend("rima", name = "রিমা"))
        friendsTest { viewModel, _ ->
            assertTrue(viewModel.ready.searchable)
            viewModel.search("রিম")
            assertEquals(listOf("rima"), viewModel.ready.shown.map { it.userId })
            viewModel.search("@PLAYER3 ")
            assertEquals(listOf("player3"), viewModel.ready.shown.map { it.userId })
            viewModel.search("")
            assertEquals(10, viewModel.ready.shown.size)
        }
    }

    private class FakePlayer(var relation: Relation) : PlayerSource {
        val calls = mutableListOf<String>()
        override suspend fun player(userId: String) =
            PlayerCard(userId, "rima", "রিমা", null, null, null, null, 3, 100, 4, 1, 2, 0, 0, null, relation)
        override suspend fun add(userId: String) = turn("add", Relation.REQUESTED)
        override suspend fun accept(userId: String) = turn("accept", Relation.FRIENDS)
        override suspend fun remove(userId: String) = turn("remove", Relation.NONE)
        override suspend fun block(userId: String) = turn("block", Relation.BLOCKED)
        override suspend fun unblock(userId: String) = turn("unblock", Relation.NONE)
        override suspend fun report(userId: String, reason: PlayerReportReason) = turn("report", relation)

        private fun turn(call: String, next: Relation) {
            calls += call
            relation = next
        }
    }

    @Test
    fun `every relation has its next step on the profile`() {
        val steps = mapOf(
            Relation.NONE to "add", Relation.REQUESTED to "remove", Relation.INCOMING to "accept", Relation.BLOCKED to "unblock",
        )
        for ((relation, step) in steps) {
            val player = FakePlayer(relation)
            playerTest(player) { viewModel, settle ->
                viewModel.friendAction()
                settle()
                assertEquals(listOf(step), player.calls)
                assertEquals(player.relation, (viewModel.state.value as PlayerUiState.Ready).card.relation)
            }
        }
    }

    @Test
    fun `a request can be turned down on the profile`() {
        val player = FakePlayer(Relation.INCOMING)
        playerTest(player) { viewModel, settle ->
            viewModel.removeFriend()
            settle()
            assertEquals(listOf("remove"), player.calls)
            assertEquals(Relation.NONE, (viewModel.state.value as PlayerUiState.Ready).card.relation)
        }
    }

    private fun playerTest(player: FakePlayer, check: (PlayerViewModel, settle: () -> Unit) -> Unit) = runTest(dispatcher) {
        val viewModel = PlayerViewModel("rima", player as PlayerSource)
        viewModel.load()
        advanceUntilIdle()
        check(viewModel) { advanceUntilIdle() }
    }
}

private fun friend(id: String, name: String = id) =
    Friend(id, id, name, null, null, null, null, 1, 0, 0, playedToday = false, relation = Relation.FRIENDS)

private fun duel(code: String, sent: Boolean, accepted: Boolean): Duel {
    val side = DuelSide("rima", "রিমা", null, null, DuelSideState.WAITING, emptyList(), 0, 0, 0, 0)
    return Duel(code, null, null, null, DuelState.OPEN, null, sent, 1, 5, 120, side, side, 0, 0, accepted)
}
