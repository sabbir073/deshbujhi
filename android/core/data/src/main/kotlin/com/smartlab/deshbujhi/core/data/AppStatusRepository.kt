package com.smartlab.deshbujhi.core.data

import android.graphics.Bitmap
import com.smartlab.deshbujhi.core.datastore.AppPrefsStore
import com.smartlab.deshbujhi.core.datastore.SplashPrefs
import com.smartlab.deshbujhi.core.model.AppStatus
import com.smartlab.deshbujhi.core.model.SplashLook
import com.smartlab.deshbujhi.core.network.ApiConfig
import com.smartlab.deshbujhi.core.network.AuthApi
import com.smartlab.deshbujhi.core.network.apiCall
import com.smartlab.deshbujhi.core.network.dto.SplashDto
import javax.inject.Inject
import javax.inject.Singleton

/** Whether this build is still welcome, and the opening screen the team set for the next start. */
@Singleton
class AppStatusRepository @Inject internal constructor(
    private val api: AuthApi,
    private val config: ApiConfig,
    private val prefs: AppPrefsStore,
    private val pictures: PictureRepository,
) {
    val appVersionCode: Int get() = config.appVersionCode

    private var newestSplash: SplashDto? = null

    suspend fun status(): AppStatus {
        val dto = apiCall { api.appStatus() }
        newestSplash = dto.splash
        return AppStatus(dto.minVersion, dto.maintenance, dto.maintenanceMessageBn, dto.maintenanceMessageEn)
    }

    /**
     * Keeps the opening screen of the last [status] on the phone, with its picture. The old one
     * stays until the new picture is here, so a start never shows half of it.
     */
    suspend fun saveSplash() {
        val fresh = newestSplash
        if (fresh == null) {
            prefs.saveSplash(null)
        } else if (pictures.load(fresh.imageUrl) != null) {
            prefs.saveSplash(SplashPrefs(fresh.version, fresh.imageUrl, fresh.background, fresh.lineBn, fresh.lineEn))
        }
    }

    /** The saved opening screen with its picture, or null for the built-in one. Never uses the internet. */
    suspend fun savedSplash(): Pair<SplashLook, Bitmap>? {
        val saved = prefs.splash() ?: return null
        val picture = pictures.onPhone(saved.imageUrl) ?: return null
        return SplashLook(saved.version, saved.imageUrl, saved.background, saved.lineBn, saved.lineEn) to picture
    }
}
