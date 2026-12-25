package com.smartlab.deshbujhi.feature.home

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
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
import com.smartlab.deshbujhi.core.designsystem.component.DeshListRow
import com.smartlab.deshbujhi.core.designsystem.component.DeshSwitch
import com.smartlab.deshbujhi.core.designsystem.component.DeshTextField
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.FailedScreen
import com.smartlab.deshbujhi.core.designsystem.component.FittingText
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.RowChevron
import com.smartlab.deshbujhi.core.designsystem.component.SHEET_OVERLAP
import com.smartlab.deshbujhi.core.designsystem.component.ScenePage
import com.smartlab.deshbujhi.core.designsystem.component.placeName
import com.smartlab.deshbujhi.core.designsystem.component.spoken
import com.smartlab.deshbujhi.core.designsystem.component.words
import com.smartlab.deshbujhi.core.designsystem.isEnglish
import com.smartlab.deshbujhi.core.designsystem.localClockTime
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.onGold
import com.smartlab.deshbujhi.core.designsystem.scene.LocalLiveSky
import com.smartlab.deshbujhi.core.designsystem.scene.SCENE_WIDTH
import com.smartlab.deshbujhi.core.designsystem.scene.SceneCanvas
import com.smartlab.deshbujhi.core.designsystem.scene.SkyLook
import com.smartlab.deshbujhi.core.designsystem.scene.drawLiveLandscape
import com.smartlab.deshbujhi.core.designsystem.scene.rememberLandmark
import com.smartlab.deshbujhi.core.designsystem.scene.rememberSkyClock
import com.smartlab.deshbujhi.core.designsystem.scene.sceneHeight
import com.smartlab.deshbujhi.core.model.DayTime
import com.smartlab.deshbujhi.core.model.District
import com.smartlab.deshbujhi.core.model.LiveSky
import com.smartlab.deshbujhi.core.model.Season
import com.smartlab.deshbujhi.core.model.SkyMoment
import com.smartlab.deshbujhi.core.model.SkyPlaceSource
import com.smartlab.deshbujhi.core.model.SunDay
import com.smartlab.deshbujhi.core.model.WeatherKind
import java.text.Collator
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

// ---- Chip -------------------------------------------------------------------

/**
 * The weather at the edge of the sky, as a sign and the degrees: its name would not fit beside the
 * line of the level in every language. Screen readers hear the name. It opens the sheet of the sky.
 */
@Composable
internal fun SkyChip(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val sky = LocalLiveSky.current
    // Switched off by the team: there is nothing to look at or to choose.
    if (!sky.on && sky.wanted) return
    val weather = sky.weather
    val text = when {
        !sky.on -> stringResource(R.string.home_sky)
        weather != null -> degrees(weather.temperature)
        else -> sky.moment.time.words()
    }
    val spoken = if (sky.on) sky.spoken() else text
    Box(
        modifier = modifier
            .height(48.dp)
            .clickable(interactionSource = null, indication = null, onClick = onOpen)
            .clearAndSetSemantics {
                contentDescription = spoken
                role = Role.Button
                onClick {
                    onOpen()
                    true
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .background(ChipColor, Radius.full)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (sky.on && weather == null && sky.offline) {
                Icon(painterResource(DeshIcons.WifiOff), contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
            if (weather != null) {
                WeatherGlyph(weather.kind, night = sky.moment.time == DayTime.NIGHT, Color.White, Modifier.size(18.dp))
            }
            Text(text, style = DeshTheme.typography.labelMedium, color = Color.White, maxLines = 1, softWrap = false)
        }
    }
}

private val ChipColor = Color(0xB814103A)

@Composable
private fun degrees(temperature: Int) = localDigits("$temperature°")

// ---- Sheet ------------------------------------------------------------------

/** What the sky shows and why: the weather, the sun, the season, and the two choices of the player. */
@Composable
internal fun SkySheet(onOpenPlace: () -> Unit, onSetOn: (Boolean) -> Unit, onDismiss: () -> Unit) {
    val sky = LocalLiveSky.current
    val colors = DeshTheme.colors
    val weather = sky.weather
    DeshBottomSheet(onDismiss, horizontalAlignment = Alignment.Start) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        !sky.on -> stringResource(R.string.home_sky)
                        weather != null -> "${weather.kind.words()}, ${degrees(weather.temperature)}"
                        else -> sky.moment.time.words()
                    },
                    style = DeshTheme.typography.display,
                    color = colors.textPrimary,
                    modifier = Modifier.semantics { heading() },
                )
                if (sky.on) {
                    Text(
                        "${sky.placeName()}, ${localClockTime(minuteOfDay(Instant.ofEpochMilli(sky.nowEpochMillis)))}",
                        style = DeshTheme.typography.bodyLarge,
                        color = colors.textSecondary,
                    )
                }
            }
            DeshIconButton(DeshIcons.Close, stringResource(R.string.home_sky_close), onDismiss, container = Color.Transparent)
        }
        if (sky.on) SunCard(sky)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DeshListRow(
                iconRes = DeshIcons.LocationOn,
                title = stringResource(R.string.home_sky_place),
                subtitle = stringResource(
                    when (sky.source) {
                        SkyPlaceSource.PHONE -> R.string.home_sky_place_phone
                        SkyPlaceSource.PICKED -> R.string.home_sky_place_picked
                        SkyPlaceSource.PROFILE -> R.string.home_sky_place_profile
                        SkyPlaceSource.NONE -> R.string.home_sky_place_none
                    },
                ),
                modifier = Modifier.clip(Radius.xl).background(colors.surface),
                onClick = onOpenPlace,
            ) { RowChevron() }
            DeshListRow(
                iconRes = DeshIcons.Visibility,
                title = stringResource(R.string.home_sky_real),
                subtitle = stringResource(R.string.home_sky_real_body),
                modifier = Modifier.clip(Radius.xl).background(colors.surface),
                onClick = { onSetOn(!sky.wanted) },
            ) { DeshSwitch(sky.wanted, onCheckedChange = null) }
        }
        val note = when {
            weather != null -> stringResource(
                R.string.home_sky_credit,
                localClockTime(minuteOfDay(Instant.ofEpochMilli(weather.fetchedAtEpochMillis))),
            )
            sky.on && sky.offline -> stringResource(R.string.home_sky_offline)
            else -> null
        }
        if (note != null) {
            Text(
                note,
                style = DeshTheme.typography.bodySmall,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        DeshButton(stringResource(R.string.home_sky_ok), onDismiss, Modifier.fillMaxWidth(), style = DeshButtonStyle.Neutral)
    }
}

@Composable
private fun SunCard(sky: LiveSky) {
    val sun = sky.sun ?: return
    Row(Modifier.fillMaxWidth().background(DeshTheme.colors.surface, Radius.xl).padding(vertical = 10.dp, horizontal = 8.dp)) {
        // Near the poles there are days without a sunrise and a sunset.
        when (sun.day) {
            SunDay.RISES_AND_SETS -> {
                SunFact(clock(sun.sunrise), stringResource(R.string.home_sky_sunrise))
                SunFact(clock(sun.sunset), stringResource(R.string.home_sky_sunset))
            }
            SunDay.STAYS_UP -> SunFact(stringResource(R.string.home_sky_sun_stays_up), stringResource(R.string.home_sky_sun))
            SunDay.STAYS_DOWN -> SunFact(stringResource(R.string.home_sky_sun_stays_down), stringResource(R.string.home_sky_sun))
        }
        sky.moment.season?.let { SunFact(it.words(), stringResource(R.string.home_sky_season)) }
    }
}

@Composable
private fun RowScope.SunFact(value: String, label: String) {
    Column(
        Modifier.weight(1f).semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FittingText(value, DeshTheme.typography.titleMedium, DeshTheme.colors.textPrimary, maxLines = 1, minSize = 13.sp)
        Text(label, style = DeshTheme.typography.bodySmall, color = DeshTheme.colors.textSecondary, maxLines = 1)
    }
}

/** The time on the clock of the phone, without the part of the day: the label already tells it. */
@Composable
private fun clock(time: Instant): String {
    val minutes = minuteOfDay(time)
    val hour = (minutes / 60 % 12).let { if (it == 0) 12 else it }
    return localDigits(String.format(Locale.ROOT, "%d:%02d", hour, minutes % 60))
}

private fun minuteOfDay(time: Instant): Int = time.atZone(ZoneId.systemDefault()).run { hour * 60 + minute }

// ---- Place ------------------------------------------------------------------

/** Asks once where the player is, and lets them pick a district instead. */
@Composable
fun SkyPlaceRoute(onClose: () -> Unit, viewModel: SkyViewModel = hiltViewModel()) {
    val state by viewModel.place.collectAsStateWithLifecycle()
    LaunchedEffect(state.done) { if (state.done) onClose() }
    BackHandler(onBack = viewModel::leave)

    val askPlace = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        if (allowed) viewModel.followPhone() else viewModel.choose()
    }
    if (state.choosing) {
        ChooseDistrict(state, viewModel::leave, viewModel::select, viewModel::keepSelected, viewModel::loadDistricts)
    } else {
        AskForPlace(
            searching = state.searching,
            // Android answers at once when the place is allowed already.
            onAllow = { askPlace.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
            onChoose = viewModel::choose,
        )
    }
}

@Composable
private fun AskForPlace(searching: Boolean, onAllow: () -> Unit, onChoose: () -> Unit) {
    // The same fine autumn day for everyone, as the player's own sky is what is being asked for.
    val look = remember { SkyLook(AutumnNoon, WeatherKind.PARTLY_CLOUDY) }
    val clock = rememberSkyClock(look)
    val landmark = rememberLandmark(1)
    ScenePage(
        sheetTop = 520.dp,
        scene = {
            SceneCanvas(Modifier.fillMaxSize()) {
                drawLiveLandscape(look, clock.longValue, sceneHeight - SHEET_OVERLAP.toPx() * SCENE_WIDTH / size.width, landmark)
            }
            Mascot(
                MascotPose.Wave,
                128.dp,
                Modifier.align(Alignment.BottomEnd).padding(end = 56.dp).offset(y = -(SHEET_OVERLAP + 36.dp)),
            )
        },
        footer = {
            DeshButton(
                stringResource(if (searching) R.string.home_sky_searching else R.string.home_sky_allow),
                onAllow,
                Modifier.fillMaxWidth(),
                enabled = !searching,
            )
            DeshButton(stringResource(R.string.home_sky_choose), onChoose, Modifier.fillMaxWidth(), style = DeshButtonStyle.Neutral)
        },
    ) {
        Text(
            stringResource(R.string.home_sky_ask_title),
            style = DeshTheme.typography.display,
            color = DeshTheme.colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Text(stringResource(R.string.home_sky_ask_body), style = DeshTheme.typography.bodyLarge, color = DeshTheme.colors.textSecondary)
    }
}

private val AutumnNoon = SkyMoment(DayTime.NOON, DayTime.NOON, 1f, 0.5f, Season.AUTUMN, kites = false)

@Composable
private fun ChooseDistrict(
    state: SkyPlaceUiState,
    onBack: () -> Unit,
    onSelect: (Int) -> Unit,
    onKeep: () -> Unit,
    onRetry: () -> Unit,
) {
    val colors = DeshTheme.colors
    Column(Modifier.fillMaxSize().background(colors.canvas).windowInsetsPadding(WindowInsets.safeDrawing)) {
        DeshTopBar(stringResource(R.string.home_sky_district), onNavigate = onBack, navigateLabel = stringResource(R.string.home_back))
        val districts = state.districts
        when {
            state.failed -> FailedScreen(offline = state.offline, onRetry = onRetry)
            districts == null -> LoadingScreen()
            else -> {
                if (state.notFound) {
                    Text(
                        stringResource(R.string.home_sky_not_found),
                        style = DeshTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                    )
                }
                DistrictPicker(districts, state.selectedId, onSelect, Modifier.weight(1f))
                val chosen = districts.firstOrNull { it.id == state.selectedId }
                DeshButton(
                    text = if (chosen == null) {
                        stringResource(R.string.home_sky_pick_one)
                    } else {
                        stringResource(R.string.home_sky_keep, if (isEnglish()) chosen.nameEn else chosen.nameBn)
                    },
                    onClick = onKeep,
                    modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 16.dp),
                    enabled = chosen != null,
                )
            }
        }
    }
}

/** The districts under their divisions, with a field that finds one in Bangla or English. */
@Composable
private fun DistrictPicker(districts: List<District>, selectedId: Int?, onSelect: (Int) -> Unit, modifier: Modifier) {
    val english = isEnglish()
    val locale = LocalConfiguration.current.locales[0]
    var search by rememberSaveable { mutableStateOf("") }
    val divisions = remember(districts, search, locale) {
        val collator = Collator.getInstance(locale)
        val wanted = search.trim()
        districts
            .filter { it.nameBn.contains(wanted) || it.nameEn.contains(wanted, ignoreCase = true) }
            .sortedWith { a, b -> if (english) collator.compare(a.nameEn, b.nameEn) else collator.compare(a.nameBn, b.nameBn) }
            .groupBy { if (english) it.divisionEn else it.divisionBn }
            .toSortedMap(collator)
    }
    val list = rememberLazyListState()
    // Opens at the chosen district, a little below the top so its division can be seen.
    LaunchedEffect(Unit) {
        val rows = divisions.values.flatMap { listOf(null) + it }
        val at = rows.indexOfFirst { it != null && it.id == selectedId }
        if (at > 1) list.scrollToItem(at - 1)
    }
    Column(modifier) {
        DeshTextField(
            value = search,
            onValueChange = { search = it },
            label = stringResource(R.string.home_sky_search),
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )
        LazyColumn(
            Modifier.fillMaxWidth().weight(1f),
            state = list,
            contentPadding = PaddingValues(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (divisions.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.home_sky_no_match),
                        style = DeshTheme.typography.bodyLarge,
                        color = DeshTheme.colors.textSecondary,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
            }
            divisions.forEach { (division, members) ->
                item(key = division) {
                    Text(
                        stringResource(R.string.home_sky_division, division),
                        style = DeshTheme.typography.labelMedium,
                        color = DeshTheme.colors.textSecondary,
                        modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                    )
                }
                items(members, key = District::id) { DistrictRow(it, it.id == selectedId) { onSelect(it.id) } }
            }
        }
    }
}

@Composable
private fun DistrictRow(district: District, selected: Boolean, onSelect: () -> Unit) {
    val colors = DeshTheme.colors
    val content = if (selected) colors.onGold else colors.textPrimary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Radius.lg)
            .background(if (selected) colors.gold else colors.surface)
            .selectable(selected, role = Role.RadioButton, onClick = onSelect)
            .heightIn(min = 60.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (isEnglish()) district.nameEn else district.nameBn,
            style = DeshTheme.typography.titleSmall,
            color = content,
            modifier = Modifier.weight(1f),
        )
        if (selected) Icon(painterResource(DeshIcons.Check), contentDescription = null, tint = content, modifier = Modifier.size(24.dp))
    }
}
