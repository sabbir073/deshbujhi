package com.smartlab.deshbujhi.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

private val Context.sheetDataStore: DataStore<Preferences> by preferencesDataStore(name = "round_sheet")

/** An answer sheet as it is kept on the phone; [answers] is JSON. */
data class StoredSheet(val attemptId: String, val seq: Int, val answers: String, val submit: Boolean)

/** Keeps the one answer sheet the server does not have yet, also when the app is closed. */
@Singleton
class RoundSheetStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    suspend fun get(): StoredSheet? {
        val prefs = context.sheetDataStore.data.first()
        return StoredSheet(
            attemptId = prefs[ATTEMPT_ID] ?: return null,
            seq = prefs[SEQ] ?: return null,
            answers = prefs[ANSWERS] ?: return null,
            submit = prefs[SUBMIT] ?: false,
        )
    }

    suspend fun save(sheet: StoredSheet) {
        context.sheetDataStore.edit { prefs ->
            prefs[ATTEMPT_ID] = sheet.attemptId
            prefs[SEQ] = sheet.seq
            prefs[ANSWERS] = sheet.answers
            prefs[SUBMIT] = sheet.submit
        }
    }

    suspend fun clear() {
        context.sheetDataStore.edit { it.clear() }
    }

    private companion object {
        val ATTEMPT_ID = stringPreferencesKey("attempt_id")
        val SEQ = intPreferencesKey("seq")
        val ANSWERS = stringPreferencesKey("answers")
        val SUBMIT = booleanPreferencesKey("submit")
    }
}
