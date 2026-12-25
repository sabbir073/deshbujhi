package com.smartlab.deshbujhi.core.notifications

import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.ErrorCodes
import com.smartlab.deshbujhi.core.model.NoticeGroup
import com.smartlab.deshbujhi.core.model.NoticeKind
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoticeAnswerTest {
    @Test
    fun `every notification has the buttons of its kind`() {
        assertEquals(listOf(NoticeButton.ACCEPT_FRIEND, NoticeButton.REMOVE_REQUEST), buttonsOf(NoticeKind.FRIEND_REQUEST))
        assertEquals(listOf(NoticeButton.ACCEPT_DUEL, NoticeButton.DECLINE_DUEL), buttonsOf(NoticeKind.DUEL_INVITE))
        assertEquals(listOf(NoticeButton.PLAY), buttonsOf(NoticeKind.DUEL_ACCEPTED))
        assertEquals(listOf(NoticeButton.PLAY), buttonsOf(NoticeKind.DUEL_TURN))
        assertEquals(listOf(NoticeButton.RESULT), buttonsOf(NoticeKind.DUEL_RESULT))
        assertEquals(listOf(NoticeButton.PROFILE), buttonsOf(NoticeKind.FRIEND_ACCEPTED))
        assertEquals(listOf(NoticeButton.OPEN), buttonsOf(NoticeKind.CLASS_WORK))
        assertTrue(buttonsOf(NoticeKind.CLASS_REMOVED).isEmpty())
    }

    @Test
    fun `a button answers on the notification it stands on`() {
        for (kind in NoticeKind.entries) {
            buttonsOf(kind).mapNotNull { it.answer }.forEach { assertEquals(kind, it.kind) }
        }
        assertEquals("friend_request:x", NoticeAnswer.ACCEPT_FRIEND.tag("x"))
        assertNull(NoticeAnswer.of("DELETE_ACCOUNT"))
    }

    @Test
    fun `every group has a channel of its own`() {
        assertEquals(NoticeGroup.entries.size, NoticeGroup.entries.map { NoticeChannel.of(it).id }.toSet().size)
    }

    @Test
    fun `tells how an answer ended`() = runTest {
        assertEquals(AnswerOutcome.DONE, sendAnswer {})
        assertEquals(AnswerOutcome.GONE, sendAnswer { throw AppError.Server(404, "request_not_found") })
        assertEquals(AnswerOutcome.GONE, sendAnswer { throw AppError.Server(409, ErrorCodes.DUEL_OVER) })
        assertEquals(AnswerOutcome.LIST_FULL, sendAnswer { throw AppError.Server(409, ErrorCodes.FRIEND_LIMIT) })
        assertEquals(AnswerOutcome.FAILED, sendAnswer { throw AppError.Server(403, "forbidden") })
    }

    @Test
    fun `sends again after a lost network or a tired server`() = runTest {
        assertEquals(AnswerOutcome.AGAIN, sendAnswer { throw AppError.Offline(IOException()) })
        assertEquals(AnswerOutcome.AGAIN, sendAnswer { throw AppError.Server(503, "internal") })
        assertEquals(AnswerOutcome.AGAIN, sendAnswer { throw AppError.Server(429, "slow_down") })
    }

    @Test
    fun `a no needs no words, a yes does`() {
        assertNull(AnswerOutcome.DONE.line(NoticeAnswer.REMOVE_REQUEST))
        assertNull(AnswerOutcome.GONE.line(NoticeAnswer.DECLINE_DUEL))
        assertEquals(R.string.notice_friends_now, AnswerOutcome.DONE.line(NoticeAnswer.ACCEPT_FRIEND))
        assertEquals(R.string.notice_gone, AnswerOutcome.GONE.line(NoticeAnswer.ACCEPT_FRIEND))
    }

    private var address: String? = "secret-address"
    private var error: AppError? = null
    private val sent = mutableListOf<String>()
    private val warnings = mutableListOf<String>()
    private var later = 0
    private val sender = PushTokenSender(
        token = { address },
        send = { token -> error?.let { throw it } ?: sent.add(token) },
        warn = { warnings += it },
        later = { later++ },
    )

    @Test
    fun `registers the phone without a word`() = runTest {
        sender.register()
        sender.register(known = "newer")
        assertEquals(listOf("secret-address", "newer"), sent)
        assertEquals(0, later)
        assertTrue(warnings.isEmpty())
    }

    @Test
    fun `before anybody signed in there is nothing to try again`() = runTest {
        error = AppError.Server(401, "unauthorized")
        sender.register()
        assertEquals(0, later)
        assertTrue(warnings.isEmpty())
    }

    @Test
    fun `a failed registration is noted and tried again`() = runTest {
        error = AppError.Offline(IOException())
        sender.register()
        address = null
        sender.register()
        assertEquals(2, later)
        assertEquals(2, warnings.size)
        assertTrue("the address is never written down", warnings.none { "secret" in it })

        assertFalse("the second try does not queue a third by itself", sender.attempt())
        assertEquals(2, later)
        address = "secret-address"
        error = null
        assertTrue(sender.attempt())
    }
}
