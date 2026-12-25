package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.model.AnswerSheet
import com.smartlab.deshbujhi.core.model.RoundOpening
import com.smartlab.deshbujhi.core.model.RoundOutcome

/** What the round screen needs of [PlayRepository]. */
interface RoundCalls {
    /**
     * Opens a round for the round screen. [launchId] is made once per visit to that
     * screen: the first call with it starts the round (or resumes one whose timer is
     * running); a later call with the same id, after Android restored the screen, only
     * picks the round up again and never starts another.
     */
    suspend fun openRound(level: Int, round: Int, launchId: String): RoundOpening

    /** Keeps the answers on the phone at once. They count as the server's only after [saveAnswers]. */
    fun keepAnswers(attemptId: String, seq: Int, answers: AnswerSheet)

    suspend fun saveAnswers(attemptId: String, seq: Int, answers: AnswerSheet)

    /** Hands the round in. Without a network the sheet stays on the phone and goes out by itself later. */
    suspend fun submit(attemptId: String, seq: Int, answers: AnswerSheet): RoundOutcome

    /** Sends what [keepAnswers] kept as soon as there is a network, even when the app is closed. */
    fun sendKeptLater()

    /** False when the phone has no network at all. */
    fun online(): Boolean

    /** Milliseconds left until [deadlineEpochMillis] by the server's clock. */
    fun millisUntil(deadlineEpochMillis: Long): Long
}
