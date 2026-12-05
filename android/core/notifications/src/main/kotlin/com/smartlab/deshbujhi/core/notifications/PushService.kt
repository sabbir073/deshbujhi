package com.smartlab.deshbujhi.core.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.model.AppLink
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/**
 * Takes what the push service sends this phone. While the app is closed Android shows a
 * push by itself; this shows the ones that arrive while the app is open.
 */
internal class PushService : FirebaseMessagingService() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun pushRegistrar(): PushRegistrar
    }

    /** The push service gave this install a new address. */
    override fun onNewToken(token: String) {
        EntryPointAccessors.fromApplication(applicationContext, Dependencies::class.java).pushRegistrar().register(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val title = message.notification?.title ?: return
        if (!mayNotify()) return

        val open = packageManager.getLaunchIntentForPackage(packageName)?.let { intent ->
            intent.putExtra(AppLink.PUSH_OPENS, message.data[AppLink.PUSH_OPENS])
            // Each push keeps its own target, so an older one in the shade still opens its screen.
            val requestCode = message.messageId.hashCode()
            PendingIntent.getActivity(this, requestCode, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }
        val notification = NotificationCompat.Builder(this, PushRegistrar.CHANNEL_ID)
            .setSmallIcon(DeshIcons.Notifications)
            .setColor(getColor(R.color.push_accent))
            .setContentTitle(title)
            .setContentText(message.notification?.body)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        @Suppress("MissingPermission") // Checked in mayNotify.
        NotificationManagerCompat.from(this).notify(message.messageId.hashCode(), notification)
    }

    private fun mayNotify(): Boolean {
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return granted && NotificationManagerCompat.from(this).areNotificationsEnabled()
    }
}
