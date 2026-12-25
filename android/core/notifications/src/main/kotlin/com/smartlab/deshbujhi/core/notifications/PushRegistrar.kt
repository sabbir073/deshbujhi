package com.smartlab.deshbujhi.core.notifications

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.smartlab.deshbujhi.core.data.FriendsRepository
import com.smartlab.deshbujhi.core.data.NoticeRepository
import com.smartlab.deshbujhi.core.data.PushTokenRepository
import com.smartlab.deshbujhi.core.data.SessionRepository
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.NoticeKind
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Connects this phone to the push service and keeps the server told where its pushes go.
 * The address is sent again whenever another player signs in on the phone.
 */
@Singleton
class PushRegistrar @Inject internal constructor(
    @param:ApplicationContext private val context: Context,
    private val config: PushConfig,
    private val session: SessionRepository,
    private val tokens: PushTokenRepository,
    private val notices: NoticeRepository,
    private val friends: FriendsRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var started = false

    private val sender = PushTokenSender(
        token = { firebaseToken(context) },
        send = tokens::send,
        warn = { Log.w(LOG_TAG, it) },
        later = { PushTokenWorker.enqueue(context) },
    )

    /** Called once when the app starts. Without a Firebase project no push arrives, and the rest works. */
    fun start() {
        if (started) return
        started = true
        NoticeChannel.createAll(context)

        if (config.isSet && FirebaseApp.getApps(context).isEmpty()) {
            val options = FirebaseOptions.Builder()
                .setProjectId(config.projectId)
                .setApplicationId(config.appId)
                .setApiKey(config.apiKey)
                .setGcmSenderId(config.senderId)
                .build()
            FirebaseApp.initializeApp(context, options)
        }

        scope.launch {
            var before: String? = null
            session.player.map { it?.id }.distinctUntilChanged().collect { player ->
                // What the shade and the bell tell belongs to the player who left.
                if (before != null) {
                    notices.forget()
                    friends.forget()
                }
                before = player
                if (player != null && config.isSet) launch { sender.register() }
            }
        }
    }

    /** The push service gave this install a new address. */
    internal fun register(token: String) {
        scope.launch { sender.register(token) }
    }

    internal suspend fun tryAgain(): Boolean = sender.attempt()

    /** A push told of something new, so the bell and the count of requests are read again. */
    internal fun arrived(kind: NoticeKind) {
        scope.launch {
            try {
                notices.refresh()
                if (kind == NoticeKind.FRIEND_REQUEST) friends.friends()
            } catch (_: AppError) {
                // The next look at the home screen reads them.
            }
        }
    }

    private companion object {
        const val LOG_TAG = "Push"
    }
}
