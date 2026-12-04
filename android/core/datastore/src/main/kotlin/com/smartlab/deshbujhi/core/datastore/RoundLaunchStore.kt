package com.smartlab.deshbujhi.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

private val Context.playDataStore: DataStore<Preferences> by preferencesDataStore(name = "play")

/** Which attempt the round screen opened for a given launch of that screen. */
data class RoundLaunch(val launchId: String, val attemptId: String)

/**
 * Remembers the round the player last opened. When Android restores the round
 * screen after closing the app, this tells a restored screen apart from a new
 * start, so restoring never begins a new round by accident.
 */
@Singleton
class RoundLaunchStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    suspend fun get(): RoundLaunch? {
        val prefs = context.playDataStore.data.first()
        val launchId = prefs[LAUNCH_ID] ?: return null
        val attemptId = prefs[ATTEMPT_ID] ?: return null
        return RoundLaunch(launchId, attemptId)
    }

    suspend fun save(launch: RoundLaunch) {
        context.playDataStore.edit { prefs ->
            prefs[LAUNCH_ID] = launch.launchId
            prefs[ATTEMPT_ID] = launch.attemptId
        }
    }

    private companion object {
        val LAUNCH_ID = stringPreferencesKey("round_launch_id")
        val ATTEMPT_ID = stringPreferencesKey("round_attempt_id")
    }
}
