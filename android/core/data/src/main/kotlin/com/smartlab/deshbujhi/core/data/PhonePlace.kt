package com.smartlab.deshbujhi.core.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.Executors
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The rough position of the phone, to within a few kilometres. It never leaves the phone: the
 * caller turns it into a district or an area of about 50 km at once and forgets it.
 */
internal class PhonePlace @Inject constructor(@param:ApplicationContext private val context: Context) {
    private val manager = context.getSystemService(LocationManager::class.java)

    fun allowed(): Boolean =
        context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    /** Null without the permission, with location switched off, or when the phone does not know. */
    @SuppressLint("MissingPermission")
    suspend fun find(): Location? {
        if (!allowed()) return null
        return try {
            val known = manager.allProviders.mapNotNull(manager::getLastKnownLocation).maxByOrNull { it.time }
            if (known != null && System.currentTimeMillis() - known.time < FRESH_MILLIS) known else ask() ?: known
        } catch (_: SecurityException) {
            // The permission went away in this moment.
            null
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun ask(): Location? {
        // Older phones do with the last position any app asked for.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val provider = PROVIDERS.firstOrNull(manager::isProviderEnabled) ?: return null
        return withTimeoutOrNull(WAIT_MILLIS) {
            suspendCancellableCoroutine { waiting ->
                val signal = CancellationSignal()
                waiting.invokeOnCancellation { signal.cancel() }
                manager.getCurrentLocation(provider, signal, executor) { waiting.resume(it) }
            }
        }
    }

    private companion object {
        /** A position younger than this is where the phone is now. */
        const val FRESH_MILLIS = 10 * 60 * 1000L
        const val WAIT_MILLIS = 15_000L
        val PROVIDERS = listOf("fused", LocationManager.NETWORK_PROVIDER)
        val executor = Executors.newSingleThreadExecutor { task -> Thread(task, "place").apply { isDaemon = true } }
    }
}
