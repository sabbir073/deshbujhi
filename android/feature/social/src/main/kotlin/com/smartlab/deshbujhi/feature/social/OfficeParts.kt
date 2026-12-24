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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smartlab.deshbujhi.core.designsystem.DeshIcons
import com.smartlab.deshbujhi.core.designsystem.DeshTheme
import com.smartlab.deshbujhi.core.designsystem.Ink
import com.smartlab.deshbujhi.core.designsystem.Radius
import com.smartlab.deshbujhi.core.designsystem.component.BannerScene
import com.smartlab.deshbujhi.core.designsystem.component.SurfaceCard
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.onGold
import com.smartlab.deshbujhi.core.designsystem.scene.ScenePalette
import com.smartlab.deshbujhi.core.designsystem.scene.scenePalette
import com.smartlab.deshbujhi.core.model.Office
import com.smartlab.deshbujhi.core.model.OfficeList
import com.smartlab.deshbujhi.core.model.OfficeRarity

private const val OFFICE_COLUMNS = 2

internal val OfficeCardShape = RoundedCornerShape(20.dp)
private val CardShape = OfficeCardShape

/** The office cards tab: how many cards are won, the way to the directory, and the cards. */
@Composable
internal fun OfficeGrid(offices: OfficeList, onOpen: (Office) -> Unit, onOpenDirectory: () -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(OFFICE_COLUMNS),
        // Room under the last row for the shadows of the cards.
        contentPadding = PaddingValues(bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DirectoryCard(onOpenDirectory)
                Text(
                    stringResource(R.string.office_count, localDigits(offices.owned), localDigits(offices.items.size)),
                    style = DeshTheme.typography.titleSmall,
                    color = DeshTheme.colors.textPrimary,
                )
            }
        }
        items(offices.items, key = { it.key }) { office ->
            if (office.owned) OfficeCell(office, onClick = { onOpen(office) }) else LockedOfficeCell()
        }
    }
}

/** The way to the directory, where every office can be found by the job it does. */
@Composable
private fun DirectoryCard(onClick: () -> Unit) {
    val colors = DeshTheme.colors
    SurfaceCard(Modifier.fillMaxWidth(), color = colors.gold, contentPadding = PaddingValues(12.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(44.dp).background(Ink, Radius.md), contentAlignment = Alignment.Center) {
                Icon(painterResource(DeshIcons.AccountBalanceFilled), null, tint = colors.gold, modifier = Modifier.size(24.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.office_directory_title), style = DeshTheme.typography.titleSmall, color = colors.onGold)
                Text(stringResource(R.string.office_directory_body), style = DeshTheme.typography.bodyMedium, color = colors.onGold)
            }
            Icon(painterResource(DeshIcons.ChevronRight), null, tint = colors.onGold, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun OfficeCell(office: Office, onClick: () -> Unit) {
    OfficeFace(
        office,
        Modifier
            .fillMaxWidth()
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
        BannerScene(Modifier.fillMaxWidth().height(110.dp), palette = officePalette(office.levelNumber), level = office.levelNumber)
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                localName(office.nameBn, office.nameEn).orEmpty(),
                style = DeshTheme.typography.titleSmall,
                color = colors.textPrimary,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            RarityLine(office.rarity)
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
            .heightIn(min = 186.dp)
            .clip(CardShape)
            .background(colors.surface)
            .padding(12.dp)
            .semantics(mergeDescendants = true) { contentDescription = spoken },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Icon(painterResource(DeshIcons.LockFilled), null, tint = colors.textSecondary, modifier = Modifier.size(32.dp))
        Text(
            stringResource(R.string.office_locked_hint),
            style = DeshTheme.typography.labelSmall,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

/** How rare a card is, in words and in colour. */
@Composable
internal fun RarityLine(rarity: OfficeRarity, modifier: Modifier = Modifier, long: Boolean = false) {
    val label = when (rarity) {
        OfficeRarity.SPECIAL -> if (long) R.string.office_card_special else R.string.office_rarity_special
        OfficeRarity.RARE -> if (long) R.string.office_card_rare else R.string.office_rarity_rare
        OfficeRarity.COMMON -> if (long) R.string.office_card_common else R.string.office_rarity_common
    }
    Text(
        stringResource(label),
        style = if (long) DeshTheme.typography.labelMedium else DeshTheme.typography.labelSmall,
        color = if (rarity == OfficeRarity.SPECIAL) DeshTheme.colors.coral else DeshTheme.colors.textBrand,
        modifier = modifier,
    )
}

/** The light over an office, which changes from level to level so the cards differ. */
@Composable
internal fun officePalette(levelNumber: Int): ScenePalette = when (levelNumber.mod(3)) {
    1 -> scenePalette()
    2 -> scenePalette(ScenePalette.Dawn)
    else -> scenePalette(ScenePalette.Late)
}
