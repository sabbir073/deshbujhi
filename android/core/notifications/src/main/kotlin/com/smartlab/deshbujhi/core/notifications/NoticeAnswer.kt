package com.smartlab.deshbujhi.core.notifications

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.smartlab.deshbujhi.core.data.DuelRepository
import com.smartlab.deshbujhi.core.data.FriendsRepository
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.ErrorCodes
import com.smartlab.deshbujhi.core.model.NoticeKind
import com.smartlab.deshbujhi.core.model.PushMessage
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit

/** What a button answers without opening the app, and the notification it stands on. */
internal enum class NoticeAnswer(val kind: NoticeKind) {
    ACCEPT_FRIEND(NoticeKind.FRIEND_REQUEST),
    REMOVE_REQUEST(NoticeKind.FRIEND_REQUEST),
    DECLINE_DUEL(NoticeKind.DUEL_INVITE),
    ;

    fun tag(ref: String) = PushMessage.tag(kind, ref)

    companion object {
        fun of(name: String?): NoticeAnswer? = entries.firstOrNull { it.name == name }
    }
}

/** How an answer ended, or that it has to be sent again. */
internal enum class AnswerOutcome {
    DONE,

    /** The request or the invitation was answered or taken back before. */
    GONE,
    LIST_FULL,
    AGAIN,
    FAILED,
    ;

    /** The words that take the place of the notification; null when it just goes. */
    fun line(answer: NoticeAnswer): Int? = when (this) {
        DONE -> R.string.notice_friends_now.takeIf { answer == NoticeAnswer.ACCEPT_FRIEND }
        // Who says no gets what they want when there is nothing left to say no to.
        GONE -> R.string.notice_gone.takeIf { answer == NoticeAnswer.ACCEPT_FRIEND }
        LIST_FULL -> R.string.notice_list_full
        AGAIN, FAILED -> R.string.notice_failed
    }
}

/** Sends one answer. The server decides whether there is still something to answer. */
internal suspend fun sendAnswer(send: suspend () -> Unit): AnswerOutcome = try {
    send()
    AnswerOutcome.DONE
} catch (e: AppError.Server) {
    when {
        e.code == ErrorCodes.FRIEND_LIMIT -> AnswerOutcome.LIST_FULL
        e.status == TOO_MANY || e.status >= SERVER_FAULT -> AnswerOutcome.AGAIN
        e.status == NOT_FOUND || e.status == CONFLICT -> AnswerOutcome.GONE
        else -> AnswerOutcome.FAILED
    }
} catch (_: AppError) {
    AnswerOutcome.AGAIN
}

private const val NOT_FOUND = 404
private const val CONFLICT = 409
private const val TOO_MANY = 429
private const val SERVER_FAULT = 500

/** Hears a button of a notification and hands the answer to [NoticeAnswerWorker], which outlives the app. */
internal class NoticeAnswerReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val answer = NoticeAnswer.of(intent.getStringExtra(ANSWER)) ?: return
        val ref = intent.getStringExtra(REF)?.takeIf { answer.kind.target(it) != null } ?: return
        val title = intent.getStringExtra(TITLE).orEmpty()
        EntryPointAccessors.fromApplication(context.applicationContext, NoticeAnswerWorker.Dependencies::class.java)
            .shade()
            .showSending(answer, ref, title)
        val work = OneTimeWorkRequestBuilder<NoticeAnswerWorker>()
            .setInputData(workDataOf(ANSWER to answer.name, REF to ref, TITLE to title))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, FIRST_WAIT_SECONDS, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(answer.tag(ref), ExistingWorkPolicy.KEEP, work)
    }

    companion object {
        const val ANSWER = "answer"
        const val REF = "ref"
        const val TITLE = "title"
        private const val FIRST_WAIT_SECONDS = 15L

        fun intent(context: Context, answer: NoticeAnswer, ref: String, title: String): PendingIntent = PendingIntent.getBroadcast(
            context,
            // Intents that differ in their extras only need a number of their own.
            "${answer.name}:$ref".hashCode(),
            Intent(context, NoticeAnswerReceiver::class.java).putExtra(ANSWER, answer.name).putExtra(REF, ref).putExtra(TITLE, title),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}

/** Sends the answer as soon as there is a network, and puts the outcome where the notification was. */
internal class NoticeAnswerWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun friends(): FriendsRepository
        fun duels(): DuelRepository
        fun shade(): PhoneShade
    }

    private val dependencies = EntryPointAccessors.fromApplication(applicationContext, Dependencies::class.java)
    private val answer = NoticeAnswer.of(inputData.getString(NoticeAnswerReceiver.ANSWER))
    private val title = inputData.getString(NoticeAnswerReceiver.TITLE).orEmpty()

    override suspend fun doWork(): Result {
        val answer = answer ?: return Result.failure()
        val ref = inputData.getString(NoticeAnswerReceiver.REF)?.takeIf { answer.kind.target(it) != null } ?: return Result.failure()
        val outcome = sendAnswer {
            when (answer) {
                NoticeAnswer.ACCEPT_FRIEND -> dependencies.friends().accept(ref)
                NoticeAnswer.REMOVE_REQUEST -> dependencies.friends().remove(ref)
                NoticeAnswer.DECLINE_DUEL -> dependencies.duels().decline(ref)
            }
        }
        if (outcome == AnswerOutcome.AGAIN && runAttemptCount < MAX_TRIES) return Result.retry()
        dependencies.shade().showOutcome(answer, ref, title, outcome)
        return Result.success()
    }

    /** Before Android 12 urgent work shows a notification while it runs. */
    override suspend fun getForegroundInfo() =
        ForegroundInfo(WORK_ID, dependencies.shade().sending(answer ?: NoticeAnswer.ACCEPT_FRIEND, title))

    private companion object {
        const val MAX_TRIES = 8
        const val WORK_ID = 2002
    }
}
