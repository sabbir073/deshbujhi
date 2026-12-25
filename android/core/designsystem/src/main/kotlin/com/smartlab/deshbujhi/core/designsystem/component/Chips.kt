package com.smartlab.deshbujhi.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshMotion
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import kotlinx.coroutines.delay

/** What a [StatPill] counts; each kind has its own icon and colour. */
enum class StatKind { Streak, Coins, Xp, Shield }

/** The "Stat pill" of the design: a small flat pill with a coloured icon and a number. */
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
        StatKind.Coins -> DeshIcons.PaidFilled to colors.goldStrong
        StatKind.Xp -> DeshIcons.BoltFilled to colors.textBrand
        StatKind.Shield -> DeshIcons.ShieldFilled to colors.info
    }
    Row(
        modifier = modifier
            .clip(Radius.full)
            .background(colors.surface)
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

/** A filter chip: filled indigo when selected, a soft tile otherwise. */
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
        color = if (selected) colors.textOnPrimary else colors.textPrimary,
        modifier = modifier
            .clip(Radius.full)
            .background(if (selected) colors.primary else colors.surface)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
    )
}

/** Three stars, [earned] of them gold. */
@Composable
fun StarRow(
    earned: Int,
    modifier: Modifier = Modifier,
    starSize: Dp = 16.dp,
    earnedColor: Color = DeshTheme.colors.gold,
    emptyColor: Color = DeshTheme.colors.borderStrong,
    /** The won stars pop up one after the other. */
    popping: Boolean = false,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        repeat(MAX_STARS) { index ->
            val size = remember { Animatable(if (popping && index < earned) 0f else 1f) }
            LaunchedEffect(Unit) {
                if (size.value == 1f) return@LaunchedEffect
                delay(STAR_DELAY_MILLIS * index)
                size.animateTo(1f, DeshMotion.settle())
            }
            Icon(
                painter = painterResource(DeshIcons.Star),
                contentDescription = null,
                tint = if (index < earned) earnedColor else emptyColor,
                modifier = Modifier.size(starSize).graphicsLayer {
                    scaleX = size.value
                    scaleY = size.value
                },
            )
        }
    }
}

private const val MAX_STARS = 3
private const val STAR_DELAY_MILLIS = 90L
