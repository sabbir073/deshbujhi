package com.smartlab.deshbujhi

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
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

private const val TAB_HOME = 0
private const val TAB_RANK = 1
private const val TAB_COLLECTION = 2
private const val TAB_PROFILE = 3

/** The four main tabs and the bar that switches between them. Each tab keeps its own state. */
@Composable
fun MainScreen(
    onOpenLevel: (Int) -> Unit,
    onOpenSignIn: () -> Unit,
    onOpenMistakes: () -> Unit,
    onOpenOffice: (key: String) -> Unit,
    onOpenDirectory: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenStreak: () -> Unit,
    onOpenDaily: () -> Unit,
    onOpenEvent: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenPlayer: (userId: String) -> Unit,
    onAddFriend: () -> Unit,
    onDuel: (userId: String) -> Unit,
    onOpenDuel: (code: String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenClasses: () -> Unit,
    onOpenInbox: () -> Unit,
    onAnnouncementAction: (AnnouncementAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selected by rememberSaveable { mutableIntStateOf(TAB_HOME) }
    val tabStates = rememberSaveableStateHolder()
    val tabs = listOf(
        NavTab(stringResource(R.string.tab_home), DeshIcons.Home, DeshIcons.HomeFilled),
        NavTab(stringResource(R.string.tab_rank), DeshIcons.Leaderboard, DeshIcons.LeaderboardFilled),
        NavTab(stringResource(R.string.tab_collection), DeshIcons.MenuBook, DeshIcons.CollectionsBookmarkFilled),
        NavTab(stringResource(R.string.tab_profile), DeshIcons.Person, DeshIcons.PersonFilled),
    )

    Column(modifier.fillMaxSize().background(DeshTheme.colors.canvas)) {
        // Home and the profile draw their own tops under the status bar; the other tabs start below it.
        val sides = if (selected == TAB_PROFILE || selected == TAB_HOME) WindowInsetsSides.Horizontal else WindowInsetsSides.Top + WindowInsetsSides.Horizontal
        Box(Modifier.weight(1f).windowInsetsPadding(WindowInsets.safeDrawing.only(sides))) {
            tabStates.SaveableStateProvider(selected) {
                when (selected) {
                    TAB_HOME -> HomeRoute(onOpenLevel = onOpenLevel, onOpenSignIn = onOpenSignIn, onOpenShop = onOpenShop, onOpenStreak = onOpenStreak, onOpenDaily = onOpenDaily, onOpenEvent = onOpenEvent, onOpenInbox = onOpenInbox)
                    TAB_COLLECTION -> CollectionRoute(
                        onBack = { selected = TAB_HOME },
                        onOpenMistakes = onOpenMistakes,
                        onOpenOffice = onOpenOffice,
                        onOpenDirectory = onOpenDirectory,
                    )
                    TAB_RANK -> LeaderboardRoute(onOpenPlayer = onOpenPlayer, onAddFriend = onAddFriend, onDuel = onDuel, onOpenDuel = onOpenDuel)
                    else -> ProfileRoute(onEditProfile = onEditProfile, onOpenFriendCode = onAddFriend, onOpenSettings = onOpenSettings, onOpenClasses = onOpenClasses)
                }
            }
        }
        DeshNavigationBar(tabs, selected, onSelect = { selected = it })
    }
    NewOfficeCards(onOpenOffice = onOpenOffice)
    LeagueResultOverlay()
    AnnouncementPopup(onAction = onAnnouncementAction)
}
