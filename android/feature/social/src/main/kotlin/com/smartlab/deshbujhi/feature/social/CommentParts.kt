package com.smartlab.deshbujhi.feature.social

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.component.HeroBrush
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val CommentShape = RoundedCornerShape(22.dp)

/** A comment card as it is shown in lists: the level it came from, its title and what it says. */
@Composable
internal fun CommentBanner(label: String, title: String, text: String, modifier: Modifier = Modifier) {
    val gold = DeshTheme.colors.gold
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(CommentShape)
            .background(HeroBrush)
            .padding(16.dp)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(DeshIcons.StyleFilled), null, tint = gold, modifier = Modifier.size(16.dp))
            Text(label, style = DeshTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
        }
        if (title.isNotBlank()) {
            Text(title, style = DeshTheme.typography.titleLarge, color = gold)
        }
        Text(text, style = DeshTheme.typography.bodyMedium, color = Color.White)
    }
}

/** A day as "16 Dec", in the words of [locale] and with plain digits. */
internal fun shortDate(epochMillis: Long, locale: Locale): String =
    DateTimeFormatter.ofPattern("d MMM", locale).format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()))
