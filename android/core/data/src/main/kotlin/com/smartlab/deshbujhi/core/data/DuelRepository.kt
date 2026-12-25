package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.model.Duel
import com.smartlab.deshbujhi.core.model.DuelLevel
import com.smartlab.deshbujhi.core.model.DuelOutcome
import com.smartlab.deshbujhi.core.model.DuelPlay
import com.smartlab.deshbujhi.core.model.DuelSide
import com.smartlab.deshbujhi.core.model.DuelSideState
import com.smartlab.deshbujhi.core.model.DuelState
import com.smartlab.deshbujhi.core.model.DuelTopics
import com.smartlab.deshbujhi.core.network.PlayApi
import com.smartlab.deshbujhi.core.network.ServerClock
import com.smartlab.deshbujhi.core.network.apiCall
import com.smartlab.deshbujhi.core.network.dto.CreateDuelRequest
import com.smartlab.deshbujhi.core.network.dto.DuelAnswerRequest
import com.smartlab.deshbujhi.core.network.dto.DuelDto
import com.smartlab.deshbujhi.core.network.dto.DuelSideDto
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/** Duels: two players answer the same five questions, each in their own time within a day. */
@Singleton
class DuelRepository @Inject internal constructor(
    private val api: PlayApi,
    private val clock: ServerClock,
    private val session: SessionRepository,
    private val notices: NoticeRepository,
) : DuelCalls {
    /** The player's latest duels, the newest first. */
    suspend fun duels(): List<Duel> = apiCall { api.duels() }.duels.map { it.toModel() }

    /**
     * Challenges a player on one level, or on a mix when [levelNumber] is null.
     * Two players have one open duel at a time: a second challenge hands back
     * the one still open, and says yes when it was the other player who called.
     */
    override suspend fun challenge(opponentId: String, levelNumber: Int?): Duel {
        val duel = apiCall { api.createDuel(CreateDuelRequest(opponentId, levelNumber)) }.toModel()
        if (!duel.sent) notices.answered(duel.code)
        notices.awaitsAnswer()
        return duel
    }

    /** Says yes to the invitation [code]. Saying it twice does no harm. */
    override suspend fun accept(code: String): Duel {
        val duel = apiCall { api.acceptDuel(code) }.toModel()
        notices.answered(code)
        notices.awaitsAnswer()
        return duel
    }

    /** Says no to an invitation, or takes back the player's own. */
    override suspend fun decline(code: String) {
        apiCall { api.declineDuel(code) }
        notices.answered(code)
    }

    /** The other player and the levels the two have both opened. */
    suspend fun topics(opponentId: String): DuelTopics {
        val dto = apiCall { api.duelTopics(opponentId) }
        return DuelTopics(
            opponent = dto.opponent.toModel(),
            levels = dto.levels.map { DuelLevel(it.number, it.titleBn, it.titleEn) },
        )
    }

    override suspend fun duel(code: String): Duel = apiCall { api.duel(code) }.toModel()

    /** Starts the player's part, or hands back the part whose timer is running. */
    override suspend fun start(code: String): DuelPlay {
        val dto = apiCall { api.startDuel(code) }
        notices.answered(code)
        return DuelPlay(
            duel = dto.duel.toModel(),
            deadlineEpochMillis = Instant.parse(dto.deadlineAt).toEpochMilli(),
            questions = dto.questions.map { it.toModel() },
        )
    }

    /** Locks the answer to the next question. The last one may settle the duel and pay the player. */
    override suspend fun answer(code: String, questionId: String, itemIds: List<String>): Duel {
        val duel = apiCall { api.answerDuel(code, DuelAnswerRequest(questionId, itemIds)) }.toModel()
        if (duel.state == DuelState.SETTLED) {
            // The XP and coins of the duel have been paid.
            runCatching { session.refreshPlayer() }
        }
        return duel
    }

    /** Milliseconds left until [epochMillis] by the server's clock. */
    override fun millisUntil(epochMillis: Long): Long = epochMillis - clock.nowMillis()
}

/** What the screen of one duel asks for. */
interface DuelCalls {
    suspend fun duel(code: String): Duel
    suspend fun accept(code: String): Duel
    suspend fun decline(code: String)
    suspend fun start(code: String): DuelPlay
    suspend fun answer(code: String, questionId: String, itemIds: List<String>): Duel
    suspend fun challenge(opponentId: String, levelNumber: Int?): Duel
    fun millisUntil(epochMillis: Long): Long
}

internal fun DuelDto.toModel() = Duel(
    code = code,
    levelNumber = levelNumber,
    levelTitleBn = levelTitleBn,
    levelTitleEn = levelTitleEn,
    state = when (state) {
        "settled" -> DuelState.SETTLED
        "expired" -> DuelState.EXPIRED
        else -> DuelState.OPEN
    },
    outcome = when (outcome) {
        "won" -> DuelOutcome.WON
        "lost" -> DuelOutcome.LOST
        "draw" -> DuelOutcome.DRAW
        else -> null
    },
    sent = sent,
    expiresAtEpochMillis = Instant.parse(expiresAt).toEpochMilli(),
    questionCount = questionCount,
    timeLimitSeconds = timeLimitSeconds,
    me = me.toModel(),
    opponent = opponent.toModel(),
    wins = wins,
    losses = losses,
    accepted = accepted,
    declined = declined,
)

private fun DuelSideDto.toModel() = DuelSide(
    userId = userId,
    displayName = displayName,
    avatar = avatar,
    frame = frame,
    state = when (state) {
        "playing" -> DuelSideState.PLAYING
        "done" -> DuelSideState.DONE
        else -> DuelSideState.WAITING
    },
    marks = marks,
    correctCount = correctCount,
    seconds = seconds,
    xp = xp,
    coins = coins,
)
