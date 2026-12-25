package com.smartlab.deshbujhi.core.model

import java.time.LocalDate

/** What the player has done with today's challenge. */
enum class DailyState { READY, RUNNING, DONE }

/** Today's challenge: the same questions for every player, one try. */
data class Daily(
    val date: LocalDate,
    val state: DailyState,
    val questionCount: Int,
    val timeLimitSeconds: Int,
    /** Players who have finished today's challenge. */
    val players: Int,
    /** When the next challenge opens. */
    val nextAtEpochMillis: Long,
)

/** The player's running try of the day, without the answer key. */
data class DailyAttempt(
    val id: String,
    val deadlineEpochMillis: Long,
    val timeLimitSeconds: Int,
    val questions: List<Question>,
    /** What this phone kept of an earlier look at the same try. */
    val answers: AnswerSheet = emptyMap(),
    /** Rises with every change of the answers. */
    val answersSeq: Int = 0,
)

/** One marked question of the day with the share of players who got it right. */
data class DailyQuestion(
    val question: ReviewQuestion,
    val rightPercent: Int,
)

data class DailyResult(
    val date: LocalDate,
    val correctCount: Int,
    val total: Int,
    val players: Int,
    /** The share of the other players with a lower score; null while nobody else has finished. */
    val betterThanPercent: Int?,
    val nextAtEpochMillis: Long,
    /** In the order asked. */
    val questions: List<DailyQuestion>,
    /** The light the challenge gave; null when it brought nothing new, and on a later look. */
    val light: LightGain? = null,
)
