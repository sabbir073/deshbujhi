package com.smartlab.deshbujhi.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class StreakDayDto(
    val date: String,
    val kind: String,
)

@Serializable
data class StreakCalendarDto(
    @SerialName("streak_current") val streakCurrent: Int,
    @SerialName("streak_best") val streakBest: Int,
    val shields: Int,
    val today: String,
    val month: String,
    val days: List<StreakDayDto> = emptyList(),
)
