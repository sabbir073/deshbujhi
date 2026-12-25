package com.smartlab.deshbujhi.feature.social

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.CappedFontScale
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Ink
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.AvatarArt
import com.smartlab.deshbujhi.core.designsystem.component.BadgeStamp
import com.smartlab.deshbujhi.core.designsystem.component.CountBadge
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshListRow
import com.smartlab.deshbujhi.core.designsystem.component.FailedScreen
import com.smartlab.deshbujhi.core.designsystem.component.FittingText
import com.smartlab.deshbujhi.core.designsystem.component.FrameArt
import com.smartlab.deshbujhi.core.designsystem.component.FramedAvatar
import com.smartlab.deshbujhi.core.designsystem.component.Kite
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.PostcardTile
import com.smartlab.deshbujhi.core.designsystem.component.RowChevron
import com.smartlab.deshbujhi.core.designsystem.component.ScenePage
import com.smartlab.deshbujhi.core.designsystem.component.SectionHeader
import com.smartlab.deshbujhi.core.designsystem.component.StatTile
import com.smartlab.deshbujhi.core.designsystem.component.SurfaceCard
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.localGrouped
import com.smartlab.deshbujhi.core.designsystem.onBrandMuted
import com.smartlab.deshbujhi.core.designsystem.onGold
import com.smartlab.deshbujhi.core.designsystem.scene.SCENE_WIDTH
import com.smartlab.deshbujhi.core.designsystem.scene.SceneCanvas
import com.smartlab.deshbujhi.core.designsystem.scene.drawHeavens
import com.smartlab.deshbujhi.core.designsystem.scene.drawHill
import com.smartlab.deshbujhi.core.designsystem.scene.drawLandmark
import com.smartlab.deshbujhi.core.designsystem.scene.drawTrees
import com.smartlab.deshbujhi.core.designsystem.scene.drawWeather
import com.smartlab.deshbujhi.core.designsystem.scene.liveSkyLook
import com.smartlab.deshbujhi.core.designsystem.scene.rememberLandmark
import com.smartlab.deshbujhi.core.designsystem.scene.rememberSkyClock
import com.smartlab.deshbujhi.core.designsystem.share.ShareSheet
import com.smartlab.deshbujhi.core.designsystem.share.Shareable
import com.smartlab.deshbujhi.core.model.Leaderboard
import com.smartlab.deshbujhi.core.model.PlayerCard
import com.smartlab.deshbujhi.core.model.StreakCalendar
import java.time.DayOfWeek
import java.time.temporal.TemporalAdjusters

/** The Profile tab. */
@Composable
fun ProfileRoute(
    onEditProfile: () -> Unit,
    onOpenFriends: () -> Unit,
    onOpenFriendCode: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenClasses: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenMistakes: () -> Unit,
    onOpenRank: () -> Unit,
    onOpenCollection: () -> Unit,
    onOpenStreak: () -> Unit,
    onOpenMap: () -> Unit,
    onChangeDistrict: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val extras by viewModel.extras.collectAsStateWithLifecycle()
    val waiting by viewModel.waitingRequests.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }

    Box(modifier.fillMaxSize().background(DeshTheme.colors.canvas)) {
        when (val s = state) {
            ProfileUiState.Loading -> LoadingScreen(Modifier.statusBarsPadding())
            is ProfileUiState.Failed -> FailedScreen(offline = s.offline, onRetry = viewModel::load, modifier = Modifier.statusBarsPadding())
            is ProfileUiState.Ready -> Profile(
                card = s.card,
                extras = extras,
                onEditProfile = onEditProfile,
                onOpenSettings = onOpenSettings,
                onOpenRank = onOpenRank,
                onOpenCollection = onOpenCollection,
                onOpenStreak = onOpenStreak,
                links = listOf(
                    ProfileLink(R.string.friends_title, DeshIcons.Group, onOpenFriends, waiting),
                    ProfileLink(R.string.profile_classes, DeshIcons.School, onOpenClasses),
                    ProfileLink(R.string.profile_friend_code, DeshIcons.PersonAdd, onOpenFriendCode),
                    ProfileLink(R.string.profile_map, DeshIcons.LocationOn, onOpenMap),
                    ProfileLink(R.string.profile_change_district, DeshIcons.Edit, onChangeDistrict),
                    ProfileLink(R.string.shop_title, DeshIcons.PaidFilled, onOpenShop),
                    ProfileLink(R.string.col_mistakes, DeshIcons.Quiz, onOpenMistakes),
                    ProfileLink(R.string.profile_settings, DeshIcons.Settings, onOpenSettings),
                ),
            )
        }
    }
}

@Composable
private fun Profile(
    card: PlayerCard,
    extras: ProfileExtras,
    onEditProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenRank: () -> Unit,
    onOpenCollection: () -> Unit,
    onOpenStreak: () -> Unit,
    links: List<ProfileLink>,
) {
    val shareText = stringResource(R.string.profile_share_text, localDigits(card.level), localGrouped(card.xp))
    var sharing by rememberSaveable { mutableStateOf(false) }
    if (sharing) ShareSheet(Shareable.Made(Shareable.Kind.PROFILE), shareText, onDismiss = { sharing = false })

    ProfilePage(
        card = card,
        topBar = {
            EditPill(onEditProfile)
            Spacer(Modifier.weight(1f))
            HeroIconButton(DeshIcons.Share, stringResource(R.string.profile_share), { sharing = true })
            HeroIconButton(DeshIcons.Settings, stringResource(R.string.profile_settings), onOpenSettings)
        },
    ) {
        ProfileStats(card, onStreak = onOpenStreak, onCollection = onOpenCollection, onRank = onOpenRank)
        // Friends and classes stand high up, where nobody has to look for them.
        LinkCard(links.take(PEOPLE_LINKS))
        extras.board?.let { LeagueCard(it, onOpenRank) }
        if (extras.postcards.isNotEmpty()) {
            SectionHeader(
                stringResource(R.string.profile_postcards),
                action = stringResource(R.string.profile_see_all),
                onAction = onOpenCollection,
            )
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                extras.postcards.forEach { comment ->
                    PostcardTile(
                        comment.levelNumber,
                        localName(comment.levelTitleBn, comment.levelTitleEn).orEmpty(),
                        Modifier.width(150.dp),
                        onClick = onOpenCollection,
                    )
                }
            }
        }
        extras.calendar?.let { calendar ->
            SectionHeader(
                stringResource(R.string.profile_week),
                action = stringResource(R.string.profile_streak_days, localDigits(calendar.streakCurrent)),
                onAction = onOpenStreak,
            )
            WeekStrip(calendar, onOpenStreak)
        }
        if (extras.badges.isNotEmpty()) {
            SectionHeader(
                stringResource(R.string.profile_stat_badges),
                action = stringResource(R.string.profile_all_badges, localDigits(card.badges)),
                onAction = onOpenCollection,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                extras.badges.take(BADGES_SHOWN).forEach { badge ->
                    BadgeStamp(
                        badge.icon,
                        badge.color,
                        Modifier.weight(1f).clickable(role = Role.Button, onClickLabel = localName(badge.titleBn, badge.titleEn), onClick = onOpenCollection),
                    )
                }
                repeat(BADGES_SHOWN - extras.badges.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        LinkCard(links.drop(PEOPLE_LINKS))
        DeshButton(stringResource(R.string.profile_share), { sharing = true }, Modifier.fillMaxWidth().padding(top = 4.dp))
    }
}

@Composable
private fun EditPill(onClick: () -> Unit) {
    Box(Modifier.heightIn(min = 48.dp).clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Row(
            modifier = Modifier.background(DeshTheme.colors.gold, Radius.full).padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(painterResource(DeshIcons.Edit), null, tint = Ink, modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.profile_edit_short), style = DeshTheme.typography.labelMedium, color = Ink)
        }
    }
}

/** The four numbers of a player. Without actions they only tell. */
@Composable
internal fun ProfileStats(
    card: PlayerCard,
    onStreak: (() -> Unit)? = null,
    onCollection: (() -> Unit)? = null,
    onRank: (() -> Unit)? = null,
) {
    val colors = DeshTheme.colors
    val tiles = listOf<@Composable (Modifier) -> Unit>(
        {
            StatTile(
                localGrouped(card.xp), stringResource(R.string.profile_stat_xp), it,
                iconRes = DeshIcons.BoltFilled, iconTint = colors.textBrand, onClick = onRank,
            )
        },
        {
            StatTile(
                localDigits(card.streakCurrent), stringResource(R.string.profile_stat_streak), it,
                iconRes = DeshIcons.LocalFireDepartmentFilled, iconTint = colors.coral, onClick = onStreak,
            )
        },
        {
            StatTile(
                localDigits(card.badges), stringResource(R.string.profile_stat_badges), it,
                iconRes = DeshIcons.WorkspacePremiumFilled, iconTint = colors.goldStrong, onClick = onCollection,
            )
        },
        {
            StatTile(
                localDigits(card.offices), stringResource(R.string.profile_stat_offices), it,
                iconRes = DeshIcons.StyleFilled, iconTint = colors.textBrand, onClick = onCollection,
            )
        },
    )
    // With large text four in a row leave no room for the words.
    val perRow = if (LocalDensity.current.fontScale > LARGE_TEXT) 2 else tiles.size
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tiles.chunked(perRow).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { tile -> tile(Modifier.weight(1f)) }
            }
        }
    }
}

private const val LARGE_TEXT = 1.3f

/** Where the player stands in their league this week. */
@Composable
private fun LeagueCard(board: Leaderboard, onClick: () -> Unit) {
    val colors = DeshTheme.colors
    val me = board.me ?: return
    val league = board.league ?: return
    SurfaceCard(Modifier.fillMaxWidth(), color = colors.gold, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Kite(KiteBrand, KiteCoral, 48.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.profile_league, leagueName(league.tier), leaguePlace(me.rank)),
                    style = DeshTheme.typography.titleSmall,
                    color = colors.onGold,
                )
                Text(
                    when {
                        me.xp == 0L -> stringResource(R.string.lb_me_start)
                        board.xpToNextRank > 0 -> stringResource(R.string.lb_me_next, localDigits(board.xpToNextRank))
                        else -> stringResource(R.string.lb_me_top)
                    },
                    style = DeshTheme.typography.bodyMedium,
                    color = colors.onGold,
                )
            }
            Icon(painterResource(DeshIcons.ChevronRight), null, tint = colors.onGold, modifier = Modifier.size(24.dp))
        }
    }
}

/** The days of this week, Saturday first: gold with a flame when the player played. */
@Composable
private fun WeekStrip(calendar: StreakCalendar, onClick: () -> Unit) {
    val colors = DeshTheme.colors
    val names = stringArrayResource(R.array.profile_weekdays)
    val saturday = calendar.today.with(TemporalAdjusters.previousOrSame(DayOfWeek.SATURDAY))
    SurfaceCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(Modifier.fillMaxWidth()) {
            names.forEachIndexed { index, name ->
                val day = saturday.plusDays(index.toLong())
                val played = day in calendar.played
                val shielded = day in calendar.shielded
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        Modifier.size(36.dp).background(if (played || shielded) colors.gold else colors.surfaceMuted, Radius.full),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (played || shielded) {
                            Icon(
                                painterResource(if (played) DeshIcons.LocalFireDepartmentFilled else DeshIcons.ShieldFilled),
                                null,
                                tint = colors.onGold,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Text(
                        name,
                        style = if (day == calendar.today) DeshTheme.typography.labelSmall else DeshTheme.typography.caption,
                        color = if (day == calendar.today) colors.textPrimary else colors.textSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** One named row of the profile that opens another part of the app. */
private class ProfileLink(
    val label: Int,
    val icon: Int,
    val onOpen: () -> Unit,
    /** How many things wait there. */
    val waiting: Int = 0,
)

@Composable
private fun LinkCard(links: List<ProfileLink>) {
    Column(Modifier.fillMaxWidth().padding(top = 4.dp).clip(Radius.lg).background(DeshTheme.colors.surface).padding(vertical = 4.dp)) {
        links.forEach { link ->
            DeshListRow(link.icon, stringResource(link.label), onClick = link.onOpen) {
                if (link.waiting > 0) CountBadge(link.waiting, stringResource(R.string.friends_waiting, localDigits(link.waiting)))
                RowChevron()
            }
        }
    }
}

/**
 * The page every profile shares: the player stands in the sun over a row of landmarks, with the name
 * on the ground below, the [topBar] buttons above and the [sheet] with everything else.
 */
@Composable
internal fun ProfilePage(card: PlayerCard, topBar: @Composable RowScope.() -> Unit, sheet: @Composable ColumnScope.() -> Unit) {
    ScenePage(
        sheetTop = 440.dp,
        scene = { ProfileScene(card) },
        header = {
            Row(
                modifier = Modifier.fillMaxWidth().height(60.dp).padding(start = 16.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = topBar,
            )
        },
        spacing = 14.dp,
        sheet = sheet,
    )
}

@Composable
private fun ProfileScene(card: PlayerCard) {
    val look = liveSkyLook()
    val clock = rememberSkyClock(look)
    val palette = look.palette
    val landmarks = PROFILE_LANDMARKS.map { rememberLandmark((card.level - 1 + it).coerceAtLeast(1)) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val unit = maxWidth / SCENE_WIDTH
        // The name stands on the ground, which keeps its height; the sky takes the rest.
        val ground = maxHeight - SHEET_OVERLAP - NAME_GROUND
        val sunY = ground * SUN_SHARE
        val sun = minOf(70.dp, ground * SUN_SIZE)
        SceneCanvas(Modifier.fillMaxSize()) {
            val feet = ground / unit
            drawHeavens(look, clock.longValue, horizon = feet - 28f, center = Offset(SCENE_WIDTH / 2, sunY / unit), radius = sun / unit)
            drawTrees(look, palette.farGround, feet - 28f)
            landmarks.forEachIndexed { index, landmark ->
                drawLandmark(landmark, palette, LANDMARK_X[index], feet, LANDMARK_SCALE)
            }
            drawHill(look, palette.nearGround, feet)
            drawWeather(look, clock.longValue, top = 0f, bottom = feet + 30f)
        }
        FramedAvatar(
            AvatarArt.of(card.avatar, card.userId),
            sun * 2,
            DeshTheme.colors.gold,
            Modifier.align(Alignment.TopCenter).offset(y = sunY - sun),
            frame = FrameArt.of(card.frame),
        )
        // The ground has a fixed height, so the name grows only as far as it fits.
        CappedFontScale {
            Column(
                modifier = Modifier.align(Alignment.TopCenter).offset(y = ground + 10.dp).padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                FittingText(
                    card.displayName,
                    DeshTheme.typography.display,
                    Color.White,
                    Modifier.semantics { heading() },
                    maxLines = 1,
                    minSize = 16.sp,
                    textAlign = TextAlign.Center,
                )
                Text(
                    listOfNotNull("@${card.username}", localName(card.districtBn, card.districtEn)).joinToString(", "),
                    style = DeshTheme.typography.bodyMedium,
                    color = DeshTheme.colors.onBrandMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private const val BADGES_SHOWN = 4

/** The links to other people, shown over the rest: friends and classes. */
private const val PEOPLE_LINKS = 2
private val KiteCoral = Color(0xFFF27660)
private val KiteBrand = Color(0xFF4326E8)
private val SHEET_OVERLAP = 40.dp
private val NAME_GROUND = 92.dp
private const val SUN_SHARE = 0.56f
private const val SUN_SIZE = 0.2f
private const val LANDMARK_SCALE = 0.34f
// Around the level the player is on, so the row changes as they get further.
private val PROFILE_LANDMARKS = listOf(-1, 0, 1, 2)
private val LANDMARK_X = floatArrayOf(58f, 132f, 280f, 356f)
