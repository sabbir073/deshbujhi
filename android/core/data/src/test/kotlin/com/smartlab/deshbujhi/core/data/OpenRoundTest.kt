package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.RoundAttempt
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OpenRoundTest {
    private var asked = 0
    private var handedIn: String? = null
    private var now = 0L
    private var server: suspend () -> RoundAttempt? = { round(3) }
    private val open = OpenRound({ asked++; server() }, { handedIn }, { it - now })

    private fun round(number: Int) = RoundAttempt("round $number", 2, number, 60_000, 600, emptyList(), emptyMap(), 0)

    @Test
    fun `after a restart the running round comes from the server, asked once`() = runTest {
        assertNull(open.of(2))
        open.find("me")
        open.find("me")
        assertEquals(3, open.of(2)?.roundNumber)
        assertEquals(1, asked)
        assertNull("another level", open.of(1))
        now = 60_000
        assertNull("its time is over", open.of(2))
    }

    @Test
    fun `without a network it asks again the next time`() = runTest {
        server = { throw AppError.Offline(IOException()) }
        open.find("me")
        assertNull(open.of(2))
        server = { round(3) }
        open.find("me")
        assertEquals(3, open.of(2)?.roundNumber)
    }

    @Test
    fun `a round that was handed in does not run any more`() = runTest {
        handedIn = "round 3"
        open.find("me")
        assertNull(open.of(2))
    }

    @Test
    fun `a late answer does not bring back a round that was closed meanwhile`() = runTest {
        server = {
            open.set(null)
            round(3)
        }
        open.find("me")
        assertNull(open.of(2))
    }

    @Test
    fun `another player does not get the round of the last one`() = runTest {
        open.find("me")
        server = { null }
        open.find("somebody else")
        assertNull(open.of(2))
    }
}
