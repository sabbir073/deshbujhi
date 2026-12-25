package com.smartlab.deshbujhi.core.data

import android.content.Context
import android.os.Build
import com.smartlab.deshbujhi.core.datastore.RoundSheetStore
import com.smartlab.deshbujhi.core.datastore.SessionStore
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.GoogleSignInResult
import com.smartlab.deshbujhi.core.model.Player
import com.smartlab.deshbujhi.core.network.ApiConfig
import com.smartlab.deshbujhi.core.network.AuthApi
import com.smartlab.deshbujhi.core.network.PlayApi
import com.smartlab.deshbujhi.core.network.apiCall
import com.smartlab.deshbujhi.core.network.auth.AuthTokens
import com.smartlab.deshbujhi.core.network.dto.DeviceInfoDto
import com.smartlab.deshbujhi.core.network.dto.GoogleSignInRequest
import com.smartlab.deshbujhi.core.network.dto.GuestSignInRequest
import com.smartlab.deshbujhi.core.network.dto.MeDto
import com.smartlab.deshbujhi.core.network.dto.RefreshRequest
import com.smartlab.deshbujhi.core.network.dto.UpdateProfileRequest
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Who is playing. A fresh install plays as a guest right away; signing in comes later. */
@Singleton
class SessionRepository @Inject internal constructor(
    private val authApi: AuthApi,
    private val playApi: PlayApi,
    private val store: SessionStore,
    private val sheets: RoundSheetStore,
    private val config: ApiConfig,
    @param:ApplicationContext private val app: Context,
) {
    private val signInLock = Mutex()

    private val _player = MutableStateFlow<Player?>(null)
    val player: StateFlow<Player?> = _player.asStateFlow()

    /** Makes sure there is a signed-in player, creating a guest account on first launch. */
    suspend fun ensureSignedIn(): Player = signInLock.withLock {
        if (store.tokens() != null) {
            try {
                return apiCall { playApi.me() }.also { tellLanguage(it) }.toModel().also { _player.value = it }
            } catch (e: AppError.Server) {
                // The server no longer accepts this sign-in (the account was removed or
                // the tokens were revoked). Start again as a new guest.
                if (e.status != HTTP_UNAUTHORIZED) throw e
                store.clear()
                sheets.clearAll()
            }
        }
        val session = apiCall {
            authApi.guestSignIn(GuestSignInRequest(installId = store.installId(), device = thisDevice()))
        }
        store.save(AuthTokens(session.tokens.accessToken, session.tokens.refreshToken))
        tellLanguage(session.me)
        session.me.toModel().also { _player.value = it }
    }

    /**
     * Invitations of the player are shown to others in the language of the app, so the server has to
     * know it. Nothing waits for it to work: the next start of the app tries again.
     */
    private suspend fun tellLanguage(me: MeDto) {
        val language = AppLanguage.current(app)
        if (me.language == language) return
        try {
            apiCall { playApi.updateMe(UpdateProfileRequest(language = language)) }
        } catch (_: AppError) {
        }
    }

    /** The client ID Google sign-in asks tokens for. Blank when this build has none. */
    val googleWebClientId: String get() = config.googleWebClientId

    /**
     * Finishes a Google sign-in with the ID token Google gave the app. A guest keeps
     * the account; a Google account that already has a player gets that player.
     */
    suspend fun signInWithGoogle(idToken: String): GoogleSignInResult = signInLock.withLock {
        val before = _player.value?.id
        val session = apiCall {
            playApi.googleSignIn(GoogleSignInRequest(idToken, store.installId(), thisDevice()))
        }
        store.save(AuthTokens(session.tokens.accessToken, session.tokens.refreshToken))
        val player = session.me.toModel().also { _player.value = it }
        if (player.id == before) return@withLock GoogleSignInResult.LINKED
        sheets.clearAll()
        GoogleSignInResult.SWITCHED
    }

    /**
     * Signs out on this phone. The account stays as it is and the phone goes on as a new guest.
     * It works offline too: the server forgets the sign-in by itself when it is not told.
     */
    suspend fun signOut() = signInLock.withLock {
        val tokens = store.tokens()
        if (tokens != null) {
            try {
                apiCall { authApi.logout(RefreshRequest(tokens.refreshToken)) }
            } catch (_: AppError) {
                // Signing out must never fail for the player.
            }
        }
        store.clear()
        // Answers that wait on the phone belong to the player who gave them.
        sheets.clearAll()
        _player.value = null
    }

    /**
     * Deletes the account. A Google player can still get it back by signing in
     * again within a week; a guest account is gone at once.
     */
    suspend fun deleteAccount() = signInLock.withLock {
        apiCall { playApi.deleteMe() }
        store.clear()
        // Answers that wait on the phone belong to the player who gave them.
        sheets.clearAll()
        _player.value = null
    }

    /** The server sent a newer copy of the player, after a profile change. */
    internal fun playerChanged(player: Player) {
        _player.value = player
    }

    private fun thisDevice() = DeviceInfoDto(
        appVersion = config.appVersionCode,
        osVersion = Build.VERSION.RELEASE.orEmpty().take(MAX_OS_VERSION),
        model = Build.MODEL.orEmpty().ifBlank { "unknown" }.take(MAX_MODEL),
    )

    /** Reloads XP, coins, streak and level after something changed them. */
    suspend fun refreshPlayer(): Player =
        apiCall { playApi.me() }.toModel().also { _player.value = it }

    private companion object {
        const val HTTP_UNAUTHORIZED = 401
        const val MAX_OS_VERSION = 32
        const val MAX_MODEL = 64
    }
}
