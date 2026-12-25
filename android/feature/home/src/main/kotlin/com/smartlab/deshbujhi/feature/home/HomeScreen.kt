package com.smartlab.deshbujhi.feature.home

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.smartlab.deshbujhi.core.designsystem.CappedFontScale
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Ink
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.AvatarArt
import com.smartlab.deshbujhi.core.designsystem.component.CountBadge
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.EventArt
import com.smartlab.deshbujhi.core.designsystem.component.EventBadge
import com.smartlab.deshbujhi.core.designsystem.component.EventFront
import com.smartlab.deshbujhi.core.designsystem.component.EventScene
import com.smartlab.deshbujhi.core.designsystem.component.FailedScreen
import com.smartlab.deshbujhi.core.designsystem.component.FittingText
import com.smartlab.deshbujhi.core.designsystem.component.HomeSkeleton
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.MessageScreen
import com.smartlab.deshbujhi.core.designsystem.component.PlayerAvatar
import com.smartlab.deshbujhi.core.designsystem.component.ScenePage
import com.smartlab.deshbujhi.core.designsystem.component.SkyDoyel
import com.smartlab.deshbujhi.core.designsystem.component.pressScale
import com.smartlab.deshbujhi.core.designsystem.hopAt
import com.smartlab.deshbujhi.core.designsystem.lineOnBrand
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.localGrouped
import com.smartlab.deshbujhi.core.designsystem.localPercent
import com.smartlab.deshbujhi.core.designsystem.onGold
import com.smartlab.deshbujhi.core.designsystem.scene.LocalLiveSky
import com.smartlab.deshbujhi.core.designsystem.scene.SCENE_WIDTH
import com.smartlab.deshbujhi.core.designsystem.scene.SceneCanvas
import com.smartlab.deshbujhi.core.designsystem.scene.StopState
import com.smartlab.deshbujhi.core.designsystem.scene.drawLiveLandscape
import com.smartlab.deshbujhi.core.designsystem.scene.drawRouteStep
import com.smartlab.deshbujhi.core.designsystem.scene.drawStop
import com.smartlab.deshbujhi.core.designsystem.scene.liveSkyLook
import com.smartlab.deshbujhi.core.designsystem.scene.rememberLandmark
import com.smartlab.deshbujhi.core.designsystem.scene.rememberSkyClock
import com.smartlab.deshbujhi.core.model.Daily
import com.smartlab.deshbujhi.core.model.DailyState
import com.smartlab.deshbujhi.core.model.Event
import com.smartlab.deshbujhi.core.model.Level
import com.smartlab.deshbujhi.core.model.Player
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

@Composable
fun HomeRoute(
    onOpenLevel: (level: Int) -> Unit,
    onPlayRound: (level: Int, round: Int, minutes: Int) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenRank: () -> Unit,
    onOpenSignIn: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenStreak: () -> Unit,
    onOpenDaily: () -> Unit,
    onOpenEvent: () -> Unit,
    onOpenInbox: () -> Unit,
    onOpenMistakes: () -> Unit,
    onOpenFriends: () -> Unit,
    onOpenDuels: () -> Unit,
    onOpenClasses: () -> Unit,
    onOpenDirectory: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenSkyPlace: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
    skyViewModel: SkyViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var roundToStart by rememberSaveable { mutableStateOf<Int?>(null) }

    // Runs again when the player comes back from a round or to the app, so XP and rounds are fresh.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) { lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.load() } }

    var skyOpen by rememberSaveable { mutableStateOf(false) }
    val sky = LocalLiveSky.current
    val ready = state as? HomeUiState.Ready
    // The weather is asked for only while the home screen is in front and somebody is signed in.
    LaunchedEffect(ready != null, ready?.player?.districtId) {
        if (ready != null) lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { skyViewModel.keepFresh() }
    }
    // Asked once, the first time the home screen is ready.
    val askPlace = ready != null && sky.on && sky.askPlace
    LaunchedEffect(askPlace) { if (askPlace) onOpenSkyPlace() }

    // The scenes run under the status bar, so only the other states keep clear of it.
    val clear = if (state !is HomeUiState.NoLevels) Modifier else Modifier.windowInsetsPadding(WindowInsets.statusBars)
    Box(modifier.fillMaxSize().then(clear)) {
        when (val s = state) {
            HomeUiState.Loading -> HomeSkeleton()

            HomeUiState.NoLevels -> MessageScreen(
                title = stringResource(R.string.home_no_levels_title),
                message = stringResource(R.string.home_no_levels_body),
                actionLabel = stringResource(R.string.home_retry),
                onAction = viewModel::load,
            )

            is HomeUiState.Failed -> FailedScreen(offline = s.offline, onRetry = viewModel::load, edgeToEdge = true)

            is HomeUiState.Ready -> {
                val openLevel = { onOpenLevel(s.level.number) }
                HomeContent(
                    state = s,
                    onOpenLevel = openLevel,
                    // The rounds are asked for by name; with none left the level shows them all.
                    // A round that still runs goes on at once.
                    onPlay = {
                        val minutesLeft = s.runningRound?.let { viewModel.minutesLeft(s.level.number) }
                        when {
                            s.runningRound != null && minutesLeft != null -> onPlayRound(s.level.number, s.runningRound, minutesLeft)
                            else -> s.level.nextRound?.let { roundToStart = it.number } ?: openLevel()
                        }
                    },
                    onOpenDaily = onOpenDaily,
                    onOpenMap = onOpenMap,
                    onOpenEvent = onOpenEvent,
                    onOpenSignIn = onOpenSignIn,
                    onOpenSky = { skyOpen = true },
                    header = { content ->
                        HomeHeader(
                            content = content,
                            player = s.player,
                            unread = s.unread,
                            onOpenProfile = onOpenProfile,
                            onOpenStreak = onOpenStreak,
                            onOpenShop = onOpenShop,
                            onOpenRank = onOpenRank,
                            onOpenInbox = onOpenInbox,
                        )
                    },
                    shortcuts = listOf(
                        // The coins on top of the screen open the shop.
                        Shortcut(R.string.home_go_friends, DeshIcons.Group, onOpenFriends, s.waitingRequests),
                        Shortcut(R.string.home_go_duel, DeshIcons.Swords, onOpenDuels),
                        Shortcut(R.string.home_go_mistakes, DeshIcons.Quiz, onOpenMistakes),
                        Shortcut(R.string.home_go_classes, DeshIcons.School, onOpenClasses),
                        Shortcut(R.string.home_go_offices, DeshIcons.AccountBalanceFilled, onOpenDirectory),
                    ),
                )
                roundToStart?.let { round ->
                    StartRoundSheet(
                        level = s.level,
                        round = round,
                        onStart = {
                            roundToStart = null
                            onPlayRound(s.level.number, round, s.level.timeLimitSeconds / SECONDS_PER_MINUTE)
                        },
                        onDismiss = { roundToStart = null },
                    )
                }
                if (skyOpen) {
                    SkySheet(
                        onOpenPlace = {
                            skyOpen = false
                            onOpenSkyPlace()
                        },
                        onSetOn = skyViewModel::setOn,
                        onDismiss = { skyOpen = false },
                    )
                }
            }
        }
    }
}

/** One labelled way from the home screen to another part of the app. */
private class Shortcut(
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
    val onOpen: () -> Unit,
    /** How many things wait there. */
    val waiting: Int = 0,
)

@Composable
private fun HomeContent(
    state: HomeUiState.Ready,
    onOpenLevel: () -> Unit,
    onPlay: () -> Unit,
    onOpenDaily: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenEvent: () -> Unit,
    onOpenSignIn: () -> Unit,
    onOpenSky: () -> Unit,
    /** Takes the colour of its texts. */
    header: @Composable (Color) -> Unit,
    shortcuts: List<Shortcut>,
) {
    val event = state.event
    val art = remember(event) { event?.let { EventArt.of(it) } }
    // The team can keep the home screen in its usual look and show the day as a card only.
    val dressed = event?.takeIf { it.themedHome }
    val next = state.level.nextRound?.number

    ScenePage(
        sheetTop = if (event == null) SHEET_TOP else EVENT_SHEET_TOP,
        headerShade = art?.shade?.takeIf { dressed != null },
        scene = {
            if (dressed != null && art != null) {
                EventHomeScene(art, onOpenEvent)
            } else {
                LevelScene(state.level, state.allLevelsPassed, onOpenLevel)
            }
        },
        header = {
            Column {
                header(art?.onImage?.takeIf { dressed != null } ?: Color.White)
                if (dressed != null && art != null) {
                    HomeTitle(
                        local(dressed.greetingBn, dressed.greetingEn),
                        local(dressed.titleBn, dressed.titleEn),
                        onOpenEvent,
                        color = art.onImage,
                        shade = art.shade.copy(alpha = TITLE_SHADE),
                    )
                } else {
                    LevelTitle(state, onOpenLevel, onOpenSky)
                }
            }
        },
        spacing = 10.dp,
        sheetPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 22.dp, bottom = 16.dp),
    ) {
        if (event != null && art != null) EventCard(event, art, onOpenEvent)
        DeshButton(
            text = when {
                state.runningRound != null -> stringResource(R.string.home_continue_round, localDigits(state.runningRound))
                state.allLevelsPassed -> stringResource(R.string.home_replay_levels)
                next == null -> stringResource(R.string.home_continue_replay)
                else -> stringResource(R.string.home_play_round, localDigits(next))
            },
            onClick = onPlay,
            modifier = Modifier.fillMaxWidth(),
            // Ink goes with the colour of any special day.
            style = if (event != null) DeshButtonStyle.Strong else DeshButtonStyle.Primary,
        )
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val half = Modifier.weight(1f).fillMaxHeight()
            state.daily?.let { DailyCard(it, onOpenDaily, half) }
            MapCard(state, onOpenMap, half)
        }
        Shortcuts(shortcuts)
        if (state.canSignIn) SaveProgressCard(onOpenSignIn)
    }
}

// ---- Header -----------------------------------------------------------------

@Composable
private fun HomeHeader(
    content: Color,
    player: Player,
    unread: Int,
    onOpenProfile: () -> Unit,
    onOpenStreak: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenRank: () -> Unit,
    onOpenInbox: () -> Unit,
) {
    val profile = stringResource(R.string.home_open_profile, player.displayName)
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onOpenProfile)
                .semantics { contentDescription = profile },
            contentAlignment = Alignment.Center,
        ) {
            PlayerAvatar(AvatarArt.of(player.avatar, seed = player.id), 44.dp, player.frame)
        }
        // Four equal places, so the numbers never push the bell off a narrow phone.
        Row(Modifier.weight(1f).padding(start = 4.dp)) {
            HeaderStat(DeshIcons.LocalFireDepartmentFilled, localDigits(player.streakCurrent), R.string.home_streak, content, onOpenStreak)
            HeaderStat(DeshIcons.PaidFilled, localGrouped(player.coins.toLong()), R.string.home_coins, content, onOpenShop)
            HeaderStat(DeshIcons.BoltFilled, localGrouped(player.xpTotal), R.string.home_xp, content, onOpenRank)
            HeaderStat(DeshIcons.ShieldFilled, localDigits(player.shields), R.string.home_shields, content, onOpenShop)
        }
        val bell = if (unread > 0) stringResource(R.string.home_inbox_count, localDigits(unread)) else stringResource(R.string.home_inbox)
        Box {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onOpenInbox)
                    .semantics { contentDescription = bell },
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(DeshIcons.Notifications), contentDescription = null, tint = content, modifier = Modifier.size(26.dp))
            }
            // The bell says the number itself.
            if (unread > 0) CountBadge(unread, description = "", Modifier.align(Alignment.TopEnd).padding(top = 3.dp, end = 2.dp))
        }
    }
}

/** A number of the player on the sky. All of them are equally wide. */
@Composable
private fun RowScope.HeaderStat(
    @DrawableRes iconRes: Int,
    value: String,
    @StringRes name: Int,
    content: Color,
    onClick: () -> Unit,
) {
    val description = "${stringResource(name)}: $value"
    Row(
        modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .clip(Radius.full)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
    ) {
        // Gold is lost on a light picture.
        val tint = if (content == Color.White) DeshTheme.colors.gold else content
        Icon(painterResource(iconRes), contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
        FittingText(value, DeshTheme.typography.labelMedium, content, maxLines = 1, minSize = 10.sp)
    }
}


@Composable
private fun LevelTitle(state: HomeUiState.Ready, onOpen: () -> Unit, onOpenSky: () -> Unit) {
    val level = state.level
    val number = localDigits(level.number)
    // The line beside the chip gets what the chip leaves, at any text size.
    var chipWidth by remember { mutableIntStateOf(0) }
    val chipSpace = with(LocalDensity.current) { chipWidth.toDp() }
    Box {
        HomeTitle(
            line = when {
                state.allLevelsPassed -> stringResource(R.string.home_all_levels_passed_short)
                state.player.playedToday -> stringResource(R.string.home_today_done, number)
                else -> stringResource(R.string.home_today_left, number)
            },
            title = if (state.allLevelsPassed) stringResource(R.string.home_all_levels_passed_title) else local(level.titleBn, level.titleEn),
            onOpen = onOpen,
            lineEnd = if (chipWidth == 0) 0.dp else chipSpace + 8.dp,
        )
        // Its touch area reaches a little over the line beside it, so the pill stays level with the text.
        SkyChip(
            onOpenSky,
            Modifier.align(Alignment.TopEnd).padding(end = 24.dp).offset(y = (-4).dp).onSizeChanged { chipWidth = it.width },
        )
    }
}

/** The title on the sky. [lineEnd] keeps the first line clear of what stands beside it. */
@Composable
private fun HomeTitle(
    line: String,
    title: String,
    onOpen: () -> Unit,
    lineEnd: Dp = 0.dp,
    color: Color = Color.White,
    shade: Color = TitleShade,
) {
    val shadow = with(LocalDensity.current) { Shadow(shade, blurRadius = 12.dp.toPx()) }
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onOpen)
            .padding(start = 24.dp, end = 24.dp, top = 8.dp),
    ) {
        FittingText(
            line,
            DeshTheme.typography.titleSmall.copy(shadow = shadow),
            color,
            Modifier.padding(end = lineEnd),
            maxLines = 1,
            minSize = 12.sp,
        )
        FittingText(title, DeshTheme.typography.hero.copy(shadow = shadow), color, Modifier.heightIn(max = 128.dp).padding(end = 16.dp))
    }
}

/** The ring near the sun is light in the morning and the evening. */
private val TitleShade = Color(0x5914103A)
private const val TITLE_SHADE = 0.6f

// ---- Scene ------------------------------------------------------------------

/** The landmark of the level and the route to the next round. A tap anywhere opens the level. */
@Composable
private fun BoxScope.LevelScene(level: Level, allLevelsPassed: Boolean, onOpen: () -> Unit) {
    val sky = LocalLiveSky.current
    val look = liveSkyLook()
    val clock = rememberSkyClock(look)
    val palette = look.palette
    val landmark = rememberLandmark(level.number)
    val gold = DeshTheme.colors.gold
    val coming = DeshTheme.colors.lineOnBrand
    val description = stringResource(R.string.home_open_level, localDigits(level.number))
    val passed = level.passedRounds
    val ahead = (level.rounds.size - passed - 1).coerceIn(0, STOPS_AHEAD.size)
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onOpen)
            .semantics { contentDescription = description },
    ) {
        val unit = maxWidth / SCENE_WIDTH
        // Where the sheet starts, in the units of the scene: the scene runs on 40dp under it.
        val sheet = (maxHeight - 40.dp) / unit
        val route = sheet - 60f
        val opening = rememberHomeOpening()
        SceneCanvas(Modifier.fillMaxSize()) {
            drawLiveLandscape(look, clock.longValue, sheet, landmark) { ring -> openingRing(ring, opening()) }
            drawRouteStep(coming, route, from = CURRENT_STOP)
            drawRouteStep(gold, route, to = CURRENT_STOP, drop = 30f)
            repeat(passed.coerceAtMost(STOPS_BEHIND.size)) {
                drawStop(StopState.Done, Offset(STOPS_BEHIND[it], route + 30f), gold, palette.nearGround)
            }
            repeat(ahead) { drawStop(StopState.Coming, Offset(STOPS_AHEAD[it], route), coming, palette.nearGround) }
            drawStop(StopState.Current, Offset(CURRENT_STOP, route), gold, palette.nearGround)
        }
        val doyel = Modifier
            .offset(x = unit * (CURRENT_STOP - DOYEL / 2), y = unit * (route - DOYEL))
            .graphicsLayer {
                val back = 1f - openingWalk(opening())
                val hop = hopAt(openingHop(opening()))
                // The last stop lies lower, before the step of the route.
                translationX = (unit * (STOPS_BEHIND[0] - CURRENT_STOP) * back).toPx()
                translationY = (unit * (30f * back - hop.lift)).toPx()
                scaleY = hop.stretch
                transformOrigin = TransformOrigin(0.5f, 1f)
            }
        if (allLevelsPassed) Mascot(MascotPose.Trophy, unit * DOYEL, doyel) else SkyDoyel(sky, unit * DOYEL, doyel)
    }
}

private const val CURRENT_STOP = 292f
private const val DOYEL = 128f
private val STOPS_BEHIND = floatArrayOf(106f, 38f)
private val STOPS_AHEAD = floatArrayOf(348f, 388f)

/** The picture of a special day in place of the level's scene, with its front picture or the doyel on it. */
@Composable
private fun BoxScope.EventHomeScene(art: EventArt, onOpen: () -> Unit) {
    EventScene(art, Modifier.fillMaxSize().clickable(interactionSource = null, indication = null, onClick = onOpen))
    EventFront(art, bottom = 42.dp)
    art.mascot?.let { Mascot(it, 116.dp, Modifier.align(Alignment.BottomEnd).padding(end = 28.dp, bottom = 42.dp)) }
}

// ---- Sheet ------------------------------------------------------------------

/** A wide coloured card with a picture, two lines and an arrow. The whole card is the button. */
@Composable
private fun BannerCard(
    title: String,
    body: String,
    container: Color,
    content: Color,
    onClick: () -> Unit,
    leading: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction)
            .clip(BannerShape)
            .background(container)
            .clickable(interaction, indication = null, role = Role.Button, onClick = onClick)
            .heightIn(min = 62.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        leading()
        Column(Modifier.weight(1f)) {
            Text(title, style = DeshTheme.typography.titleSmall, color = content, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(body, style = DeshTheme.typography.bodySmall, color = content, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Icon(painterResource(DeshIcons.ChevronRight), contentDescription = null, tint = content, modifier = Modifier.size(24.dp))
    }
}

private val BannerShape = RoundedCornerShape(24.dp)

/** Half a row: an icon with a name and one line. The daily challenge and the map stand side by side. */
@Composable
private fun HalfCard(
    @DrawableRes iconRes: Int,
    title: String,
    body: String,
    container: Color,
    titleColor: Color,
    bodyColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .pressScale(interaction)
            .clip(BannerShape)
            .background(container)
            .clickable(interaction, indication = null, role = Role.Button, onClick = onClick)
            .heightIn(min = 62.dp)
            .padding(start = 12.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(painterResource(iconRes), contentDescription = null, tint = titleColor, modifier = Modifier.size(26.dp))
        Column(Modifier.weight(1f)) {
            FittingText(title, DeshTheme.typography.labelMedium, titleColor, maxLines = 1, minSize = 12.sp)
            // Large text needs a second line; at the normal size the card stays low.
            val lines = if (LocalDensity.current.fontScale > 1.3f) 2 else 1
            FittingText(body, DeshTheme.typography.caption, bodyColor, maxLines = lines, minSize = 11.sp)
        }
    }
}

/** The way into the daily challenge: the same questions for every player, once a day. */
@Composable
private fun DailyCard(daily: Daily, onOpen: () -> Unit, modifier: Modifier) {
    val colors = DeshTheme.colors
    HalfCard(
        iconRes = if (daily.state == DailyState.DONE) DeshIcons.CheckCircleFilled else DeshIcons.BoltFilled,
        title = stringResource(R.string.home_daily_title),
        body = when (daily.state) {
            DailyState.READY -> stringResource(
                R.string.home_daily_ready,
                localDigits(daily.questionCount),
                localDigits(daily.timeLimitSeconds / SECONDS_PER_MINUTE),
            )
            DailyState.RUNNING -> stringResource(R.string.home_daily_running)
            DailyState.DONE -> stringResource(R.string.home_daily_done)
        },
        container = colors.gold,
        titleColor = colors.onGold,
        bodyColor = colors.onGold,
        onClick = onOpen,
        modifier = modifier,
    )
}

private const val SECONDS_PER_MINUTE = 60

/** The way to the map of light, with the light of the player's own district. */
@Composable
private fun MapCard(state: HomeUiState.Ready, onOpen: () -> Unit, modifier: Modifier) {
    val light = state.light
    HalfCard(
        iconRes = DeshIcons.LocationOn,
        title = stringResource(R.string.home_map_title),
        body = when {
            light != null -> {
                val name = local(light.district.nameBn, light.district.nameEn)
                val share = localPercent(light.state.progress)
                if (light.state.lights == 0 && light.state.progress < 0.01f) {
                    stringResource(R.string.home_map_begins, name)
                } else if (light.state.lights == 0) {
                    stringResource(R.string.home_map_light, name, share)
                } else {
                    stringResource(R.string.home_map_next_light, name, localDigits(light.state.lights + 1), share)
                }
            }
            state.player.districtId == null -> stringResource(R.string.home_map_choose)
            else -> stringResource(R.string.home_map_all)
        },
        container = if (DeshTheme.colors.isDark) DeshTheme.colors.hero else Ink,
        titleColor = DeshTheme.colors.gold,
        bodyColor = MapCardText,
        onClick = onOpen,
        modifier = modifier,
    )
}

private val MapCardText = Color(0xFFFFF0C4)

/** The way into the special day that runs now. */
@Composable
private fun EventCard(event: Event, art: EventArt, onOpen: () -> Unit) {
    val daysLeft = remember(event.date) { ChronoUnit.DAYS.between(LocalDate.now(Dhaka), event.date).coerceAtLeast(0) }
    val questions = localDigits(event.questionCount)
    BannerCard(
        title = local(event.titleBn, event.titleEn),
        body = if (daysLeft == 0L) {
            stringResource(R.string.home_event_last_day, questions)
        } else {
            stringResource(R.string.home_event_days_left, questions, localDigits(daysLeft.toInt()))
        },
        container = art.accent,
        content = art.onAccent,
        onClick = onOpen,
    ) {
        EventBadge(art, 56.dp)
    }
}

private val Dhaka = ZoneId.of("Asia/Dhaka")

/** The parts of the app that are not a tab, each with its name under its icon. */
@Composable
private fun Shortcuts(shortcuts: List<Shortcut>) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        shortcuts.forEach { shortcut ->
            val interaction = remember { MutableInteractionSource() }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .pressScale(interaction)
                    .clickable(interaction, indication = null, role = Role.Button, onClick = shortcut.onOpen),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    Modifier.fillMaxWidth().height(50.dp).background(DeshTheme.colors.surface, RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(shortcut.icon),
                        contentDescription = null,
                        tint = DeshTheme.colors.textBrand,
                        modifier = Modifier.size(25.dp),
                    )
                    if (shortcut.waiting > 0) {
                        CountBadge(
                            shortcut.waiting,
                            stringResource(R.string.home_waiting, localDigits(shortcut.waiting)),
                            Modifier.align(Alignment.TopEnd).padding(4.dp),
                        )
                    }
                }
                CappedFontScale {
                    Text(
                        stringResource(shortcut.label),
                        style = DeshTheme.typography.labelSmall,
                        color = DeshTheme.colors.textPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Shown to guests: their progress lives only on this phone until they sign in. */
@Composable
private fun SaveProgressCard(onSignIn: () -> Unit) {
    val colors = DeshTheme.colors
    BannerCard(
        title = stringResource(R.string.home_sign_in_title),
        body = stringResource(R.string.home_sign_in_body),
        container = colors.surface,
        content = colors.textPrimary,
        onClick = onSignIn,
    ) {
        Icon(painterResource(DeshIcons.Google), contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(28.dp))
    }
}

@Composable
internal fun local(bn: String, en: String): String =
    if (LocalConfiguration.current.locales[0].language == "en" && en.isNotBlank()) en else bn

private val SHEET_TOP = 546.dp
private val EVENT_SHEET_TOP = 462.dp
