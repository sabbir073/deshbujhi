package com.smartlab.deshbujhi.core.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** Turns the daily reminder on and off. The schedule survives restarts of the phone. */
@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    /** Reminds once a day at [minuteOfDay], minutes after midnight in the phone's time. */
    fun schedule(minuteOfDay: Int) {
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(untilNext(minuteOfDay, LocalDateTime.now()))
            // The reminder first asks the server whether a round was played today.
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    private companion object {
        const val WORK_NAME = "daily_reminder"
    }
}

/** How long from [now] until the clock next shows [minuteOfDay]. */
internal fun untilNext(minuteOfDay: Int, now: LocalDateTime): Duration {
    val today = now.toLocalDate().atStartOfDay().plusMinutes(minuteOfDay.toLong())
    val next = if (today.isAfter(now)) today else today.plusDays(1)
    return Duration.between(now, next)
}
