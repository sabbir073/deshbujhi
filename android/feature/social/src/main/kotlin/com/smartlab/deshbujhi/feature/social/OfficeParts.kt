package com.smartlab.deshbujhi.feature.social

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.Tag
import com.smartlab.deshbujhi.core.designsystem.component.TopicArt
import com.smartlab.deshbujhi.core.designsystem.component.softShadow
import com.smartlab.deshbujhi.core.designsystem.component.topicBrush
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.model.Office
import com.smartlab.deshbujhi.core.model.OfficeList
import com.smartlab.deshbujhi.core.model.OfficeRarity

private const val OFFICE_COLUMNS = 2

internal val OfficeCardShape = RoundedCornerShape(20.dp)
private val CardShape = OfficeCardShape

// The label of the big card sits on gold or white in both themes, so it keeps the dark ink of the light theme.
private val InkOnGold = Color(0xFF1B1640)

/** The office cards tab: how many cards are won, the way to the directory, and the cards. */
@Composable
internal fun OfficeGrid(offices: OfficeList, onOpen: (Office) -> Unit, onOpenDirectory: () -> Unit) {
    val colors = DeshTheme.colors
    LazyVerticalGrid(
        columns = GridCells.Fixed(OFFICE_COLUMNS),
        // Room under the last row for the shadows of the cards.
        contentPadding = PaddingValues(bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.office_count, localDigits(offices.owned), localDigits(offices.items.size)),
                    style = DeshTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    modifier = Modifier
                        .clip(Radius.full)
                        .clickable(role = Role.Button, onClick = onOpenDirectory)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(painterResource(DeshIcons.Search), null, tint = colors.textBrand, modifier = Modifier.size(18.dp))
                    Text(
                        stringResource(R.string.office_directory),
                        style = DeshTheme.typography.labelLarge,
                        color = colors.textBrand,
                    )
                }
            }
        }
        items(offices.items, key = { it.key }) { office ->
            if (office.owned) OfficeCell(office, onClick = { onOpen(office) }) else LockedOfficeCell()
        }
    }
}

@Composable
private fun OfficeCell(office: Office, onClick: () -> Unit) {
    OfficeFace(
        office,
        Modifier
            .fillMaxWidth()
            .softShadow(CardShape, raised = true)
            .clip(CardShape)
            .background(DeshTheme.colors.surface)
            .clickable(role = Role.Button, onClick = onClick),
    )
}

/** The face of a won card: the picture of its topic, the office's name and how rare the card is. */
@Composable
internal fun OfficeFace(office: Office, modifier: Modifier = Modifier) {
    val colors = DeshTheme.colors
    Column(modifier) {
        Box(
            modifier = Modifier.fillMaxWidth().height(104.dp).background(topicBrush(office.levelNumber)),
            contentAlignment = Alignment.Center,
        ) {
            TopicArt(office.levelNumber, 84.dp)
        }
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                localName(office.nameBn, office.nameEn).orEmpty(),
                style = DeshTheme.typography.labelLarge,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            RarityTag(office.rarity)
        }
    }
}

/** A card the player has not won yet: no name, no picture, only how to win it. */
@Composable
private fun LockedOfficeCell() {
    val colors = DeshTheme.colors
    val spoken = stringResource(R.string.office_locked_spoken)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(colors.surface)
            .semantics(mergeDescendants = true) { contentDescription = spoken },
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().height(104.dp).background(colors.surfaceMuted),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(DeshIcons.LockFilled), null, tint = colors.textTertiary, modifier = Modifier.size(34.dp))
        }
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("???", style = DeshTheme.typography.labelLarge, color = colors.textTertiary)
            Text(
                stringResource(R.string.office_locked_hint),
                style = DeshTheme.typography.caption,
                color = colors.textTertiary,
            )
        }
    }
}

@Composable
private fun RarityTag(rarity: OfficeRarity) {
    val colors = DeshTheme.colors
    val (label, container, content) = when (rarity) {
        OfficeRarity.SPECIAL -> Triple(R.string.office_rarity_special, colors.goldSoft, colors.goldStrong)
        OfficeRarity.RARE -> Triple(R.string.office_rarity_rare, colors.infoSoft, colors.info)
        OfficeRarity.COMMON -> Triple(R.string.office_rarity_common, colors.surfaceMuted, colors.textSecondary)
    }
    Text(
        stringResource(label),
        style = DeshTheme.typography.caption,
        color = content,
        modifier = Modifier.background(container, Radius.full).padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

/** The label on the big card of the office's own screen: gold for a rare or special card. */
@Composable
internal fun RarityBadge(rarity: OfficeRarity, modifier: Modifier = Modifier) {
    val label = when (rarity) {
        OfficeRarity.SPECIAL -> R.string.office_card_special
        OfficeRarity.RARE -> R.string.office_card_rare
        OfficeRarity.COMMON -> R.string.office_card_common
    }
    Tag(
        text = stringResource(label),
        container = if (rarity == OfficeRarity.COMMON) Color.White else DeshTheme.colors.gold,
        contentColor = InkOnGold,
        modifier = modifier,
        iconRes = DeshIcons.StarFilled.takeIf { rarity == OfficeRarity.SPECIAL },
    )
}
