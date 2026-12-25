package com.smartlab.deshbujhi.core.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.IconCompat
import com.smartlab.deshbujhi.core.data.AppLanguage
import com.smartlab.deshbujhi.core.data.AppSettingsRepository
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.R as DesignR
import com.smartlab.deshbujhi.core.model.AppLink
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** The round whose time is running. [endsAtMillis] is on the clock of the phone. */
data class RunningRound(
    val attemptId: String,
    /** What a tap on the notice opens. */
    val link: AppLink.Round,
    val answered: Int,
    val questions: Int,
    val endsAtMillis: Long,
)

/**
 * The clock of a running round while the app is not on screen: on the lock screen, in the shade
 * and, from Android 16, in the status bar. It never shows a question or an answer.
 *
 * Android counts the seconds down by itself, so nothing of the app has to run meanwhile.
 */
@Singleton
class RoundTimer @Inject internal constructor(
    @param:ApplicationContext private val app: Context,
    private val settings: AppSettingsRepository,
) {
    // On the main thread, so showing and hiding keep their order.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val notifications = NotificationManagerCompat.from(app)
    private var round: RunningRound? = null
    private var onScreen = false
    private var showing: Job? = null

    /** The round the player swiped the clock away in. It stays away until the next one. */
    private var dismissedIn: String? = null

    /** A round started, or an answer in it changed. */
    fun running(round: RunningRound) {
        this.round = round
    }

    /** The round was handed in. When the time ended it, the last notice still tells so. */
    fun finished(timeUp: Boolean) {
        round = null
        if (!timeUp || onScreen) clear()
    }

    fun appShown() {
        onScreen = true
        clear()
    }

    fun appHidden() {
        onScreen = false
        val round = round ?: return
        showing = scope.launch {
            if (settings.lockScreenTimer.first() && mayNotify(app)) show(round)
        }
    }

    internal fun dismissed(attemptId: String) {
        dismissedIn = attemptId
    }

    private fun clear() {
        showing?.cancel()
        notifications.cancel(CLOCK_ID)
        notifications.cancel(END_ID)
        alarms().cancel(endIntent(round = null))
    }

    @Suppress("MissingPermission") // Checked in appHidden.
    private fun show(round: RunningRound) {
        val left = round.endsAtMillis - System.currentTimeMillis()
        if (left <= 0) return
        // Not an exact alarm: a notice some minutes late is still right, and it needs no permission.
        alarms().setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, round.endsAtMillis, endIntent(round))
        if (dismissedIn == round.attemptId) return

        val texts = AppLanguage.wrap(app)
        createChannel(texts)
        val open = openApp(app, round.link.asPush())
        val unanswered = texts.digits(round.questions - round.answered)
        val builder = NotificationCompat.Builder(app, CHANNEL_ID)
            .setSmallIcon(DeshIcons.TimerFilled)
            .setContentTitle(texts.getString(R.string.timer_running, texts.digits(round.link.round)))
            .setContentText(
                if (round.answered == 0) {
                    texts.getString(R.string.timer_left, unanswered)
                } else {
                    texts.getString(R.string.timer_answered_and_left, texts.digits(round.answered), unanswered)
                },
            )
            .setWhen(round.endsAtMillis)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setTimeoutAfter(left)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setColor(app.getColor(R.color.push_accent))
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(open)
            .addAction(0, texts.getString(R.string.timer_back), open)
            .setDeleteIntent(
                RoundTimerReceiver.intent(app, RoundTimerReceiver.DISMISSED) {
                    putExtra(RoundTimerReceiver.ATTEMPT_ID, round.attemptId)
                },
            )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            builder.setStyle(questionBar(round)).setRequestPromotedOngoing(true)
        }
        notifications.notify(CLOCK_ID, builder.build())
    }

    /**
     * One part of the bar for each question, with the doyel after the answered ones. A bar of the
     * time would stop when Android freezes the app.
     */
    private fun questionBar(round: RunningRound) = NotificationCompat.ProgressStyle()
        .setStyledByProgress(false)
        .setProgressSegments(
            List(round.questions) { NotificationCompat.ProgressStyle.Segment(1).setColor(if (it < round.answered) GOLD else PURPLE) },
        )
        .setProgress(round.answered)
        .setProgressTrackerIcon(IconCompat.createWithBitmap(doyel()))

    /** The doyel on a round purple ground, as on the app icon. */
    private fun doyel(): Bitmap {
        val size = (TRACKER_DP * app.resources.displayMetrics.density).toInt()
        val bitmap = createBitmap(size, size)
        val canvas = Canvas(bitmap)
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BRAND })
        ContextCompat.getDrawable(app, DesignR.drawable.mascot_default)?.run {
            val inset = size / 8
            setBounds(inset, inset, size - inset, size - inset)
            draw(canvas)
        }
        return bitmap
    }

    private fun alarms() = app.getSystemService(AlarmManager::class.java)

    private fun endIntent(round: RunningRound?): PendingIntent = RoundTimerReceiver.intent(app, RoundTimerReceiver.TIME_UP) {
        if (round != null) putExtra(AppLink.PUSH_OPENS, round.link.asPush())
    }

    internal companion object {
        const val CHANNEL_ID = "round_clock"
        const val CLOCK_ID = 1002
        const val END_ID = 1003
        private const val TRACKER_DP = 24
        private const val GOLD = 0xFFFFC21F.toInt()
        private const val PURPLE = 0xFF8F78F5.toInt()
        private const val BRAND = 0xFF4326E8.toInt()

        fun createChannel(texts: Context) {
            NotificationManagerCompat.from(texts).createNotificationChannel(
                // Many phones keep a channel of low importance off the lock screen, so this is an ordinary one without a sound.
                NotificationChannel(CHANNEL_ID, texts.getString(R.string.timer_channel_name), NotificationManager.IMPORTANCE_DEFAULT).apply {
                    setSound(null, null)
                    enableVibration(false)
                    description = texts.getString(R.string.timer_channel_description)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                },
            )
        }
    }
}

/** Hears that the time of a round ended while the app was away, and that the clock was swiped away. */
internal class RoundTimerReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun roundTimer(): RoundTimer
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            TIME_UP -> (AppLink.ofPush(intent.getStringExtra(AppLink.PUSH_OPENS)) as? AppLink.Round)?.let { tellTimeUp(context, it) }
            DISMISSED -> EntryPointAccessors.fromApplication(context.applicationContext, Dependencies::class.java)
                .roundTimer()
                .dismissed(intent.getStringExtra(ATTEMPT_ID).orEmpty())
        }
    }

    @Suppress("MissingPermission") // Checked first.
    private fun tellTimeUp(context: Context, link: AppLink.Round) {
        if (!mayNotify(context)) return
        val texts = AppLanguage.wrap(context)
        RoundTimer.createChannel(texts)
        val open = openApp(context, link.asPush())
        val notifications = NotificationManagerCompat.from(context)
        notifications.cancel(RoundTimer.CLOCK_ID)
        notifications.notify(
            RoundTimer.END_ID,
            NotificationCompat.Builder(context, RoundTimer.CHANNEL_ID)
                .setSmallIcon(DeshIcons.TimerFilled)
                .setColor(context.getColor(R.color.push_accent))
                .setContentTitle(texts.getString(R.string.timer_up_title))
                .setContentText(texts.getString(R.string.timer_up_text, texts.digits(link.round)))
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(open)
                .addAction(0, texts.getString(R.string.timer_up_open), open)
                .setAutoCancel(true)
                .build(),
        )
    }

    companion object {
        const val TIME_UP = "com.smartlab.deshbujhi.ROUND_TIME_UP"
        const val DISMISSED = "com.smartlab.deshbujhi.ROUND_CLOCK_DISMISSED"
        const val ATTEMPT_ID = "attempt_id"

        inline fun intent(context: Context, action: String, extras: Intent.() -> Unit): PendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, RoundTimerReceiver::class.java).setAction(action).apply(extras),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}

/** Brings the app back as the player left it, or on the place that [opens] names. */
internal fun openApp(context: Context, opens: String? = null): PendingIntent? =
    context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
        it.putExtra(AppLink.PUSH_OPENS, opens)
        // Intents that differ in their extras only need a number of their own.
        PendingIntent.getActivity(context, opens.hashCode(), it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

internal fun mayNotify(context: Context): Boolean {
    val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    return granted && NotificationManagerCompat.from(context).areNotificationsEnabled()
}

/** [number] in the digits of the app's language. */
private fun Context.digits(number: Int): String {
    val text = number.toString()
    if (!resources.getBoolean(DesignR.bool.use_bangla_digits)) return text
    return text.map { BANGLA_ZERO + (it - '0') }.joinToString("")
}

private const val BANGLA_ZERO = '০'
