package com.smartlab.deshbujhi.core.model

import java.time.LocalDate
import java.time.YearMonth

/** The player's streak with the days the calendar marks. Days follow the Dhaka calendar. */
data class StreakCalendar(
    val streakCurrent: Int,
    val streakBest: Int,
    val shields: Int,
    val today: LocalDate,
    val month: YearMonth,
    /** Days with a finished round. */
    val played: Set<LocalDate>,
    /** Missed days that a streak shield covered. */
    val shielded: Set<LocalDate>,
)
