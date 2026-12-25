package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.datastore.SkyPrefs
import com.smartlab.deshbujhi.core.model.DHAKA
import com.smartlab.deshbujhi.core.model.District
import com.smartlab.deshbujhi.core.model.LiveSky
import com.smartlab.deshbujhi.core.model.SkyAlmanac
import com.smartlab.deshbujhi.core.model.SkyMoment
import com.smartlab.deshbujhi.core.model.SkyPlace
import com.smartlab.deshbujhi.core.model.SkyPlaceSource
import com.smartlab.deshbujhi.core.model.WeatherKind
import com.smartlab.deshbujhi.core.model.WeatherNow
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** A place as it is saved on the phone. An area abroad is saved the same way, already rounded. */
@Serializable
internal data class SavedPlace(val id: Int, val bn: String, val en: String, val lat: Double, val lon: Double) {
    fun toPlace() = SkyPlace(id, bn, en, lat, lon)
}

/** What the server said last. [place] is where, [at] when it was asked. */
@Serializable
internal data class SavedReport(
    val place: SavedPlace,
    /** The place was the district of the profile, so it can stand in for it without internet. */
    val ofProfile: Boolean,
    val at: Long,
    val enabled: Boolean,
    val kind: String? = null,
    val temperature: Int = 0,
    val fetchedAt: Long = 0,
)

internal fun SkyPlace.toSaved() = SavedPlace(districtId, nameBn, nameEn, latitude, longitude)

internal fun District.toPlace() = SkyPlace(id, nameBn, nameEn, latitude, longitude)

internal fun SavedPlace.toJson(): String = json.encodeToString(SavedPlace.serializer(), this)

internal fun SavedReport.toJson(): String = json.encodeToString(SavedReport.serializer(), this)

internal fun SkyPrefs.savedPlace(): SkyPlace? = place?.let { read(SavedPlace.serializer(), it) }?.toPlace()

internal fun SkyPrefs.savedReport(): SavedReport? = report?.let { read(SavedReport.serializer(), it) }

/** The sky at [now] from what is saved. [home] is the place of the profile, if it is known. */
internal fun skyOf(saved: SkyPrefs, home: SkyPlace?, now: Long, zone: ZoneId, isOffline: Boolean): LiveSky {
    val report = saved.savedReport()
    val picked = saved.savedPlace()
    val profiled = home ?: report?.takeIf { it.ofProfile }?.place?.toPlace()
    val source = when {
        picked != null -> if (saved.fromPhone) SkyPlaceSource.PHONE else SkyPlaceSource.PICKED
        profiled != null -> SkyPlaceSource.PROFILE
        else -> SkyPlaceSource.NONE
    }
    val place = picked ?: profiled ?: DHAKA
    // The weather of the place before this one is never shown here.
    val weather = report
        ?.takeIf { it.kind != null && it.place.toPlace().isSameAs(place) && now - it.at < KEEP.toMillis() }
        ?.let { WeatherNow(WeatherKind.of(it.kind!!), it.temperature, it.fetchedAt) }
    val on = saved.on && report?.enabled != false
    val instant = Instant.ofEpochMilli(now)
    return LiveSky(
        moment = if (on) SkyAlmanac.moment(instant, place, zone, weather?.kind ?: WeatherKind.CLEAR) else SkyMoment.Still,
        weather = weather.takeIf { on },
        place = place,
        source = source,
        sun = SkyAlmanac.sunTimes(instant, place),
        nowEpochMillis = now,
        on = on,
        wanted = saved.on,
        offline = isOffline,
        askPlace = !saved.asked,
    )
}

private fun <T> read(serializer: KSerializer<T>, text: String): T? = try {
    json.decodeFromString(serializer, text)
} catch (_: SerializationException) {
    null
}

private val json = Json { ignoreUnknownKeys = true }

/** Weather older than this is no weather. */
private val KEEP: Duration = Duration.ofHours(3)
