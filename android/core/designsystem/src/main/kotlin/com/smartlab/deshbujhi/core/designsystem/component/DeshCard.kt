package com.smartlab.deshbujhi.core.designsystem.component

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.Spacing

/** A white (or dark surface) card with the soft border the design uses instead of shadows. */
@Composable
fun DeshCard(
    modifier: Modifier = Modifier,
    color: Color = DeshTheme.colors.surface,
    borderColor: Color = DeshTheme.colors.border,
    shape: Shape = Radius.lg,
    contentPadding: PaddingValues = PaddingValues(Spacing.lg),
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(color)
            .border(BorderStroke(1.dp, borderColor), shape)
            .padding(contentPadding),
        content = content,
    )
}
