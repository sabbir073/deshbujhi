package com.smartlab.deshbujhi.feature.social

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.BadgeStamp
import com.smartlab.deshbujhi.core.designsystem.component.DeshChip
import com.smartlab.deshbujhi.core.designsystem.component.FailedScreen
import com.smartlab.deshbujhi.core.designsystem.component.FittingText
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.PostcardTile
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.Badge
import com.smartlab.deshbujhi.core.model.BadgeList
import com.smartlab.deshbujhi.core.model.WonComment

private const val BADGE_COLUMNS = 3
private const val POSTCARD_COLUMNS = 2

/** The Collection tab: badges, office cards and comment cards, with the mistakes list one tap away. */
@Composable
fun CollectionRoute(
    onOpenMistakes: () -> Unit,
    onOpenOffice: (key: String) -> Unit,
    onOpenDirectory: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CollectionViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val player by viewModel.player.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }

    // The key of the badge whose sheet is open; the badge itself is read from the fresh list.
    var openBadge by rememberSaveable { mutableStateOf<String?>(null) }

    // The key of the level whose postcard is open.
    var openPostcard by rememberSaveable { mutableStateOf<Int?>(null) }

    Column(modifier.fillMaxSize().background(DeshTheme.colors.canvas).padding(horizontal = 24.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            FittingText(
                stringResource(R.string.col_title),
                DeshTheme.typography.display,
                DeshTheme.colors.textPrimary,
                Modifier.weight(1f).semantics { heading() },
                maxLines = 1,
            )
            MistakesButton(onOpenMistakes)
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = 8.dp).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CollectionTab.entries.forEach { tab ->
                val label = when (tab) {
                    CollectionTab.POSTCARDS -> R.string.col_tab_comments
                    CollectionTab.BADGES -> R.string.col_tab_badges
                    CollectionTab.OFFICES -> R.string.col_tab_offices
                }
                DeshChip(stringResource(label), selected = tab == state.tab, onClick = { viewModel.select(tab) })
            }
        }
        when (state.tab) {
            CollectionTab.BADGES -> ShelfContent(state.badges, viewModel::load) { badges ->
                BadgeGrid(badges, onOpen = { openBadge = it.key })
            }
            CollectionTab.OFFICES -> ShelfContent(state.offices, viewModel::load) { offices ->
                OfficeGrid(offices, onOpen = { onOpenOffice(it.key) }, onOpenDirectory = onOpenDirectory)
            }
            CollectionTab.POSTCARDS -> ShelfContent(state.comments, viewModel::load) { comments ->
                if (comments.isEmpty()) {
                    EmptyShelf(
                        title = stringResource(R.string.col_comments_empty_title),
                        body = stringResource(R.string.col_comments_empty_body),
                    )
                } else {
                    PostcardGrid(comments, onOpen = { openPostcard = it.levelNumber })
                }
            }
        }
    }

    (state.comments as? Shelf.Ready)?.value?.firstOrNull { it.levelNumber == openPostcard }?.let { comment ->
        PostcardDialog(comment, player, onDismiss = { openPostcard = null })
    }
    val badge = (state.badges as? Shelf.Ready)?.value?.items?.firstOrNull { it.key == openBadge }
    if (badge != null) {
        BadgeSheet(badge, onDismiss = { openBadge = null })
    }
}

/** The way to the list of questions the player got wrong, which also lives in the collection. */
@Composable
private fun MistakesButton(onClick: () -> Unit) {
    val colors = DeshTheme.colors
    Row(
        modifier = Modifier
            .clip(Radius.full)
            .background(colors.surface)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(painterResource(DeshIcons.Quiz), null, tint = colors.textBrand, modifier = Modifier.size(18.dp))
        Text(stringResource(R.string.col_mistakes), style = DeshTheme.typography.labelMedium, color = colors.textBrand)
    }
}

@Composable
internal fun <T> ShelfContent(shelf: Shelf<T>, onRetry: () -> Unit, content: @Composable (T) -> Unit) {
    when (shelf) {
        Shelf.Loading -> LoadingScreen()
        is Shelf.Failed -> FailedScreen(offline = shelf.offline, onRetry = onRetry)
        is Shelf.Ready -> content(shelf.value)
    }
}

@Composable
private fun BadgeGrid(badges: BadgeList, onOpen: (Badge) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(BADGE_COLUMNS),
        contentPadding = PaddingValues(bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "progress", span = { GridItemSpan(maxLineSpan) }) {
            Text(
                stringResource(R.string.col_badges_earned, localDigits(badges.earned)),
                style = DeshTheme.typography.titleSmall,
                color = DeshTheme.colors.textPrimary,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        items(badges.items, key = { it.key }) { badge ->
            BadgeCell(badge, onClick = { onOpen(badge) })
        }
    }
}

@Composable
private fun BadgeCell(badge: Badge, onClick: () -> Unit) {
    val colors = DeshTheme.colors
    val title = localName(badge.titleBn, badge.titleEn).orEmpty()
    val spoken = if (badge.earned) title else stringResource(R.string.col_badge_locked_spoken, title)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = spoken },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        BadgeStamp(badge.icon, badge.color, Modifier.fillMaxWidth(), locked = !badge.earned)
        Text(
            title,
            style = DeshTheme.typography.labelSmall,
            color = if (badge.earned) colors.textPrimary else colors.textSecondary,
            textAlign = TextAlign.Center,
            // Always two lines high, so every stamp in a row has the same height.
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** The postcards of the passed levels, the newest first as the server sends them. */
@Composable
private fun PostcardGrid(comments: List<WonComment>, onOpen: (WonComment) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(POSTCARD_COLUMNS),
        contentPadding = PaddingValues(top = 10.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(comments, key = { it.levelNumber }) { comment ->
            PostcardTile(
                comment.levelNumber,
                localName(comment.levelTitleBn, comment.levelTitleEn).orEmpty(),
                Modifier.fillMaxWidth(),
                onClick = { onOpen(comment) },
            )
        }
    }
}

@Composable
internal fun EmptyShelf(title: String, body: String) {
    Box(Modifier.fillMaxSize().padding(bottom = 48.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Mascot(MascotPose.Think, 140.dp)
            Text(title, style = DeshTheme.typography.titleLarge, color = DeshTheme.colors.textPrimary, textAlign = TextAlign.Center)
            Text(body, style = DeshTheme.typography.bodyLarge, color = DeshTheme.colors.textSecondary, textAlign = TextAlign.Center)
        }
    }
}
