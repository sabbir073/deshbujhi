package com.smartlab.deshbujhi.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius

/** A flat tile, the usual container of a row on a screen. It shrinks a little while pressed when it opens something. */
@Composable
fun SurfaceCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    color: Color = DeshTheme.colors.surface,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .then(if (onClick != null) Modifier.pressScale(interaction) else Modifier)
            .clip(shape)
            .background(color)
            .then(
                if (onClick != null) {
                    Modifier.clickable(interaction, LocalIndication.current, role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(contentPadding),
    ) {
        content()
    }
}

/** A square tile with an icon, as at the start of cards and rows. */
@Composable
fun IconTile(
    @DrawableRes iconRes: Int,
    container: Color = DeshTheme.colors.surfaceMuted,
    tint: Color = DeshTheme.colors.textBrand,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    corner: Dp = 14.dp,
    iconSize: Dp = 26.dp,
) {
    Box(modifier.size(size).background(container, RoundedCornerShape(corner)), contentAlignment = Alignment.Center) {
        Icon(painterResource(iconRes), contentDescription = null, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/** The title of a part of a page, with a link to all of it when there is more. */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    Row(modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            title,
            style = DeshTheme.typography.titleMedium,
            color = DeshTheme.colors.textPrimary,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (action != null) {
            Text(
                action,
                style = DeshTheme.typography.labelMedium,
                color = DeshTheme.colors.textBrand,
                modifier = Modifier
                    .clip(Radius.full)
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 12.dp),
            )
        }
    }
}

/** A number and what it counts, as in the rows of tiles on profiles and before a quiz. */
@Composable
fun StatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    container: Color = DeshTheme.colors.surface,
    valueColor: Color = DeshTheme.colors.textPrimary,
    labelColor: Color = DeshTheme.colors.textSecondary,
    @DrawableRes iconRes: Int? = null,
    iconTint: Color = DeshTheme.colors.textBrand,
    onClick: (() -> Unit)? = null,
) {
    SurfaceCard(
        modifier.semantics(mergeDescendants = true) {},
        color = container,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 12.dp),
        onClick = onClick,
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            if (iconRes != null) Icon(painterResource(iconRes), null, tint = iconTint, modifier = Modifier.size(24.dp))
            FittingText(value, DeshTheme.typography.titleLarge, valueColor, maxLines = 1, minSize = 14.sp)
            Text(
                label,
                style = DeshTheme.typography.bodySmall,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun DeshProgressBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    track: Color = DeshTheme.colors.borderStrong,
    color: Color = DeshTheme.colors.gold,
) {
    Box(modifier.height(height).clip(Radius.full).background(track)) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .background(color, Radius.full),
        )
    }
}

/** A small rounded label, such as "বিশেষ আয়োজন" on a banner. */
@Composable
fun Tag(
    text: String,
    container: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int? = null,
    iconTint: Color = contentColor,
    padding: PaddingValues = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
) {
    Row(
        modifier = modifier.background(container, Radius.full).padding(padding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (iconRes != null) {
            Icon(painterResource(iconRes), contentDescription = null, tint = iconTint, modifier = Modifier.size(16.dp))
        }
        Text(text, style = DeshTheme.typography.labelSmall, color = contentColor, maxLines = 1)
    }
}

/** The bottom sheet of the design: 36dp top corners, a short handle, content centred unless told otherwise. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeshBottomSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalAlignment: Alignment.Horizontal = Alignment.CenterHorizontally,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = Radius.sheet,
        containerColor = DeshTheme.colors.canvas,
        scrimColor = SheetShade,
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 12.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .background(DeshTheme.colors.borderStrong, Radius.full),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = horizontalAlignment,
            content = content,
        )
    }
}

/** The centred dialog of the design: a card with 36dp corners and stacked content. */
@Composable
fun DeshDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissible: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnBackPress = dismissible, dismissOnClickOutside = dismissible),
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(36.dp))
                .background(DeshTheme.colors.canvas)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
    }
}

/** What lies between a sheet and the page under it. */
private val SheetShade = Color(0x9E0E0A2B)

/** The flat brand colour behind full-screen moments. */
val HeroBrush: Brush = SolidColor(Color(0xFF4326E8))
