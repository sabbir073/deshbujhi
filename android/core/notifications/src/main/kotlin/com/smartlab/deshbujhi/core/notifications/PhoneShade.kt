package com.smartlab.deshbujhi.core.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.smartlab.deshbujhi.core.data.AppLanguage
import com.smartlab.deshbujhi.core.data.NoticeShade
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.model.AppLink
import com.smartlab.deshbujhi.core.model.NoticeGroup
import com.smartlab.deshbujhi.core.model.NoticeKind
import com.smartlab.deshbujhi.core.model.PushMessage
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton

/** A button of a notification. [answer] is what it does without opening the app; null for one that opens it. */
internal enum class NoticeButton(val label: Int, val answer: NoticeAnswer? = null) {
    ACCEPT_FRIEND(R.string.notice_accept, NoticeAnswer.ACCEPT_FRIEND),
    REMOVE_REQUEST(R.string.notice_remove, NoticeAnswer.REMOVE_REQUEST),

    /** Opens the duel: who says yes wants to play. */
    ACCEPT_DUEL(R.string.notice_accept),
    DECLINE_DUEL(R.string.notice_decline, NoticeAnswer.DECLINE_DUEL),
    PLAY(R.string.notice_play),
    RESULT(R.string.notice_result),
    PROFILE(R.string.notice_profile),
    OPEN(R.string.notice_open),
}

internal fun buttonsOf(kind: NoticeKind): List<NoticeButton> = when (kind) {
    NoticeKind.FRIEND_REQUEST -> listOf(NoticeButton.ACCEPT_FRIEND, NoticeButton.REMOVE_REQUEST)
    NoticeKind.FRIEND_ACCEPTED -> listOf(NoticeButton.PROFILE)
    NoticeKind.DUEL_INVITE -> listOf(NoticeButton.ACCEPT_DUEL, NoticeButton.DECLINE_DUEL)
    NoticeKind.DUEL_ACCEPTED, NoticeKind.DUEL_TURN -> listOf(NoticeButton.PLAY)
    NoticeKind.DUEL_RESULT -> listOf(NoticeButton.RESULT)
    NoticeKind.CLASS_JOINED, NoticeKind.CLASS_WORK, NoticeKind.CLASS_NOTE, NoticeKind.CLASS_DUE -> listOf(NoticeButton.OPEN)
    NoticeKind.DUEL_DECLINED, NoticeKind.CLASS_REMOVED, NoticeKind.OTHER -> emptyList()
}

/** The channels a player can switch off one by one in the settings of the phone. */
internal enum class NoticeChannel(val id: String, val title: Int, val about: Int, val importance: Int) {
    FRIENDS("friends", R.string.channel_friends, R.string.channel_friends_about, NotificationManager.IMPORTANCE_HIGH),
    DUELS("duels", R.string.channel_duels, R.string.channel_duels_about, NotificationManager.IMPORTANCE_HIGH),
    CLASSES("classes", R.string.channel_classes, R.string.channel_classes_about, NotificationManager.IMPORTANCE_DEFAULT),

    /** The server and the manifest name this one for news to everybody. */
    NEWS("messages", R.string.channel_news, R.string.channel_news_about, NotificationManager.IMPORTANCE_DEFAULT),
    ;

    companion object {
        fun of(group: NoticeGroup): NoticeChannel = when (group) {
            NoticeGroup.FRIENDS -> FRIENDS
            NoticeGroup.DUELS -> DUELS
            NoticeGroup.CLASSES -> CLASSES
            NoticeGroup.NEWS -> NEWS
        }

        /** Creating a channel again only gives it the name in the language of now. */
        fun createAll(context: Context) {
            val texts = AppLanguage.wrap(context)
            NotificationManagerCompat.from(context).createNotificationChannels(
                entries.map { channel ->
                    NotificationChannel(channel.id, texts.getString(channel.title), channel.importance)
                        .apply { description = texts.getString(channel.about) }
                },
            )
        }
    }
}

/** Draws what other players and teachers did in the shade of the phone, and takes it away again. */
@Singleton
class PhoneShade @Inject internal constructor(
    @param:ApplicationContext private val app: Context,
) : NoticeShade {
    private val manager = NotificationManagerCompat.from(app)

    @Volatile private var appInFront = false

    @Volatile private var place: AppLink? = null

    /** The player looks at [place] now; what the shade tells about it is no news any more. */
    fun placeShown(place: AppLink?) {
        this.place = place
        if (appInFront) clearPlace()
    }

    fun appShown() {
        appInFront = true
        clearPlace()
    }

    fun appHidden() {
        appInFront = false
    }

    private fun clearPlace() {
        when (val shown = place) {
            is AppLink.Duel -> clear(shown.code)
            is AppLink.Player -> clear(shown.userId)
            is AppLink.Classroom -> clear(shown.classId)
            AppLink.Friends -> clear(NoticeGroup.FRIENDS)
            else -> Unit
        }
    }

    override fun clear(ref: String) = cancel { tag -> tag.substringAfter(':') == ref }

    override fun clear(group: NoticeGroup) = cancel { tag -> NoticeKind.of(tag.substringBefore(':')).group == group }

    override fun clearAll() = cancel { true }

    private fun cancel(which: (tag: String) -> Boolean) {
        val (gone, left) = manager.activeNotifications
            .filter { shown -> shown.id == NOTICE_ID && shown.tag != null }
            .partition { shown -> which(shown.tag) }
        gone.forEach { manager.cancel(it.tag, it.id) }
        if (left.isEmpty()) manager.cancel(STACK_ID)
    }

    internal fun show(message: PushMessage) {
        // The duel on screen looks after itself.
        val duel = place as? AppLink.Duel
        if (appInFront && duel != null && duel.code == (message.opens as? AppLink.Duel)?.code) return
        val ref = message.ref
        if (ref != null && message.kind.group != NoticeGroup.CLASSES) {
            // A friend or a duel has one line in the shade: the latest.
            cancel { tag -> tag.substringAfter(':') == ref && tag != message.tag }
        }
        val english = AppLanguage.current(app) == AppLanguage.ENGLISH
        val texts = AppLanguage.wrap(app)
        val builder = builder(message.kind, message.title(english), message.body(english))
            .setContentIntent(openApp(app, AppLink.asPush(message.opens)))
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
        for (button in buttonsOf(message.kind)) {
            builder.addAction(0, texts.getString(button.label), intentOf(button, message, message.title(english)))
        }
        post(message.tag, builder.build())
    }

    private fun intentOf(button: NoticeButton, message: PushMessage, title: String): PendingIntent? = when {
        button.answer != null -> NoticeAnswerReceiver.intent(app, button.answer, message.ref.orEmpty(), title)
        // Android lets only a tap on the button itself open the app, so the app says yes when it is there.
        else -> openApp(app, AppLink.asPush(message.kind.target(message.ref)), accept = button == NoticeButton.ACCEPT_DUEL)
    }

    /** The answer is on its way: the buttons go at once, so nobody taps twice. */
    internal fun showSending(answer: NoticeAnswer, ref: String, title: String) = post(answer.tag(ref), sending(answer, title))

    internal fun sending(answer: NoticeAnswer, title: String): Notification =
        builder(answer.kind, title, AppLanguage.wrap(app).getString(R.string.notice_sending))
            .setSilent(true)
            .build()

    /** Takes the place of the notification that was answered. Without words it just goes. */
    internal fun showOutcome(answer: NoticeAnswer, ref: String, title: String, outcome: AnswerOutcome) {
        val tag = answer.tag(ref)
        val line = outcome.line(answer)
        if (line == null) {
            cancel { it == tag }
            return
        }
        val texts = AppLanguage.wrap(app)
        val target = answer.kind.target(ref)
        val builder = builder(answer.kind, title, texts.getString(line))
            .setSilent(true)
            .setAutoCancel(true)
            .setContentIntent(openApp(app, AppLink.asPush(target)))
        if (outcome == AnswerOutcome.DONE) {
            builder.addAction(0, texts.getString(R.string.notice_profile), openApp(app, AppLink.asPush(target)))
        }
        post(tag, builder.build())
    }

    /** News to everybody that arrives while the app is open. */
    internal fun showNews(id: Int, title: String, body: String?, opens: String?) = post(
        "news:$id",
        builder(NoticeKind.OTHER, title, body.orEmpty()).setContentIntent(openApp(app, opens)).setAutoCancel(true).build(),
    )

    private fun builder(kind: NoticeKind, title: String, body: String) =
        NotificationCompat.Builder(app, NoticeChannel.of(kind.group).id)
            .setSmallIcon(
                when (kind.group) {
                    NoticeGroup.FRIENDS -> DeshIcons.PersonAdd
                    NoticeGroup.DUELS -> DeshIcons.Swords
                    NoticeGroup.CLASSES -> DeshIcons.School
                    NoticeGroup.NEWS -> DeshIcons.Notifications
                },
            )
            .setColor(app.getColor(R.color.push_accent))
            .setGroup(STACK)
            .setContentTitle(title)
            .setContentText(body.ifBlank { null })
            .setStyle(body.takeIf { it.isNotBlank() }?.let { NotificationCompat.BigTextStyle().bigText(it) })

    @Suppress("MissingPermission") // Checked first.
    private fun post(tag: String, notification: Notification) {
        if (!mayNotify(app)) return
        NoticeChannel.createAll(app)
        manager.notify(tag, NOTICE_ID, notification)
        manager.notify(STACK_ID, stack())
    }

    /**
     * What Android shows around several notifications. A tap on it opens the list of all of them;
     * without it Android makes one that opens a single notification and drops the others.
     */
    private fun stack(): Notification =
        NotificationCompat.Builder(app, NoticeChannel.NEWS.id)
            .setSmallIcon(DeshIcons.Notifications)
            .setColor(app.getColor(R.color.push_accent))
            .setGroup(STACK)
            .setGroupSummary(true)
            // The notifications make their own sound.
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .setContentIntent(openApp(app, AppLink.asPush(AppLink.Inbox)))
            .setAutoCancel(true)
            .build()

    private companion object {
        /** One number for all of them; the tag tells them apart. */
        const val NOTICE_ID = 2001
        const val STACK_ID = 2003
        const val STACK = "notices"
    }
}

@Module
@InstallIn(SingletonComponent::class)
internal interface NoticeShadeModule {
    @Binds
    fun shade(shade: PhoneShade): NoticeShade
}
