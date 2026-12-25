package com.smartlab.deshbujhi.feature.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.BannerScene
import com.smartlab.deshbujhi.core.designsystem.component.DeshBottomSheet
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshProgressBar
import com.smartlab.deshbujhi.core.designsystem.component.FittingText
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.Level

private const val SECONDS_PER_MINUTE = 60

/** Asks before a round starts, because the timer cannot be paused once it runs. */
@Composable
internal fun StartRoundSheet(level: Level, round: Int, onStart: () -> Unit, onDismiss: () -> Unit) {
    val colors = DeshTheme.colors
    DeshBottomSheet(onDismiss, horizontalAlignment = Alignment.Start) {
        Column {
            Text(
                stringResource(R.string.home_start_title, localDigits(round)),
                style = DeshTheme.typography.display,
                color = colors.textPrimary,
            )
            Text(
                stringResource(R.string.home_start_level, local(level.titleBn, level.titleEn), localDigits(level.number)),
                style = DeshTheme.typography.bodyLarge,
                color = colors.textSecondary,
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RuleTile(DeshIcons.Quiz, localDigits(level.questionsPerRound), stringResource(R.string.home_start_questions))
            RuleTile(
                DeshIcons.TimerFilled,
                stringResource(R.string.home_start_minutes, localDigits(level.timeLimitSeconds / SECONDS_PER_MINUTE)),
                stringResource(R.string.home_start_time),
            )
            RuleTile(
                DeshIcons.Check,
                stringResource(R.string.home_start_right, localDigits(level.passMark)),
                stringResource(R.string.home_start_to_pass),
            )
        }
        Text(stringResource(R.string.home_start_note), style = DeshTheme.typography.bodyMedium, color = colors.textSecondary)
        Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            DeshButton(stringResource(R.string.home_start_confirm), onStart, Modifier.fillMaxWidth())
            DeshButton(stringResource(R.string.home_start_later), onDismiss, Modifier.fillMaxWidth(), style = DeshButtonStyle.Neutral)
        }
    }
}

@Composable
private fun RowScope.RuleTile(@DrawableRes iconRes: Int, value: String, label: String) {
    Column(
        modifier = Modifier
            .weight(1f)
            .background(DeshTheme.colors.surface, Radius.lg)
            .padding(horizontal = 6.dp, vertical = 12.dp)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(painterResource(iconRes), null, tint = DeshTheme.colors.textBrand, modifier = Modifier.size(24.dp))
        FittingText(value, DeshTheme.typography.titleLarge, DeshTheme.colors.textPrimary, maxLines = 1, minSize = 16.sp)
        Text(
            label,
            style = DeshTheme.typography.bodySmall,
            color = DeshTheme.colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Explains what opens the next level and how far the player is. */
@Composable
internal fun NextLevelSheet(level: Level, onDismiss: () -> Unit) {
    val colors = DeshTheme.colors
    val total = level.rounds.size
    DeshBottomSheet(onDismiss) {
        BannerScene(Modifier.fillMaxWidth().height(170.dp).clip(Radius.xl), level = level.number + 1)
        Text(stringResource(R.string.home_next_level), style = DeshTheme.typography.headline, color = colors.textPrimary)
        Text(
            text = if (level.passed) {
                stringResource(R.string.home_next_level_open_body)
            } else {
                stringResource(
                    R.string.home_next_level_body,
                    localDigits(level.number),
                    localDigits(total),
                    localDigits(total - level.passedRounds),
                )
            },
            style = DeshTheme.typography.bodyLarge,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DeshProgressBar(
                fraction = level.passedRounds.toFloat() / total.coerceAtLeast(1),
                modifier = Modifier.width(220.dp),
                height = 10.dp,
            )
            Text(
                localDigits("${level.passedRounds}/$total"),
                style = DeshTheme.typography.labelMedium,
                color = colors.textSecondary,
            )
        }
        DeshButton(stringResource(R.string.home_ok), onDismiss, Modifier.fillMaxWidth())
    }
}
