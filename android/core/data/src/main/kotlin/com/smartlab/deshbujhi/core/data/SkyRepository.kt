package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.datastore.AppPrefsStore
import com.smartlab.deshbujhi.core.datastore.SkyPrefs
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.District
import com.smartlab.deshbujhi.core.model.LiveSky
import com.smartlab.deshbujhi.core.model.SkyPlace
import com.smartlab.deshbujhi.core.model.SkyPlaceSource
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

/**
 * The living sky. Time, season, sun and moon come from the phone; only the weather comes from the
 * server. Inside Bangladesh it is told the district, elsewhere an area of about 50 km, never a position.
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
        skyOf(saved, home, clock.nowMillis(), ZoneId.systemDefault(), isOffline)
    }.stateIn(scope, SharingStarted.WhileSubscribed(5_000), LiveSky())

    /** The area abroad whose weather the server did not know yet, and how often it said so. */
    private var unknownArea: SkyPlace? = null
    private var unknownAnswers = 0

    /**
     * Follows the phone to where it is now, then asks for the weather there unless it is known and
     * recent. Called whenever the app comes on screen and while it stays there. Returns how long to
     * wait before the next call.
     */
    suspend fun refresh(): Duration = refreshing.withLock {
        if (!prefs.sky.first().on) return@withLock LOOK_EVERY
        try {
            // Without a position the last known place stays. This comes first, as abroad it needs no internet.
            if (followsPhone(prefs.sky.first(), phone.allowed())) placeOfPhone()?.let { savePlace(it, fromPhone = true) }
            profilePlace.value = session.player.value?.districtId
                ?.let { id -> profile.districts().firstOrNull { it.id == id } }
                ?.toPlace()

            val saved = prefs.sky.first()
            val last = saved.savedReport()
            val current = skyOf(saved, profilePlace.value, clock.nowMillis(), ZoneId.systemDefault(), isOffline = false)
            val place = current.place
            if (current.source == SkyPlaceSource.NONE) return@withLock LOOK_EVERY
            // After a restart of the app the count is gone, but the saved answer was one of them.
            val unknown = if (place.abroad) unknownAnswers(place).coerceAtLeast(1) else 0
            val recent = last != null && last.place.toPlace().isSameAs(place) &&
                clock.nowMillis() - last.at in 0..<askAgainAfter(last.kind != null, last.enabled, unknown).toMillis()
            if (recent) {
                if (last.kind == null && last.enabled && soonKnown(unknown)) LOOK_SOON else LOOK_EVERY
            } else {
                ask(place, ofProfile = current.source == SkyPlaceSource.PROFILE)
                if (soonKnown(unknownAnswers(place))) LOOK_SOON else LOOK_EVERY
            }
        } catch (e: AppError) {
            // The sky goes on with the saved weather, or with none.
            offline.value = e is AppError.Offline
            LOOK_EVERY
        }
    }

    private suspend fun ask(place: SkyPlace, ofProfile: Boolean) {
        val answer = apiCall {
            if (place.abroad) api.sky(null, place.latitude, place.longitude) else api.sky(place.districtId, null, null)
        }
        val unknown = place.abroad && answer.enabled && answer.weather == null
        unknownAnswers = if (unknown) unknownAnswers(place) + 1 else 0
        unknownArea = place.takeIf { unknown }
        val report = SavedReport(
            place = place.toSaved(),
            ofProfile = ofProfile,
            at = clock.nowMillis(),
            enabled = answer.enabled,
            kind = answer.weather?.kind,
            temperature = answer.weather?.temperature ?: 0,
            fetchedAt = answer.weather?.let { Instant.parse(it.fetchedAt).toEpochMilli() } ?: 0,
        )
        prefs.saveSkyReport(report.toJson())
        offline.value = false
    }

    private fun unknownAnswers(place: SkyPlace): Int = if (unknownArea?.isSameAs(place) == true) unknownAnswers else 0

    suspend fun setOn(on: Boolean) {
        prefs.setSkyOn(on)
        if (on) scope.launch { refresh() }
    }

    /** Follows the phone from now on, anywhere in the world. False when its position could not be found. */
    suspend fun followPhone(): Boolean {
        val place = try {
            placeOfPhone()
        } catch (_: AppError) {
            null
        } ?: return false
        savePlace(place, fromPhone = true)
        scope.launch { refresh() }
        return true
    }

    /** The player answered no: the sky follows the district of the profile. */
    suspend fun useProfile() = prefs.saveSkyPlace(null, fromPhone = false)

    suspend fun pick(district: District) {
        savePlace(district.toPlace(), fromPhone = false)
        scope.launch { refresh() }
    }

    private suspend fun savePlace(place: SkyPlace, fromPhone: Boolean) = prefs.saveSkyPlace(place.toSaved().toJson(), fromPhone)

    /** The exact position ends here: only a district or a rounded area comes out. */
    private suspend fun placeOfPhone(): SkyPlace? {
        val here = phone.find() ?: return null
        return placeAt(here.latitude, here.longitude, profile::districts)
    }

    private companion object {
        /** How often to look whether it is time to ask again. */
        val LOOK_EVERY: Duration = Duration.ofMinutes(5)

        /** While the server fetches the weather of an area it did not know. */
        val LOOK_SOON: Duration = Duration.ofSeconds(15)
    }
}

/** The sky follows the phone wherever that is allowed, unless the player picked a district by hand. */
internal fun followsPhone(saved: SkyPrefs, allowed: Boolean): Boolean = allowed && (saved.fromPhone || saved.place == null)

/**
 * How long an answer of the server counts. Without weather yet in it, the next one may come any
 * minute. [unknownAnswers] is how often in a row the server did not know an area abroad.
 */
internal fun askAgainAfter(weatherKnown: Boolean, enabled: Boolean, unknownAnswers: Int = 0): Duration = when {
    weatherKnown || !enabled -> Duration.ofMinutes(30)
    soonKnown(unknownAnswers) -> ASK_AT_ONCE
    else -> ASK_SOON
}

/** The server fetches a new area at once, so a few quick questions are worth it, but no more. */
internal fun soonKnown(unknownAnswers: Int): Boolean = unknownAnswers in 1..QUICK_QUESTIONS

private const val QUICK_QUESTIONS = 4

// Both a little less than the time between two looks, so none of them comes just too early.
private val ASK_SOON: Duration = Duration.ofSeconds(290)
private val ASK_AT_ONCE: Duration = Duration.ofSeconds(13)

/**
 * The place of the sky for a position: the nearest district, or outside Bangladesh the rounded area.
 * [districts] is only asked for near the country, so elsewhere no internet is needed.
 */
internal suspend fun placeAt(latitude: Double, longitude: Double, districts: suspend () -> List<District>): SkyPlace {
    val near = latitude in NEAR_LATITUDES && longitude in NEAR_LONGITUDES
    return (if (near) nearestDistrict(districts(), latitude, longitude)?.toPlace() else null)
        ?: SkyPlace.areaAround(latitude, longitude)
}

// The country with more than the 120 km around it.
private val NEAR_LATITUDES = 19.0..28.0
private val NEAR_LONGITUDES = 86.5..94.5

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
