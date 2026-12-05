package com.smartlab.deshbujhi.core.model

/** What a player can say is wrong with a question. */
enum class ReportReason { WRONG_ANSWER, OUTDATED, TYPO, UNCLEAR, BROKEN_SOURCE, OTHER }

/** A question the player got wrong and has not learned yet. */
data class Mistake(
    val questionId: String,
    val levelNumber: Int,
    val prompt: String,
    val timesWrong: Int,
    /** Right answers in a row since the last mistake. */
    val learnedCount: Int,
)

/** The mistakes of one level, for the filter chips. */
data class MistakeTopic(
    val levelNumber: Int,
    val title: String,
    val count: Int,
)

data class MistakeList(
    val total: Int,
    /** Right answers in a row that take a question off the list. */
    val learnTarget: Int,
    val topics: List<MistakeTopic>,
    val items: List<Mistake>,
)

/** An untimed set of the player's own mistakes, without the answer key. */
data class Practice(
    val id: String,
    val questions: List<Question>,
)

data class PracticeResult(
    val correctCount: Int,
    val total: Int,
    /** Questions that left the mistakes list with this practice. */
    val learned: Int,
    val remaining: Int,
    /** With the answer key, wrong answers first. */
    val questions: List<ReviewQuestion>,
)
