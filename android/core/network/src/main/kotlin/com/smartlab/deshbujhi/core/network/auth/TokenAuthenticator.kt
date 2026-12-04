package com.smartlab.deshbujhi.core.network.auth

import com.smartlab.deshbujhi.core.network.AuthApi
import com.smartlab.deshbujhi.core.network.dto.RefreshRequest
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import retrofit2.HttpException
import java.net.HttpURLConnection
import javax.inject.Provider

/**
 * Called by OkHttp when a call comes back with 401. It swaps the refresh token for
 * a new pair once, even when several calls fail at the same moment, and retries.
 */
internal class TokenAuthenticator(
    private val storage: TokenStorage,
    private val authApi: Provider<AuthApi>,
) : Authenticator {

    override fun authenticate(route: Route?, response: Response): Request? {
        if (response.priorResponse != null) return null // Already retried once.
        val failedToken = response.request.header(HEADER_AUTHORIZATION)?.removePrefix("Bearer ")

        return synchronized(this) {
            runBlocking {
                val current = storage.tokens() ?: return@runBlocking null
                if (current.accessToken != failedToken) {
                    // Another call refreshed while this one was waiting.
                    return@runBlocking response.request.withBearer(current.accessToken)
                }
                refresh(current)?.let { response.request.withBearer(it.accessToken) }
            }
        }
    }

    private suspend fun refresh(current: AuthTokens): AuthTokens? =
        try {
            val dto = authApi.get().refresh(RefreshRequest(current.refreshToken))
            AuthTokens(dto.accessToken, dto.refreshToken).also { storage.save(it) }
        } catch (e: HttpException) {
            // The sign-in is gone for good; a network error keeps it for the next try.
            if (e.code() == HttpURLConnection.HTTP_UNAUTHORIZED) storage.clear()
            null
        } catch (e: java.io.IOException) {
            null
        }
}
