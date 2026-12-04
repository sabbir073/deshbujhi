package com.smartlab.deshbujhi.core.data

import android.os.Build
import com.smartlab.deshbujhi.core.datastore.SessionStore
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.Player
import com.smartlab.deshbujhi.core.network.ApiConfig
import com.smartlab.deshbujhi.core.network.AuthApi
import com.smartlab.deshbujhi.core.network.PlayApi
import com.smartlab.deshbujhi.core.network.apiCall
import com.smartlab.deshbujhi.core.network.auth.AuthTokens
import com.smartlab.deshbujhi.core.network.dto.DeviceInfoDto
import com.smartlab.deshbujhi.core.network.dto.GuestSignInRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/** Who is playing. A fresh install plays as a guest right away; signing in comes later. */
@Singleton
class SessionRepository @Inject internal constructor(
    private val authApi: AuthApi,
    private val playApi: PlayApi,
    private val store: SessionStore,
    private val config: ApiConfig,
) {
    private val signInLock = Mutex()

    private val _player = MutableStateFlow<Player?>(null)
    val player: StateFlow<Player?> = _player.asStateFlow()

    /** Makes sure there is a signed-in player, creating a guest account on first launch. */
    suspend fun ensureSignedIn(): Player = signInLock.withLock {
        if (store.tokens() != null) {
            try {
                return apiCall { playApi.me() }.toModel().also { _player.value = it }
            } catch (e: AppError.Server) {
                // The server no longer accepts this sign-in (the account was removed or
                // the tokens were revoked). Start again as a new guest.
                if (e.status != HTTP_UNAUTHORIZED) throw e
                store.clear()
            }
        }
        val session = apiCall {
            authApi.guestSignIn(
                GuestSignInRequest(
                    installId = store.installId(),
                    device = DeviceInfoDto(
                        appVersion = config.appVersionCode,
                        osVersion = Build.VERSION.RELEASE.orEmpty().take(MAX_OS_VERSION),
                        model = Build.MODEL.orEmpty().ifBlank { "unknown" }.take(MAX_MODEL),
                    ),
                ),
            )
        }
        store.save(AuthTokens(session.tokens.accessToken, session.tokens.refreshToken))
        session.me.toModel().also { _player.value = it }
    }

    /** Reloads XP, coins, streak and level after something changed them. */
    suspend fun refreshPlayer(): Player =
        apiCall { playApi.me() }.toModel().also { _player.value = it }

    private companion object {
        const val HTTP_UNAUTHORIZED = 401
        const val MAX_OS_VERSION = 32
        const val MAX_MODEL = 64
    }
}
