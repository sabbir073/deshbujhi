package com.smartlab.deshbujhi.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.MessageScreen
import com.smartlab.deshbujhi.core.designsystem.component.softShadow
import com.smartlab.deshbujhi.core.designsystem.localClockTime
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.ReminderSettings
import com.smartlab.deshbujhi.core.model.StreakCalendar
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val HeroShape = RoundedCornerShape(28.dp)
private val WeekShape = RoundedCornerShape(18.dp)
private val CardShape = RoundedCornerShape(20.dp)
private val DayShape = RoundedCornerShape(10.dp)
private val RowIconShape = RoundedCornerShape(14.dp)
private val HeroTop = Color(0xFFFF8A5B)
private val HeroBottom = Color(0xFFE0453A)

/** What a day shows on the week strip and the calendar. */
private enum class DayMark { NONE, PLAYED, SHIELDED }

private fun StreakCalendar.markOf(day: LocalDate): DayMark = when (day) {
    in played -> DayMark.PLAYED
    in shielded -> DayMark.SHIELDED
    else -> DayMark.NONE
}

/** The streak screen: the run of days, this week, the month, the shields and the reminder. */
@Composable
fun StreakRoute(
    onBack: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenReminder: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StreakViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }

    Column(modifier.fillMaxSize().background(DeshTheme.colors.canvas).safeDrawingPadding()) {
        DeshTopBar(stringResource(R.string.streak_title), onBack, stringResource(R.string.streak_back))
        when (val s = state) {
            StreakUiState.Loading -> LoadingScreen()
            is StreakUiState.Failed -> MessageScreen(
                title = stringResource(if (s.offline) R.string.home_offline_title else R.string.home_error_title),
                message = stringResource(if (s.offline) R.string.home_offline_body else R.string.home_error_body),
                actionLabel = stringResource(R.string.home_retry),
                onAction = viewModel::load,
            )
            is StreakUiState.Ready -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                StreakHero(s.calendar)
                MonthCard(s.calendar)
                ShieldRow(s.calendar.shields, onOpenShop)
                ReminderRow(s.reminder, onOpenReminder)
            }
        }
    }
}

@Composable
private fun StreakHero(calendar: StreakCalendar) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HeroShape)
            .drawBehind { drawRect(heroBrush(size)) }
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Column(
            modifier = Modifier.semantics(mergeDescendants = true) { heading() },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    painterResource(DeshIcons.LocalFireDepartmentFilled),
                    contentDescription = null,
                    tint = DeshTheme.colors.gold,
                    modifier = Modifier.size(56.dp),
                )
                Text(localDigits(calendar.streakCurrent), style = DeshTheme.typography.display, color = Color.White)
            }
            Text(
                stringResource(
                    when {
                        calendar.streakCurrent == 0 -> R.string.streak_start
                        calendar.today in calendar.played -> R.string.streak_running
                        else -> R.string.streak_play_today
                    },
                ),
                style = DeshTheme.typography.titleMedium,
                color = Color.White,
            )
            Text(
                stringResource(R.string.streak_best, localDigits(calendar.streakBest)),
                style = DeshTheme.typography.bodySmall,
                color = Color.White.copy(alpha = BEST_ALPHA),
            )
        }
        WeekStrip(calendar)
    }
}

/** The week of today, from Saturday to Friday. */
@Composable
private fun WeekStrip(calendar: StreakCalendar) {
    val saturday = calendar.today.with(TemporalAdjusters.previousOrSame(DayOfWeek.SATURDAY))
    val names = stringArrayResource(R.array.streak_weekdays)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = WEEK_ALPHA), WeekShape)
            .padding(10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        repeat(DAYS_IN_WEEK) { index ->
            val mark = calendar.markOf(saturday.plusDays(index.toLong()))
            val name = names[index]
            val said = when (mark) {
                DayMark.PLAYED -> stringResource(R.string.streak_day_played, name)
                DayMark.SHIELDED -> stringResource(R.string.streak_day_shielded, name)
                DayMark.NONE -> stringResource(R.string.streak_day_empty, name)
            }
            Column(
                modifier = Modifier.clearAndSetSemantics { contentDescription = said },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                WeekDot(mark)
                Text(name, style = DeshTheme.typography.caption, color = Color.White)
            }
        }
    }
}

@Composable
private fun WeekDot(mark: DayMark) {
    val colors = DeshTheme.colors
    val fill = when (mark) {
        DayMark.PLAYED -> colors.gold
        DayMark.SHIELDED -> colors.info
        DayMark.NONE -> Color.White.copy(alpha = EMPTY_DOT_ALPHA)
    }
    Box(Modifier.size(32.dp).background(fill, Radius.full), contentAlignment = Alignment.Center) {
        when (mark) {
            DayMark.PLAYED -> Icon(painterResource(DeshIcons.Check), null, tint = GoldInk, modifier = Modifier.size(18.dp))
            DayMark.SHIELDED ->
                Icon(painterResource(DeshIcons.ShieldFilled), null, tint = Color.White, modifier = Modifier.size(16.dp))
            DayMark.NONE -> Unit
        }
    }
}

@Composable
private fun MonthCard(calendar: StreakCalendar) {
    val colors = DeshTheme.colors
    val locale = LocalConfiguration.current.locales[0]
    val monthName = calendar.month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .softShadow(CardShape)
            .clip(CardShape)
            .background(colors.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            stringResource(R.string.streak_month, monthName, localDigits(calendar.month.year)),
            style = DeshTheme.typography.titleSmall,
            color = colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..calendar.month.lengthOfMonth()).chunked(DAYS_IN_WEEK).forEach { week ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    week.forEach { dayOfMonth -> MonthDay(calendar, calendar.month.atDay(dayOfMonth)) }
                }
            }
        }
    }
}

@Composable
private fun MonthDay(calendar: StreakCalendar, day: LocalDate) {
    val colors = DeshTheme.colors
    val mark = calendar.markOf(day)
    val today = day == calendar.today
    val (fill, ink) = when (mark) {
        DayMark.PLAYED -> colors.coralSoft to colors.coral
        DayMark.SHIELDED -> colors.infoSoft to colors.info
        // Today waits in the streak's colour until a round is played.
        DayMark.NONE -> Color.Transparent to if (today) colors.coral else colors.textTertiary
    }
    val number = localDigits(day.dayOfMonth)
    val said = when {
        mark == DayMark.PLAYED -> stringResource(R.string.streak_day_played, number)
        mark == DayMark.SHIELDED -> stringResource(R.string.streak_day_shielded, number)
        today -> stringResource(R.string.streak_day_today, number)
        else -> stringResource(R.string.streak_day_empty, number)
    }
    Box(
        modifier = Modifier
            .size(width = 38.dp, height = 34.dp)
            .background(fill, DayShape)
            .then(if (today) Modifier.border(2.dp, colors.coral, DayShape) else Modifier)
            .clearAndSetSemantics { contentDescription = said },
        contentAlignment = Alignment.Center,
    ) {
        Text(number, style = DeshTheme.typography.labelMedium, color = ink)
    }
}

@Composable
private fun ShieldRow(shields: Int, onOpenShop: () -> Unit) {
    val colors = DeshTheme.colors
    InfoRow(
        icon = DeshIcons.ShieldFilled,
        iconSize = 28,
        iconTint = colors.info,
        iconFill = colors.infoSoft,
        title = stringResource(R.string.streak_shields, localDigits(shields)),
        body = stringResource(if (shields > 0) R.string.streak_shields_body else R.string.streak_shields_none),
        onClick = onOpenShop,
        clickLabel = stringResource(R.string.streak_buy_shields),
    ) {
        Icon(painterResource(DeshIcons.Add), null, tint = colors.primary, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun ReminderRow(reminder: ReminderSettings, onOpenReminder: () -> Unit) {
    val colors = DeshTheme.colors
    InfoRow(
        icon = DeshIcons.Notifications,
        iconSize = 26,
        iconTint = colors.primary,
        iconFill = colors.primarySoft,
        title = stringResource(R.string.streak_reminder),
        body = if (reminder.enabled) {
            stringResource(R.string.streak_reminder_at, localClockTime(reminder.minuteOfDay, short = true))
        } else {
            stringResource(R.string.streak_reminder_off)
        },
        onClick = onOpenReminder,
        clickLabel = stringResource(R.string.streak_change_reminder),
    ) {
        Icon(painterResource(DeshIcons.ChevronRight), null, tint = colors.textTertiary, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun InfoRow(
    icon: Int,
    iconSize: Int,
    iconTint: Color,
    iconFill: Color,
    title: String,
    body: String,
    onClick: () -> Unit,
    clickLabel: String,
    trailing: @Composable () -> Unit,
) {
    val colors = DeshTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .softShadow(CardShape)
            .clip(CardShape)
            .background(colors.surface)
            .clickable(onClickLabel = clickLabel, role = Role.Button, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(48.dp).background(iconFill, RowIconShape), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), null, tint = iconTint, modifier = Modifier.size(iconSize.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = DeshTheme.typography.titleSmall, color = colors.textPrimary)
            Text(
                body,
                style = DeshTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        trailing()
    }
}

/** The orange gradient of the hero, turned 148 degrees as a CSS gradient of the design would be. */
private fun heroBrush(size: Size): Brush {
    val angle = Math.toRadians(HERO_GRADIENT_DEGREES)
    val across = sin(angle).toFloat()
    val down = -cos(angle).toFloat()
    val half = (abs(size.width * across) + abs(size.height * down)) / 2
    val centre = Offset(size.width / 2, size.height / 2)
    return Brush.linearGradient(
        HERO_GRADIENT_START to HeroTop,
        HERO_GRADIENT_END to HeroBottom,
        start = Offset(centre.x - across * half, centre.y - down * half),
        end = Offset(centre.x + across * half, centre.y + down * half),
    )
}

/** The dark ink the design uses on gold, in both themes. */
private val GoldInk = Color(0xFF1B1640)

private const val DAYS_IN_WEEK = 7
private const val BEST_ALPHA = 0.85f
private const val WEEK_ALPHA = 0.15f
private const val EMPTY_DOT_ALPHA = 0.25f
private const val HERO_GRADIENT_DEGREES = 147.9
private const val HERO_GRADIENT_START = 0.143f
private const val HERO_GRADIENT_END = 0.857f
