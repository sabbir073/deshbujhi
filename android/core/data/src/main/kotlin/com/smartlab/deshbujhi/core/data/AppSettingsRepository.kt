package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.datastore.AppPrefsStore
import com.smartlab.deshbujhi.core.model.FeelSettings
import com.smartlab.deshbujhi.core.model.ReminderSettings
import com.smartlab.deshbujhi.core.model.ThemeChoice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Choices kept on this phone: whether the intro was seen, and the daily reminder. */
@Singleton
class AppSettingsRepository @Inject internal constructor(
    private val store: AppPrefsStore,
) {
    suspend fun onboarded(): Boolean = store.onboarded()

    suspend fun setOnboarded() = store.setOnboarded()

    suspend fun reminder(): ReminderSettings = ReminderSettings(
        asked = store.reminderAsked(),
        enabled = store.reminderEnabled(),
        minuteOfDay = store.reminderMinuteOfDay() ?: ReminderSettings.DEFAULT_MINUTE_OF_DAY,
    )

    suspend fun saveReminder(enabled: Boolean, minuteOfDay: Int) = store.saveReminder(enabled, minuteOfDay)

    /** Sounds, haptics and theme. Everything is on and the theme follows the phone until changed. */
    val feel: Flow<FeelSettings> = store.feel.map { prefs ->
        FeelSettings(
            sound = prefs.sound ?: true,
            haptics = prefs.haptics ?: true,
            theme = ThemeChoice.entries.firstOrNull { it.name == prefs.theme } ?: ThemeChoice.SYSTEM,
        )
    }

    /** Whether the clock of a running round is shown outside the app. On until changed. */
    val lockScreenTimer: Flow<Boolean> = store.lockScreenTimer

    suspend fun setLockScreenTimer(on: Boolean) = store.setLockScreenTimer(on)

    suspend fun setSound(on: Boolean) = store.setSound(on)

    suspend fun setHaptics(on: Boolean) = store.setHaptics(on)

    suspend fun setTheme(theme: ThemeChoice) = store.setTheme(theme.name)
}
