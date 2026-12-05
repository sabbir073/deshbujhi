package com.smartlab.deshbujhi.core.designsystem.component

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius

/** The top bar of inner screens: a back or close button, the title, and optional actions. */
@Composable
fun DeshTopBar(
    title: String,
    onNavigate: () -> Unit,
    navigateLabel: String,
    modifier: Modifier = Modifier,
    close: Boolean = false,
    contentColor: Color = DeshTheme.colors.textPrimary,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            // The actions end where the cards under the bar end.
            .padding(start = 8.dp, end = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(Radius.full)
                .clickable(role = Role.Button, onClickLabel = navigateLabel, onClick = onNavigate),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(if (close) DeshIcons.Close else DeshIcons.ArrowBack),
                contentDescription = navigateLabel,
                tint = contentColor,
                modifier = Modifier.size(24.dp),
            )
        }
        Text(
            title,
            style = DeshTheme.typography.titleMedium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        actions()
    }
}

/**
 * The top bar of the main tabs: the same height as [DeshTopBar], but with no way back,
 * because a tab is left through the bottom bar. The title starts at the edge of the content.
 */
@Composable
fun DeshTabBar(
    title: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            title,
            style = DeshTheme.typography.titleLarge,
            color = DeshTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        actions()
    }
}

/** A round 44dp icon button on a white disc, as used in headers. */
@Composable
fun DeshIconButton(
    @DrawableRes iconRes: Int,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    container: Color = DeshTheme.colors.surface,
    tint: Color = DeshTheme.colors.textPrimary,
    outlined: Boolean = true,
) {
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(Radius.full)
            .background(container)
            .then(if (outlined) Modifier.border(1.5.dp, DeshTheme.colors.border, Radius.full) else Modifier)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(iconRes), contentDescription = description, tint = tint, modifier = Modifier.size(22.dp))
    }
}

/**
 * The way out of a screen that is painted in colour from edge to edge: a see-through
 * disc in the top corner, where the back arrow of the other screens is.
 */
@Composable
fun DeshOverlayIconButton(
    @DrawableRes iconRes: Int,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DeshIconButton(
        iconRes = iconRes,
        description = description,
        onClick = onClick,
        modifier = modifier,
        container = Color.White.copy(alpha = OVERLAY_BUTTON_ALPHA),
        tint = Color.White,
        outlined = false,
    )
}

private const val OVERLAY_BUTTON_ALPHA = 0.18f

data class NavTab(val label: String, @DrawableRes val icon: Int, @DrawableRes val selectedIcon: Int)

/** The bottom bar with the four main tabs. The selected tab gets a soft pill and a filled icon. */
@Composable
fun DeshNavigationBar(
    tabs: List<NavTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = DeshTheme.colors
    Column(modifier.fillMaxWidth().background(c.surface).navigationBarsPadding()) {
        HorizontalDivider(color = c.border, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(79.dp)
                .padding(horizontal = 12.dp)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                val selected = index == selectedIndex
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .selectable(
                            selected = selected,
                            role = Role.Tab,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelect(index) },
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 60.dp, height = 32.dp)
                            .background(if (selected) c.primarySoft else Color.Transparent, Radius.full),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painterResource(if (selected) tab.selectedIcon else tab.icon),
                            contentDescription = null,
                            tint = if (selected) c.textBrand else c.textSecondary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Text(
                        tab.label,
                        style = DeshTheme.typography.labelSmall,
                        color = if (selected) c.textBrand else c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** The 52 by 32 switch of the design. */
@Composable
fun DeshSwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier) {
    val c = DeshTheme.colors
    val thumbStart by animateDpAsState(if (checked) 24.dp else 8.dp, label = "thumb")
    Box(
        modifier = modifier
            .size(width = 52.dp, height = 32.dp)
            .clip(Radius.full)
            .background(if (checked) c.primary else c.surfaceMuted)
            .then(if (checked) Modifier else Modifier.border(2.dp, c.borderStrong, Radius.full))
            .then(
                if (onCheckedChange != null) {
                    Modifier.toggleable(checked, role = Role.Switch, onValueChange = onCheckedChange)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .offset(x = thumbStart)
                .size(if (checked) 24.dp else 16.dp)
                .background(if (checked) c.surface else c.textTertiary, Radius.full),
        )
    }
}

/** A settings-style row: an icon tile, a title with a line under it, and something at the end. */
@Composable
fun DeshListRow(
    @DrawableRes iconRes: Int,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    iconTint: Color = DeshTheme.colors.textBrand,
    iconContainer: Color = DeshTheme.colors.primarySoft,
    onClick: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val c = DeshTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(40.dp).background(iconContainer, Radius.md), contentAlignment = Alignment.Center) {
            Icon(painterResource(iconRes), contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = DeshTheme.typography.titleSmall, color = c.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(subtitle, style = DeshTheme.typography.bodySmall, color = c.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        trailing()
    }
}

@Composable
fun RowChevron() {
    Icon(
        painterResource(DeshIcons.ChevronRight),
        contentDescription = null,
        tint = DeshTheme.colors.textTertiary,
        modifier = Modifier.size(24.dp),
    )
}

/**
 * Turns the status bar icons white while a screen with a dark top is shown,
 * and gives them back their colour when it leaves.
 */
@Composable
fun LightStatusBarIcons() {
    val view = LocalView.current
    if (view.isInEditMode) return
    DisposableEffect(view) {
        val window = view.context.findActivity()?.window
        val bars = window?.let { WindowCompat.getInsetsController(it, view) }
        // Screens that ask for light icons overlap while one replaces another, so the last to leave restores them.
        if (lightIconScreens == 0) iconsBefore = bars?.isAppearanceLightStatusBars
        lightIconScreens++
        bars?.isAppearanceLightStatusBars = false
        onDispose {
            lightIconScreens--
            val before = iconsBefore
            if (lightIconScreens == 0 && before != null) bars?.isAppearanceLightStatusBars = before
        }
    }
}

private var lightIconScreens = 0
private var iconsBefore: Boolean? = null

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
