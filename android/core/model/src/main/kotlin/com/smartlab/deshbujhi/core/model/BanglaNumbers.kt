package com.smartlab.deshbujhi.core.model

private const val BANGLA_ZERO = '০'

/** Replaces Latin digits with Bangla digits and leaves everything else as it is. */
fun String.toBanglaDigits(): String = buildString(length) {
    for (c in this@toBanglaDigits) {
        append(if (c in '0'..'9') BANGLA_ZERO + (c - '0') else c)
    }
}

fun Int.toBangla(): String = toString().toBanglaDigits()

fun Long.toBangla(): String = toString().toBanglaDigits()

/** Thousands with commas, the way the design shows XP: 1250 becomes ১,২৫০. */
fun Long.toBanglaGrouped(): String {
    val digits = kotlin.math.abs(this).toString()
    val grouped = digits.reversed().chunked(3).joinToString(",").reversed()
    return (if (this < 0) "-" else "") + grouped.toBanglaDigits()
}

/** A countdown as minutes and seconds: 462 seconds becomes ০৭:৪২. */
fun formatCountdown(totalSeconds: Long): String {
    val seconds = totalSeconds.coerceAtLeast(0)
    return "%02d:%02d".format(seconds / 60, seconds % 60).toBanglaDigits()
}
