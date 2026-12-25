package com.smartlab.deshbujhi.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Buttons side by side, always of one width and one height, also when a label needs a second line.
 * Every button takes the modifier it is given.
 */
@Composable
fun ButtonPair(modifier: Modifier = Modifier, spacing: Dp = 10.dp, buttons: @Composable (Modifier) -> Unit) {
    Row(modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(spacing)) {
        buttons(Modifier.weight(1f).fillMaxHeight())
    }
}
