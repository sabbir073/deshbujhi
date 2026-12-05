package com.smartlab.deshbujhi.feature.start

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshTheme

/** The two tints the start screens paint their picture panels with. */
internal enum class PanelTint(val top: Color, val bottom: Color) {
    Violet(Color(0xFFECE8FF), Color(0xFFF9F7FF)),
    Gold(Color(0xFFFFF4D6), Color(0xFFFFFDF6)),
}

private val PanelShape = RoundedCornerShape(36.dp)

/** The rounded picture panel at the top of a start screen. */
@Composable
internal fun PicturePanel(
    tint: PanelTint,
    height: Dp,
    modifier: Modifier = Modifier,
    gap: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = DeshTheme.colors
    // The light tints would glare on the dark theme, so it uses its own soft surfaces.
    val brush = if (colors.isDark) {
        Brush.verticalGradient(listOf(colors.primarySoft, colors.surface))
    } else {
        Brush.verticalGradient(listOf(tint.top, tint.bottom))
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(PanelShape)
            .background(brush),
        verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}

/** The headline and the two lines under it that every start screen has. */
@Composable
internal fun HeadlineAndBody(headline: String, body: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Text(
            text = headline,
            style = DeshTheme.typography.headline,
            color = DeshTheme.colors.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = body,
            style = DeshTheme.typography.bodyLarge,
            color = DeshTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
