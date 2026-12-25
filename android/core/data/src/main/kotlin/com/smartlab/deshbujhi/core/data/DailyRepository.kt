package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.datastore.RoundSheetStore
import com.smartlab.deshbujhi.core.datastore.SheetSlot
import com.smartlab.deshbujhi.core.model.AnswerSheet
import com.smartlab.deshbujhi.core.model.Daily
import com.smartlab.deshbujhi.core.model.DailyAttempt
import com.smartlab.deshbujhi.core.model.DailyQuestion
import com.smartlab.deshbujhi.core.model.DailyResult
import com.smartlab.deshbujhi.core.model.DailyState
import com.smartlab.deshbujhi.core.network.PlayApi
import com.smartlab.deshbujhi.core.network.ServerClock
import com.smartlab.deshbujhi.core.network.apiCall
import com.smartlab.deshbujhi.core.network.dto.DailyResultDto
import com.smartlab.deshbujhi.core.network.dto.PracticeAnswersDto
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** The daily challenge: the same questions for every player, three minutes, one try. */
@Singleton
class DailyRepository @Inject internal constructor(
    private val api: PlayApi,
    private val clock: ServerClock,
    sheets: RoundSheetStore,
    sender: AnswerSender,
    private val network: NetworkState,
) : DailyCalls {
    private val outbox = QuizOutbox(PhoneSheetStore(sheets, SheetSlot.Daily), sender::sendWhenOnline, ::handIn)

    // Outlives the screen, so the last tap before leaving is kept as well.
    private val keeping = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override suspend fun today(): Daily {
        // Answers handed in without a network go first, or the challenge would seem to run still.
        outbox.sendWaiting()
        val dto = apiCall { api.daily() }
        return Daily(
            date = LocalDate.parse(dto.date),
            state = when (dto.state) {
                STATE_RUNNING -> DailyState.RUNNING
                STATE_DONE -> DailyState.DONE
                else -> DailyState.READY
            },
            questionCount = dto.questionCount,
            timeLimitSeconds = dto.timeLimitSeconds,
            players = dto.players,
            nextAtEpochMillis = Instant.parse(dto.nextAt).toEpochMilli(),
        )
    }

    override suspend fun start(): DailyAttempt {
        val (dto, kept) = outbox.open({ apiCall { api.startDaily() } }, idOf = { it.id })
        return DailyAttempt(
            id = dto.id,
            deadlineEpochMillis = Instant.parse(dto.deadlineAt).toEpochMilli(),
            timeLimitSeconds = dto.timeLimitSeconds,
            questions = dto.questions.map { it.toModel() },
            answers = kept?.answers.orEmpty(),
            answersSeq = kept?.seq ?: 0,
        )
    }

    override fun keepAnswers(attempt: DailyAttempt, seq: Int, answers: AnswerSheet) {
        val sheet = outbox.sheet(attempt.id, seq, answers, millisUntil(attempt.deadlineEpochMillis))
        keeping.launch { outbox.keep(sheet) }
    }

    override suspend fun submit(attempt: DailyAttempt, seq: Int, answers: AnswerSheet): DailyResult =
        outbox.submit(outbox.sheet(attempt.id, seq, answers, millisUntil(attempt.deadlineEpochMillis), submit = true))

    override suspend fun result(): DailyResult {
        val result = apiCall { api.dailyResult() }.toModel()
        // Only the submit says what the map won, and that one may have gone out by itself.
        return result.copy(light = outbox.takeLate()?.takeIf { it.date == result.date }?.light)
    }

    /** Sends what waits on the phone. False when it has to be tried again. */
    internal suspend fun sendWaiting(): Boolean = outbox.sendWaiting()

    private suspend fun handIn(answers: AnswerSheet): DailyResult =
        apiCall { api.submitDaily(PracticeAnswersDto(answers)) }.toModel()

    override fun online(): Boolean = network.online()

    override fun millisUntil(epochMillis: Long): Long = epochMillis - clock.nowMillis()

    private fun DailyResultDto.toModel() = DailyResult(
        date = LocalDate.parse(date),
        correctCount = correctCount,
        total = total,
        players = players,
        betterThanPercent = betterThanPercent,
        nextAtEpochMillis = Instant.parse(nextAt).toEpochMilli(),
        questions = questions.map { DailyQuestion(it.question.toModel(), it.rightPercent) },
        light = light?.toModel(),
    )

    private companion object {
        const val STATE_RUNNING = "running"
        const val STATE_DONE = "done"
    }
}
