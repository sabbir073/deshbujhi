package com.smartlab.deshbujhi.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme

/** What a field says about the value in it. */
enum class FieldState { Default, Valid, Error }

private val FieldShape = RoundedCornerShape(20.dp)

/**
 * A labelled one-line text field. [message] sits under the field and takes the colour
 * of [state]; [prefix] is shown before the text and is not part of the value.
 */
@Composable
fun DeshTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    state: FieldState = FieldState.Default,
    message: String? = null,
    prefix: String? = null,
    placeholder: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    val c = DeshTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val outline = when {
        state == FieldState.Error -> c.danger
        focused -> c.primary
        else -> null
    }
    FieldFrame(label, outline, modifier, message, state) {
        if (prefix != null) {
            Text(prefix, style = DeshTheme.typography.bodyLarge, color = c.textPrimary)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f).semantics { contentDescription = label },
            singleLine = true,
            textStyle = DeshTheme.typography.bodyLarge.copy(color = c.textPrimary),
            cursorBrush = SolidColor(c.primary),
            keyboardOptions = keyboardOptions,
            interactionSource = interaction,
            decorationBox = { field ->
                Box {
                    if (value.isEmpty() && placeholder != null) {
                        Text(placeholder, style = DeshTheme.typography.bodyLarge, color = c.textTertiary)
                    }
                    field()
                }
            },
        )
        when (state) {
            FieldState.Valid -> StateIcon(DeshIcons.CheckCircleFilled, c.success)
            FieldState.Error -> StateIcon(DeshIcons.Error, c.danger)
            FieldState.Default -> Unit
        }
    }
}

/** Looks like a text field but opens a list to pick from. */
@Composable
fun DeshSelectField(
    value: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
) {
    val c = DeshTheme.colors
    FieldFrame(label, null, modifier, onClick = onClick) {
        Text(
            text = value.ifEmpty { placeholder },
            style = DeshTheme.typography.bodyLarge,
            color = if (value.isEmpty()) c.textTertiary else c.textPrimary,
            modifier = Modifier.weight(1f),
        )
        StateIcon(DeshIcons.KeyboardArrowDown, c.textSecondary)
    }
}

@Composable
private fun FieldFrame(
    label: String,
    /** Drawn while the field is typed in or has an error; a resting field is a plain tile. */
    outline: Color?,
    modifier: Modifier,
    message: String? = null,
    state: FieldState = FieldState.Default,
    onClick: (() -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    val c = DeshTheme.colors
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = DeshTheme.typography.labelMedium, color = c.textSecondary)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(FieldShape)
                .background(c.surface)
                .then(if (outline != null) Modifier.border(2.dp, outline, FieldShape) else Modifier)
                .then(if (onClick != null) Modifier.clickable(role = Role.DropdownList, onClick = onClick) else Modifier)
                .heightIn(min = 58.dp)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            content = content,
        )
        if (message != null) {
            Text(
                text = message,
                style = DeshTheme.typography.caption,
                color = when (state) {
                    FieldState.Valid -> c.successStrong
                    FieldState.Error -> c.dangerStrong
                    FieldState.Default -> c.textSecondary
                },
            )
        }
    }
}

@Composable
private fun StateIcon(icon: Int, tint: Color) {
    Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.padding(start = 8.dp).size(24.dp))
}
