package com.smartlab.deshbujhi.core.notifications

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.smartlab.deshbujhi.core.model.AppError
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Gets the address of this phone and tells the server. Without it no push ever arrives,
 * so a failure is noted and sent again [later]. The address itself is never written down.
 */
internal class PushTokenSender(
    private val token: suspend () -> String?,
    private val send: suspend (String) -> Unit,
    private val warn: (String) -> Unit,
    private val later: () -> Unit,
) {
    /** The first try, when the app starts or the address changes. */
    suspend fun register(known: String? = null) {
        if (!attempt(known)) later()
    }

    /** True once there is nothing more to try. */
    suspend fun attempt(known: String? = null): Boolean {
        val token = known ?: token()
        if (token == null) {
            warn("No push address from the push service; trying again later")
            return false
        }
        return try {
            send(token)
            true
        } catch (e: AppError) {
            // Nobody is signed in yet. Whoever signs in registers the phone.
            if (e is AppError.Server && e.status == UNAUTHORIZED) return true
            val reason = if (e is AppError.Server) "${e.status} ${e.code}" else e.javaClass.simpleName
            warn("The push address was not registered ($reason); trying again later")
            false
        }
    }
}

private const val UNAUTHORIZED = 401

/** The address Firebase gave this install, or null when it could not be had now. */
internal suspend fun firebaseToken(context: Context): String? {
    if (FirebaseApp.getApps(context).isEmpty()) return null
    return suspendCancellableCoroutine { waiting ->
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            waiting.resume(if (task.isSuccessful) task.result else null)
        }
    }
}

/** Registers the phone again when the network is back, also after the app was closed. */
internal class PushTokenWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun pushRegistrar(): PushRegistrar
    }

    override suspend fun doWork(): Result {
        val registrar = EntryPointAccessors.fromApplication(applicationContext, Dependencies::class.java).pushRegistrar()
        return when {
            registrar.tryAgain() -> Result.success()
            // The next start of the app tries again anyway.
            runAttemptCount < MAX_TRIES -> Result.retry()
            else -> Result.failure()
        }
    }

    companion object {
        private const val MAX_TRIES = 6
        private const val NAME = "push_token"

        fun enqueue(context: Context) {
            val work = OneTimeWorkRequestBuilder<PushTokenWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(NAME, ExistingWorkPolicy.REPLACE, work)
        }
    }
}
