package com.smartlab.deshbujhi.core.network.auth

data class AuthTokens(
    val accessToken: String,
    val refreshToken: String,
)

/** Where the sign-in tokens are kept. Implemented with encrypted storage in :core:datastore. */
interface TokenStorage {
    suspend fun tokens(): AuthTokens?
    suspend fun save(tokens: AuthTokens)
    suspend fun clear()
}
