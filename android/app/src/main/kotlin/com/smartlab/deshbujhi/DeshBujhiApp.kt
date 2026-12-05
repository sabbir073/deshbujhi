package com.smartlab.deshbujhi

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import io.sentry.android.core.SentryAndroid

@HiltAndroidApp
class DeshBujhiApp : Application() {

    override fun onCreate() {
        super.onCreate()
        startCrashReports()
    }

    /**
     * Crashes and freezes go to our own error tracker, so they can be fixed.
     * A report says what broke and on which phone model, never who the player is.
     */
    private fun startCrashReports() {
        if (BuildConfig.SENTRY_DSN.isBlank()) return
        SentryAndroid.init(this) { options ->
            options.dsn = BuildConfig.SENTRY_DSN
            options.release = "${BuildConfig.APPLICATION_ID}@${BuildConfig.VERSION_NAME}+${BuildConfig.VERSION_CODE}"
            options.environment = if (BuildConfig.DEBUG) "development" else "production"
            options.isSendDefaultPii = false
            options.isAttachScreenshot = false
            options.isAttachViewHierarchy = false
            // What the player taps and types stays on the phone.
            options.isEnableUserInteractionBreadcrumbs = false
            options.tracesSampleRate = null
        }
    }
}
