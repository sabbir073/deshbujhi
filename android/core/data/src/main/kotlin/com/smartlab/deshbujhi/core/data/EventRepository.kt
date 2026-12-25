package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.datastore.RoundSheetStore
import com.smartlab.deshbujhi.core.datastore.SheetSlot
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** The national-day events: a week-long quiz with its own leaderboard and a limited badge. */
@Singleton
class EventRepository @Inject internal constructor(
    private val api: PlayApi,
    private val clock: ServerClock,
    sheets: RoundSheetStore,
    sender: AnswerSender,
    private val network: NetworkState,
) : EventCalls {
    private val outbox = QuizOutbox(PhoneSheetStore(sheets, SheetSlot.Event), sender::sendWhenOnline, ::handIn)

    // Outlives the screen, so the last tap before leaving is kept as well.
    private val keeping = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var latest: Event? = null

    /** The event the app last heard of, while it still runs. Asks nothing of the server. */
    val running: Event? get() = latest?.takeIf { millisUntil(it.endsAtEpochMillis) > 0 }

    override suspend fun current(): Event? {
        // Answers handed in without a network go first, so the ranking has them.
        outbox.sendWaiting()
        val event = try {
            apiCall { api.event() }.toModel()
        } catch (e: AppError.Server) {
            if (e.code == ErrorCodes.NO_EVENT) null else throw e
        }
        latest = event
        return event
    }

    override suspend fun start(): RoundAttempt {
        val (dto, kept) = outbox.open({ apiCall { api.startEvent() } }, idOf = { it.id })
        return RoundAttempt(
            id = dto.id,
            levelNumber = 0,
            roundNumber = 0,
            deadlineEpochMillis = Instant.parse(dto.deadlineAt).toEpochMilli(),
            timeLimitSeconds = dto.timeLimitSeconds,
            questions = dto.questions.map { it.toModel() },
            answers = kept?.answers.orEmpty(),
            answersSeq = kept?.seq ?: 0,
        )
    }

    override fun keepAnswers(attempt: RoundAttempt, seq: Int, answers: AnswerSheet) {
        val sheet = outbox.sheet(attempt.id, seq, answers, millisUntil(attempt.deadlineEpochMillis))
        keeping.launch { outbox.keep(sheet) }
    }

    override suspend fun submit(attempt: RoundAttempt, seq: Int, answers: AnswerSheet): EventResult =
        outbox.submit(outbox.sheet(attempt.id, seq, answers, millisUntil(attempt.deadlineEpochMillis), submit = true))

    /** Sends what waits on the phone. False when it has to be tried again. */
    internal suspend fun sendWaiting(): Boolean = outbox.sendWaiting()

    private suspend fun handIn(answers: AnswerSheet): EventResult {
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

    override fun online(): Boolean = network.online()

    override fun millisUntil(epochMillis: Long): Long = epochMillis - clock.nowMillis()
}

/** Every field of the look may be missing: an older server does not send them. */
internal fun EventDto.toModel() = Event(
    key = key,
    theme = theme,
    imageUrl = imageUrl?.takeIf(String::isNotBlank),
    mood = mood,
    focusX = focusX ?: MIDDLE,
    focusY = focusY ?: MIDDLE,
    frontImageUrl = frontImageUrl?.takeIf(String::isNotBlank),
    shadeColor = shadeColor.orEmpty(),
    textOnImage = textOnImage ?: "light",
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

private const val MIDDLE = 0.5f
