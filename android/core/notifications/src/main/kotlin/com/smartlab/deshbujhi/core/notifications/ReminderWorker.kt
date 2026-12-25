package com.smartlab.deshbujhi.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.smartlab.deshbujhi.core.data.AppLanguage
import com.smartlab.deshbujhi.core.data.SessionRepository
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.model.AppError
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/** Runs once a day and reminds the player, but only when no round was played today. */
internal class ReminderWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun session(): SessionRepository
    }

    override suspend fun doWork(): Result {
        if (!mayNotify(applicationContext)) return Result.success()

        val session = EntryPointAccessors.fromApplication(applicationContext, Dependencies::class.java).session()
        val player = try {
            session.refreshPlayer()
        } catch (_: AppError.Offline) {
            // Not knowing is no reason to nag. Try a little later, a few times.
            return if (runAttemptCount < MAX_TRIES) Result.retry() else Result.success()
        } catch (_: AppError) {
            return Result.success()
        }
        if (!player.playedToday) remind()
        return Result.success()
    }

    @Suppress("MissingPermission") // Checked in mayNotify before this is reached.
    private fun remind() {
        val context = applicationContext
        val texts = AppLanguage.wrap(context)
        val manager = NotificationManagerCompat.from(context)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                texts.getString(R.string.reminder_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply { description = texts.getString(R.string.reminder_channel_description) },
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(DeshIcons.LocalFireDepartmentFilled)
            .setColor(BRAND_COLOR)
            .setContentTitle(texts.getString(R.string.reminder_title))
            .setContentText(texts.getString(R.string.reminder_text))
            .setContentIntent(openApp(context))
            .setAutoCancel(true)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    private companion object {
        const val CHANNEL_ID = "daily_reminder"
        const val NOTIFICATION_ID = 1001
        const val MAX_TRIES = 3
        const val BRAND_COLOR = 0xFF5B3DF5.toInt()
    }
}
