package com.smartlab.deshbujhi

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.component.DeshNavigationBar
import com.smartlab.deshbujhi.core.designsystem.component.NavTab
import com.smartlab.deshbujhi.core.model.AnnouncementAction
import com.smartlab.deshbujhi.feature.home.HomeRoute
import com.smartlab.deshbujhi.feature.settings.AnnouncementPopup
import com.smartlab.deshbujhi.feature.social.CollectionRoute
import com.smartlab.deshbujhi.feature.social.LeaderboardRoute
import com.smartlab.deshbujhi.feature.social.LeagueResultOverlay
import com.smartlab.deshbujhi.feature.social.NewOfficeCards
import com.smartlab.deshbujhi.feature.social.ProfileRoute

const val TAB_HOME = 0
private const val TAB_RANK = 1
private const val TAB_COLLECTION = 2
private const val TAB_PROFILE = 3

@Composable
private fun mainTabs() = listOf(
    NavTab(stringResource(R.string.tab_home), DeshIcons.Home, DeshIcons.HomeFilled),
    NavTab(stringResource(R.string.tab_rank), DeshIcons.Leaderboard, DeshIcons.LeaderboardFilled),
    NavTab(stringResource(R.string.tab_collection), DeshIcons.MenuBook, DeshIcons.CollectionsBookmarkFilled),
    NavTab(stringResource(R.string.tab_profile), DeshIcons.Person, DeshIcons.PersonFilled),
)

/**
 * A screen opened from a tab that keeps the bottom bar, so the player always sees where
 * they are and can jump to another tab. Screens where the player plays or fills in a form
 * go without it. [selected] is the tab the screen was opened from.
 */
@Composable
fun WithMainTabs(selected: Int, onSelect: (Int) -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().background(DeshTheme.colors.canvas)) {
        // The bar stands on the system navigation, so the screen above it must not keep clear of that again.
        Box(Modifier.weight(1f).consumeWindowInsets(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))) {
            content()
        }
        DeshNavigationBar(mainTabs(), selected, onSelect = onSelect)
    }
}

/**
 * The four main tabs and the bar that switches between them. Each tab keeps its own state.
 * [selected] lives with the caller, because the screens opened from a tab show the bar too.
 */
@Composable
fun MainScreen(
    selected: Int,
    onSelect: (Int) -> Unit,
    onOpenLevel: (Int) -> Unit,
    onPlayRound: (level: Int, round: Int, minutes: Int) -> Unit,
    onOpenSignIn: () -> Unit,
    onOpenMistakes: () -> Unit,
    onOpenOffice: (key: String) -> Unit,
    onOpenDirectory: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenSkyPlace: () -> Unit,
    onChangeDistrict: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenStreak: () -> Unit,
    onOpenDuels: () -> Unit,
    onOpenDaily: () -> Unit,
    onOpenEvent: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenPlayer: (userId: String) -> Unit,
    onOpenFriends: () -> Unit,
    onAddFriend: () -> Unit,
    onDuel: (userId: String) -> Unit,
    onOpenDuel: (code: String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenClasses: () -> Unit,
    onOpenInbox: () -> Unit,
    onAnnouncementAction: (AnnouncementAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabStates = rememberSaveableStateHolder()
    // Back on another tab returns to the home tab; only from there does it leave the app.
    BackHandler(enabled = selected != TAB_HOME) { onSelect(TAB_HOME) }

    Column(modifier.fillMaxSize().background(DeshTheme.colors.canvas)) {
        // The scenes of the other tabs run under the status bar; the collection starts below it.
        val sides = if (selected == TAB_COLLECTION) WindowInsetsSides.Top + WindowInsetsSides.Horizontal else WindowInsetsSides.Horizontal
        Box(Modifier.weight(1f).windowInsetsPadding(WindowInsets.safeDrawing.only(sides))) {
            tabStates.SaveableStateProvider(selected) {
                when (selected) {
                    TAB_HOME -> HomeRoute(
                        onOpenLevel = onOpenLevel,
                        onPlayRound = onPlayRound,
                        onOpenProfile = { onSelect(TAB_PROFILE) },
                        onOpenRank = { onSelect(TAB_RANK) },
                        onOpenSignIn = onOpenSignIn,
                        onOpenShop = onOpenShop,
                        onOpenStreak = onOpenStreak,
                        onOpenDaily = onOpenDaily,
                        onOpenEvent = onOpenEvent,
                        onOpenInbox = onOpenInbox,
                        onOpenMistakes = onOpenMistakes,
                        onOpenFriends = onOpenFriends,
                        onOpenDuels = onOpenDuels,
                        onOpenClasses = onOpenClasses,
                        onOpenDirectory = onOpenDirectory,
                        onOpenMap = onOpenMap,
                        onOpenSkyPlace = onOpenSkyPlace,
                    )
                    TAB_COLLECTION -> CollectionRoute(
                        onOpenMistakes = onOpenMistakes,
                        onOpenOffice = onOpenOffice,
                        onOpenDirectory = onOpenDirectory,
                    )
                    TAB_RANK -> LeaderboardRoute(onOpenPlayer = onOpenPlayer, onAddFriend = onAddFriend, onDuel = onDuel, onOpenDuel = onOpenDuel)
                    else -> ProfileRoute(
                        onEditProfile = onEditProfile,
                        onOpenFriends = onOpenFriends,
                        onOpenFriendCode = onAddFriend,
                        onOpenSettings = onOpenSettings,
                        onOpenClasses = onOpenClasses,
                        onOpenShop = onOpenShop,
                        onOpenMistakes = onOpenMistakes,
                        onOpenRank = { onSelect(TAB_RANK) },
                        onOpenCollection = { onSelect(TAB_COLLECTION) },
                        onOpenStreak = onOpenStreak,
                        onOpenMap = onOpenMap,
                        onChangeDistrict = onChangeDistrict,
                    )
                }
            }
        }
        DeshNavigationBar(mainTabs(), selected, onSelect = onSelect)
    }
    NewOfficeCards(onOpenOffice = onOpenOffice)
    LeagueResultOverlay()
    AnnouncementPopup(onAction = onAnnouncementAction)
}
