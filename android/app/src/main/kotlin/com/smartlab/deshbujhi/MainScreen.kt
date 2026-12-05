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
import com.smartlab.deshbujhi.feature.home.HomeRoute

private const val TAB_HOME = 0

/** The four main tabs and the bar that switches between them. Each tab keeps its own state. */
@Composable
fun MainScreen(onOpenLevel: (Int) -> Unit, onOpenSignIn: () -> Unit, modifier: Modifier = Modifier) {
    var selected by rememberSaveable { mutableIntStateOf(TAB_HOME) }
    val tabStates = rememberSaveableStateHolder()
    val tabs = listOf(
        NavTab(stringResource(R.string.tab_home), DeshIcons.Home, DeshIcons.HomeFilled),
        NavTab(stringResource(R.string.tab_rank), DeshIcons.Leaderboard, DeshIcons.LeaderboardFilled),
        NavTab(stringResource(R.string.tab_collection), DeshIcons.MenuBook, DeshIcons.CollectionsBookmarkFilled),
        NavTab(stringResource(R.string.tab_profile), DeshIcons.Person, DeshIcons.PersonFilled),
    )

    Column(modifier.fillMaxSize().background(DeshTheme.colors.canvas)) {
        Box(
            Modifier
                .weight(1f)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
        ) {
            tabStates.SaveableStateProvider(selected) {
                when (selected) {
                    TAB_HOME -> HomeRoute(onOpenLevel = onOpenLevel, onOpenSignIn = onOpenSignIn)
                    else -> ComingSoonTab()
                }
            }
        }
        DeshNavigationBar(tabs, selected, onSelect = { selected = it })
    }
}
