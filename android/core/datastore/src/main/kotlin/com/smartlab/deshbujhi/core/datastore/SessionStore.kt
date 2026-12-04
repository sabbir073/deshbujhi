package com.smartlab.deshbujhi.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.smartlab.deshbujhi.core.network.auth.AuthTokens
import com.smartlab.deshbujhi.core.network.auth.TokenStorage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "session")

/** The sign-in of this install: encrypted tokens and the random install id. */
@Singleton
class SessionStore @Inject internal constructor(
    @ApplicationContext private val context: Context,
    private val cipher: TokenCipher,
) : TokenStorage {

    // Tokens are read on every API call, so the decrypted pair is kept in memory.
    @Volatile
    private var cached: AuthTokens? = null

    override suspend fun tokens(): AuthTokens? {
        cached?.let { return it }
        val prefs = context.sessionDataStore.data.first()
        val access = prefs[ACCESS_TOKEN]?.let(cipher::decrypt)
        val refresh = prefs[REFRESH_TOKEN]?.let(cipher::decrypt)
        if (access == null || refresh == null) return null
        return AuthTokens(access, refresh).also { cached = it }
    }

    override suspend fun save(tokens: AuthTokens) {
        context.sessionDataStore.edit { prefs ->
            prefs[ACCESS_TOKEN] = cipher.encrypt(tokens.accessToken)
            prefs[REFRESH_TOKEN] = cipher.encrypt(tokens.refreshToken)
        }
        cached = tokens
    }

    override suspend fun clear() {
        context.sessionDataStore.edit { prefs ->
            prefs.remove(ACCESS_TOKEN)
            prefs.remove(REFRESH_TOKEN)
        }
        cached = null
    }

    /** A random id made on first launch. It is not a hardware or advertising id. */
    suspend fun installId(): String {
        context.sessionDataStore.data.first()[INSTALL_ID]?.let { return it }
        val created = UUID.randomUUID().toString()
        context.sessionDataStore.edit { it[INSTALL_ID] = created }
        return created
    }

    private companion object {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val INSTALL_ID = stringPreferencesKey("install_id")
    }
}
