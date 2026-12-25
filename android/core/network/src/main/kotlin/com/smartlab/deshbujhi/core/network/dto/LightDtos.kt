package com.smartlab.deshbujhi.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class LightStateDto(
    val lights: Int,
    val progress: Float,
    val goal: Long,
    val total: Long? = null,
    val players: Int? = null,
)

@Serializable
data class DistrictLightDto(
    @SerialName("district_id") val districtId: Int,
    val lights: Int,
    val progress: Float,
    val goal: Long,
    val total: Long? = null,
    val players: Int? = null,
    val reached: Int,
    @SerialName("reached_at") val reachedAt: String? = null,
    @SerialName("lit_today") val litToday: Boolean,
)

@Serializable
data class MapDayDto(
    @SerialName("title_bn") val titleBn: String,
    @SerialName("title_en") val titleEn: String,
)

@Serializable
data class LightMapDto(
    @SerialName("my_district_id") val myDistrictId: Int? = null,
    @SerialName("my_total") val myTotal: Long,
    val districts: List<DistrictLightDto>,
    val day: MapDayDto? = null,
)

@Serializable
data class LightMoveDto(
    @SerialName("my_total") val myTotal: Long,
    @SerialName("from_id") val fromId: Int? = null,
    @SerialName("from_before") val fromBefore: LightStateDto? = null,
    @SerialName("from_after") val fromAfter: LightStateDto? = null,
    @SerialName("to_before") val toBefore: LightStateDto,
    @SerialName("to_after") val toAfter: LightStateDto,
)

@Serializable
data class LightGainDto(
    val added: Int,
    val total: Long,
    @SerialName("first_today") val firstToday: Boolean,
    @SerialName("district_id") val districtId: Int? = null,
)
