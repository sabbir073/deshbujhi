package com.smartlab.deshbujhi.core.network.auth

import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response

internal const val HEADER_AUTHORIZATION = "Authorization"

internal fun Request.withBearer(accessToken: String): Request =
    newBuilder().header(HEADER_AUTHORIZATION, "Bearer $accessToken").build()

/** Adds the access token to every call of the signed-in player. */
internal class AuthInterceptor(private val storage: TokenStorage) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        // OkHttp runs interceptors on its own background threads, so blocking here is fine.
        val tokens = runBlocking { storage.tokens() }
        val request = tokens?.let { chain.request().withBearer(it.accessToken) } ?: chain.request()
        return chain.proceed(request)
    }
}
