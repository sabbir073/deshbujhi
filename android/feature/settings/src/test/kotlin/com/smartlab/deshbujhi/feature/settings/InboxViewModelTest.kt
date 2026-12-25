package com.smartlab.deshbujhi.feature.settings

import com.smartlab.deshbujhi.core.model.Announcement
import com.smartlab.deshbujhi.core.model.AnnouncementKind
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.ErrorCodes
import com.smartlab.deshbujhi.core.model.Inbox
import com.smartlab.deshbujhi.core.model.Notice
import com.smartlab.deshbujhi.core.model.NoticeKind
import com.smartlab.deshbujhi.core.model.NoticeList
import java.io.IOException
import java.time.Instant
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InboxViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val rima = "0f8b6a52-3c1d-4e7f-9a2b-5d6c7e8f9a0b"

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val request = notice("request", NoticeKind.FRIEND_REQUEST, rima, day = 4)
    private val invite = notice("invite", NoticeKind.DUEL_INVITE, "K7P4Q2", day = 2)
    private val work = notice("work", NoticeKind.CLASS_WORK, rima, day = 1).copy(actionable = false)

    private inner class FakeInbox : InboxSource {
        override val messages = MutableStateFlow<Inbox?>(null)
        override val notices = MutableStateFlow<NoticeList?>(null)
        var messagesError: AppError? = null
        var noticesError: AppError? = null
        var answerError: AppError? = null
        val calls = mutableListOf<String>()
        var reads = 0

        override suspend fun refreshMessages() {
            messagesError?.let { throw it }
            messages.value = Inbox(listOf(message("event", AnnouncementKind.EVENT, day = 3)), unread = 1)
        }
        override suspend fun refreshNotices() {
            noticesError?.let { throw it }
            notices.value = NoticeList(listOf(request, invite, work), unread = 3)
        }
        override suspend fun markNoticesRead() {
            val list = notices.value ?: return
            if (list.unread == 0) return
            reads++
            notices.value = NoticeList(list.items.map { it.copy(read = true) }, unread = 0)
        }
        override suspend fun acceptFriend(userId: String) = hear("accept $userId")
        override suspend fun removeFriend(userId: String) = hear("remove $userId")
        override suspend fun declineDuel(code: String) = hear("decline $code")

        private fun hear(call: String) {
            calls += call
            answerError?.let { throw it }
        }
    }

    private val source = FakeInbox()

    private val InboxViewModel.ready get() = state.value as InboxUiState.Ready

    private fun inboxTest(check: (InboxViewModel, settle: () -> Unit) -> Unit) = runTest(dispatcher) {
        val viewModel = InboxViewModel(source)
        viewModel.load()
        advanceUntilIdle()
        check(viewModel) { advanceUntilIdle() }
    }

    @Test
    fun `notices and messages stand together, the newest first`() = inboxTest { viewModel, _ ->
        assertEquals(listOf("notice-request", "message-event", "notice-invite", "notice-work"), viewModel.ready.all.map { it.key })
        viewModel.filter(InboxFilter.PLAYERS)
        assertEquals(listOf("notice-request", "notice-invite"), viewModel.ready.shown.map { it.key })
        viewModel.filter(InboxFilter.CLASSES)
        assertEquals(listOf("notice-work"), viewModel.ready.shown.map { it.key })
        viewModel.filter(InboxFilter.EVENTS)
        assertEquals(listOf("message-event"), viewModel.ready.shown.map { it.key })
    }

    @Test
    fun `seen is read, and the dots stay for this visit`() = inboxTest { viewModel, settle ->
        assertEquals(1, source.reads)
        assertEquals(0, source.notices.value!!.unread)
        assertTrue(viewModel.ready.all.all { viewModel.ready.isNew(it) })

        val late = notice("late", NoticeKind.DUEL_TURN, "K7P4Q2", day = 5)
        source.notices.value = NoticeList(listOf(late), unread = 1)
        settle()
        assertEquals("what arrives on the open page is seen too", 2, source.reads)

        viewModel.hidden()
        source.notices.value = NoticeList(listOf(late.copy(id = "later")), unread = 1)
        settle()
        assertEquals("nobody looked", 2, source.reads)
    }

    @Test
    fun `an answer takes the place of the buttons`() = inboxTest { viewModel, settle ->
        viewModel.acceptFriend(request)
        viewModel.acceptFriend(request)
        viewModel.declineDuel(invite)
        settle()
        assertEquals(listOf("accept $rima", "decline K7P4Q2"), source.calls)
        assertEquals(mapOf("request" to InboxAnswer.ACCEPTED, "invite" to InboxAnswer.DECLINED), viewModel.ready.answers)
        assertTrue(viewModel.ready.busy.isEmpty())
    }

    @Test
    fun `an answer never goes to the wrong thing`() = inboxTest { viewModel, settle ->
        viewModel.acceptFriend(invite)
        viewModel.declineDuel(request)
        viewModel.removeFriend(request.copy(ref = "../me"))
        settle()
        assertTrue(source.calls.isEmpty())
    }

    @Test
    fun `says why an answer did not go through`() = inboxTest { viewModel, settle ->
        source.answerError = AppError.Offline(IOException())
        viewModel.removeFriend(request)
        settle()
        assertEquals(InboxProblem.OFFLINE, viewModel.ready.problem)
        source.answerError = AppError.Server(409, ErrorCodes.FRIEND_LIMIT)
        viewModel.acceptFriend(request)
        settle()
        assertEquals(InboxProblem.LIST_FULL, viewModel.ready.problem)
        source.answerError = AppError.Server(404, "request_not_found")
        viewModel.acceptFriend(request)
        settle()
        assertNull(viewModel.ready.problem)
        assertFalse("request" in viewModel.ready.answers)
    }

    @Test
    fun `one half is enough`() {
        source.noticesError = AppError.Server(500, "internal")
        inboxTest { viewModel, _ -> assertEquals(1, viewModel.ready.all.size) }
    }

    @Test
    fun `fails only when nothing came`() {
        source.noticesError = AppError.Offline(IOException())
        source.messagesError = AppError.Offline(IOException())
        inboxTest { viewModel, settle ->
            assertEquals(InboxUiState.Failed(offline = true), viewModel.state.value)
            source.noticesError = null
            viewModel.load()
            settle()
            assertEquals(3, viewModel.ready.all.size)
        }
    }

    private fun at(day: Int) = Instant.parse("2026-12-0${day}T10:00:00Z")

    private fun notice(id: String, kind: NoticeKind, ref: String, day: Int) =
        Notice(id, kind, "শিরোনাম", "", "", "", null, ref, actionable = true, createdAt = at(day), read = false)

    private fun message(id: String, kind: AnnouncementKind, day: Int) =
        Announcement(id, kind, "শিরোনাম", null, "", null, "", null, null, popup = false, publishedAt = at(day), read = false)
}
