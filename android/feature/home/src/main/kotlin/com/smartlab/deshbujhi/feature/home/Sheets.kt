package com.smartlab.deshbujhi.feature.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.DeshBottomSheet
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonSize
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshProgressBar
import com.smartlab.deshbujhi.core.designsystem.component.IconTile
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.TopicArt
import com.smartlab.deshbujhi.core.designsystem.component.softShadow
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.Level

private const val SECONDS_PER_MINUTE = 60
private const val LOCKED_ART_ALPHA = 0.45f

/** Asks before a round starts, because the timer cannot be paused once it runs. */
@Composable
internal fun StartRoundSheet(level: Level, round: Int, onStart: () -> Unit, onDismiss: () -> Unit) {
    DeshBottomSheet(onDismiss) {
        Mascot(MascotPose.Timer, 110.dp)
        Text(
            stringResource(R.string.home_start_title, localDigits(round)),
            style = DeshTheme.typography.headline,
            color = DeshTheme.colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            RuleRow(
                DeshIcons.TimerFilled,
                stringResource(R.string.home_start_rule_time, localDigits(level.timeLimitSeconds / SECONDS_PER_MINUTE)),
            )
            RuleRow(
                DeshIcons.Quiz,
                stringResource(
                    R.string.home_start_rule_pass,
                    localDigits(level.questionsPerRound),
                    localDigits(level.passMark),
                ),
            )
            RuleRow(DeshIcons.Edit, stringResource(R.string.home_start_rule_change))
        }
        DeshButton(stringResource(R.string.home_start_confirm), onStart, Modifier.fillMaxWidth())
        DeshButton(
            text = stringResource(R.string.home_start_later),
            onClick = onDismiss,
            modifier = Modifier.width(160.dp),
            style = DeshButtonStyle.Ghost,
            size = DeshButtonSize.Medium,
        )
    }
}

@Composable
private fun RuleRow(@DrawableRes iconRes: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        IconTile(
            iconRes = iconRes,
            container = DeshTheme.colors.primarySoft,
            tint = DeshTheme.colors.textBrand,
            size = 36.dp,
            corner = 10.dp,
            iconSize = 20.dp,
        )
        Text(text, style = DeshTheme.typography.bodyLarge, color = DeshTheme.colors.textPrimary)
    }
}

/** Explains what opens the next level and how far the player is. */
@Composable
internal fun NextLevelSheet(level: Level, onDismiss: () -> Unit) {
    val colors = DeshTheme.colors
    val total = level.rounds.size
    DeshBottomSheet(onDismiss) {
        Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
            TopicArt(level.number + 1, 104.dp, Modifier.alpha(if (level.passed) 1f else LOCKED_ART_ALPHA))
            if (!level.passed) {
                Box(
                    Modifier
                        .size(44.dp)
                        .softShadow(Radius.full, raised = true)
                        .background(colors.surface, Radius.full),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(DeshIcons.LockFilled),
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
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

@Composable
internal fun ResetLevelSheet(levelNumber: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val colors = DeshTheme.colors
    DeshBottomSheet(onDismiss) {
        Mascot(MascotPose.Think, 110.dp)
        Text(
            stringResource(R.string.home_reset_title, localDigits(levelNumber)),
            style = DeshTheme.typography.headline,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(R.string.home_reset_body),
            style = DeshTheme.typography.bodyLarge,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        DeshButton(
            text = stringResource(R.string.home_reset_confirm),
            onClick = onConfirm,
            modifier = Modifier.fillMaxWidth(),
            style = DeshButtonStyle.Danger,
        )
        DeshButton(
            text = stringResource(R.string.home_cancel),
            onClick = onDismiss,
            modifier = Modifier.width(160.dp),
            style = DeshButtonStyle.Ghost,
            size = DeshButtonSize.Medium,
        )
    }
}
