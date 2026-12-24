package com.smartlab.deshbujhi.core.designsystem

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Spacing tokens from Figma (space/xs to space/2xl). */
object Spacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

/** Corners: tiles are 20, cards 26, sheets 36, buttons fully round. */
object Radius {
    val sm = RoundedCornerShape(10.dp)
    val md = RoundedCornerShape(16.dp)
    val lg = RoundedCornerShape(20.dp)
    val xl = RoundedCornerShape(26.dp)
    val sheet = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp)
    val full = CircleShape
}
