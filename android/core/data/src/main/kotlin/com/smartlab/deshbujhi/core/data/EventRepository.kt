package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.model.AnswerSheet
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.ErrorCodes
import com.smartlab.deshbujhi.core.model.Event
import com.smartlab.deshbujhi.core.model.EventLeader
import com.smartlab.deshbujhi.core.model.EventResult
import com.smartlab.deshbujhi.core.model.EventStanding
import com.smartlab.deshbujhi.core.model.RoundAttempt
import com.smartlab.deshbujhi.core.network.PlayApi
import com.smartlab.deshbujhi.core.network.ServerClock
import com.smartlab.deshbujhi.core.network.apiCall
import com.smartlab.deshbujhi.core.network.dto.EventDto
import com.smartlab.deshbujhi.core.network.dto.PracticeAnswersDto
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** The national-day events: a week-long quiz with its own leaderboard and a limited badge. */
@Singleton
class EventRepository @Inject internal constructor(
    private val api: PlayApi,
    private val clock: ServerClock,
) {
    @Volatile
    private var latest: Event? = null

    /** The event the app last heard of, while it still runs. Asks nothing of the server. */
    val running: Event? get() = latest?.takeIf { millisUntil(it.endsAtEpochMillis) > 0 }

    /** The event that runs today, or null on an ordinary day. */
    suspend fun current(): Event? {
        val event = try {
            apiCall { api.event() }.toModel()
        } catch (e: AppError.Server) {
            if (e.code == ErrorCodes.NO_EVENT) null else throw e
        }
        latest = event
        return event
    }

    /** Starts a try of the event quiz, or hands back the one whose timer is running. */
    suspend fun start(): RoundAttempt {
        val dto = apiCall { api.startEvent() }
        return RoundAttempt(
            id = dto.id,
            levelNumber = 0,
            roundNumber = 0,
            deadlineEpochMillis = Instant.parse(dto.deadlineAt).toEpochMilli(),
            timeLimitSeconds = dto.timeLimitSeconds,
            questions = dto.questions.map { it.toModel() },
            answers = emptyMap(),
            answersSeq = 0,
        )
    }

    suspend fun submit(answers: AnswerSheet): EventResult {
        val dto = apiCall { api.submitEvent(PracticeAnswersDto(answers)) }
        return EventResult(
            correctCount = dto.correctCount,
            total = dto.total,
            best = dto.best,
            rank = dto.rank,
            newBadge = dto.newBadge?.toModel(),
            questions = dto.questions.map { it.toModel() },
        )
    }

    /** Milliseconds left until [epochMillis] by the server's clock. */
    fun millisUntil(epochMillis: Long): Long = epochMillis - clock.nowMillis()

    private fun EventDto.toModel() = Event(
        key = key,
        theme = theme,
        imageUrl = imageUrl?.takeIf(String::isNotBlank),
        accent = accent,
        titleBn = titleBn,
        titleEn = titleEn,
        introBn = introBn,
        introEn = introEn,
        greetingBn = greetingBn,
        greetingEn = greetingEn,
        themedHome = themedHome,
        date = LocalDate.parse(date),
        endsAtEpochMillis = Instant.parse(endsAt).toEpochMilli(),
        questionCount = questionCount,
        timeLimitSeconds = timeLimitSeconds,
        badgeScore = badgeScore,
        players = players,
        badge = badge.toModel(),
        leaders = leaders.map {
            EventLeader(it.rank, it.userId, it.displayName, it.avatar?.takeIf(String::isNotBlank), it.districtBn, it.districtEn, it.score)
        },
        me = me?.let { EventStanding(it.rank, it.score) },
    )
}
