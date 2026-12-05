package com.smartlab.deshbujhi.feature.round

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.Avatar
import com.smartlab.deshbujhi.core.designsystem.component.AvatarArt
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.LevelArt
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.MessageScreen
import com.smartlab.deshbujhi.core.designsystem.component.MixedArt
import com.smartlab.deshbujhi.core.designsystem.component.cssGradient
import com.smartlab.deshbujhi.core.designsystem.component.softShadow
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.DuelLevel

/**
 * Choosing whom to challenge to a duel and what about. [rivalId] is the
 * player the screen was opened for, or null to start with the first friend.
 */
@Composable
fun DuelInviteRoute(
    rivalId: String?,
    onClose: () -> Unit,
    onSent: (code: String) -> Unit,
    onAddFriend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = hiltViewModel<DuelInviteViewModel, DuelInviteViewModel.Factory>(
        key = "duel-invite-$rivalId",
        creationCallback = { factory -> factory.create(rivalId) },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sent by viewModel.sent.collectAsStateWithLifecycle()
    LaunchedEffect(sent) { sent?.let(onSent) }

    Column(
        modifier
            .fillMaxSize()
            .background(DeshTheme.colors.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        DeshTopBar(
            title = stringResource(R.string.duel_title),
            onNavigate = onClose,
            navigateLabel = stringResource(R.string.duel_close),
            close = true,
        )
        when (val s = state) {
            DuelInviteUiState.Loading -> LoadingScreen()

            is DuelInviteUiState.Failed -> MessageScreen(
                title = stringResource(if (s.offline) R.string.round_error_offline_title else R.string.duel_problem_other),
                message = stringResource(if (s.offline) R.string.round_error_offline_body else R.string.round_error_body),
                actionLabel = stringResource(R.string.round_retry),
                onAction = viewModel::load,
            )

            DuelInviteUiState.NoRivals -> MessageScreen(
                title = stringResource(R.string.duel_no_rivals_title),
                message = stringResource(R.string.duel_no_rivals_body),
                actionLabel = stringResource(R.string.duel_add_friend),
                onAction = onAddFriend,
            )

            is DuelInviteUiState.Ready -> Invite(
                state = s,
                onChooseRival = viewModel::chooseRival,
                onChooseLevel = viewModel::chooseLevel,
                onSend = viewModel::send,
                onProblemShown = viewModel::problemShown,
            )
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.Invite(
    state: DuelInviteUiState.Ready,
    onChooseRival: (String) -> Unit,
    onChooseLevel: (Int?) -> Unit,
    onSend: () -> Unit,
    onProblemShown: () -> Unit,
) {
    val snackbar = remember { SnackbarHostState() }
    val problem = state.problem?.let {
        stringResource(
            when (it) {
                DuelInviteUiState.Ready.Problem.OFFLINE -> R.string.duel_problem_offline
                DuelInviteUiState.Ready.Problem.NOT_READY -> R.string.duel_problem_not_ready
                DuelInviteUiState.Ready.Problem.OTHER -> R.string.duel_problem_other
            },
        )
    }
    LaunchedEffect(problem) {
        if (problem != null) {
            snackbar.showSnackbar(problem)
            onProblemShown()
        }
    }

    Box(Modifier.weight(1f)) {
        Column(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Hero(Modifier.padding(horizontal = 24.dp))
                SectionTitle(stringResource(R.string.duel_whom))
                Row(
                    modifier = Modifier
                        .selectableGroup()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    state.rivals.forEach { rival ->
                        RivalFace(rival, selected = rival.userId == state.rivalId, onClick = { onChooseRival(rival.userId) })
                    }
                }
                SectionTitle(stringResource(R.string.duel_topic))
                Column(
                    modifier = Modifier.selectableGroup().padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    val levels = state.levels
                    if (levels == null) {
                        Box(Modifier.fillMaxWidth().padding(vertical = 20.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = DeshTheme.colors.primary, modifier = Modifier.size(28.dp))
                        }
                    } else {
                        // The newest level first: it is what the two are learning now.
                        levels.asReversed().forEach { level ->
                            TopicRow(
                                title = level.title(),
                                body = stringResource(R.string.duel_level, localDigits(level.number)),
                                selected = state.levelNumber == level.number,
                                onClick = { onChooseLevel(level.number) },
                                art = { LevelArt(level.number, 44.dp, Modifier.clip(Radius.full)) },
                            )
                        }
                        TopicRow(
                            title = stringResource(R.string.duel_mixed),
                            body = stringResource(R.string.duel_mixed_body),
                            selected = state.levelNumber == null,
                            onClick = { onChooseLevel(null) },
                            art = { MixedArt(44.dp, Modifier.clip(Radius.full)) },
                        )
                    }
                }
            }
            DeshButton(
                text = stringResource(R.string.duel_send),
                onClick = onSend,
                modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 10.dp, bottom = 16.dp),
                enabled = state.canSend,
            )
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun Hero(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(HeroShape)
            .drawBehind { drawRect(cssGradient(size, HERO_GRADIENT_DEGREES, HeroFrom, HeroTo)) }
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(64.dp).background(Color.White.copy(alpha = HERO_DISC_ALPHA), Radius.full),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(DeshIcons.Swords), null, tint = Color.White, modifier = Modifier.size(36.dp))
        }
        Text(
            stringResource(R.string.duel_hero_title),
            style = DeshTheme.typography.headline,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            stringResource(R.string.duel_hero_body),
            style = DeshTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = HERO_BODY_ALPHA),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = DeshTheme.typography.titleSmall,
        color = DeshTheme.colors.textPrimary,
        modifier = Modifier.padding(horizontal = 24.dp).semantics { heading() },
    )
}

@Composable
private fun RivalFace(rival: DuelRival, selected: Boolean, onClick: () -> Unit) {
    val colors = DeshTheme.colors
    Column(
        modifier = Modifier
            .widthIn(max = 72.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Avatar(
            art = AvatarArt.of(rival.avatar, seed = rival.userId),
            size = 56.dp,
            modifier = if (selected) Modifier.border(3.dp, colors.primary, Radius.full) else Modifier,
        )
        Text(
            rival.name,
            style = DeshTheme.typography.labelMedium,
            color = if (selected) colors.textBrand else colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TopicRow(title: String, body: String, selected: Boolean, onClick: () -> Unit, art: @Composable () -> Unit) {
    val colors = DeshTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (selected) Modifier.softShadow(TopicShape) else Modifier)
            .clip(TopicShape)
            .background(if (selected) colors.primarySoft else colors.surface)
            .border(if (selected) 2.dp else 1.5.dp, if (selected) colors.primary else colors.border, TopicShape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        art()
        Column(Modifier.weight(1f)) {
            Text(title, style = DeshTheme.typography.labelLarge, color = colors.textPrimary)
            Text(body, style = DeshTheme.typography.caption, color = colors.textSecondary)
        }
    }
}

@Composable
private fun DuelLevel.title(): String =
    if (LocalConfiguration.current.locales[0].language == "en" && titleEn.isNotBlank()) titleEn else titleBn

private val HeroShape = RoundedCornerShape(28.dp)
private val TopicShape = RoundedCornerShape(20.dp)
private val HeroFrom = Color(0xFFFF8A7A)
private val HeroTo = Color(0xFFC42036)

private const val HERO_GRADIENT_DEGREES = 153.69
private const val HERO_DISC_ALPHA = 0.2f
private const val HERO_BODY_ALPHA = 0.9f
