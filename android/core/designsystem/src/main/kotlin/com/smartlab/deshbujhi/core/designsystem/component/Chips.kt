package com.smartlab.deshbujhi.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius

/** A small pill with an icon and a number: streak, coins, XP. */
@Composable
fun StatChip(
    iconRes: Int,
    iconTint: Color,
    value: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .background(DeshTheme.colors.surface, Radius.full)
            .border(1.dp, DeshTheme.colors.border, Radius.full)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .semantics(mergeDescendants = true) { contentDescription = "$description $value" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(painterResource(iconRes), contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
        Text(value, style = DeshTheme.typography.labelMedium, color = DeshTheme.colors.textPrimary)
    }
}

/** Three stars, [earned] of them gold. */
@Composable
fun StarRow(
    earned: Int,
    modifier: Modifier = Modifier,
    starSize: Dp = 16.dp,
    emptyColor: Color = DeshTheme.colors.borderStrong,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        repeat(MAX_STARS) { index ->
            Icon(
                painter = painterResource(DeshIcons.Star),
                contentDescription = null,
                tint = if (index < earned) DeshTheme.colors.gold else emptyColor,
                modifier = Modifier.size(starSize),
            )
        }
    }
}

private const val MAX_STARS = 3
