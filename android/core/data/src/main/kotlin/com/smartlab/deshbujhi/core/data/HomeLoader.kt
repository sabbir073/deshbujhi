package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.Daily
import com.smartlab.deshbujhi.core.model.ErrorCodes
import com.smartlab.deshbujhi.core.model.Event
import com.smartlab.deshbujhi.core.model.Level
import com.smartlab.deshbujhi.core.model.Player
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** Everything the home screen needs before it can be drawn whole. */
data class HomeData(
    val player: Player,
    /** Null while no level is published yet. */
    val level: Level?,
    /** True when the player has passed every published level and sees the last one. */
    val allLevelsPassed: Boolean,
    val event: Event?,
    val daily: Daily?,
)

/** Loads the home screen. The opening screen does it ahead, so home stands ready when it opens. */
@Singleton
class HomeLoader internal constructor(
    private val signIn: suspend () -> Player,
    private val level: suspend (Int) -> Level,
    private val event: suspend () -> Event?,
    private val daily: suspend () -> Daily?,
    private val findRunningRound: suspend (Player) -> Unit = {},
) {
    @Inject
    internal constructor(
        session: SessionRepository,
        play: PlayRepository,
        dailyChallenge: DailyRepository,
        events: EventRepository,
    ) : this(session::ensureSignedIn, play::level, events::current, dailyChallenge::today, { play.findRunningRound(it.id) })

    @Volatile
    private var prepared: HomeData? = null

    /** Loads home ahead. [onProgress] hears how much is done, from 0 to 1. A failure is left for home to tell. */
    suspend fun prepare(onProgress: (Float) -> Unit) {
        prepared = null
        try {
            prepared = load(onProgress)
        } catch (_: AppError) {
        }
    }

    /** What [prepare] loaded. Given once: after that home asks the server again. */
    fun takePrepared(): HomeData? = prepared.also { prepared = null }

    suspend fun load(onProgress: (Float) -> Unit = {}): HomeData {
        val player = signIn()
        onProgress(SIGNED_IN)
        val (level, allPassed) = levelOf(player)
        onProgress(LEVEL_LOADED)
        // The cards come together with the level, so nothing moves under the finger of the player.
        return coroutineScope {
            val event = async { orNull { event() } }
            val daily = async { orNull { daily() } }
            // After a restart home has to know the round that still runs before it is drawn.
            launch { findRunningRound(player) }
            HomeData(player, level, allPassed, event.await(), daily.await())
        }.also { onProgress(1f) }
    }

    private suspend fun levelOf(player: Player): Pair<Level?, Boolean> =
        try {
            level(player.currentLevel) to false
        } catch (e: AppError.Server) {
            when {
                e.code != ErrorCodes.LEVEL_COMING_SOON -> throw e
                player.currentLevel <= 1 -> null to false
                else -> level(player.currentLevel - 1) to true
            }
        }

    // The event and the challenge are extras: without them home only misses a card.
    private suspend fun <T> orNull(load: suspend () -> T?): T? =
        try {
            load()
        } catch (_: AppError) {
            null
        }

    private companion object {
        const val SIGNED_IN = 0.4f
        const val LEVEL_LOADED = 0.75f
    }
}
