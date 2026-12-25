package com.smartlab.deshbujhi.core.data

import android.content.Context
import com.smartlab.deshbujhi.core.datastore.AppPrefsStore
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.DistrictLight
import com.smartlab.deshbujhi.core.model.LightGain
import com.smartlab.deshbujhi.core.model.LightMap
import com.smartlab.deshbujhi.core.model.LightMove
import com.smartlab.deshbujhi.core.model.LightState
import com.smartlab.deshbujhi.core.model.MapDay
import com.smartlab.deshbujhi.core.network.PlayApi
import com.smartlab.deshbujhi.core.network.ServerClock
import com.smartlab.deshbujhi.core.network.apiCall
import com.smartlab.deshbujhi.core.network.dto.DistrictLightDto
import com.smartlab.deshbujhi.core.network.dto.LightGainDto
import com.smartlab.deshbujhi.core.network.dto.LightMapDto
import com.smartlab.deshbujhi.core.network.dto.LightStateDto
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** The map of light. The last one is kept on the phone, so it also opens without internet. */
@Singleton
class MapRepository @Inject internal constructor(
    private val api: PlayApi,
    private val prefs: AppPrefsStore,
    private val clock: ServerClock,
    @param:ApplicationContext private val context: Context,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val file get() = File(context.filesDir, "map-of-light.json")

    /** The map as it is now, or the saved one when there is no internet. */
    suspend fun map(): LightMap = try {
        apiCall { api.lightMap() }.also { save(it) }.toModel(savedAt = null)
    } catch (e: AppError.Offline) {
        saved() ?: throw e
    }

    suspend fun previewMove(districtId: Int): LightMove {
        val dto = apiCall { api.lightMove(districtId) }
        return LightMove(
            myTotal = dto.myTotal,
            fromId = dto.fromId,
            fromBefore = dto.fromBefore?.toModel(),
            fromAfter = dto.fromAfter?.toModel(),
            toBefore = dto.toBefore.toModel(),
            toAfter = dto.toAfter.toModel(),
        )
    }

    /**
     * True when the player's district got a whole light lately and this phone has not celebrated
     * it yet. A district that falls and comes back is not celebrated twice.
     */
    suspend fun hasNewLight(map: LightMap): Boolean {
        val mine = map.mine?.takeIf { it.reached > 0 && it.state.lights >= it.reached } ?: return false
        val reachedAt = mine.reachedAtEpochMillis ?: return false
        return clock.nowMillis() - reachedAt < CELEBRATE_WITHIN.toMillis() && mine.key() !in prefs.celebratedLights()
    }

    suspend fun markCelebrated(light: DistrictLight) = prefs.addCelebratedLight(light.key())

    /** The account on this phone changed, so the saved map shows the wrong district as the player's own. */
    suspend fun forget() = withContext(Dispatchers.IO) { file.delete() }

    private fun DistrictLight.key() = "$districtId:$reached"

    private suspend fun save(map: LightMapDto) = withContext(Dispatchers.IO) {
        try {
            file.writeText(json.encodeToString(LightMapDto.serializer(), map))
        } catch (_: IOException) {
            // A full phone goes without the saved map.
        }
    }

    private suspend fun saved(): LightMap? = withContext(Dispatchers.IO) {
        try {
            json.decodeFromString(LightMapDto.serializer(), file.readText()).toModel(savedAt = file.lastModified())
        } catch (_: IOException) {
            null
        } catch (_: SerializationException) {
            null
        }
    }

    private companion object {
        val CELEBRATE_WITHIN: Duration = Duration.ofDays(14)
    }
}

private fun LightMapDto.toModel(savedAt: Long?) = LightMap(
    myDistrictId = myDistrictId,
    myTotal = myTotal,
    districts = districts.associate { it.districtId to it.toModel() },
    day = day?.let { MapDay(it.titleBn, it.titleEn) },
    savedAtEpochMillis = savedAt,
)

private fun DistrictLightDto.toModel() = DistrictLight(
    districtId = districtId,
    state = LightState(lights, progress, goal, total, players),
    reached = reached,
    reachedAtEpochMillis = reachedAt?.let { Instant.parse(it).toEpochMilli() },
    litToday = litToday,
)

private fun LightStateDto.toModel() = LightState(lights, progress, goal, total, players)

internal fun LightGainDto.toModel() = LightGain(added, total, firstToday, districtId)
