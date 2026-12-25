package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.model.AnswerSheet
import com.smartlab.deshbujhi.core.model.Daily
import com.smartlab.deshbujhi.core.model.DailyAttempt
import com.smartlab.deshbujhi.core.model.DailyResult
import com.smartlab.deshbujhi.core.model.Event
import com.smartlab.deshbujhi.core.model.EventResult
import com.smartlab.deshbujhi.core.model.RoundAttempt

/** What the screen of the daily challenge needs of [DailyRepository]. */
interface DailyCalls {
    suspend fun today(): Daily

    /** Starts the try of the day, or hands back the one whose timer is running with the answers so far. */
    suspend fun start(): DailyAttempt

    /** Keeps the answers on the phone at once, so a closed app loses none. */
    fun keepAnswers(attempt: DailyAttempt, seq: Int, answers: AnswerSheet)

    /** Hands the answers in. Without a network they stay on the phone and go out by themselves later. */
    suspend fun submit(attempt: DailyAttempt, seq: Int, answers: AnswerSheet): DailyResult

    suspend fun result(): DailyResult

    /** False when the phone has no network at all. */
    fun online(): Boolean

    /** Milliseconds left until [epochMillis] by the server's clock. */
    fun millisUntil(epochMillis: Long): Long
}

/** What the screen of a special day needs of [EventRepository]. */
interface EventCalls {
    /** The event that runs today, or null on an ordinary day. */
    suspend fun current(): Event?

    /** Starts a try of the event quiz, or hands back the one whose timer is running with the answers so far. */
    suspend fun start(): RoundAttempt

    /** Keeps the answers on the phone at once, so a closed app loses none. */
    fun keepAnswers(attempt: RoundAttempt, seq: Int, answers: AnswerSheet)

    /** Hands the answers in. Without a network they stay on the phone and go out by themselves later. */
    suspend fun submit(attempt: RoundAttempt, seq: Int, answers: AnswerSheet): EventResult

    /** False when the phone has no network at all. */
    fun online(): Boolean

    /** Milliseconds left until [epochMillis] by the server's clock. */
    fun millisUntil(epochMillis: Long): Long
}
