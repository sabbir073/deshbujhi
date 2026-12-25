package com.smartlab.deshbujhi.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoticeTest {
    private val id = "0f8b6a52-3c1d-4e7f-9a2b-5d6c7e8f9a0b"

    private fun push(kind: String, ref: String? = null, vararg more: Pair<String, String>) = PushMessage.of(
        mapOf("kind" to kind, "title_bn" to "শিরোনাম", "title_en" to "Title", "body_bn" to "কথা", "notification_id" to "n1") +
            listOfNotNull(ref?.let { "ref" to it }) + more,
    )

    @Test
    fun `every kind leads to its own place`() {
        assertEquals(AppLink.Player(id), NoticeKind.FRIEND_ACCEPTED.target(id))
        assertEquals(AppLink.Duel("K7P4Q2"), NoticeKind.DUEL_INVITE.target("K7P4Q2"))
        assertEquals(AppLink.Classroom(id), NoticeKind.CLASS_WORK.target(id))
        assertNull("the class is closed to the player", NoticeKind.CLASS_REMOVED.target(id))
        assertNull("a duel code is no player", NoticeKind.FRIEND_REQUEST.target("K7P4Q2"))
        assertEquals(NoticeKind.OTHER, NoticeKind.of("something_new"))
        assertEquals(NoticeKind.OTHER, NoticeKind.of(""))
    }

    @Test
    fun `a request opens the list where it is answered`() {
        val push = push("friend_request", id)!!
        assertEquals(NoticeKind.FRIEND_REQUEST, push.kind)
        assertEquals(id, push.ref)
        assertEquals(AppLink.Friends, push.opens)
    }

    @Test
    fun `the same thing told twice has the same tag`() {
        assertEquals(push("duel_turn", "K7P4Q2")!!.tag, push("duel_turn", "K7P4Q2", "notification_id" to "n2")!!.tag)
        assertEquals("duel_turn:K7P4Q2", push("duel_turn", "K7P4Q2")!!.tag)
        assertEquals("class_removed:n1", push("class_removed")!!.tag)
    }

    @Test
    fun `a push without a real id is not shown`() {
        assertNull(push("duel_invite", "not a code"))
        assertNull(push("friend_request"))
        assertNull(push("class_note", "K7P4Q2"))
        assertNull(PushMessage.of(mapOf("kind" to "friend_request", "ref" to id)))
        assertNull("news to everybody has no kind", PushMessage.of(mapOf("opens" to "event")))
    }

    @Test
    fun `a kind of a newer server is told and opens what it names`() {
        val push = push("something_new", null, "opens" to "event")
        assertNotNull(push)
        assertEquals(AppLink.Event, push!!.opens)
        assertNull(push.ref)
    }

    @Test
    fun `speaks the language of the app and falls back to Bangla`() {
        val push = push("friend_accepted", id)!!
        assertEquals("Title", push.title(english = true))
        assertEquals("শিরোনাম", push.title(english = false))
        assertEquals("কথা", push.body(english = true))
    }

    @Test
    fun `nobody plays before the yes`() {
        val called = duel(sent = false, accepted = false)
        assertTrue(called.invited)
        assertFalse(called.myTurn || called.calling)
        val caller = duel(sent = true, accepted = false)
        assertTrue(caller.calling)
        assertFalse(caller.myTurn || caller.invited)
        assertTrue(duel(sent = true, accepted = true).myTurn)
        assertFalse(duel(sent = false, accepted = false, state = DuelState.EXPIRED).invited)
    }

    private fun duel(sent: Boolean, accepted: Boolean, state: DuelState = DuelState.OPEN): Duel {
        val side = DuelSide(id, "রিমা", null, null, DuelSideState.WAITING, emptyList(), 0, 0, 0, 0)
        return Duel("K7P4Q2", null, null, null, state, null, sent, 0, 5, 120, side, side, 0, 0, accepted)
    }
}
