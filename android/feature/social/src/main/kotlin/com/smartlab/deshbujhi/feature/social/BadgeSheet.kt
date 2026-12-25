package com.smartlab.deshbujhi.feature.social

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.component.BadgeStamp
import com.smartlab.deshbujhi.core.designsystem.component.DeshBottomSheet
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.share.ShareSheet
import com.smartlab.deshbujhi.core.designsystem.share.Shareable
import com.smartlab.deshbujhi.core.model.Badge

private val FactShape = RoundedCornerShape(20.dp)

/** What a badge is for, when it was earned, how rare it is, and a way to show it off. */
@Composable
internal fun BadgeSheet(badge: Badge, onDismiss: () -> Unit) {
    val colors = DeshTheme.colors
    val locale = LocalConfiguration.current.locales[0]
    val title = localName(badge.titleBn, badge.titleEn).orEmpty()
    val shareText = stringResource(R.string.col_badge_share_text, title)
    var sharing by rememberSaveable { mutableStateOf(false) }
    if (sharing) ShareSheet(Shareable.Made(Shareable.Kind.BADGE, badge.key), shareText, onDismiss = { sharing = false })

    DeshBottomSheet(onDismiss) {
        BadgeStamp(badge.icon, badge.color, Modifier.width(132.dp), locked = !badge.earned)
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                title,
                style = DeshTheme.typography.headline,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                localName(badge.descriptionBn, badge.descriptionEn).orEmpty(),
                style = DeshTheme.typography.bodyLarge,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val earnedAt = badge.earnedAtEpochMillis
            if (earnedAt != null) {
                Fact(localDigits(shortDate(earnedAt, locale)), stringResource(R.string.col_badge_earned_on))
            } else {
                Fact(stringResource(R.string.col_badge_locked), stringResource(R.string.col_badge_locked_note))
            }
            Fact(
                stringResource(R.string.col_percent, localDigits(badge.holdersPercent)),
                stringResource(R.string.col_badge_holders),
            )
            if (badge.limited) {
                Fact(stringResource(R.string.col_badge_limited), stringResource(R.string.col_badge_limited_note))
            } else {
                Fact(stringResource(R.string.col_badge_open), stringResource(R.string.col_badge_open_note))
            }
        }
        if (badge.earned) {
            DeshButton(
                text = stringResource(R.string.col_share),
                onClick = { sharing = true },
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
            )
        } else {
            DeshButton(
                text = stringResource(R.string.col_close),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                style = DeshButtonStyle.Neutral,
            )
        }
    }
}

@Composable
private fun RowScope.Fact(value: String, label: String) {
    val colors = DeshTheme.colors
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .background(colors.surface, FactShape)
            .padding(vertical = 10.dp, horizontal = 4.dp)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = DeshTheme.typography.titleSmall, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            label,
            style = DeshTheme.typography.bodySmall,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
