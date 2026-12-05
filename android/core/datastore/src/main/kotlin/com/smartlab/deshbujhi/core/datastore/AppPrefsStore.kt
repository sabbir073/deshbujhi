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
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.appPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "app")

data class FeelPrefs(val sound: Boolean?, val haptics: Boolean?, val theme: String?)

/** Small choices that belong to this install, not to the account. */
@Singleton
class AppPrefsStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    suspend fun onboarded(): Boolean = read()[ONBOARDED] ?: false

    suspend fun setOnboarded() {
        context.appPrefsDataStore.edit { it[ONBOARDED] = true }
    }

    /** True once the player has answered the reminder question, yes or no. */
    suspend fun reminderAsked(): Boolean = read()[REMINDER_ASKED] ?: false

    suspend fun reminderEnabled(): Boolean = read()[REMINDER_ENABLED] ?: false

    /** Minutes after midnight, or null when the player never picked a time. */
    suspend fun reminderMinuteOfDay(): Int? = read()[REMINDER_MINUTE]

    suspend fun saveReminder(enabled: Boolean, minuteOfDay: Int) {
        context.appPrefsDataStore.edit { prefs ->
            prefs[REMINDER_ASKED] = true
            prefs[REMINDER_ENABLED] = enabled
            prefs[REMINDER_MINUTE] = minuteOfDay
        }
    }

    /** Sounds, haptics and theme as the player set them; anything never set is null. */
    val feel: Flow<FeelPrefs> = context.appPrefsDataStore.data
        .map { FeelPrefs(it[SOUND], it[HAPTICS], it[THEME]) }
        .distinctUntilChanged()

    suspend fun setSound(on: Boolean) {
        context.appPrefsDataStore.edit { it[SOUND] = on }
    }

    suspend fun setHaptics(on: Boolean) {
        context.appPrefsDataStore.edit { it[HAPTICS] = on }
    }

    suspend fun setTheme(theme: String) {
        context.appPrefsDataStore.edit { it[THEME] = theme }
    }

    private suspend fun read(): Preferences = context.appPrefsDataStore.data.first()

    private companion object {
        val ONBOARDED = booleanPreferencesKey("onboarded")
        val REMINDER_ASKED = booleanPreferencesKey("reminder_asked")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute_of_day")
        val SOUND = booleanPreferencesKey("sound")
        val HAPTICS = booleanPreferencesKey("haptics")
        val THEME = stringPreferencesKey("theme")
    }
}
