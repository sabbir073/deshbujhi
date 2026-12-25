package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.Daily
import com.smartlab.deshbujhi.core.model.DailyState
import com.smartlab.deshbujhi.core.model.ErrorCodes
import com.smartlab.deshbujhi.core.model.Level
import com.smartlab.deshbujhi.core.model.Player
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeLoaderTest {
    private val daily = Daily(LocalDate.of(2026, 12, 25), DailyState.READY, 5, 120, 10, 0)

    private fun loader(
        currentLevel: Int = 3,
        lastLevel: Int = 50,
        signIn: suspend () -> Player = { player(currentLevel) },
        daily: suspend () -> Daily? = { this.daily },
        findRunningRound: suspend (Player) -> Unit = {},
    ) = HomeLoader(
        signIn = signIn,
        level = { if (it > lastLevel) throw AppError.Server(404, ErrorCodes.LEVEL_COMING_SOON) else level(it) },
        event = { null },
        daily = daily,
        findRunningRound = findRunningRound,
    )

    @Test
    fun `loads the level of the player and tells how far it is`() = runTest {
        val progress = mutableListOf<Float>()
        val home = loader().load { progress += it }
        assertEquals(3, home.level?.number)
        assertFalse(home.allLevelsPassed)
        assertEquals(daily, home.daily)
        assertEquals(progress.sorted(), progress)
        assertEquals(1f, progress.last(), 0f)
    }

    @Test
    fun `shows the last level when the next one is not there yet`() = runTest {
        val home = loader(currentLevel = 6, lastLevel = 5).load()
        assertEquals(5, home.level?.number)
        assertTrue(home.allLevelsPassed)
    }

    @Test
    fun `has no level while none is published`() = runTest {
        assertNull(loader(currentLevel = 1, lastLevel = 0).load().level)
    }

    @Test
    fun `goes without the challenge when it cannot be loaded`() = runTest {
        val home = loader(daily = { throw AppError.Server(404, ErrorCodes.DAILY_NOT_READY) }).load()
        assertNull(home.daily)
        assertEquals(3, home.level?.number)
    }

    @Test
    fun `knows the round that still runs before home is drawn`() = runTest {
        var found: String? = null
        loader(findRunningRound = {
            delay(500)
            found = it.id
        }).load()
        assertEquals("me", found)
    }

    @Test
    fun `what was prepared is given once`() = runTest {
        val loader = loader()
        loader.prepare {}
        assertNotNull(loader.takePrepared())
        assertNull(loader.takePrepared())
    }

    @Test
    fun `a failed preparation is silent and leaves nothing old behind`() = runTest {
        var offline = false
        val loader = loader(signIn = { if (offline) throw AppError.Offline(IOException()) else player(3) })
        loader.prepare {}
        offline = true
        loader.prepare {}
        assertNull(loader.takePrepared())
    }

    private fun player(currentLevel: Int) = Player(
        id = "me", isGuest = true, username = "me", displayName = "Me", avatar = null, avatarUrl = null, xpTotal = 0, coins = 0,
        currentLevel = currentLevel, streakCurrent = 0, streakBest = 0, shields = 0, playedToday = false, profileComplete = true,
        districtId = null, areaType = null,
    )

    private fun level(number: Int) = Level(number, "লেভেল", "Level", "", 600, 10, 90, passed = false, commentBn = null, rounds = emptyList())
}
