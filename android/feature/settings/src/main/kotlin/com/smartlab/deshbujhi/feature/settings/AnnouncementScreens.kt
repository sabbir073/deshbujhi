package com.smartlab.deshbujhi.feature.settings

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshChip
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.FailedScreen
import com.smartlab.deshbujhi.core.designsystem.component.IconTile
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.MessageScreen
import com.smartlab.deshbujhi.core.designsystem.component.StatePill
import com.smartlab.deshbujhi.core.designsystem.component.StateScreen
import com.smartlab.deshbujhi.core.designsystem.component.Tag
import com.smartlab.deshbujhi.core.designsystem.component.cssGradient
import com.smartlab.deshbujhi.core.designsystem.component.softShadow
import com.smartlab.deshbujhi.core.designsystem.isEnglish
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.Announcement
import com.smartlab.deshbujhi.core.model.AnnouncementAction
import com.smartlab.deshbujhi.core.model.AnnouncementKind
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** The inbox behind the bell on the home screen. */
@Composable
fun AnnouncementsRoute(
    onBack: () -> Unit,
    onOpen: (id: String) -> Unit,
    viewModel: AnnouncementsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        Modifier
            .fillMaxSize()
            .background(DeshTheme.colors.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        DeshTopBar(stringResource(R.string.inbox_title), onBack, stringResource(R.string.settings_back))
        when (val s = state) {
            AnnouncementsUiState.Loading -> LoadingScreen()
            is AnnouncementsUiState.Failed -> FailedScreen(offline = s.offline, onRetry = viewModel::load)
            is AnnouncementsUiState.Ready ->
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
                    Inbox(s, viewModel::filter, onOpen)
                }
        }
    }
}

@Composable
private fun Inbox(state: AnnouncementsUiState.Ready, onFilter: (InboxFilter) -> Unit, onOpen: (String) -> Unit) {
    val english = isEnglish()
    Column(Modifier.fillMaxSize()) {
        // Scrolls sideways when the chips are wider than a narrow phone.
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DeshChip(stringResource(R.string.inbox_filter_all), state.filter == InboxFilter.ALL, { onFilter(InboxFilter.ALL) })
            DeshChip(stringResource(R.string.inbox_filter_events), state.filter == InboxFilter.EVENTS, { onFilter(InboxFilter.EVENTS) })
            DeshChip(stringResource(R.string.inbox_filter_levels), state.filter == InboxFilter.LEVELS, { onFilter(InboxFilter.LEVELS) })
        }
        val shown = state.shown
        if (shown.isEmpty()) {
            StateScreen(
                pose = MascotPose.Sleep,
                title = stringResource(R.string.inbox_empty_title),
                message = stringResource(R.string.inbox_empty_body),
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(shown, key = { it.id }) { message -> InboxRow(message, english, onClick = { onOpen(message.id) }) }
            }
        }
    }
}

@Composable
private fun InboxRow(message: Announcement, english: Boolean, onClick: () -> Unit) {
    val c = DeshTheme.colors
    val look = message.kind.look()
    val unread = stringResource(R.string.inbox_unread)
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // A read message lies flat; only unread ones are raised.
            .then(if (message.read) Modifier else Modifier.softShadow(shape))
            .clip(shape)
            .background(c.surface)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { if (!message.read) stateDescription = unread }
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconTile(look.icon, look.container(), look.tint(), size = 44.dp, corner = 14.dp, iconSize = 24.dp)
        Column(Modifier.weight(1f)) {
            Text(message.title(english), style = DeshTheme.typography.labelLarge, color = c.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(message.summary(english), style = DeshTheme.typography.bodySmall, color = c.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(relativeDay(message), style = DeshTheme.typography.caption, color = c.textTertiary)
        }
        if (!message.read) {
            Box(Modifier.size(10.dp).background(c.primary, CircleShape))
        }
    }
}

@Composable
private fun relativeDay(message: Announcement): String {
    val zone = ZoneId.systemDefault()
    val days = ChronoUnit.DAYS.between(message.publishedAt.atZone(zone).toLocalDate(), LocalDate.now(zone)).toInt()
    return when {
        days <= 0 -> stringResource(R.string.inbox_today)
        days == 1 -> stringResource(R.string.inbox_yesterday)
        else -> stringResource(R.string.inbox_days_ago, localDigits(days))
    }
}

/** One message in full. */
@Composable
fun AnnouncementRoute(
    id: String,
    onBack: () -> Unit,
    onAction: (AnnouncementAction) -> Unit,
    viewModel: AnnouncementsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val english = isEnglish()
    val message = (state as? AnnouncementsUiState.Ready)?.all?.firstOrNull { it.id == id }

    LaunchedEffect(message?.id) { if (message != null) viewModel.opened(id) }

    Column(
        Modifier
            .fillMaxSize()
            .background(DeshTheme.colors.canvas)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        DeshTopBar(stringResource(R.string.inbox_title), onBack, stringResource(R.string.settings_back))
        when (val s = state) {
            AnnouncementsUiState.Loading -> LoadingScreen()
            is AnnouncementsUiState.Failed -> FailedScreen(offline = s.offline, onRetry = viewModel::load)
            is AnnouncementsUiState.Ready ->
                if (message == null) {
                    MessageScreen(
                        title = stringResource(R.string.inbox_gone_title),
                        message = stringResource(R.string.inbox_gone_body),
                        actionLabel = stringResource(R.string.settings_back),
                        onAction = onBack,
                    )
                } else {
                    Detail(message, english, onAction)
                }
        }
    }
}

@Composable
private fun Detail(message: Announcement, english: Boolean, onAction: (AnnouncementAction) -> Unit) {
    val c = DeshTheme.colors
    val look = message.kind.look()
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AnnouncementBanner(message.kind, Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(24.dp)), mascotSize = 160)
            Tag(
                text = stringResource(look.label),
                container = look.container(),
                contentColor = look.tint(),
                iconRes = look.icon,
            )
            Text(message.title(english), style = DeshTheme.typography.headline, color = c.textPrimary)
            Text(fullDate(message), style = DeshTheme.typography.caption, color = c.textTertiary)
            Text(message.body(english), style = DeshTheme.typography.bodyLarge, color = c.textSecondary)
        }
        val action = message.action
        if (action != null) {
            DeshButton(
                stringResource(action.label()),
                onClick = { onAction(action) },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
            )
        }
    }
}

@Composable
private fun fullDate(message: Announcement): String {
    val locale = if (isEnglish()) Locale.ENGLISH else Locale.forLanguageTag("bn")
    val date = message.publishedAt.atZone(ZoneId.systemDefault()).toLocalDate()
    return localDigits(date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale)))
}

internal fun AnnouncementAction.label(): Int = when (this) {
    AnnouncementAction.PLAY -> R.string.inbox_action_play
    AnnouncementAction.EVENT -> R.string.inbox_action_event
    AnnouncementAction.REMINDER -> R.string.inbox_action_reminder
}

/** The icon, colours and name of a kind of message. */
internal class KindLook(
    val icon: Int,
    val label: Int,
    val container: @Composable () -> Color,
    val tint: @Composable () -> Color,
)

internal fun AnnouncementKind.look(): KindLook = when (this) {
    AnnouncementKind.EVENT -> KindLook(DeshIcons.Flag, R.string.inbox_kind_event, { DeshTheme.colors.successSoft }, { DeshTheme.colors.successStrong })
    AnnouncementKind.LEVELS -> KindLook(DeshIcons.MenuBook, R.string.inbox_kind_levels, { DeshTheme.colors.primarySoft }, { DeshTheme.colors.textBrand })
    AnnouncementKind.MAINTENANCE -> KindLook(DeshIcons.Construction, R.string.inbox_kind_maintenance, { DeshTheme.colors.goldSoft }, { DeshTheme.colors.goldStrong })
    AnnouncementKind.NEWS -> KindLook(DeshIcons.Campaign, R.string.inbox_kind_news, { DeshTheme.colors.coralSoft }, { DeshTheme.colors.coral })
}

private val EventDisc = Color(0xFFF42A41)

/** The picture at the top of a message: a gradient in the colours of its kind, with the mascot. */
@Composable
internal fun AnnouncementBanner(kind: AnnouncementKind, modifier: Modifier = Modifier, mascotSize: Int) {
    val (from, to, pose) = when (kind) {
        AnnouncementKind.EVENT -> Triple(Color(0xFF00835F), Color(0xFF003D2C), MascotPose.VictoryDay)
        AnnouncementKind.LEVELS -> Triple(Color(0xFF6A4BFF), Color(0xFF2A1B7A), MascotPose.Book)
        AnnouncementKind.MAINTENANCE -> Triple(Color(0xFFFFC233), Color(0xFFDE9A00), MascotPose.Sleep)
        AnnouncementKind.NEWS -> Triple(Color(0xFFFF8A73), Color(0xFFE2543A), MascotPose.Wave)
    }
    Box(
        modifier.drawBehind { drawRect(cssGradient(size, 155.0, from, to)) },
        contentAlignment = Alignment.BottomCenter,
    ) {
        if (kind == AnnouncementKind.EVENT) {
            Box(Modifier.align(Alignment.Center).offset(x = (-64).dp).size(140.dp).background(EventDisc, CircleShape))
        }
        Mascot(pose, mascotSize.dp, Modifier.offset(y = 8.dp))
    }
}
