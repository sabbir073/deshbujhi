package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.datastore.AppPrefsStore
import com.smartlab.deshbujhi.core.datastore.SkyPrefs
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.DHAKA
import com.smartlab.deshbujhi.core.model.District
import com.smartlab.deshbujhi.core.model.LiveSky
import com.smartlab.deshbujhi.core.model.SkyAlmanac
import com.smartlab.deshbujhi.core.model.SkyMoment
import com.smartlab.deshbujhi.core.model.SkyPlace
import com.smartlab.deshbujhi.core.model.SkyPlaceSource
import com.smartlab.deshbujhi.core.model.WeatherKind
import com.smartlab.deshbujhi.core.model.WeatherNow
import com.smartlab.deshbujhi.core.network.PlayApi
import com.smartlab.deshbujhi.core.network.ServerClock
import com.smartlab.deshbujhi.core.network.apiCall
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.cos
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * The living sky. Time, season, sun and moon come from the phone; only the weather comes from the
 * server, which is told the district and never a position.
 */
@Singleton
class SkyRepository @Inject internal constructor(
    private val api: PlayApi,
    private val prefs: AppPrefsStore,
    private val profile: ProfileRepository,
    private val session: SessionRepository,
    private val clock: ServerClock,
    private val phone: PhonePlace,
) {
    @Serializable
    private data class SavedPlace(val id: Int, val bn: String, val en: String, val lat: Double, val lon: Double)

    /** What the server said last. [place] is where, [at] when it was asked. */
    @Serializable
    private data class SavedReport(
        val place: SavedPlace,
        /** The place was the district of the profile, so it can stand in for it without internet. */
        val ofProfile: Boolean,
        val at: Long,
        val enabled: Boolean,
        val kind: String? = null,
        val temperature: Int = 0,
        val fetchedAt: Long = 0,
    )

    private val json = Json { ignoreUnknownKeys = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val refreshing = Mutex()
    private val offline = MutableStateFlow(false)

    /** The place of the profile, saved nowhere: a picked place or the phone comes first. */
    private val profilePlace = MutableStateFlow<SkyPlace?>(null)

    private val minutes: Flow<Unit> = flow {
        while (true) {
            emit(Unit)
            delay(Duration.ofMinutes(1).toMillis())
        }
    }

    /** The sky now. It moves on every minute while somebody looks. */
    val sky: StateFlow<LiveSky> = combine(prefs.sky, profilePlace, offline, minutes) { saved, home, isOffline, _ ->
        skyOf(saved, home, isOffline)
    }.stateIn(scope, SharingStarted.WhileSubscribed(5_000), LiveSky())

    private fun skyOf(saved: SkyPrefs, home: SkyPlace?, isOffline: Boolean): LiveSky {
        val report = saved.report?.let { read(SavedReport.serializer(), it) }
        val picked = saved.place?.let { read(SavedPlace.serializer(), it) }?.toPlace()
        val profiled = home ?: report?.takeIf { it.ofProfile }?.place?.toPlace()
        val source = when {
            picked != null -> if (saved.fromPhone) SkyPlaceSource.PHONE else SkyPlaceSource.PICKED
            profiled != null -> SkyPlaceSource.PROFILE
            else -> SkyPlaceSource.NONE
        }
        val place = picked ?: profiled ?: DHAKA
        val now = clock.nowMillis()
        val weather = report
            ?.takeIf { it.kind != null && it.place.id == place.districtId && now - it.at < KEEP.toMillis() }
            ?.let { WeatherNow(WeatherKind.of(it.kind!!), it.temperature, it.fetchedAt) }
        val on = saved.on && report?.enabled != false
        val zone = ZoneId.systemDefault()
        val instant = Instant.ofEpochMilli(now)
        return LiveSky(
            moment = if (on) SkyAlmanac.moment(instant, place, zone, weather?.kind ?: WeatherKind.CLEAR) else SkyMoment.Still,
            weather = weather.takeIf { on },
            place = place,
            source = source,
            sun = SkyAlmanac.sunTimes(instant.atZone(zone).toLocalDate(), place.latitude, place.longitude),
            nowEpochMillis = now,
            on = on,
            wanted = saved.on,
            offline = isOffline,
            askPlace = !saved.asked,
        )
    }

    /**
     * Follows the phone to where it is now, then asks for the weather there unless it is known and
     * recent. Called whenever the app comes on screen and while it stays there.
     */
    suspend fun refresh() = refreshing.withLock {
        if (!prefs.sky.first().on) return@withLock
        try {
            profilePlace.value = session.player.value?.districtId
                ?.let { id -> profile.districts().firstOrNull { it.id == id } }
                ?.toPlace()
            // Without a position the last known place stays.
            if (followsPhone(prefs.sky.first(), phone.allowed())) nearestToPhone()?.let { savePlace(it, fromPhone = true) }

            val saved = prefs.sky.first()
            val last = saved.report?.let { read(SavedReport.serializer(), it) }
            val current = skyOf(saved, profilePlace.value, isOffline = false)
            val recent = last != null && last.place.id == current.place.districtId &&
                clock.nowMillis() - last.at in 0..<askAgainAfter(last.kind != null, last.enabled).toMillis()
            if (recent || current.source == SkyPlaceSource.NONE) return@withLock
            val place = current.place
            val answer = apiCall { api.sky(place.districtId) }
            val report = SavedReport(
                place = SavedPlace(place.districtId, place.nameBn, place.nameEn, place.latitude, place.longitude),
                ofProfile = current.source == SkyPlaceSource.PROFILE,
                at = clock.nowMillis(),
                enabled = answer.enabled,
                kind = answer.weather?.kind,
                temperature = answer.weather?.temperature ?: 0,
                fetchedAt = answer.weather?.let { Instant.parse(it.fetchedAt).toEpochMilli() } ?: 0,
            )
            prefs.saveSkyReport(json.encodeToString(SavedReport.serializer(), report))
            offline.value = false
        } catch (e: AppError) {
            // The sky goes on with the saved weather, or with none.
            offline.value = e is AppError.Offline
        }
    }

    suspend fun setOn(on: Boolean) {
        prefs.setSkyOn(on)
        if (on) scope.launch { refresh() }
    }

    /** Follows the phone from now on. False when its position could not be found or is outside the country. */
    suspend fun followPhone(): Boolean {
        val district = try {
            nearestToPhone()
        } catch (_: AppError) {
            null
        } ?: return false
        savePlace(district, fromPhone = true)
        scope.launch { refresh() }
        return true
    }

    /** The player answered no: the sky follows the district of the profile. */
    suspend fun useProfile() = prefs.saveSkyPlace(null, fromPhone = false)

    suspend fun pick(district: District) {
        savePlace(district, fromPhone = false)
        scope.launch { refresh() }
    }

    private suspend fun savePlace(district: District, fromPhone: Boolean) {
        val place = SavedPlace(district.id, district.nameBn, district.nameEn, district.latitude, district.longitude)
        prefs.saveSkyPlace(json.encodeToString(SavedPlace.serializer(), place), fromPhone)
    }

    private suspend fun nearestToPhone(): District? {
        val here = phone.find() ?: return null
        return nearestDistrict(profile.districts(), here.latitude, here.longitude)
    }

    private fun SavedPlace.toPlace() = SkyPlace(id, bn, en, lat, lon)

    private fun District.toPlace() = SkyPlace(id, nameBn, nameEn, latitude, longitude)

    private fun <T> read(serializer: KSerializer<T>, text: String): T? = try {
        json.decodeFromString(serializer, text)
    } catch (_: SerializationException) {
        null
    }

    private companion object {
        /** Weather older than this is no weather. */
        val KEEP: Duration = Duration.ofHours(3)
    }
}

/** The sky follows the phone wherever that is allowed, unless the player picked a district by hand. */
internal fun followsPhone(saved: SkyPrefs, allowed: Boolean): Boolean = allowed && (saved.fromPhone || saved.place == null)

/** How long an answer of the server counts. Without weather yet in it, the next one may come any minute. */
internal fun askAgainAfter(weatherKnown: Boolean, enabled: Boolean): Duration =
    if (weatherKnown || !enabled) Duration.ofMinutes(30) else ASK_SOON

// A little less than the five minutes between two looks, so none of them comes just too early.
private val ASK_SOON: Duration = Duration.ofSeconds(290)

/** The district whose middle is nearest, or null for a place far outside the country. */
internal fun nearestDistrict(districts: List<District>, latitude: Double, longitude: Double): District? {
    fun distance(district: District): Double {
        val north = (district.latitude - latitude) * KM_PER_DEGREE
        val east = (district.longitude - longitude) * KM_PER_DEGREE * cos(Math.toRadians(latitude))
        return north * north + east * east
    }
    return districts.minByOrNull(::distance)?.takeIf { distance(it) < FARTHEST_KM * FARTHEST_KM }
}

private const val KM_PER_DEGREE = 111.2
private const val FARTHEST_KM = 120.0
