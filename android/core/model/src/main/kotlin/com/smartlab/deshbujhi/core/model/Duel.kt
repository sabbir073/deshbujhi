package com.smartlab.deshbujhi.core.model

enum class DuelState { OPEN, SETTLED, EXPIRED }

/** What one player has done with their part of a duel. */
enum class DuelSideState { WAITING, PLAYING, DONE }

enum class DuelOutcome { WON, LOST, DRAW }

/** One player's half of a duel. */
data class DuelSide(
    val userId: String,
    val displayName: String,
    val avatar: String?,
    val frame: String?,
    val state: DuelSideState,
    /**
     * Right or wrong for the answered questions, in order. The other player's
     * marks stay empty until that player is done.
     */
    val marks: List<Boolean>,
    val correctCount: Int,
    /** How long the part took; 0 until it is done. */
    val seconds: Int,
    val xp: Int,
    val coins: Int,
)

/** A duel as one of its two players sees it. */
data class Duel(
    val code: String,
    /** The level the questions come from; null for a mix of the levels both have opened. */
    val levelNumber: Int?,
    val levelTitleBn: String?,
    val levelTitleEn: String?,
    val state: DuelState,
    /** Null until the duel is settled, and after one that ran out. */
    val outcome: DuelOutcome?,
    /** True when the player sent the challenge. */
    val sent: Boolean,
    val expiresAtEpochMillis: Long,
    val questionCount: Int,
    val timeLimitSeconds: Int,
    val me: DuelSide,
    val opponent: DuelSide,
    /** Finished duels between the two that the player won, and lost. */
    val wins: Int,
    val losses: Int,
    /** False until the called player says yes. Nobody plays before that. */
    val accepted: Boolean = true,
    /** True when the called player said no, or the challenger took the duel back. */
    val declined: Boolean = false,
) {
    /** True while the player still has their own part to play and may play it. */
    val myTurn: Boolean
        get() = state == DuelState.OPEN && accepted && me.state != DuelSideState.DONE

    /** The player is called and has yet to say yes or no. */
    val invited: Boolean
        get() = state == DuelState.OPEN && !accepted && !sent

    /** The player called the other one and waits for a yes. */
    val calling: Boolean
        get() = state == DuelState.OPEN && !accepted && sent

    companion object {
        private const val LINK = "${AppLink.HOST}/d/"

        /** The invite link as it is shown: without the scheme, to stay short. */
        fun shortLink(code: String): String = LINK + code

        fun link(code: String): String = "https://$LINK$code"
    }
}

/** The player's running part of a duel: the questions without the answer key. */
data class DuelPlay(
    val duel: Duel,
    val deadlineEpochMillis: Long,
    val questions: List<Question>,
)

/** A level two players can duel about. */
data class DuelLevel(val number: Int, val titleBn: String, val titleEn: String)

/** What a challenge to one player can be about. */
data class DuelTopics(
    val opponent: DuelSide,
    /** The levels both players have opened, the lowest first. */
    val levels: List<DuelLevel>,
)
