package com.smartlab.deshbujhi.core.model

/** A running round: questions without the answer key, and the server deadline. */
data class RoundAttempt(
    val id: String,
    val levelNumber: Int,
    val roundNumber: Int,
    val deadlineEpochMillis: Long,
    val timeLimitSeconds: Int,
    val questions: List<Question>,
    val answers: AnswerSheet,
    val answersSeq: Int,
)

/** What opening the round screen found. */
sealed interface RoundOpening {
    data class Running(val attempt: RoundAttempt) : RoundOpening

    /** The round ended while the app was away; its result is ready. */
    data class Finished(val attemptId: String) : RoundOpening
}

data class RoundResult(
    val attemptId: String,
    val levelNumber: Int,
    val roundNumber: Int,
    val correctCount: Int,
    val total: Int,
    val passed: Boolean,
    val stars: Int,
    val timeTakenSeconds: Int,
    val autoSubmitted: Boolean,
    val xpAwarded: Int,
    val coinsAwarded: Int,
)

/** What a submit changed beyond the score. */
data class RoundOutcome(
    val result: RoundResult,
    val nextRoundUnlocked: Int?,
    val levelPassed: Boolean,
    val levelComment: String?,
    /** The name the comment gives the player. */
    val levelCommentTitle: String?,
    val streak: Int,
    /** Streak shields this round spent to cover missed days. */
    val shieldsUsed: Int = 0,
    /** Badges this round earned. */
    val newBadges: List<Badge> = emptyList(),
    /** Office cards this round won. */
    val newOffices: List<Office> = emptyList(),
    /** The light the round gave; null when it brought nothing new. */
    val light: LightGain? = null,
)

data class ReviewItem(
    val id: String,
    val text: String,
    val side: PairSide?,
    val isCorrect: Boolean,
    val correctPosition: Int?,
    val pairKey: Int?,
)

data class ReviewQuestion(
    val id: String,
    /** The place the question had in the round, counted from one. */
    val number: Int,
    val type: QuestionType,
    val prompt: String,
    val explanation: String,
    /** The official law or website the answer rests on, or null when the question names none. */
    val source: QuestionSource?,
    val correct: Boolean,
    val selected: List<String>,
    val items: List<ReviewItem>,
)

/** Where an answer can be checked. */
data class QuestionSource(
    val title: String,
    /** The section or page, such as "ধারা ১২". Empty when none is given. */
    val ref: String,
    /** Empty when the source is not online. */
    val url: String,
)

data class RoundReview(
    val result: RoundResult,
    val questions: List<ReviewQuestion>,
)
