package com.smartlab.deshbujhi.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

private val Context.sheetDataStore: DataStore<Preferences> by preferencesDataStore(name = "round_sheet")

/** Whose answers a sheet holds. Each quiz has a place of its own, as one of each can run at the same time. */
enum class SheetSlot(internal val prefix: String) { Round(""), Daily("daily_"), Event("event_") }

/** An answer sheet as it is kept on the phone; [answers] is JSON. */
data class StoredSheet(
    val attemptId: String,
    val seq: Int,
    val answers: String,
    val submit: Boolean,
    /** When the time of the try ends, by the clock of the phone. Only the quizzes set it. */
    val closesAt: Long = 0,
)

/** Keeps the answer sheets the server does not have yet, also when the app is closed. */
@Singleton
class RoundSheetStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    suspend fun get(slot: SheetSlot): StoredSheet? {
        val prefs = context.sheetDataStore.data.first()
        val keys = Keys(slot)
        return StoredSheet(
            attemptId = prefs[keys.attemptId] ?: return null,
            seq = prefs[keys.seq] ?: return null,
            answers = prefs[keys.answers] ?: return null,
            submit = prefs[keys.submit] ?: false,
            closesAt = prefs[keys.closesAt] ?: 0,
        )
    }

    suspend fun save(slot: SheetSlot, sheet: StoredSheet) {
        val keys = Keys(slot)
        context.sheetDataStore.edit { prefs ->
            prefs[keys.attemptId] = sheet.attemptId
            prefs[keys.seq] = sheet.seq
            prefs[keys.answers] = sheet.answers
            prefs[keys.submit] = sheet.submit
            prefs[keys.closesAt] = sheet.closesAt
        }
    }

    suspend fun clear(slot: SheetSlot) {
        context.sheetDataStore.edit { prefs -> Keys(slot).all.forEach { prefs.remove(it) } }
    }

    /** Another player goes on with this phone. */
    suspend fun clearAll() {
        context.sheetDataStore.edit { it.clear() }
    }

    private class Keys(slot: SheetSlot) {
        val attemptId = stringPreferencesKey(slot.prefix + "attempt_id")
        val seq = intPreferencesKey(slot.prefix + "seq")
        val answers = stringPreferencesKey(slot.prefix + "answers")
        val submit = booleanPreferencesKey(slot.prefix + "submit")
        val closesAt = longPreferencesKey(slot.prefix + "closes_at")
        val all = listOf(attemptId, seq, answers, submit, closesAt)
    }
}
