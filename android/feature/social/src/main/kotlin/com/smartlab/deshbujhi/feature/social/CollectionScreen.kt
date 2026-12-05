package com.smartlab.deshbujhi.feature.social

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.DeshProgressBar
import com.smartlab.deshbujhi.core.designsystem.component.DeshSegmentedTabs
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.LoadingScreen
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.Medal
import com.smartlab.deshbujhi.core.designsystem.component.MessageScreen
import com.smartlab.deshbujhi.core.designsystem.component.softShadow
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.Badge
import com.smartlab.deshbujhi.core.model.BadgeList
import com.smartlab.deshbujhi.core.model.WonComment

private const val BADGE_COLUMNS = 3

private val CardShape = RoundedCornerShape(20.dp)

/** The Collection tab: badges, office cards and comment cards, with the mistakes list one tap away. */
@Composable
fun CollectionRoute(
    onBack: () -> Unit,
    onOpenMistakes: () -> Unit,
    onOpenOffice: (key: String) -> Unit,
    onOpenDirectory: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CollectionViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }

    // The key of the badge whose sheet is open; the badge itself is read from the fresh list.
    var openBadge by rememberSaveable { mutableStateOf<String?>(null) }

    Column(modifier.fillMaxSize().background(DeshTheme.colors.canvas)) {
        DeshTopBar(stringResource(R.string.col_title), onBack, stringResource(R.string.col_back)) {
            MistakesButton(onOpenMistakes)
        }
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            DeshSegmentedTabs(
                labels = listOf(
                    stringResource(R.string.col_tab_badges),
                    stringResource(R.string.col_tab_offices),
                    stringResource(R.string.col_tab_comments),
                ),
                selected = state.tab.ordinal,
                onSelect = { viewModel.select(CollectionTab.entries[it]) },
            )
            when (state.tab) {
                CollectionTab.BADGES -> ShelfContent(state.badges, viewModel::load) { badges ->
                    BadgeGrid(badges, onOpen = { openBadge = it.key })
                }
                CollectionTab.OFFICES -> ShelfContent(state.offices, viewModel::load) { offices ->
                    OfficeGrid(offices, onOpen = { onOpenOffice(it.key) }, onOpenDirectory = onOpenDirectory)
                }
                CollectionTab.COMMENTS -> ShelfContent(state.comments, viewModel::load) { comments ->
                    if (comments.isEmpty()) {
                        EmptyShelf(
                            title = stringResource(R.string.col_comments_empty_title),
                            body = stringResource(R.string.col_comments_empty_body),
                        )
                    } else {
                        CommentList(comments)
                    }
                }
            }
        }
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
            .background(colors.primarySoft)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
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
        is Shelf.Failed -> MessageScreen(
            title = stringResource(if (shelf.offline) R.string.social_offline_title else R.string.social_error_title),
            message = stringResource(if (shelf.offline) R.string.social_offline_body else R.string.social_error_body),
            actionLabel = stringResource(R.string.social_retry),
            onAction = onRetry,
        )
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
            // The grid's own gap and this make the 14dp the design leaves under the progress card.
            BadgeProgress(badges.earned, badges.items.size, Modifier.padding(bottom = 2.dp))
        }
        items(badges.items, key = { it.key }) { badge ->
            BadgeCell(badge, onClick = { onOpen(badge) })
        }
    }
}

@Composable
private fun BadgeProgress(earned: Int, total: Int, modifier: Modifier = Modifier) {
    val colors = DeshTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .softShadow(CardShape)
            .clip(CardShape)
            .background(colors.surface)
            .padding(14.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(painterResource(DeshIcons.TrophyFilled), null, tint = colors.gold, modifier = Modifier.size(32.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                stringResource(R.string.col_badges_earned, localDigits(earned)),
                style = DeshTheme.typography.titleSmall,
                color = colors.textPrimary,
            )
            DeshProgressBar(
                fraction = if (total == 0) 0f else earned.toFloat() / total,
                modifier = Modifier.fillMaxWidth().padding(end = 26.dp),
            )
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
            .then(if (badge.earned) Modifier.softShadow(CardShape) else Modifier)
            .clip(CardShape)
            .background(if (badge.earned) colors.surface else colors.surfaceMuted)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(12.dp)
            .semantics(mergeDescendants = true) { contentDescription = spoken },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Medal(badge.icon, badge.color, 60.dp, locked = !badge.earned)
        Text(
            title,
            style = DeshTheme.typography.labelSmall,
            color = if (badge.earned) colors.textPrimary else colors.textTertiary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CommentList(comments: List<WonComment>) {
    val locale = LocalConfiguration.current.locales[0]
    LazyColumn(
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(comments, key = { it.levelNumber }) { comment ->
            CommentBanner(
                label = stringResource(
                    R.string.col_comment_label,
                    localDigits(comment.levelNumber),
                    localName(comment.levelTitleBn, comment.levelTitleEn).orEmpty(),
                    localDigits(shortDate(comment.passedAtEpochMillis, locale)),
                ),
                title = comment.title,
                text = comment.text,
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
