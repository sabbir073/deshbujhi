package com.smartlab.deshbujhi.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.booleanResource
import androidx.compose.ui.res.stringResource
import java.util.Locale
import kotlin.math.floor
import kotlin.math.pow

private const val BANGLA_ZERO = '০'

/** True when the app is shown in English. */
@Composable
@ReadOnlyComposable
fun isEnglish(): Boolean = !booleanResource(R.bool.use_bangla_digits)

/** Shows the digits of [text] in the script of the app's language. */
@Composable
@ReadOnlyComposable
fun localDigits(text: String): String {
    if (!booleanResource(R.bool.use_bangla_digits)) return text
    return buildString(text.length) {
        for (c in text) append(if (c in '0'..'9') BANGLA_ZERO + (c - '0') else c)
    }
}

@Composable
@ReadOnlyComposable
fun localDigits(number: Int): String = localDigits(number.toString())

/** A number with thousands separators, for XP and coins: 1250 becomes ১,২৫০. */
@Composable
@ReadOnlyComposable
fun localGrouped(number: Long): String = localDigits("%,d".format(java.util.Locale.ROOT, number))

/**
 * A share as the player reads it, rounded down. Small shares
 * get decimals, so slow progress can still be seen.
 */
fun percentText(share: Float): String {
    val percent = share.toDouble() * 100
    val decimals = when {
        percent <= 0.0 || percent >= 10 -> 0
        percent >= 1 -> 1
        else -> 2
    }
    val step = 10.0.pow(decimals)
    // The tiny addition keeps 0.29 from becoming 0.28 through the way computers store fractions.
    return "%.${decimals}f%%".format(Locale.ROOT, floor(percent * step + ROUNDING) / step)
}

private const val ROUNDING = 1e-4

/** [percentText] in the script of the app's language. */
@Composable
@ReadOnlyComposable
fun localPercent(share: Float): String = localDigits(percentText(share))

/**
 * A time of day as people say it: "রাত ৮:০০" in Bangla, "8:00 PM" in English.
 * With [short], a full hour drops its minutes in Bangla: "রাত ৮টা".
 */
@Composable
@ReadOnlyComposable
fun localClockTime(minuteOfDay: Int, short: Boolean = false): String {
    val hour = minuteOfDay / MINUTES_PER_HOUR
    val minute = minuteOfDay % MINUTES_PER_HOUR
    val hourOnClock = (hour % HOURS_ON_CLOCK).let { if (it == 0) HOURS_ON_CLOCK else it }
    val full = localDigits(String.format(Locale.ROOT, "%d:%02d", hourOnClock, minute))
    val clock = if (short && minute == 0 && booleanResource(R.bool.use_bangla_digits)) {
        stringResource(R.string.time_whole_hour, localDigits(hourOnClock))
    } else {
        full
    }
    val partOfDay = when (hour) {
        in LATE_NIGHT -> R.string.time_late_night
        in MORNING -> R.string.time_morning
        in NOON -> R.string.time_noon
        in AFTERNOON -> R.string.time_afternoon
        in EVENING -> R.string.time_evening
        else -> R.string.time_night
    }
    return stringResource(partOfDay, clock)
}

private const val MINUTES_PER_HOUR = 60
private const val HOURS_ON_CLOCK = 12
private val LATE_NIGHT = 0..3
private val MORNING = 4..11
private val NOON = 12..14
private val AFTERNOON = 15..17
private val EVENING = 18..19
