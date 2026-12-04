package com.smartlab.deshbujhi.core.network

import android.os.SystemClock
import okhttp3.Interceptor
import okhttp3.Response
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The server's time, learned from the X-Server-Time header of every response.
 * Round timers use this, so changing the phone's clock changes nothing.
 */
@Singleton
class ServerClock @Inject constructor() {

    private data class Sync(val serverMillis: Long, val elapsedMillis: Long)

    @Volatile
    private var sync: Sync? = null

    fun nowMillis(): Long {
        val s = sync ?: return System.currentTimeMillis()
        return s.serverMillis + (SystemClock.elapsedRealtime() - s.elapsedMillis)
    }

    internal fun update(serverMillis: Long) {
        sync = Sync(serverMillis, SystemClock.elapsedRealtime())
    }
}

internal class ServerClockInterceptor(private val clock: ServerClock) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        response.header(HEADER)?.let { value ->
            runCatching { Instant.parse(value).toEpochMilli() }.onSuccess(clock::update)
        }
        return response
    }

    private companion object {
        const val HEADER = "X-Server-Time"
    }
}
