package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.datastore.RoundLaunch
import com.smartlab.deshbujhi.core.datastore.RoundLaunchStore
import com.smartlab.deshbujhi.core.model.AnswerSheet
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.ErrorCodes
import com.smartlab.deshbujhi.core.model.Level
import com.smartlab.deshbujhi.core.model.RoundAttempt
import com.smartlab.deshbujhi.core.model.RoundOpening
import com.smartlab.deshbujhi.core.model.RoundOutcome
import com.smartlab.deshbujhi.core.model.RoundReview
import com.smartlab.deshbujhi.core.network.PlayApi
import com.smartlab.deshbujhi.core.network.ServerClock
import com.smartlab.deshbujhi.core.network.apiCall
import com.smartlab.deshbujhi.core.network.dto.AnswerSheetDto
import javax.inject.Inject
import javax.inject.Singleton

/** Levels and rounds. Every rule is checked by the server; this only carries the calls. */
@Singleton
class PlayRepository @Inject internal constructor(
    private val api: PlayApi,
    private val clock: ServerClock,
    private val launches: RoundLaunchStore,
    private val rewards: RewardInbox,
) {
    // The submit result has details the review call does not repeat (unlocked round,
    // level pass), so the last one is kept for the result screen.
    @Volatile
    private var lastOutcome: RoundOutcome? = null

    // The round the player may have left on the way. Only known while the app stays open.
    @Volatile
    private var opened: RoundAttempt? = null

    /** The round of [level] whose time still runs. */
    fun runningRound(level: Int): RoundAttempt? =
        opened?.takeIf { it.levelNumber == level && millisUntil(it.deadlineEpochMillis) > 0 }

    /** The whole minutes left of that round, or null once its time is over. */
    fun runningMinutes(level: Int): Int? = runningRound(level)?.let {
        (millisUntil(it.deadlineEpochMillis) / MILLIS_PER_MINUTE).toInt().coerceAtLeast(1)
    }

    suspend fun level(number: Int): Level = apiCall { api.level(number) }.toModel()

    suspend fun resetLevel(number: Int): Level = apiCall { api.resetLevel(number) }.toModel()

    /**
     * Opens a round for the round screen. [launchId] is made once per visit to that
     * screen: the first call with it starts the round (or resumes one whose timer is
     * running); a later call with the same id, after Android restored the screen, only
     * picks the round up again and never starts another.
     */
    suspend fun openRound(level: Int, round: Int, launchId: String): RoundOpening {
        val earlier = launches.get()?.takeIf { it.launchId == launchId }
        if (earlier != null) {
            val running = activeRound()?.takeIf { it.id == earlier.attemptId }
            opened = running
            return running?.let(RoundOpening::Running) ?: RoundOpening.Finished(earlier.attemptId)
        }
        val attempt = apiCall { api.startAttempt(level, round) }.toModel()
        launches.save(RoundLaunch(launchId, attempt.id))
        opened = attempt
        return RoundOpening.Running(attempt)
    }

    private suspend fun activeRound(): RoundAttempt? =
        try {
            apiCall { api.activeAttempt() }.toModel()
        } catch (e: AppError.Server) {
            if (e.code == ErrorCodes.NO_ACTIVE_ATTEMPT) null else throw e
        }

    suspend fun saveAnswers(attemptId: String, seq: Int, answers: AnswerSheet) {
        apiCall { api.saveAnswers(attemptId, AnswerSheetDto(seq, answers)) }
    }

    suspend fun submit(attemptId: String, seq: Int, answers: AnswerSheet): RoundOutcome =
        apiCall { api.submit(attemptId, AnswerSheetDto(seq, answers)) }.toModel().also {
            lastOutcome = it
            opened = null
            rewards.add(it.newOffices)
        }

    suspend fun review(attemptId: String): RoundReview = apiCall { api.review(attemptId) }.toModel()

    fun outcomeOf(attemptId: String): RoundOutcome? = lastOutcome?.takeIf { it.result.attemptId == attemptId }

    /** Milliseconds left until [deadlineEpochMillis] by the server's clock. */
    fun millisUntil(deadlineEpochMillis: Long): Long = deadlineEpochMillis - clock.nowMillis()

    private companion object {
        const val MILLIS_PER_MINUTE = 60_000L
    }
}
