package com.smartlab.deshbujhi.core.network

import com.smartlab.deshbujhi.core.network.di.BaseClient
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

/** Fetches the pictures the team uploads in the admin. They are public, so no sign-in goes along. */
@Singleton
class PictureDownloader @Inject internal constructor(
    @BaseClient private val client: OkHttpClient,
    private val config: ApiConfig,
) {
    /** The bytes of the picture at [path] on our own server, or null when it cannot be had now. */
    suspend fun download(path: String): ByteArray? = withContext(Dispatchers.IO) {
        val base = config.baseUrl.toHttpUrl()
        // A path only: an address of another host is never followed.
        val url = base.resolve(path)?.takeIf { it.host == base.host && it.scheme == base.scheme } ?: return@withContext null
        try {
            client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                if (response.isSuccessful) response.body.bytes().takeIf { it.size <= MAX_BYTES } else null
            }
        } catch (_: IOException) {
            null
        }
    }

    private companion object {
        const val MAX_BYTES = 2 * 1024 * 1024
    }
}
