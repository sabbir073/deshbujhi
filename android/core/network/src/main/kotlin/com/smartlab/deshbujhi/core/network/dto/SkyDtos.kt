package com.smartlab.deshbujhi.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SkyDto(val enabled: Boolean, val weather: WeatherDto? = null)

@Serializable
data class WeatherDto(
    val kind: String,
    val temperature: Int,
    @SerialName("fetched_at") val fetchedAt: String,
)
