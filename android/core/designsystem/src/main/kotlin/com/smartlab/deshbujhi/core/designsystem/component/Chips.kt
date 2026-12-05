package com.smartlab.deshbujhi.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius

/** What a [StatPill] counts; each kind has its own icon and colour. */
enum class StatKind { Streak, Coins, Xp, Shield }

/** The "Stat pill" of the design: a small white pill with a coloured icon and a number. */
@Composable
fun StatPill(
    kind: StatKind,
    value: String,
    description: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = DeshTheme.colors
    val (icon, tint) = when (kind) {
        StatKind.Streak -> DeshIcons.LocalFireDepartmentFilled to colors.coral
        StatKind.Coins -> DeshIcons.PaidFilled to colors.gold
        StatKind.Xp -> DeshIcons.BoltFilled to colors.primary
        StatKind.Shield -> DeshIcons.ShieldFilled to colors.info
    }
    Row(
        modifier = modifier
            .clip(Radius.full)
            .background(colors.surface)
            .border(1.5.dp, colors.border, Radius.full)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(start = 8.dp, end = 12.dp, top = 6.dp, bottom = 6.dp)
            .semantics(mergeDescendants = true) { contentDescription = "$description $value" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(value, style = DeshTheme.typography.labelMedium, color = colors.textPrimary)
    }
}

/** A filter chip: filled indigo when selected, outlined white otherwise. */
@Composable
fun DeshChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DeshTheme.colors
    Text(
        text = label,
        style = DeshTheme.typography.labelMedium,
        color = if (selected) colors.textOnPrimary else colors.textSecondary,
        modifier = modifier
            .clip(Radius.full)
            .background(if (selected) colors.primary else colors.surface)
            .then(if (selected) Modifier else Modifier.border(1.5.dp, colors.border, Radius.full))
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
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
