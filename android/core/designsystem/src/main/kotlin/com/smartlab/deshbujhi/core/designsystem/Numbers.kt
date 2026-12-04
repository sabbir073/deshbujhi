package com.smartlab.deshbujhi.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.booleanResource

private const val BANGLA_ZERO = '০'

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
