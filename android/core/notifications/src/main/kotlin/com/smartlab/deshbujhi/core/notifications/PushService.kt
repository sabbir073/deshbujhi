package com.smartlab.deshbujhi.core.notifications

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.smartlab.deshbujhi.core.model.AppLink
import com.smartlab.deshbujhi.core.model.PushMessage
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/**
 * Takes what the push service sends this phone. What players and teachers do comes as plain data and is
 * drawn here, with buttons, whether the app is open or not. News to everybody Android shows by itself
 * while the app is closed; this shows the ones that arrive while it is open.
 */
internal class PushService : FirebaseMessagingService() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun pushRegistrar(): PushRegistrar
        fun shade(): PhoneShade
    }

    private val dependencies by lazy { EntryPointAccessors.fromApplication(applicationContext, Dependencies::class.java) }

    /** The push service gave this install a new address. */
    override fun onNewToken(token: String) {
        dependencies.pushRegistrar().register(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        PushMessage.of(message.data)?.let { push ->
            dependencies.shade().show(push)
            dependencies.pushRegistrar().arrived(push.kind)
            return
        }
        val title = message.notification?.title ?: return
        // Each one keeps its own target, so an older one in the shade still opens its screen.
        dependencies.shade().showNews(message.messageId.hashCode(), title, message.notification?.body, message.data[AppLink.PUSH_OPENS])
    }
}
