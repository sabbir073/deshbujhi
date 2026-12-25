package com.smartlab.deshbujhi.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.AvatarArt
import com.smartlab.deshbujhi.core.designsystem.component.ButtonPair
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonSize
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshChip
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.FailedScreen
import com.smartlab.deshbujhi.core.designsystem.component.IconTile
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.PlayerAvatar
import com.smartlab.deshbujhi.core.designsystem.component.StatePill
import com.smartlab.deshbujhi.core.designsystem.component.StateScreen
import com.smartlab.deshbujhi.core.designsystem.isEnglish
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.AppLink
import com.smartlab.deshbujhi.core.model.Notice
import com.smartlab.deshbujhi.core.model.NoticeGroup
import com.smartlab.deshbujhi.core.model.NoticeKind
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** The page behind the bell: requests, duels, classes and the news of the team together. */
@Composable
fun InboxRoute(
    onBack: () -> Unit,
    onOpenMessage: (id: String) -> Unit,
    /** Opens a player, a duel or a class. */
    onOpenPlace: (AppLink) -> Unit,
    viewModel: InboxViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.load()
        onPauseOrDispose { viewModel.hidden() }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(DeshTheme.colors.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        DeshTopBar(stringResource(R.string.inbox_title), onBack, stringResource(R.string.settings_back))
        when (val s = state) {
            InboxUiState.Loading -> LoadingScreen()
            is InboxUiState.Failed -> FailedScreen(offline = s.offline, onRetry = viewModel::load)
            is InboxUiState.Ready ->
                if (s.all.isEmpty()) {
                    StateScreen(
                        pose = MascotPose.Sleep,
                        title = stringResource(R.string.inbox_empty_title),
                        message = stringResource(R.string.inbox_empty_body),
                        pill = StatePill(DeshIcons.Notifications, stringResource(R.string.inbox_empty_pill)),
                        actionLabel = stringResource(R.string.inbox_empty_action),
                        onAction = onBack,
                    )
                } else {
                    InboxList(s, viewModel, onOpenMessage, onOpenPlace)
                }
        }
    }
}

@Composable
private fun InboxList(
    state: InboxUiState.Ready,
    viewModel: InboxViewModel,
    onOpenMessage: (String) -> Unit,
    onOpenPlace: (AppLink) -> Unit,
) {
    val english = isEnglish()
    Column(Modifier.fillMaxSize()) {
        // Scrolls sideways when the chips are wider than a narrow phone.
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            InboxFilter.entries.forEach { filter ->
                DeshChip(stringResource(filter.label()), state.filter == filter, { viewModel.filter(filter) })
            }
        }
        state.problem?.let { problem ->
            Text(
                stringResource(
                    when (problem) {
                        InboxProblem.OFFLINE -> R.string.inbox_problem_offline
                        InboxProblem.LIST_FULL -> R.string.inbox_problem_full
                        InboxProblem.OTHER -> R.string.inbox_problem_other
                    },
                ),
                style = DeshTheme.typography.bodyMedium,
                color = DeshTheme.colors.dangerStrong,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp),
            )
        }
        val shown = state.shown
        if (shown.isEmpty()) {
            StateScreen(
                pose = MascotPose.Sleep,
                title = stringResource(R.string.inbox_empty_title),
                message = stringResource(R.string.inbox_empty_body),
            )
            return@Column
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(shown, key = { it.key }) { item ->
                when (item) {
                    is InboxItem.Message -> {
                        val message = item.announcement
                        val look = message.kind.look()
                        InboxCard(
                            title = message.title(english),
                            body = message.summary(english),
                            at = message.publishedAt,
                            new = state.isNew(item),
                            onClick = { onOpenMessage(message.id) },
                            picture = { IconTile(look.icon, look.container(), look.tint(), size = 44.dp, corner = 14.dp, iconSize = 24.dp) },
                        )
                    }
                    is InboxItem.Told -> NoticeCard(item.notice, state, english, viewModel, onOpenPlace)
                }
            }
        }
    }
}

/** What a player or a teacher did, with its buttons while it waits for an answer. */
@Composable
private fun NoticeCard(
    notice: Notice,
    state: InboxUiState.Ready,
    english: Boolean,
    viewModel: InboxViewModel,
    onOpenPlace: (AppLink) -> Unit,
) {
    val target = notice.target
    val enabled = notice.id !in state.busy
    val answer = state.answers[notice.id]
    val buttons: (@Composable () -> Unit)? = when {
        answer != null || !notice.actionable || target == null -> null
        notice.kind == NoticeKind.FRIEND_REQUEST -> {
            {
                AnswerPair(
                    no = R.string.inbox_remove,
                    onNo = { viewModel.removeFriend(notice) },
                    onYes = { viewModel.acceptFriend(notice) },
                    enabled = enabled,
                )
            }
        }
        notice.kind == NoticeKind.DUEL_INVITE && target is AppLink.Duel -> {
            {
                AnswerPair(
                    no = R.string.inbox_decline,
                    onNo = { viewModel.declineDuel(notice) },
                    // The duel itself says yes to the server and shows how it goes on.
                    onYes = { onOpenPlace(target.copy(accept = true)) },
                    enabled = enabled,
                )
            }
        }
        else -> null
    }
    InboxCard(
        title = notice.title(english),
        body = if (answer != null) stringResource(answer.label()) else notice.body(english),
        at = notice.createdAt,
        new = state.isNew(InboxItem.Told(notice)),
        onClick = target?.let { { onOpenPlace(it) } },
        picture = {
            val actor = notice.actor
            if (actor != null) {
                val profile = AppLink.playerId(actor.userId)?.let(AppLink::Player)
                PlayerAvatar(
                    AvatarArt.of(actor.avatar, actor.userId),
                    44.dp,
                    actor.frame,
                    if (profile == null) {
                        Modifier
                    } else {
                        Modifier
                            .clip(CircleShape)
                            .clickable(onClickLabel = stringResource(R.string.inbox_open_profile)) { onOpenPlace(profile) }
                    },
                )
            } else {
                val (icon, container, tint) = notice.kind.group.look()
                IconTile(icon, container, tint, size = 44.dp, corner = 14.dp, iconSize = 24.dp)
            }
        },
        buttons = buttons,
    )
}

@Composable
private fun AnswerPair(no: Int, onNo: () -> Unit, onYes: () -> Unit, enabled: Boolean) = ButtonPair { half ->
    // The card has the colour of the button, so a line shows where the button is.
    val outlined = half.border(1.5.dp, DeshTheme.colors.borderStrong, Radius.full)
    DeshButton(stringResource(no), onNo, outlined, DeshButtonStyle.Neutral, DeshButtonSize.Medium, enabled)
    DeshButton(stringResource(R.string.inbox_accept), onYes, half, DeshButtonStyle.Success, DeshButtonSize.Medium, enabled)
}

@Composable
private fun InboxCard(
    title: String,
    body: String,
    at: Instant,
    new: Boolean,
    onClick: (() -> Unit)?,
    picture: @Composable () -> Unit,
    buttons: (@Composable () -> Unit)? = null,
) {
    val c = DeshTheme.colors
    val unread = stringResource(R.string.inbox_unread)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(c.surface)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .semantics { if (new) stateDescription = unread }
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            picture()
            Column(Modifier.weight(1f)) {
                Text(title, style = DeshTheme.typography.titleSmall, color = c.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (body.isNotBlank()) {
                    Text(body, style = DeshTheme.typography.bodySmall, color = c.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Text(relativeDay(at), style = DeshTheme.typography.bodySmall, color = c.textSecondary)
            }
            if (new) Box(Modifier.size(10.dp).background(c.primary, CircleShape))
        }
        buttons?.invoke()
    }
}

@Composable
private fun relativeDay(at: Instant): String {
    val zone = ZoneId.systemDefault()
    val days = ChronoUnit.DAYS.between(at.atZone(zone).toLocalDate(), LocalDate.now(zone)).toInt()
    return when {
        days <= 0 -> stringResource(R.string.inbox_today)
        days == 1 -> stringResource(R.string.inbox_yesterday)
        else -> stringResource(R.string.inbox_days_ago, localDigits(days))
    }
}

private fun InboxFilter.label(): Int = when (this) {
    InboxFilter.ALL -> R.string.inbox_filter_all
    InboxFilter.PLAYERS -> R.string.inbox_filter_players
    InboxFilter.CLASSES -> R.string.inbox_filter_classes
    InboxFilter.EVENTS -> R.string.inbox_filter_events
    InboxFilter.LEVELS -> R.string.inbox_filter_levels
}

private fun InboxAnswer.label(): Int = when (this) {
    InboxAnswer.ACCEPTED -> R.string.inbox_answer_accepted
    InboxAnswer.REMOVED -> R.string.inbox_answer_removed
    InboxAnswer.DECLINED -> R.string.inbox_answer_declined
}

/** The icon of a notice without a player, its ground and its colour. */
@Composable
private fun NoticeGroup.look(): Triple<Int, Color, Color> {
    val c = DeshTheme.colors
    return when (this) {
        NoticeGroup.FRIENDS -> Triple(DeshIcons.PersonAdd, c.primarySoft, c.textBrand)
        NoticeGroup.DUELS -> Triple(DeshIcons.Swords, c.coralSoft, c.coral)
        NoticeGroup.CLASSES -> Triple(DeshIcons.School, c.successSoft, c.successStrong)
        NoticeGroup.NEWS -> Triple(DeshIcons.Campaign, c.coralSoft, c.coral)
    }
}
