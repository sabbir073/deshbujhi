package com.smartlab.deshbujhi.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.Spacing

/** A flat card. It only has an outline when a screen asks for one. */
@Composable
fun DeshCard(
    modifier: Modifier = Modifier,
    color: Color = DeshTheme.colors.surface,
    borderColor: Color = Color.Unspecified,
    shape: Shape = Radius.lg,
    contentPadding: PaddingValues = PaddingValues(Spacing.lg),
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(color)
            .then(if (borderColor.isSpecified) Modifier.border(2.dp, borderColor, shape) else Modifier)
            .padding(contentPadding),
        content = content,
    )
}
