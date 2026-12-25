package com.smartlab.deshbujhi.core.data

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

/** The daily challenge: the same questions for every player, three minutes, one try. */
@Singleton
class DailyRepository @Inject internal constructor(
    private val api: PlayApi,
    private val clock: ServerClock,
) {
    suspend fun today(): Daily {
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

    /** Starts the try of the day, or hands back the one whose timer is running. */
    suspend fun start(): DailyAttempt {
        val dto = apiCall { api.startDaily() }
        return DailyAttempt(
            id = dto.id,
            deadlineEpochMillis = Instant.parse(dto.deadlineAt).toEpochMilli(),
            timeLimitSeconds = dto.timeLimitSeconds,
            questions = dto.questions.map { it.toModel() },
        )
    }

    suspend fun submit(answers: AnswerSheet): DailyResult =
        apiCall { api.submitDaily(PracticeAnswersDto(answers)) }.toModel()

    suspend fun result(): DailyResult = apiCall { api.dailyResult() }.toModel()

    /** Milliseconds left until [epochMillis] by the server's clock. */
    fun millisUntil(epochMillis: Long): Long = epochMillis - clock.nowMillis()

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
