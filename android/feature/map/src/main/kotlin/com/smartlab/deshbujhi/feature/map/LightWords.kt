package com.smartlab.deshbujhi.feature.map

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import com.smartlab.deshbujhi.core.designsystem.isEnglish
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.localPercent
import com.smartlab.deshbujhi.core.model.LightState

@Composable
internal fun LightState.percent(): String = localPercent(progress)

/** "৭৮%" while the first light grows, "দ্বিতীয় আলো ২৮%" after it. */
@Composable
internal fun LightState.standing(): String {
    if (lights == 0) return percent()
    val names = stringArrayResource(R.array.map_light_names)
    val name = names.getOrNull(lights) ?: stringResource(R.string.map_light_number, localDigits(lights + 1))
    return "$name ${percent()}"
}

/** The same district before a round gave it [added] light. */
internal fun LightState.before(added: Int): LightState {
    val start = if (lights > 0) goal / LIGHT_STEP else 0L
    return copy(progress = (progress - added.toFloat() / (goal - start).coerceAtLeast(1)).coerceAtLeast(0f))
}

/** Every light takes four times the total of the one before. */
private const val LIGHT_STEP = 4

@Composable
internal fun DistrictShape.nameIn(): String = if (isEnglish()) nameEn else banglaIn(nameBn)

@Composable
internal fun DistrictShape.nameOf(): String = if (isEnglish()) nameEn else banglaOf(nameBn)
