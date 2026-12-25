package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.model.AppLink
import com.smartlab.deshbujhi.core.model.DuelState
import com.smartlab.deshbujhi.core.model.NoticeGroup
import com.smartlab.deshbujhi.core.model.NoticeKind
import com.smartlab.deshbujhi.core.network.dto.DuelDto
import com.smartlab.deshbujhi.core.network.dto.DuelSideDto
import com.smartlab.deshbujhi.core.network.dto.NoticeActorDto
import com.smartlab.deshbujhi.core.network.dto.NoticeDto
import com.smartlab.deshbujhi.core.network.dto.NoticeListDto
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoticeRepositoryTest {
    private val rima = "0f8b6a52-3c1d-4e7f-9a2b-5d6c7e8f9a0b"
    private val request = NoticeDto(
        id = "n1", kind = "friend_request", titleBn = "রিমা বন্ধু হতে চায়", actor = NoticeActorDto(rima, "রিমা", frame = ""),
        ref = rima, actionable = true, createdAt = "2026-12-25T10:00:00Z",
    )
    private val invite = request.copy(id = "n2", kind = "duel_invite", ref = "K7P4Q2")
    private var answer: () -> NoticeListDto = { NoticeListDto(listOf(request, invite), unread = 2) }
    private var reads = 0

    private val shade = object : NoticeShade {
        val cleared = mutableListOf<Any>()
        override fun clear(ref: String) {
            cleared += ref
        }
        override fun clear(group: NoticeGroup) {
            cleared += group
        }
        override fun clearAll() {
            cleared += "all"
        }
    }

    private val notices = NoticeRepository(load = { answer() }, sendRead = { reads++ }, shade = shade)

    @Test
    fun `reads what the server tells`() = runTest {
        val list = notices.refresh()
        val first = list.items.first()
        assertEquals(NoticeKind.FRIEND_REQUEST, first.kind)
        assertEquals(AppLink.Player(rima), first.target)
        assertEquals(Instant.parse("2026-12-25T10:00:00Z"), first.createdAt)
        assertNull("a blank frame is none", first.actor!!.frame)
        assertEquals("Bangla stands in for a missing English text", "রিমা বন্ধু হতে চায়", first.title(english = true))
        assertEquals(2, notices.notices.value!!.unread)
    }

    @Test
    fun `an answer ends the waiting of that one only`() = runTest {
        notices.refresh()
        notices.answered(rima)
        assertEquals(listOf(false, true), notices.notices.value!!.items.map { it.actionable })
        assertEquals(listOf<Any>(rima), shade.cleared)
    }

    @Test
    fun `marks as read once`() = runTest {
        notices.refresh()
        notices.markRead()
        notices.markRead()
        assertEquals(1, reads)
        assertEquals(0, notices.notices.value!!.unread)
        assertTrue(notices.notices.value!!.items.all { it.read })
    }

    @Test
    fun `a failed load keeps the old list`() = runTest {
        notices.refresh()
        answer = { throw IOException() }
        assertTrue(runCatching { notices.refresh() }.isFailure)
        assertEquals(2, notices.notices.value!!.items.size)
    }

    @Test
    fun `nothing stays of the player who left`() = runTest {
        notices.refresh()
        notices.forget()
        assertNull(notices.notices.value)
        assertEquals(listOf<Any>("all"), shade.cleared)
    }

    @Test
    fun `a duel of an older server can be played at once`() {
        val side = """{"user_id":"$rima","display_name":"রিমা","state":"waiting"}"""
        val old = """{"code":"K7P4Q2","state":"open","sent":true,"expires_at":"2026-12-26T10:00:00Z",
            "question_count":5,"time_limit_seconds":120,"me":$side,"opponent":$side}"""
        val duel = Json.decodeFromString<DuelDto>(old).toModel()
        assertTrue(duel.accepted && duel.myTurn)
    }

    @Test
    fun `a duel that was turned down has no winner`() {
        val side = DuelSideDto(rima, "রিমা", state = "waiting")
        val duel = DuelDto(
            "K7P4Q2", state = "expired", sent = true, expiresAt = "2026-12-26T10:00:00Z", questionCount = 5, timeLimitSeconds = 120,
            me = side, opponent = side, accepted = false, declined = true,
        ).toModel()
        assertEquals(DuelState.EXPIRED, duel.state)
        assertTrue(duel.declined)
        assertFalse(duel.accepted)
        assertNull(duel.outcome)
    }
}
