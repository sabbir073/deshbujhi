package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.datastore.AppPrefsStore
import com.smartlab.deshbujhi.core.model.ReminderSettings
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
}
