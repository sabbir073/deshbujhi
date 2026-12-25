package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.model.AnswerSheet
import com.smartlab.deshbujhi.core.model.AppError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The [RoundOutbox] of a quiz the server takes in one go: the daily challenge and the event quiz.
 * Its submit does not say which try it is for, so handed in answers are sent only while the time of
 * their own try runs, and never at the same time as a new try starts. [R] is the marked quiz.
 */
internal class QuizOutbox<R>(
    store: SheetStore,
    private val sendLater: () -> Unit,
    private val handIn: suspend (AnswerSheet) -> R,
    /** The clock of the phone. Only the time between two looks at it counts, so it may be wrong. */
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val outbox = RoundOutbox(store)
    private val turn = Mutex()

    /** What came back for answers that went out by themselves, until somebody asks for it. */
    @Volatile
    private var late: Pair<String, R>? = null

    fun sheet(attemptId: String, seq: Int, answers: AnswerSheet, millisLeft: Long, submit: Boolean = false) =
        RoundSheet(attemptId, seq, answers, submit, closesAt = now() + millisLeft)

    suspend fun keep(sheet: RoundSheet) = outbox.keep(sheet)

    /** Hands [sheet] in. Without a network it stays on the phone and goes out by itself later. */
    suspend fun submit(sheet: RoundSheet): R {
        outbox.keep(sheet)
        try {
            return turn.withLock {
                val sent = late?.takeIf { it.first == sheet.attemptId }
                if (sent != null) {
                    late = null
                    outbox.forget(sheet)
                    sent.second
                } else {
                    outbox.send(sheet) { handIn(it.answers) }
                }
            }
        } catch (e: AppError) {
            if (e.isPassing) sendLater()
            throw e
        } catch (e: CancellationException) {
            // The player left while the answers were on their way.
            sendLater()
            throw e
        }
    }

    /** Sends answers that were handed in without a network. Fails only when it may work later. */
    suspend fun sendHandedIn() = turn.withLock { sendInTurn() }

    /** The same for the background. False when it has to be tried again. */
    suspend fun sendWaiting(): Boolean =
        try {
            sendHandedIn()
            true
        } catch (_: AppError) {
            false
        }

    /**
     * Starts a try, or picks up the running one, with [start]. Brings the answers this phone kept of
     * that try; those of any other try are over and forgotten.
     */
    suspend fun <T> open(start: suspend () -> T, idOf: (T) -> String): Pair<T, RoundSheet?> = turn.withLock {
        sendInTurn()
        val attempt = start()
        val kept = outbox.waiting()
        if (kept != null && kept.attemptId != idOf(attempt)) outbox.forget(kept)
        attempt to kept?.takeIf { it.attemptId == idOf(attempt) }
    }

    /** The marked quiz that went out by itself. It is told once. */
    fun takeLate(): R? = late?.second.also { late = null }

    private suspend fun sendInTurn() {
        val sheet = outbox.waiting()?.takeIf { it.submit } ?: return
        if (now() > sheet.closesAt + GRACE_MILLIS) {
            // The server has closed this try. Sent now, the answers could end another one.
            outbox.forget(sheet)
            return
        }
        try {
            late = sheet.attemptId to outbox.send(sheet) { handIn(it.answers) }
        } catch (e: AppError) {
            if (e.isPassing) throw e
        }
    }

    private companion object {
        /** How long after the end the server still counts answers. */
        const val GRACE_MILLIS = 15_000L
    }
}
