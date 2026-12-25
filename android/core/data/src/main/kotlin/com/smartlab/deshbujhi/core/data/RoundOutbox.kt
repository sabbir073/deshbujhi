package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.datastore.RoundSheetStore
import com.smartlab.deshbujhi.core.datastore.SheetSlot
import com.smartlab.deshbujhi.core.datastore.StoredSheet
import com.smartlab.deshbujhi.core.model.AnswerSheet
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.RoundAttempt
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** The answers of a round as they were last seen on this phone. With [submit] the player has handed them in. */
internal data class RoundSheet(
    val attemptId: String,
    val seq: Int,
    val answers: AnswerSheet,
    val submit: Boolean = false,
    /** When the time of the try ends, by the clock of the phone. Only a [QuizOutbox] needs it. */
    val closesAt: Long = 0,
)

/** Where the sheet waits while the server cannot be reached. */
internal interface SheetStore {
    suspend fun get(): RoundSheet?
    suspend fun save(sheet: RoundSheet)
    suspend fun clear()
}

/**
 * Keeps the newest answers of the running round on the phone until the server has them, so a lost
 * connection or a closed app loses none. There is only one, as only one round can run.
 */
internal class RoundOutbox(private val store: SheetStore) {
    private val lock = Mutex()

    /** Keeps [sheet] unless a newer one of the same round, or a handed in one, is there already. */
    suspend fun keep(sheet: RoundSheet) = lock.withLock {
        val kept = store.get()?.takeIf { it.attemptId == sheet.attemptId }
        if (kept == null || (sheet.seq >= kept.seq && (sheet.submit || !kept.submit))) store.save(sheet)
    }

    suspend fun waiting(): RoundSheet? = lock.withLock { store.get() }

    /** Sends [sheet] with [call]. It stays on the phone only while the server cannot be reached. */
    suspend fun <T> send(sheet: RoundSheet, call: suspend (RoundSheet) -> T): T {
        val answer = try {
            call(sheet)
        } catch (e: AppError) {
            if (!e.isPassing) forget(sheet)
            throw e
        }
        forget(sheet)
        return answer
    }

    /** The answers of [attempt] with what this phone knows better than the server. */
    suspend fun withKept(attempt: RoundAttempt): RoundAttempt {
        val kept = waiting()?.takeIf { it.attemptId == attempt.id && it.seq > attempt.answersSeq } ?: return attempt
        return attempt.copy(answers = kept.answers, answersSeq = kept.seq)
    }

    /** [sheet] is done with. One that got newer while the older one was on its way stays. */
    suspend fun forget(sheet: RoundSheet) = lock.withLock {
        val kept = store.get() ?: return@withLock
        if (kept.attemptId == sheet.attemptId && kept.seq <= sheet.seq && (sheet.submit || !kept.submit)) store.clear()
    }
}

/** True when the same call may work a little later. Any other answer of the server is final. */
internal val AppError.isPassing: Boolean
    get() = when (this) {
        is AppError.Offline -> true
        is AppError.Server -> status >= 500 || status == 429 || status == 408
        is AppError.Unexpected -> false
    }

internal class PhoneSheetStore(private val store: RoundSheetStore, private val slot: SheetSlot) : SheetStore {
    override suspend fun get(): RoundSheet? = store.get(slot)?.let { kept ->
        try {
            RoundSheet(kept.attemptId, kept.seq, Json.decodeFromString<AnswerSheet>(kept.answers), kept.submit, kept.closesAt)
        } catch (_: SerializationException) {
            null
        }
    }

    override suspend fun save(sheet: RoundSheet) = store.save(
        slot,
        StoredSheet(sheet.attemptId, sheet.seq, Json.encodeToString<AnswerSheet>(sheet.answers), sheet.submit, sheet.closesAt),
    )

    override suspend fun clear() = store.clear(slot)
}
