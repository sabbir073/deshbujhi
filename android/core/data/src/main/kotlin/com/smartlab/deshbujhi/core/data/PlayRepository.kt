package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.datastore.RoundLaunch
import com.smartlab.deshbujhi.core.datastore.RoundLaunchStore
import com.smartlab.deshbujhi.core.datastore.RoundSheetStore
import com.smartlab.deshbujhi.core.datastore.SheetSlot
import com.smartlab.deshbujhi.core.model.AnswerSheet
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.ErrorCodes
import com.smartlab.deshbujhi.core.model.Level
import com.smartlab.deshbujhi.core.model.RoundAttempt
import com.smartlab.deshbujhi.core.model.RoundOpening
import com.smartlab.deshbujhi.core.model.RoundOutcome
import com.smartlab.deshbujhi.core.model.RoundResult
import com.smartlab.deshbujhi.core.model.RoundReview
import com.smartlab.deshbujhi.core.network.PlayApi
import com.smartlab.deshbujhi.core.network.ServerClock
import com.smartlab.deshbujhi.core.network.apiCall
import com.smartlab.deshbujhi.core.network.dto.AnswerSheetDto
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Levels and rounds. Every rule is checked by the server; this only carries the calls. */
@Singleton
class PlayRepository @Inject internal constructor(
    private val api: PlayApi,
    private val clock: ServerClock,
    private val launches: RoundLaunchStore,
    private val rewards: RewardInbox,
    sheets: RoundSheetStore,
    private val sender: AnswerSender,
    private val network: NetworkState,
) : RoundCalls {
    private val outbox = RoundOutbox(PhoneSheetStore(sheets, SheetSlot.Round))

    // Outlives the round screen, so the last tap before leaving is kept as well.
    private val keeping = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // The submit result has details the review call does not repeat (unlocked round,
    // level pass), so the last one is kept for the result screen.
    @Volatile
    private var lastOutcome: RoundOutcome? = null

    private val opened = OpenRound(
        askServer = ::activeRound,
        handedIn = { outbox.waiting()?.takeIf { it.submit }?.attemptId },
        millisUntil = ::millisUntil,
    )

    /** Lets [runningRound] know a round [player] left before the app was closed. */
    suspend fun findRunningRound(player: String) = opened.find(player)

    /** The round of [level] whose time still runs. */
    fun runningRound(level: Int): RoundAttempt? = opened.of(level)

    /** The whole minutes left of that round, or null once its time is over. */
    fun runningMinutes(level: Int): Int? = runningRound(level)?.let {
        (millisUntil(it.deadlineEpochMillis) / MILLIS_PER_MINUTE).toInt().coerceAtLeast(1)
    }

    suspend fun level(number: Int): Level = apiCall { api.level(number) }.toModel()

    suspend fun resetLevel(number: Int): Level = apiCall { api.resetLevel(number) }.toModel()

    override suspend fun openRound(level: Int, round: Int, launchId: String): RoundOpening {
        // A round that was handed in without a network is closed first, or it would seem to run still.
        val handedIn = sendHandedIn()
        val earlier = launches.get()?.takeIf { it.launchId == launchId }
        if (earlier == null && handedIn != null && handedIn.levelNumber == level && handedIn.roundNumber == round) {
            // The player comes back to the round they could not hand in: they see how it went, not a new try.
            launches.save(RoundLaunch(launchId, handedIn.attemptId))
            return RoundOpening.Finished(handedIn.attemptId)
        }
        if (earlier != null) {
            val running = activeRound()?.takeIf { it.id == earlier.attemptId }?.let { withKept(it) }
            opened.set(running)
            return running?.let(RoundOpening::Running) ?: RoundOpening.Finished(earlier.attemptId)
        }
        val attempt = withKept(apiCall { api.startAttempt(level, round) }.toModel())
        launches.save(RoundLaunch(launchId, attempt.id))
        opened.set(attempt)
        return RoundOpening.Running(attempt)
    }

    private suspend fun activeRound(): RoundAttempt? =
        try {
            apiCall { api.activeAttempt() }.toModel()
        } catch (e: AppError.Server) {
            if (e.code == ErrorCodes.NO_ACTIVE_ATTEMPT) null else throw e
        }

    override fun keepAnswers(attemptId: String, seq: Int, answers: AnswerSheet) {
        keeping.launch { outbox.keep(RoundSheet(attemptId, seq, answers)) }
    }

    override suspend fun saveAnswers(attemptId: String, seq: Int, answers: AnswerSheet) {
        try {
            outbox.send(RoundSheet(attemptId, seq, answers), ::save)
        } catch (e: AppError) {
            if (e.isPassing) sender.sendWhenOnline()
            throw e
        }
    }

    override suspend fun submit(attemptId: String, seq: Int, answers: AnswerSheet): RoundOutcome {
        val sheet = RoundSheet(attemptId, seq, answers, submit = true)
        outbox.keep(sheet)
        return try {
            outbox.send(sheet, ::handIn)
        } catch (e: AppError) {
            if (e.isPassing) leaveToSender()
            throw e
        } catch (e: CancellationException) {
            // The player left while the answers were on their way.
            leaveToSender()
            throw e
        }
    }

    // For the player this round is over, so home offers no way back into it.
    private fun leaveToSender() {
        opened.set(null)
        sender.sendWhenOnline()
    }

    override fun sendKeptLater() = sender.sendWhenOnline()

    /** Sends what waits on the phone. False when it has to be tried again. */
    internal suspend fun sendWaiting(): Boolean {
        val sheet = outbox.waiting() ?: return true
        return try {
            if (sheet.submit) outbox.send(sheet, ::handIn) else outbox.send(sheet, ::save)
            true
        } catch (e: AppError) {
            !e.isPassing
        }
    }

    private suspend fun sendHandedIn(): RoundResult? {
        val sheet = outbox.waiting()?.takeIf { it.submit } ?: return null
        return try {
            outbox.send(sheet, ::handIn).result
        } catch (e: AppError) {
            if (e.isPassing) throw e else null
        }
    }

    /** Goes on with the answers of this phone when they are newer, and lets the server have them too. */
    private suspend fun withKept(attempt: RoundAttempt): RoundAttempt {
        val whole = outbox.withKept(attempt)
        if (whole !== attempt) keeping.launch { sendWaiting() }
        return whole
    }

    private suspend fun save(sheet: RoundSheet) =
        apiCall { api.saveAnswers(sheet.attemptId, AnswerSheetDto(sheet.seq, sheet.answers)) }

    private suspend fun handIn(sheet: RoundSheet): RoundOutcome {
        val outcome = apiCall { api.submit(sheet.attemptId, AnswerSheetDto(sheet.seq, sheet.answers)) }.toModel()
        opened.set(null)
        // Handed in a second time, for example from the background: the first answer said what was won.
        outcomeOf(sheet.attemptId)?.let { return it }
        lastOutcome = outcome
        rewards.add(outcome.newOffices)
        return outcome
    }

    suspend fun review(attemptId: String): RoundReview = apiCall { api.review(attemptId) }.toModel()

    fun outcomeOf(attemptId: String): RoundOutcome? = lastOutcome?.takeIf { it.result.attemptId == attemptId }

    override fun online(): Boolean = network.online()

    override fun millisUntil(deadlineEpochMillis: Long): Long = deadlineEpochMillis - clock.nowMillis()

    private companion object {
        const val MILLIS_PER_MINUTE = 60_000L
    }
}
