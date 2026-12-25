package com.smartlab.deshbujhi.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshIconButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.FailedScreen
import com.smartlab.deshbujhi.core.designsystem.component.FittingText
import com.smartlab.deshbujhi.core.designsystem.component.IconTile
import com.smartlab.deshbujhi.core.designsystem.component.LandscapeScene
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.RowChevron
import com.smartlab.deshbujhi.core.designsystem.component.ScenePage
import com.smartlab.deshbujhi.core.designsystem.component.SurfaceCard
import com.smartlab.deshbujhi.core.designsystem.localClockTime
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.onGold
import com.smartlab.deshbujhi.core.designsystem.scene.ScenePalette
import com.smartlab.deshbujhi.core.designsystem.scene.scenePalette
import com.smartlab.deshbujhi.core.designsystem.share.ShareSheet
import com.smartlab.deshbujhi.core.designsystem.share.Shareable
import com.smartlab.deshbujhi.core.model.ReminderSettings
import com.smartlab.deshbujhi.core.model.StreakCalendar
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters

/** What a day shows on the calendar. */
private enum class DayMark { None, Played, Shielded }

private fun StreakCalendar.markOf(day: LocalDate): DayMark = when (day) {
    in played -> DayMark.Played
    in shielded -> DayMark.Shielded
    else -> DayMark.None
}

/** The first day of the streak that is running now. A day saved by a shield keeps the streak whole. */
private fun StreakCalendar.runStart(): LocalDate {
    var day = if (markOf(today) == DayMark.None) today.minusDays(1) else today
    while (markOf(day) != DayMark.None) day = day.minusDays(1)
    return day.plusDays(1)
}

/** The player's streak: how long it is, the days of this month, the shields and the reminder. */
@Composable
fun StreakRoute(
    onBack: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenReminder: () -> Unit,
    /** Leads to the next round. */
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StreakViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }

    when (val s = state) {
        is StreakUiState.Ready -> StreakPage(s.calendar, s.reminder, onBack, onOpenShop, onOpenReminder, onPlay, modifier)
        else -> Column(modifier.fillMaxSize().background(DeshTheme.colors.canvas).safeDrawingPadding()) {
            DeshTopBar(stringResource(R.string.streak_title), onBack, stringResource(R.string.streak_back))
            if (s is StreakUiState.Failed) FailedScreen(offline = s.offline, onRetry = viewModel::load) else LoadingScreen()
        }
    }
}

@Composable
private fun StreakPage(
    calendar: StreakCalendar,
    reminder: ReminderSettings,
    onBack: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenReminder: () -> Unit,
    onPlay: () -> Unit,
    modifier: Modifier,
) {
    val playedToday = calendar.today in calendar.played
    var sharing by rememberSaveable { mutableStateOf(false) }
    if (sharing) {
        ShareSheet(
            Shareable.Made(Shareable.Kind.STREAK),
            stringResource(R.string.streak_share_text, localDigits(calendar.streakCurrent)),
            onDismiss = { sharing = false },
        )
    }
    // There is nothing to show off before the first day.
    val onShare = { sharing = true }.takeIf { calendar.streakCurrent > 0 }
    ScenePage(
        sheetTop = 316.dp,
        modifier = modifier,
        scene = {
            LandscapeScene(
                level = null,
                palette = scenePalette(ScenePalette.Late),
                sunX = 300f,
                sunAbove = 146f,
                sunRadius = 80f,
                palmX = null,
                ground = 28f,
                pose = if (playedToday) MascotPose.Cheer else MascotPose.Wave,
                poseSize = 100.dp,
            )
        },
        header = { StreakHeader(calendar, playedToday, onShare, onBack) },
        footer = {
            DeshButton(
                stringResource(if (playedToday) R.string.streak_play_more else R.string.streak_play),
                onPlay,
                Modifier.fillMaxWidth(),
            )
        },
    ) {
        Month(calendar)
        LinkRow(
            iconRes = DeshIcons.ShieldFilled,
            iconTint = DeshTheme.colors.goldStrong,
            title = stringResource(R.string.streak_shields, localDigits(calendar.shields)),
            body = stringResource(if (calendar.shields > 0) R.string.streak_shields_body else R.string.streak_shields_none),
            onClick = onOpenShop,
        )
        LinkRow(
            iconRes = DeshIcons.Schedule,
            iconTint = DeshTheme.colors.textBrand,
            title = stringResource(R.string.streak_reminder),
            body = if (reminder.enabled) {
                stringResource(R.string.streak_reminder_at, localClockTime(reminder.minuteOfDay, short = true))
            } else {
                stringResource(R.string.streak_reminder_off)
            },
            onClick = onOpenReminder,
        )
    }
}

@Composable
private fun StreakHeader(calendar: StreakCalendar, playedToday: Boolean, onShare: (() -> Unit)?, onBack: () -> Unit) {
    Column {
        DeshTopBar("", onBack, stringResource(R.string.streak_back), contentColor = Color.White) {
            if (onShare != null) {
                DeshIconButton(DeshIcons.Share, stringResource(R.string.streak_share), onShare, container = Color.Transparent, tint = Color.White)
            }
        }
        Column(Modifier.padding(horizontal = 24.dp).semantics(mergeDescendants = true) { heading() }) {
            FittingText(
                stringResource(R.string.streak_days, localDigits(calendar.streakCurrent)),
                style = DeshTheme.typography.hero,
                color = Color.White,
                maxLines = 1,
            )
            Text(
                stringResource(
                    when {
                        calendar.streakCurrent == 0 -> R.string.streak_start
                        playedToday -> R.string.streak_running
                        else -> R.string.streak_play_today
                    },
                ),
                style = DeshTheme.typography.titleSmall,
                color = Color.White,
            )
            Text(
                stringResource(R.string.streak_best, localDigits(calendar.streakBest)),
                style = DeshTheme.typography.bodyLarge,
                color = Color.White,
            )
        }
    }
}

/** The month of today with Saturday first. The days of the running streak are gold. */
@Composable
private fun Month(calendar: StreakCalendar) {
    val colors = DeshTheme.colors
    val locale = LocalConfiguration.current.locales[0]
    val month = calendar.month
    val runStart = calendar.runStart()
    val firstOfMonth = month.atDay(1)
    val firstShown = firstOfMonth.with(TemporalAdjusters.previousOrSame(DayOfWeek.SATURDAY))
    val lastOfMonth = month.atEndOfMonth()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(
                R.string.streak_month,
                month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale),
                localDigits(month.year),
            ),
            style = DeshTheme.typography.titleMedium,
            color = colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Row(Modifier.fillMaxWidth().clearAndSetSemantics {}) {
            stringArrayResource(R.array.streak_weekdays).forEach { name ->
                Text(
                    name,
                    style = DeshTheme.typography.caption,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        generateSequence(firstShown) { it.plusWeeks(1) }.takeWhile { it <= lastOfMonth }.forEach { saturday ->
            Row(Modifier.fillMaxWidth()) {
                repeat(DAYS_IN_WEEK) { index ->
                    val day = saturday.plusDays(index.toLong())
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        if (day in firstOfMonth..lastOfMonth) MonthDay(calendar, day, inRun = day >= runStart)
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthDay(calendar: StreakCalendar, day: LocalDate, inRun: Boolean) {
    val colors = DeshTheme.colors
    val mark = calendar.markOf(day)
    val today = day == calendar.today
    val (fill, ink) = when {
        mark == DayMark.Shielded -> colors.primary to colors.textOnPrimary
        mark == DayMark.Played && inRun -> colors.gold to colors.onGold
        mark == DayMark.Played -> colors.surfaceMuted to colors.textPrimary
        day > calendar.today -> Color.Transparent to colors.textSecondary
        else -> Color.Transparent to colors.textPrimary
    }
    val number = localDigits(day.dayOfMonth)
    val said = when {
        mark == DayMark.Played -> stringResource(R.string.streak_day_played, number)
        mark == DayMark.Shielded -> stringResource(R.string.streak_day_shielded, number)
        today -> stringResource(R.string.streak_day_today, number)
        else -> stringResource(R.string.streak_day_empty, number)
    }
    Box(
        modifier = Modifier
            .size(40.dp)
            .background(fill, Radius.full)
            .then(if (today) Modifier.border(3.dp, colors.primary, Radius.full) else Modifier)
            .clearAndSetSemantics { contentDescription = said },
        contentAlignment = Alignment.Center,
    ) {
        Text(number, style = DeshTheme.typography.labelMedium, color = ink)
        if (mark == DayMark.Shielded) {
            Icon(
                painterResource(DeshIcons.ShieldFilled),
                contentDescription = null,
                tint = colors.gold,
                modifier = Modifier.align(Alignment.BottomEnd).size(16.dp),
            )
        }
    }
}

@Composable
private fun LinkRow(iconRes: Int, iconTint: Color, title: String, body: String, onClick: () -> Unit) {
    val colors = DeshTheme.colors
    SurfaceCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTile(iconRes, tint = iconTint)
            Column(Modifier.weight(1f)) {
                Text(title, style = DeshTheme.typography.titleSmall, color = colors.textPrimary)
                Text(body, style = DeshTheme.typography.bodySmall, color = colors.textSecondary)
            }
            RowChevron()
        }
    }
}

private const val DAYS_IN_WEEK = 7
