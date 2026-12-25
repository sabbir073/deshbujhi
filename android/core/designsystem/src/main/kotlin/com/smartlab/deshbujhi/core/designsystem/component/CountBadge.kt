package com.smartlab.deshbujhi.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.onStatus

/** How many things wait behind a button. [description] says it in words; blank when the button itself does. */
@Composable
fun CountBadge(count: Int, description: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
            .background(DeshTheme.colors.danger, Radius.full)
            .padding(horizontal = 5.dp)
            .clearAndSetSemantics { if (description.isNotBlank()) contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (count > MAX_SHOWN) localDigits(MAX_SHOWN) + "+" else localDigits(count),
            style = DeshTheme.typography.labelSmall,
            color = DeshTheme.colors.onStatus,
            maxLines = 1,
        )
    }
}

private const val MAX_SHOWN = 99
