package com.smartlab.deshbujhi.feature.start

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshTheme

/** The headline and the lines under it that the sheet of every start screen begins with. */
@Composable
internal fun HeadlineAndBody(headline: String, body: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = headline,
            style = DeshTheme.typography.headline,
            color = DeshTheme.colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Text(text = body, style = DeshTheme.typography.bodyLarge, color = DeshTheme.colors.textSecondary)
    }
}
