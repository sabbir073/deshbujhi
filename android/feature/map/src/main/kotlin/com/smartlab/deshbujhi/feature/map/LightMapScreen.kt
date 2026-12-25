package com.smartlab.deshbujhi.feature.map

import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.DeshBottomSheet
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshIconButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshProgressBar
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.FailedScreen
import com.smartlab.deshbujhi.core.designsystem.component.FittingText
import com.smartlab.deshbujhi.core.designsystem.component.LightStatusBarIcons
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.isEnglish
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.localGrouped
import com.smartlab.deshbujhi.core.designsystem.localPercent
import com.smartlab.deshbujhi.core.designsystem.share.ShareSheet
import com.smartlab.deshbujhi.core.designsystem.share.Shareable
import com.smartlab.deshbujhi.core.model.LightState
import com.smartlab.deshbujhi.core.model.MapDay
import java.text.Collator
import kotlinx.coroutines.delay

/**
 * The map of light. [added] is the light of the round the player comes from, or 0. With
 * [choosing] it opens on the choice of a district and closes when that is made.
 */
@Composable
fun LightMapRoute(
    onClose: () -> Unit,
    onPlay: () -> Unit,
    onOpenEvent: () -> Unit,
    added: Int = 0,
    choosing: Boolean = false,
    /** Goes on to what the player was about to do when the light of their round came in between. */
    onGoOn: () -> Unit = onClose,
) {
    val viewModel = hiltViewModel<LightMapViewModel, LightMapViewModel.Factory>(
        creationCallback = { factory -> factory.create(added, choosing) },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    LightStatusBarIcons()
    Box(Modifier.fillMaxSize().drawBehind { drawNight() }) {
        when (val s = state) {
            MapUiState.Loading -> LoadingScreen()
            is MapUiState.Failed -> FailedScreen(
                offline = s.offline,
                onRetry = viewModel::load,
                secondaryLabel = stringResource(R.string.map_back),
                onSecondary = onGoOn,
                edgeToEdge = true,
            )
            is MapUiState.Ready -> LightMapScreen(
                state = s,
                onBack = {
                    when {
                        viewModel.stopChoosing() -> Unit
                        s.pane == MapPane.Look && s.selectedId != null -> viewModel.select(null)
                        else -> onClose()
                    }
                },
                onSelect = viewModel::select,
                onChoose = viewModel::startChoosing,
                onConfirm = viewModel::confirmDistrict,
                onArrived = { viewModel.arrived(onNothingMore = onGoOn) },
                onPlay = onPlay,
                onOpenEvent = onOpenEvent,
                onProblemShown = viewModel::problemShown,
            )
        }
    }
}

@Composable
private fun LightMapScreen(
    state: MapUiState.Ready,
    onBack: () -> Unit,
    onSelect: (Int?) -> Unit,
    onChoose: () -> Unit,
    onConfirm: () -> Unit,
    onArrived: () -> Unit,
    onPlay: () -> Unit,
    onOpenEvent: () -> Unit,
    onProblemShown: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var sharing by rememberSaveable { mutableStateOf(false) }
    var listing by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val problem = state.problem?.let {
        stringResource(if (it == MapProblem.OFFLINE) R.string.map_problem_offline else R.string.map_problem_failed)
    }
    LaunchedEffect(problem) {
        if (problem != null) {
            snackbar.showSnackbar(problem)
            onProblemShown()
        }
    }
    val pane = state.pane
    // Other districts open on the map and while choosing; the light of a round has the screen to itself.
    val canPick = pane == MapPane.Look || pane == MapPane.Choose

    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Column(Modifier.fillMaxSize()) {
            DeshTopBar(
                title = title(state),
                onNavigate = onBack,
                navigateLabel = stringResource(R.string.map_back),
                close = pane == MapPane.Arrive || pane == MapPane.Celebrate,
                contentColor = Color.White,
            ) {
                if (canPick) {
                    BarButton(DeshIcons.Search, stringResource(R.string.map_list)) { listing = true }
                }
                if (pane == MapPane.Look) {
                    BarButton(DeshIcons.Share, stringResource(R.string.map_share)) { sharing = true }
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                LightMapPicture(
                    shapes = state.shapes,
                    map = state.map,
                    look = lookOf(state),
                    description = stringResource(R.string.map_description),
                    onTap = { if (canPick) onSelect(it?.id) },
                    modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
                )
                if (pane == MapPane.Look && state.selected == null) {
                    Text(
                        note(state),
                        style = DeshTheme.typography.labelMedium,
                        color = FullLight,
                        textAlign = TextAlign.End,
                        modifier = Modifier.align(Alignment.TopEnd).padding(end = 24.dp).fillMaxWidth(NOTE_WIDTH),
                    )
                }
            }
            if (pane == MapPane.Look && state.map.day == null) Legend()
            Panel { PanelContent(state, onChoose) }
            DeshButton(
                text = buttonText(state),
                onClick = {
                    when (pane) {
                        MapPane.Choose -> onConfirm()
                        MapPane.Arrive -> onArrived()
                        MapPane.Celebrate -> sharing = true
                        MapPane.Look -> when {
                            state.selected != null && state.selected != state.mine -> sharing = true
                            state.map.day != null -> onOpenEvent()
                            else -> onPlay()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 16.dp),
                style = DeshButtonStyle.Gold,
                enabled = pane != MapPane.Choose || (state.selected != null && state.selected != state.mine && !state.saving),
            )
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 88.dp))
    }

    if (sharing) {
        ShareSheet(Shareable.Made(Shareable.Kind.MAP), shareText(state), onDismiss = { sharing = false })
    }
    if (listing) {
        DistrictList(
            state = state,
            onPick = {
                listing = false
                onSelect(it)
            },
            onDismiss = { listing = false },
        )
    }
}

@Composable
private fun BarButton(iconRes: Int, label: String, onClick: () -> Unit) =
    DeshIconButton(iconRes, label, onClick, container = Color.Transparent, tint = Color.White)

@Composable
private fun title(state: MapUiState.Ready): String = when (state.pane) {
    MapPane.Look -> stringResource(R.string.map_title)
    MapPane.Arrive -> stringResource(R.string.map_arrived_title)
    MapPane.Celebrate -> stringResource(R.string.map_full_title, state.mine?.name().orEmpty())
    MapPane.Choose -> stringResource(if (state.mine == null) R.string.map_choose_title else R.string.map_change_title)
}

/** The line in the corner: when the map is from, or the national day it is dressed for. */
@Composable
private fun note(state: MapUiState.Ready): String {
    val savedAt = state.map.savedAtEpochMillis
    val day = state.map.day
    return when {
        savedAt != null -> stringResource(
            R.string.map_saved_at,
            localDigits(DateUtils.getRelativeTimeSpanString(savedAt, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString()),
        )
        day != null -> stringResource(R.string.map_day_note, day.title())
        else -> stringResource(R.string.map_since_start)
    }
}

@Composable
private fun MapDay.title(): String = if (isEnglish() && titleEn.isNotBlank()) titleEn else titleBn

@Composable
private fun buttonText(state: MapUiState.Ready): String {
    val selected = state.selected
    val other = selected?.takeIf { it != state.mine }
    return when (state.pane) {
        MapPane.Arrive -> stringResource(R.string.map_go_on)
        MapPane.Celebrate -> stringResource(R.string.map_tell_everyone)
        MapPane.Choose -> when {
            other == null -> stringResource(R.string.map_choose_tap)
            state.mine == null -> stringResource(R.string.map_choose_confirm, other.nameIn())
            else -> stringResource(R.string.map_change_confirm, other.nameIn())
        }
        MapPane.Look -> when {
            other != null -> stringResource(R.string.map_tell_friend, other.nameOf())
            state.map.day != null -> stringResource(R.string.map_play_day)
            state.map.justStarted -> stringResource(R.string.map_play_first)
            else -> stringResource(R.string.map_play)
        }
    }
}

@Composable
private fun shareText(state: MapUiState.Ready): String {
    val mine = state.mine
    val other = state.selected?.takeIf { it != mine }
    return when {
        other != null -> stringResource(R.string.map_share_friend, other.nameIn())
        state.pane == MapPane.Celebrate && mine != null -> stringResource(R.string.map_share_full, mine.name())
        mine != null -> stringResource(R.string.map_share_mine, mine.nameIn(), localGrouped(state.map.myTotal))
        else -> stringResource(R.string.map_share_all)
    }
}

/** Which districts stand out, and how the light of a round arrives. */
@Composable
private fun lookOf(state: MapUiState.Ready): MapLook {
    val mine = state.mine
    val selected = state.selected?.takeIf { it != mine }
    val rings = remember(state.pane) { Animatable(0f) }
    val blend = remember(state.pane) { Animatable(0f) }
    LaunchedEffect(state.pane) {
        if (state.pane != MapPane.Arrive && state.pane != MapPane.Celebrate) return@LaunchedEffect
        delay(ARRIVE_PAUSE)
        rings.animateTo(1f, tween(RINGS_MILLIS, easing = LinearOutSlowInEasing))
        blend.animateTo(1f, tween(BLEND_MILLIS))
    }
    return when (state.pane) {
        MapPane.Look -> MapLook(
            marked = selected ?: mine,
            faint = mine.takeIf { selected != null },
            tag = selected?.let { MapTag(it.name(), it, gold = false) },
            litToday = state.map.day != null,
        )
        MapPane.Choose -> MapLook(
            plain = mine == null,
            marked = selected,
            faint = mine,
            tag = selected?.let { MapTag(it.name(), it, gold = true) },
        )
        MapPane.Arrive -> {
            val now = state.map.mine?.state
            val before = remember(now) { now?.before(state.added) }
            MapLook(
                marked = mine,
                tag = mine?.let { MapTag(stringResource(R.string.map_added, localDigits(state.added)), it, gold = true) },
                rings = { rings.value },
                markedState = {
                    if (now == null || before == null) now
                    else now.copy(progress = before.progress + (now.progress - before.progress) * blend.value)
                },
            )
        }
        MapPane.Celebrate -> {
            val players = state.map.mine?.state?.players
            MapLook(
                marked = mine,
                tag = if (mine != null && players != null) {
                    MapTag(stringResource(R.string.map_full_players, localDigits(players)), mine, gold = true)
                } else {
                    null
                },
                rings = { rings.value },
            )
        }
    }
}

// ---- Panel ------------------------------------------------------------------

@Composable
private fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(Radius.xl)
            .background(PanelColor)
            .heightIn(min = 140.dp)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

private const val ONE_PERCENT = 0.01f

@Composable
private fun ColumnScope.PanelContent(state: MapUiState.Ready, onChoose: () -> Unit) {
    val mine = state.mine
    val light = state.map.mine?.state
    val other = state.selected?.takeIf { it != mine }
    when (state.pane) {
        MapPane.Choose -> ChoosePanel(state, other)

        MapPane.Arrive -> if (mine != null && light != null) {
            if (light.lights == 0 && light.progress < ONE_PERCENT) {
                // "0 %" would say that the answers changed nothing.
                PanelTitle(stringResource(R.string.map_first_days_title, mine.nameOf()))
                PanelLine(stringResource(R.string.map_first_days_body), Color.White)
                PanelLine(stringResource(R.string.map_my_light, localGrouped(state.map.myTotal)))
            } else {
                PanelTitle(stringResource(R.string.map_arrived_now, mine.name(), light.standing()))
                LightBar(light)
                PanelLine(stringResource(R.string.map_arrived_rest, localPercent(1f - light.progress)), Color.White)
            }
            light.total?.let { PanelLine(stringResource(R.string.map_total_light, localGrouped(it))) }
        }

        MapPane.Celebrate -> if (light != null && mine != null) {
            PanelTitle(stringResource(R.string.map_next_light))
            LightBar(light)
            PanelLine(stringResource(R.string.map_next_light_body, mine.nameOf()), Color.White)
            PanelLine(stringResource(R.string.map_next_light_hint))
        }

        MapPane.Look -> when {
            other != null -> DistrictPanel(other, state.map.districts[other.id]?.state)
            state.map.day != null -> DayPanel(state)
            mine == null || light == null -> PanelLine(stringResource(R.string.map_no_district), Color.White)
            state.map.justStarted -> {
                PanelTitle(stringResource(R.string.map_first_days_title, mine.nameOf()))
                PanelLine(stringResource(R.string.map_first_days_body))
                if (state.map.myTotal > 0) PanelLine(stringResource(R.string.map_my_light, localGrouped(state.map.myTotal)), Color.White, strong = true)
                PanelLine(stringResource(R.string.map_first_days_call), FullLight, strong = true)
                if (state.map.savedAtEpochMillis == null) ChangeDistrict(onChoose)
            }
            else -> {
                TitleAndValue(mine.name(), light.standing())
                LightBar(light)
                PanelLine(stringResource(R.string.map_my_light, localGrouped(state.map.myTotal)))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PanelLine(
                        stringResource(R.string.map_fully_lit, localDigits(state.map.fullyLit)),
                        Color.White,
                        strong = true,
                        modifier = Modifier.weight(1f),
                    )
                    if (state.map.savedAtEpochMillis == null) ChangeDistrict(onChoose)
                }
            }
        }
    }
}

/** The way to another district. The text is small, but the place to touch is not. */
@Composable
private fun ChangeDistrict(onClick: () -> Unit) {
    Box(
        Modifier.clip(Radius.full).clickable(role = Role.Button, onClick = onClick).heightIn(min = 40.dp).padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(stringResource(R.string.map_change_title), style = DeshTheme.typography.labelMedium, color = FullLight)
    }
}

@Composable
private fun ChoosePanel(state: MapUiState.Ready, chosen: DistrictShape?) {
    val mine = state.mine
    val move = state.move
    if (mine == null) {
        PanelTitle(chosen?.name() ?: stringResource(R.string.map_choose_hint_title))
        PanelLine(stringResource(R.string.map_choose_body))
        return
    }
    PanelTitle(stringResource(R.string.map_change_moves, localGrouped(state.map.myTotal)))
    if (chosen == null || move == null) {
        PanelLine(stringResource(if (chosen == null) R.string.map_change_hint else R.string.map_change_counting))
        return
    }
    val before = move.fromBefore
    val after = move.fromAfter
    if (before != null && after != null) MoveRow(mine.name(), before, after, PalePurple)
    MoveRow(chosen.name(), move.toBefore, move.toAfter, FullLight)
}

@Composable
private fun MoveRow(name: String, before: LightState, after: LightState, color: Color) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(name, style = DeshTheme.typography.labelLarge, color = Color.White, modifier = Modifier.weight(1f))
        Text(
            stringResource(R.string.map_from_to, before.percent(), after.percent()),
            style = DeshTheme.typography.labelLarge,
            color = color,
        )
    }
}

/** A district the player tapped. Its numbers are left out while they would tell about a single player. */
@Composable
private fun DistrictPanel(district: DistrictShape, light: LightState?) {
    if (light == null) return
    TitleAndValue(district.name(), light.standing())
    LightBar(light)
    val total = light.total
    val players = light.players
    if (total == null || players == null) {
        PanelLine(stringResource(R.string.map_few_players, district.nameIn()))
        return
    }
    Row(Modifier.fillMaxWidth()) {
        Count(localDigits(light.lights), stringResource(R.string.map_count_lights), Modifier.weight(1f))
        Count(localGrouped(total), stringResource(R.string.map_count_answers), Modifier.weight(1f))
        Count(localGrouped(players.toLong()), stringResource(R.string.map_count_players), Modifier.weight(1f))
    }
}

@Composable
private fun Count(value: String, label: String, modifier: Modifier) {
    Column(modifier.semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
        FittingText(value, DeshTheme.typography.titleMedium, Color.White, maxLines = 1, minSize = 13.sp)
        FittingText(label, DeshTheme.typography.bodySmall, PalePurple, maxLines = 1, minSize = 11.sp)
    }
}

/** A national day counts the districts that gave light since midnight. */
@Composable
private fun DayPanel(state: MapUiState.Ready) {
    val waiting = state.shapes.filter { state.map.districts[it.id]?.litToday != true }
    val lit = state.shapes.size - waiting.size
    PanelTitle(stringResource(R.string.map_day_count, localDigits(lit)))
    DeshProgressBar(lit.toFloat() / state.shapes.size, Modifier.fillMaxWidth(), height = 12.dp, track = Track, color = FullLight)
    PanelLine(
        when {
            waiting.isEmpty() -> stringResource(R.string.map_day_all)
            waiting.size <= NAMED_DISTRICTS -> stringResource(R.string.map_day_waiting, waiting.map { it.name() }.joinToString(", "))
            else -> stringResource(R.string.map_day_left, localDigits(waiting.size))
        },
        Color.White,
    )
    PanelLine(stringResource(R.string.map_day_hint))
}

@Composable
private fun TitleAndValue(title: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PanelTitle(title, Modifier.weight(1f))
        Text(value, style = DeshTheme.typography.titleMedium, color = FullLight, maxLines = 1)
    }
}

@Composable
private fun PanelTitle(text: String, modifier: Modifier = Modifier) =
    FittingText(text, DeshTheme.typography.titleLarge, Color.White, modifier.semantics { heading() }, maxLines = 1, minSize = 16.sp)

@Composable
private fun PanelLine(text: String, color: Color = PalePurple, strong: Boolean = false, modifier: Modifier = Modifier) {
    val style: TextStyle = if (strong) DeshTheme.typography.labelMedium else DeshTheme.typography.bodyMedium
    Text(text, style = style, color = color, modifier = modifier)
}

@Composable
private fun LightBar(light: LightState) = DeshProgressBar(
    // The first light of a large district is a hair wide, so a little is always shown.
    fraction = if (light.progress > 0f) light.progress.coerceAtLeast(LEAST_BAR) else 0f,
    modifier = Modifier.fillMaxWidth(),
    height = 12.dp,
    track = Track,
    color = FullLight,
)

/** What the colours mean, from little light to all of it. */
@Composable
private fun Legend() {
    Row(
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 10.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(stringResource(R.string.map_legend_little), style = DeshTheme.typography.caption, color = PalePurple)
        LightStops.forEach { (_, color) ->
            Box(Modifier.size(width = 23.dp, height = 12.dp).background(Track, Radius.full).padding(1.dp).background(color, Radius.full))
        }
        Text(stringResource(R.string.map_legend_full), style = DeshTheme.typography.caption, color = PalePurple)
    }
}

/** All districts by name, for a small one that is hard to hit and for TalkBack. */
@Composable
private fun DistrictList(state: MapUiState.Ready, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val english = isEnglish()
    val locale = LocalConfiguration.current.locales[0]
    val sorted = remember(state.shapes, locale) {
        val collator = Collator.getInstance(locale)
        state.shapes.sortedWith { a, b -> if (english) collator.compare(a.nameEn, b.nameEn) else collator.compare(a.nameBn, b.nameBn) }
    }
    DeshBottomSheet(onDismiss) {
        Text(
            stringResource(R.string.map_list),
            style = DeshTheme.typography.titleMedium,
            color = DeshTheme.colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 460.dp)) {
            items(sorted, key = DistrictShape::id) { district ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button) { onPick(district.id) }
                        .heightIn(min = 48.dp)
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        district.name(),
                        style = if (district == state.mine) DeshTheme.typography.titleSmall else DeshTheme.typography.bodyLarge,
                        color = DeshTheme.colors.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    state.map.districts[district.id]?.state?.let {
                        Text(it.standing(), style = DeshTheme.typography.labelMedium, color = DeshTheme.colors.textSecondary)
                    }
                }
            }
        }
    }
}

/** The night the map lies in: two soft rings and a few stars. */
private fun DrawScope.drawNight() {
    val unit = size.width / DESIGN_WIDTH
    drawRect(Night)
    drawCircle(NightOuter, 330f * unit, Offset(206f * unit, 380f * unit))
    drawCircle(NightInner, 215f * unit, Offset(206f * unit, 380f * unit))
    Stars.forEach { drawCircle(StarColor, 2.2f * unit, it * unit) }
}

private val Night = Color(0xFF100A3A)
private val NightOuter = Color(0xFF150D49)
private val NightInner = Color(0xFF1B1259)
private val PanelColor = Color(0xFF1B1354)
private val Track = Color(0xFF3D2B96)
private val PalePurple = Color(0xFFB8AEEA)
private val StarColor = Color(0xFFFFF0C4)
private val Stars = listOf(Offset(30f, 110f), Offset(300f, 120f), Offset(380f, 150f), Offset(350f, 330f), Offset(388f, 470f), Offset(24f, 560f))
private const val DESIGN_WIDTH = 412f
private const val NOTE_WIDTH = 0.5f
private const val LEAST_BAR = 0.02f
private const val NAMED_DISTRICTS = 3
private const val ARRIVE_PAUSE = 350L
private const val RINGS_MILLIS = 600
private const val BLEND_MILLIS = 900
