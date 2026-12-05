package com.smartlab.deshbujhi.core.model

enum class RoundStatus { LOCKED, OPEN, PASSED }

data class Round(
    val number: Int,
    val status: RoundStatus,
    val bestScore: Int,
    val bestStars: Int,
)

data class Level(
    val number: Int,
    val titleBn: String,
    val titleEn: String,
    /** A line under the title that names what the level covers. Blank when there is none. */
    val subtitleBn: String,
    val timeLimitSeconds: Int,
    val questionsPerRound: Int,
    val passPercent: Int,
    val passed: Boolean,
    val commentBn: String?,
    val rounds: List<Round>,
) {
    val passedRounds: Int
        get() = rounds.count { it.status == RoundStatus.PASSED }

    /** The round the player should play next, or null when every round is passed. */
    val nextRound: Round?
        get() = rounds.firstOrNull { it.status == RoundStatus.OPEN }

    /** Correct answers needed to pass a round, for example 9 of 10 at 90%. */
    val passMark: Int
        get() = (questionsPerRound * passPercent + 99) / 100
}
