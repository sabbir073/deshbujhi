package com.smartlab.deshbujhi.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.smartlab.deshbujhi.core.data.AppLanguage
import com.smartlab.deshbujhi.core.data.PushTokenRepository
import com.smartlab.deshbujhi.core.data.SessionRepository
import com.smartlab.deshbujhi.core.model.AppError
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Connects this phone to the push service and keeps the server told where its pushes go.
 * The address is sent again whenever another player signs in on the phone.
 */
@Singleton
class PushRegistrar @Inject internal constructor(
    @ApplicationContext private val context: Context,
    private val config: PushConfig,
    private val session: SessionRepository,
    private val tokens: PushTokenRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var started = false

    /** Called once when the app starts. Does nothing in a build that has no Firebase project. */
    fun start() {
        if (started || !config.isSet) return
        started = true

        if (FirebaseApp.getApps(context).isEmpty()) {
            val options = FirebaseOptions.Builder()
                .setProjectId(config.projectId)
                .setApplicationId(config.appId)
                .setApiKey(config.apiKey)
                .setGcmSenderId(config.senderId)
                .build()
            FirebaseApp.initializeApp(context, options)
        }
        createChannel()

        scope.launch {
            session.player.map { it?.id }.distinctUntilChanged().filterNotNull().collect {
                FirebaseMessaging.getInstance().token.addOnSuccessListener(::register)
            }
        }
    }

    /** Sends the address to the server. A failure waits for the next start of the app. */
    internal fun register(token: String) {
        scope.launch {
            try {
                tokens.send(token)
            } catch (_: AppError) {
                // Offline, or not signed in yet.
            }
        }
    }

    /** The channel pushes arrive in. The server names the same one. */
    private fun createChannel() {
        val texts = AppLanguage.wrap(context)
        NotificationManagerCompat.from(context).createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                texts.getString(R.string.push_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply { description = texts.getString(R.string.push_channel_description) },
        )
    }

    internal companion object {
        const val CHANNEL_ID = "messages"
    }
}
