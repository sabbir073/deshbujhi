package com.smartlab.deshbujhi.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius

private val ShadowTint = Color(0xFF2A1B7A)

/** The two soft shadows of the design: "elev/1" under cards, "elev/2" under hero cards. */
fun Modifier.softShadow(shape: Shape, raised: Boolean = false): Modifier = shadow(
    elevation = if (raised) 12.dp else 3.dp,
    shape = shape,
    ambientColor = ShadowTint.copy(alpha = if (raised) 0.35f else 0.25f),
    spotColor = ShadowTint.copy(alpha = if (raised) 0.35f else 0.25f),
)

/** A white card with a soft shadow, the usual container of a row on a screen. */
@Composable
fun SurfaceCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    color: Color = DeshTheme.colors.surface,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .softShadow(shape)
            .clip(shape)
            .background(color)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(contentPadding),
    ) {
        content()
    }
}

/** A square tile with an icon, as at the start of cards and rows. */
@Composable
fun IconTile(
    @DrawableRes iconRes: Int,
    container: Color,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    corner: Dp = 14.dp,
    iconSize: Dp = 26.dp,
) {
    Box(modifier.size(size).background(container, RoundedCornerShape(corner)), contentAlignment = Alignment.Center) {
        Icon(painterResource(iconRes), contentDescription = null, tint = tint, modifier = Modifier.size(iconSize))
    }
}

@Composable
fun DeshProgressBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    track: Color = DeshTheme.colors.surfaceMuted,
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

/** The bottom sheet of the design: 28dp top corners, a short handle, content centred unless told otherwise. */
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
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = DeshTheme.colors.surface,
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

/** The centred dialog of the design: a white card with 28dp corners and stacked content. */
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
                .clip(RoundedCornerShape(28.dp))
                .background(DeshTheme.colors.surface)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
    }
}

private val HeroTop = Color(0xFF6A4BFF)
private val HeroBottom = Color(0xFF2A1B7A)

/** The gradient of the purple hero cards and screens, from the top left to the bottom right. */
val HeroBrush: Brush
    get() = Brush.linearGradient(listOf(HeroTop, HeroBottom), start = Offset.Zero, end = Offset.Infinite)
