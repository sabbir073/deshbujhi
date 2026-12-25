package com.smartlab.deshbujhi.core.model

/** How bright a district is. Its light is the right answers of the players who are in it now. */
data class LightState(
    /** Lights that are complete. */
    val lights: Int,
    /** The part of the next light that is there, 0 to 1. */
    val progress: Float,
    /** The total that completes the next light. */
    val goal: Long,
    /** Null in a district with so few players that it would show what one of them did. */
    val total: Long?,
    val players: Int?,
)

data class DistrictLight(
    val districtId: Int,
    val state: LightState,
    /** The most lights the district ever had, and when it got the last of them. */
    val reached: Int,
    val reachedAtEpochMillis: Long?,
    /** A player of the district gave light today. */
    val litToday: Boolean,
)

/** The map of light. It is for life: nothing on it starts over. */
data class LightMap(
    /** Null until the player chooses a district. */
    val myDistrictId: Int?,
    /** All the light the player ever gave. */
    val myTotal: Long,
    val districts: Map<Int, DistrictLight>,
    /** The national day on which the map marks the districts that gave light today. */
    val day: MapDay?,
    /** Set when there is no internet and this is the map of an earlier time. */
    val savedAtEpochMillis: Long? = null,
) {
    val mine: DistrictLight? get() = myDistrictId?.let(districts::get)

    /** Districts that have at least one whole light now. */
    val fullyLit: Int get() = districts.values.count { it.state.lights > 0 }

    /** In the first days nearly every district is still dark. */
    val justStarted: Boolean get() = districts.values.none { it.state.lights > 0 || it.state.progress >= FIRST_GLOW }

    private companion object {
        const val FIRST_GLOW = 0.1f
    }
}

data class MapDay(val titleBn: String, val titleEn: String)

/** What changing to another district would do. The whole light of the player moves along. */
data class LightMove(
    val myTotal: Long,
    val fromId: Int?,
    val fromBefore: LightState?,
    val fromAfter: LightState?,
    val toBefore: LightState,
    val toAfter: LightState,
)

/** The light a finished round or daily challenge gave. */
data class LightGain(
    val added: Int,
    val total: Long,
    /** True for the first light of the player's day. */
    val firstToday: Boolean,
    /** Null while the player has no district. The light waits for one. */
    val districtId: Int?,
)
