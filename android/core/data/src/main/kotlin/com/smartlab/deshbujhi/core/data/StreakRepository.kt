package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.model.StreakCalendar
import com.smartlab.deshbujhi.core.network.PlayApi
import com.smartlab.deshbujhi.core.network.apiCall
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StreakRepository @Inject internal constructor(
    private val api: PlayApi,
) {
    /** The streak with the marked days of this month and of this week. */
    suspend fun calendar(): StreakCalendar {
        val dto = apiCall { api.streak() }
        fun daysOf(kind: String) = dto.days.filter { it.kind == kind }.mapTo(mutableSetOf()) { LocalDate.parse(it.date) }
        return StreakCalendar(
            streakCurrent = dto.streakCurrent,
            streakBest = dto.streakBest,
            shields = dto.shields,
            today = LocalDate.parse(dto.today),
            month = YearMonth.parse(dto.month),
            played = daysOf(KIND_PLAYED),
            shielded = daysOf(KIND_SHIELDED),
        )
    }

    private companion object {
        const val KIND_PLAYED = "played"
        const val KIND_SHIELDED = "shielded"
    }
}
