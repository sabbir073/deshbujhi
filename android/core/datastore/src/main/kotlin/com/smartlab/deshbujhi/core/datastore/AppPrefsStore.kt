package com.smartlab.deshbujhi.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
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

/** The living sky. [place] and [report] are JSON the sky repository writes and reads. */
data class SkyPrefs(
    val on: Boolean,
    /** True once the player has answered where they are, either way. */
    val asked: Boolean,
    /** The place follows the rough position of the phone. */
    val fromPhone: Boolean,
    val place: String?,
    val report: String?,
)

data class SplashPrefs(
    val version: String,
    val imageUrl: String,
    val background: String,
    val lineBn: String,
    val lineEn: String,
)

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

    /** The lights of districts this phone has celebrated, each as district and number. */
    suspend fun celebratedLights(): Set<String> = read()[CELEBRATED_LIGHTS].orEmpty()

    suspend fun addCelebratedLight(light: String) {
        context.appPrefsDataStore.edit { it[CELEBRATED_LIGHTS] = it[CELEBRATED_LIGHTS].orEmpty() + light }
    }

    /** Whether the clock of a running round is shown outside the app. */
    val lockScreenTimer: Flow<Boolean> = context.appPrefsDataStore.data.map { it[LOCK_SCREEN_TIMER] ?: true }.distinctUntilChanged()

    suspend fun setLockScreenTimer(on: Boolean) {
        context.appPrefsDataStore.edit { it[LOCK_SCREEN_TIMER] = on }
    }

    val sky: Flow<SkyPrefs> = context.appPrefsDataStore.data
        .map { prefs ->
            SkyPrefs(
                on = prefs[SKY_ON] ?: true,
                asked = prefs[SKY_ASKED] ?: false,
                fromPhone = prefs[SKY_FROM_PHONE] ?: false,
                place = prefs[SKY_PLACE],
                report = prefs[SKY_REPORT],
            )
        }
        .distinctUntilChanged()

    suspend fun setSkyOn(on: Boolean) {
        context.appPrefsDataStore.edit { it[SKY_ON] = on }
    }

    /** Where the sky is from now on. Null leaves it to the profile. */
    suspend fun saveSkyPlace(place: String?, fromPhone: Boolean) {
        context.appPrefsDataStore.edit { prefs ->
            prefs[SKY_ASKED] = true
            prefs[SKY_FROM_PHONE] = fromPhone
            if (place == null) prefs.remove(SKY_PLACE) else prefs[SKY_PLACE] = place
        }
    }

    suspend fun saveSkyReport(report: String) {
        context.appPrefsDataStore.edit { it[SKY_REPORT] = report }
    }

    /** The opening screen saved for the next start: version, picture, colour and the two lines. */
    suspend fun splash(): SplashPrefs? {
        val prefs = read()
        return SplashPrefs(
            version = prefs[SPLASH_VERSION] ?: return null,
            imageUrl = prefs[SPLASH_IMAGE] ?: return null,
            background = prefs[SPLASH_BACKGROUND].orEmpty(),
            lineBn = prefs[SPLASH_LINE_BN].orEmpty(),
            lineEn = prefs[SPLASH_LINE_EN].orEmpty(),
        )
    }

    /** Null goes back to the built-in opening screen. */
    suspend fun saveSplash(splash: SplashPrefs?) {
        context.appPrefsDataStore.edit { prefs ->
            if (splash == null) {
                listOf(SPLASH_VERSION, SPLASH_IMAGE, SPLASH_BACKGROUND, SPLASH_LINE_BN, SPLASH_LINE_EN).forEach { prefs.remove(it) }
            } else {
                prefs[SPLASH_VERSION] = splash.version
                prefs[SPLASH_IMAGE] = splash.imageUrl
                prefs[SPLASH_BACKGROUND] = splash.background
                prefs[SPLASH_LINE_BN] = splash.lineBn
                prefs[SPLASH_LINE_EN] = splash.lineEn
            }
        }
    }

    private suspend fun read(): Preferences = context.appPrefsDataStore.data.first()

    private companion object {
        val ONBOARDED = booleanPreferencesKey("onboarded")
        val REMINDER_ASKED = booleanPreferencesKey("reminder_asked")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute_of_day")
        val SOUND = booleanPreferencesKey("sound")
        val HAPTICS = booleanPreferencesKey("haptics")
        val SPLASH_VERSION = stringPreferencesKey("splash_version")
        val SPLASH_IMAGE = stringPreferencesKey("splash_image")
        val SPLASH_BACKGROUND = stringPreferencesKey("splash_background")
        val SPLASH_LINE_BN = stringPreferencesKey("splash_line_bn")
        val SPLASH_LINE_EN = stringPreferencesKey("splash_line_en")
        val CELEBRATED_LIGHTS = stringSetPreferencesKey("celebrated_lights")
        val LOCK_SCREEN_TIMER = booleanPreferencesKey("lock_screen_timer")
        val SKY_ON = booleanPreferencesKey("sky_on")
        val SKY_ASKED = booleanPreferencesKey("sky_asked")
        val SKY_FROM_PHONE = booleanPreferencesKey("sky_from_phone")
        val SKY_PLACE = stringPreferencesKey("sky_place")
        val SKY_REPORT = stringPreferencesKey("sky_report")
        val THEME = stringPreferencesKey("theme")
    }
}
