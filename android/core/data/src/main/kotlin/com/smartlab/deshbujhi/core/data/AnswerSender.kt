package com.smartlab.deshbujhi.core.data

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/** Sends the answers that wait on the phone as soon as there is a network, also when the app is closed. */
internal class AnswerSender @Inject constructor(@param:ApplicationContext private val context: Context) {
    fun sendWhenOnline() {
        val request = OneTimeWorkRequestBuilder<AnswerSenderWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.LINEAR, RETRY_SECONDS, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    private companion object {
        const val WORK_NAME = "round_answers"
        const val RETRY_SECONDS = 15L
    }
}

internal class AnswerSenderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun play(): PlayRepository
        fun daily(): DailyRepository
        fun event(): EventRepository
    }

    override suspend fun doWork(): Result {
        val from = EntryPointAccessors.fromApplication(applicationContext, Dependencies::class.java)
        // Each gets its try, also when one before it has to wait.
        val sent = listOf(from.play().sendWaiting(), from.daily().sendWaiting(), from.event().sendWaiting())
        return if (sent.all { it } || runAttemptCount >= MAX_TRIES) Result.success() else Result.retry()
    }

    private companion object {
        const val MAX_TRIES = 20
    }
}
