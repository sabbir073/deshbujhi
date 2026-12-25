package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.RoundAttempt

/**
 * The round the player may have left on the way. The app knows it while it stays open; after a
 * restart the server is asked once.
 */
internal class OpenRound(
    private val askServer: suspend () -> RoundAttempt?,
    /** The round that was handed in on this phone and only waits for a network. */
    private val handedIn: suspend () -> String?,
    private val millisUntil: (Long) -> Long,
) {
    @Volatile
    private var attempt: RoundAttempt? = null

    /** Rises with every round opened or handed in, so an answer that comes late changes nothing. */
    @Volatile
    private var changes = 0

    /** The player the server was asked for. */
    @Volatile
    private var askedFor: String? = null

    fun set(opened: RoundAttempt?) {
        attempt = opened
        changes++
    }

    /** Asks the server for the running round of [player], unless this is known. A failure is silent: it asks again later. */
    suspend fun find(player: String) {
        if (askedFor == player) return
        // What another player left on this phone is not theirs.
        if (askedFor != null) set(null)
        val before = changes
        val running = try {
            askServer()
        } catch (_: AppError) {
            return
        }
        askedFor = player
        val over = running != null && running.id == handedIn()
        if (changes == before && attempt == null && !over) attempt = running
    }

    /** The round of [level] whose time still runs. */
    fun of(level: Int): RoundAttempt? =
        attempt?.takeIf { it.levelNumber == level && millisUntil(it.deadlineEpochMillis) > 0 }
}
