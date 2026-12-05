package com.smartlab.deshbujhi.feature.home

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.component.DeshBottomSheet
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonSize
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshDialog
import com.smartlab.deshbujhi.core.designsystem.component.IconTile
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.Level

/**
 * Shown when a passed round is tapped: play that round again with new questions,
 * or start the whole level over.
 */
@Composable
internal fun ReplayOrResetSheet(
    level: Level,
    round: Int,
    onReplay: () -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DeshTheme.colors
    var resetChosen by rememberSaveable { mutableStateOf(false) }

    DeshBottomSheet(onDismiss, horizontalAlignment = Alignment.Start) {
        Text(
            stringResource(R.string.home_replay_title),
            style = DeshTheme.typography.headline,
            color = colors.textPrimary,
        )
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            ChoiceCard(
                iconRes = DeshIcons.Replay,
                iconContainer = colors.surface,
                iconTint = colors.primary,
                title = stringResource(R.string.home_replay_round, localDigits(round)),
                body = stringResource(R.string.home_replay_round_body, localDigits(level.questionsPerRound)),
                selected = !resetChosen,
                onSelect = { resetChosen = false },
            )
            ChoiceCard(
                iconRes = DeshIcons.RestartAlt,
                iconContainer = colors.coralSoft,
                iconTint = colors.coral,
                title = stringResource(R.string.home_replay_reset),
                body = stringResource(
                    R.string.home_replay_reset_body,
                    localDigits(level.totalQuestions),
                    localDigits(level.rounds.size),
                ),
                selected = resetChosen,
                onSelect = { resetChosen = true },
            )
        }
        DeshButton(
            text = stringResource(R.string.home_replay_start),
            onClick = { if (resetChosen) onReset() else onReplay() },
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        )
    }
}

@Composable
private fun ChoiceCard(
    @DrawableRes iconRes: Int,
    iconContainer: Color,
    iconTint: Color,
    title: String,
    body: String,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    val colors = DeshTheme.colors
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) colors.primarySoft else colors.surface)
            .border(if (selected) 2.dp else 1.5.dp, if (selected) colors.primary else colors.border, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        IconTile(iconRes, iconContainer, iconTint)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = DeshTheme.typography.titleSmall, color = colors.textPrimary)
            Text(body, style = DeshTheme.typography.bodySmall, color = colors.textSecondary)
        }
        RadioMark(selected)
    }
}

@Composable
private fun RadioMark(selected: Boolean) {
    val colors = DeshTheme.colors
    Box(
        modifier = Modifier
            .size(22.dp)
            .border(2.dp, if (selected) colors.primary else colors.borderStrong, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Box(Modifier.size(12.dp).background(colors.primary, CircleShape))
    }
}

/** Asks before a level is reset, and says plainly what the player keeps. */
@Composable
internal fun ResetLevelDialog(level: Level, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val colors = DeshTheme.colors
    DeshDialog(onDismiss) {
        Box(Modifier.size(72.dp).background(colors.coralSoft, CircleShape), contentAlignment = Alignment.Center) {
            Icon(painterResource(DeshIcons.RestartAlt), null, tint = colors.coral, modifier = Modifier.size(38.dp))
        }
        Text(
            stringResource(R.string.home_reset_title, localDigits(level.number)),
            style = DeshTheme.typography.headline,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(R.string.home_reset_body, localDigits(level.totalQuestions)),
            style = DeshTheme.typography.bodyLarge,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.successSoft, RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            KeptRow(stringResource(R.string.home_reset_keeps_badge))
            KeptRow(stringResource(R.string.home_reset_keeps_comment))
            KeptRow(stringResource(R.string.home_reset_keeps_xp))
        }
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

@Composable
private fun KeptRow(text: String) {
    val colors = DeshTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(painterResource(DeshIcons.CheckCircleFilled), null, tint = colors.success, modifier = Modifier.size(18.dp))
        Text(text, style = DeshTheme.typography.bodyMedium, color = colors.textPrimary)
    }
}

private val Level.totalQuestions: Int get() = questionsPerRound * rounds.size
