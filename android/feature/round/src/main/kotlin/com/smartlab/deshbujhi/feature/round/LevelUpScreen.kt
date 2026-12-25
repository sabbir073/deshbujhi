package com.smartlab.deshbujhi.feature.round

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.FittingText
import com.smartlab.deshbujhi.core.designsystem.component.LandscapeScene
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.Medal
import com.smartlab.deshbujhi.core.designsystem.component.ScenePage
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.Badge

/** The celebration of a level passed for the first time: the new name, the badge and the rewards. */
@Composable
internal fun LevelUpContent(
    state: ResultUiState.Ready,
    continueLabel: String,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val result = state.result
    val colors = DeshTheme.colors
    val title = state.levelCommentTitle.orEmpty()

    Box(modifier) {
        ScenePage(
            sheetTop = 560.dp,
            maxShare = SCENE_SHARE,
            scene = {
                LandscapeScene(
                    level = result.levelNumber,
                    sunX = 206f,
                    sunAbove = 130f,
                    sunRadius = 112f,
                    landmarkX = 84f,
                    palmX = 384f,
                )
                // A day of remembrance gets the news without the party.
                val pose = if (state.calm) MascotPose.Default else MascotPose.Trophy
                Mascot(pose, 220.dp, Modifier.align(Alignment.BottomCenter).padding(bottom = 60.dp))
                if (!state.calm) Confetti(Modifier.fillMaxSize())
            },
            header = {
                Column(
                    Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        stringResource(R.string.levelup_done, localDigits(result.levelNumber)),
                        style = DeshTheme.typography.titleMedium,
                        color = colors.gold,
                    )
                    FittingText(
                        title.ifBlank { stringResource(R.string.levelup_fallback_title) },
                        DeshTheme.typography.hero,
                        Color.White,
                        Modifier.semantics { heading() },
                        textAlign = TextAlign.Center,
                    )
                }
            },
            footer = { DeshButton(continueLabel, onContinue, Modifier.fillMaxWidth()) },
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // A replay that beat no best brings no points, and a tile of zero is no reward.
                if (result.xpAwarded > 0) {
                    RewardTile(
                        DeshIcons.BoltFilled,
                        colors.textBrand,
                        "+" + localDigits(result.xpAwarded),
                        stringResource(R.string.result_xp),
                        Modifier.weight(1f),
                    )
                }
                if (result.coinsAwarded > 0) {
                    RewardTile(
                        DeshIcons.PaidFilled,
                        colors.goldStrong,
                        "+" + localDigits(result.coinsAwarded),
                        stringResource(R.string.result_coins),
                        Modifier.weight(1f),
                    )
                }
                if (state.newOfficeCards > 0) {
                    RewardTile(
                        DeshIcons.StyleFilled,
                        colors.coral,
                        "+" + localDigits(state.newOfficeCards),
                        stringResource(R.string.levelup_office_cards),
                        Modifier.weight(1f),
                    )
                }
            }
            state.newBadges.forEach { NewBadgeRow(it) }
        }
    }
}

/** A badge the round has just earned. */
@Composable
internal fun NewBadgeRow(badge: Badge, modifier: Modifier = Modifier) {
    val english = LocalConfiguration.current.locales[0].language == "en"
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(DeshTheme.colors.surface, Radius.lg)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Medal(badge.icon, badge.color, 48.dp)
        Column {
            Text(stringResource(R.string.levelup_new_badge), style = DeshTheme.typography.bodySmall, color = DeshTheme.colors.textSecondary)
            Text(
                if (english && badge.titleEn.isNotBlank()) badge.titleEn else badge.titleBn,
                style = DeshTheme.typography.titleSmall,
                color = DeshTheme.colors.textPrimary,
            )
        }
    }
}

private const val SCENE_SHARE = 0.64f
