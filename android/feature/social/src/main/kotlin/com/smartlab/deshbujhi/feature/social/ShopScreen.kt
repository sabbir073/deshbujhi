package com.smartlab.deshbujhi.feature.social

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.smartlab.deshbujhi.core.designsystem.component.AvatarArt
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonSize
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshDialog
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.FrameArt
import com.smartlab.deshbujhi.core.designsystem.component.FrameRing
import com.smartlab.deshbujhi.core.designsystem.component.FramedAvatar
import com.smartlab.deshbujhi.core.designsystem.component.IconTile
import com.smartlab.deshbujhi.core.designsystem.component.LandscapeScene
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.ScenePage
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.onGold
import com.smartlab.deshbujhi.core.designsystem.localGrouped
import com.smartlab.deshbujhi.core.model.Shop
import com.smartlab.deshbujhi.core.model.ShopItem
import com.smartlab.deshbujhi.core.model.ShopItemKind

private val ItemShape = RoundedCornerShape(24.dp)

/** The coin shop: streak shields and profile frames, bought with the coins won in the game. */
@Composable
fun ShopRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ShopViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }

    val shelf = state.shop
    if (shelf is Shelf.Ready) {
        ShopContent(shelf.value, onBack, onPick = viewModel::pick, modifier)
    } else {
        Column(modifier.fillMaxSize().background(DeshTheme.colors.canvas).safeDrawingPadding()) {
            DeshTopBar(stringResource(R.string.shop_title), onBack, stringResource(R.string.office_back))
            ShelfContent(shelf, viewModel::load) {}
        }
    }

    state.confirming?.let { item ->
        (state.shop as? Shelf.Ready)?.value?.let { shop ->
            BuyDialog(item, shop, onBuy = viewModel::buyConfirmed, onDismiss = viewModel::dismiss)
        }
    }
    state.notice?.let { NoticeDialog(it, onDismiss = viewModel::dismiss) }
}

@Composable
private fun ShopContent(shop: Shop, onBack: () -> Unit, onPick: (ShopItem) -> Unit, modifier: Modifier) {
    ScenePage(
        sheetTop = 280.dp,
        modifier = modifier,
        scene = { LandscapeScene(level = null, sunX = 330f, sunAbove = 130f, sunRadius = 58f, pose = MascotPose.Wave) },
        header = {
            Column {
                DeshTopBar(stringResource(R.string.shop_title), onBack, stringResource(R.string.office_back), contentColor = Color.White)
                Balance(shop.coins)
            }
        },
    ) {
        if (shop.shieldPacks.isNotEmpty()) {
            SectionTitle(stringResource(R.string.shop_section_shields))
            shop.shieldPacks.forEach { pack -> ShieldPackRow(pack, affordable = pack.price <= shop.coins, onClick = { onPick(pack) }) }
        }
        if (shop.frames.isNotEmpty()) {
            SectionTitle(stringResource(R.string.shop_section_frames))
            // Three frames share a row, as the design lays them out.
            shop.frames.chunked(FRAMES_PER_ROW).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { frame -> FrameCard(frame, onClick = { onPick(frame) }, Modifier.weight(1f)) }
                    repeat(FRAMES_PER_ROW - row.size) { Box(Modifier.weight(1f)) }
                }
            }
        }
        Text(
            stringResource(R.string.shop_only_play),
            style = DeshTheme.typography.bodyMedium,
            color = DeshTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = DeshTheme.typography.titleMedium,
        color = DeshTheme.colors.textPrimary,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun Balance(coins: Int) {
    val label = stringResource(R.string.shop_your_coins)
    Row(
        Modifier.padding(start = 24.dp).semantics(mergeDescendants = true) { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(painterResource(DeshIcons.PaidFilled), null, tint = DeshTheme.colors.gold, modifier = Modifier.size(40.dp))
        Text(localGrouped(coins.toLong()), style = DeshTheme.typography.hero, color = Color.White, maxLines = 1)
    }
}

@Composable
private fun ShieldPackRow(pack: ShopItem, affordable: Boolean, onClick: () -> Unit) {
    val colors = DeshTheme.colors
    val price = stringResource(R.string.shop_price_description, localDigits(pack.price))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(ItemShape)
            .background(colors.surface)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(14.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconTile(DeshIcons.ShieldFilled, tint = colors.goldStrong)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(R.string.shop_shield_pack, localDigits(pack.quantity)),
                style = DeshTheme.typography.titleSmall,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                when {
                    pack.bestValue -> stringResource(R.string.shop_best_value)
                    pack.quantity == 1 -> stringResource(R.string.shop_shield_one_body)
                    else -> stringResource(R.string.shop_shield_many_body, localDigits(pack.quantity))
                },
                style = DeshTheme.typography.bodySmall,
                color = if (pack.bestValue) colors.textBrand else colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            modifier = Modifier
                .background(if (affordable) colors.gold else colors.surfaceMuted, Radius.full)
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .semantics { contentDescription = price },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val content = if (affordable) colors.onGold else colors.textSecondary
            Icon(painterResource(DeshIcons.PaidFilled), null, tint = content, modifier = Modifier.size(20.dp))
            Text(localDigits(pack.price), style = DeshTheme.typography.labelMedium, color = content)
        }
    }
}

@Composable
private fun FrameCard(item: ShopItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = DeshTheme.colors
    // A frame this version cannot draw is not sold.
    val art = FrameArt.of(item.color) ?: return Box(modifier)
    val name = stringResource(frameName(art))
    Column(
        modifier = modifier
            .clip(ItemShape)
            .background(colors.surface)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(12.dp)
            .semantics(mergeDescendants = true) { contentDescription = name },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FramedAvatar(AvatarArt.of(null, art.key), 84.dp, Color.Transparent, frame = art)
        when {
            item.equipped -> Text(
                stringResource(R.string.shop_wearing),
                style = DeshTheme.typography.labelMedium,
                color = colors.textBrand,
                maxLines = 1,
            )
            item.owned -> Text(
                stringResource(R.string.shop_owned),
                style = DeshTheme.typography.labelMedium,
                color = colors.successStrong,
                maxLines = 1,
            )
            else -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(painterResource(DeshIcons.PaidFilled), null, tint = colors.gold, modifier = Modifier.size(14.dp))
                Text(localDigits(item.price), style = DeshTheme.typography.labelMedium, color = colors.textPrimary)
            }
        }
    }
}

private fun frameName(art: FrameArt): Int = when (art) {
    FrameArt.Gold -> R.string.shop_frame_gold
    FrameArt.Green -> R.string.shop_frame_green
    FrameArt.Purple -> R.string.shop_frame_purple
}

@Composable
private fun BuyDialog(item: ShopItem, shop: Shop, onBuy: () -> Unit, onDismiss: () -> Unit) {
    val colors = DeshTheme.colors
    val frame = FrameArt.of(item.color)
    val name = if (item.kind == ShopItemKind.FRAME && frame != null) {
        stringResource(frameName(frame))
    } else {
        stringResource(R.string.shop_shield_pack, localDigits(item.quantity))
    }
    DeshDialog(onDismiss) {
        if (frame != null) {
            FrameRing(frame, 64.dp)
        } else {
            IconTile(DeshIcons.ShieldFilled, tint = colors.goldStrong)
        }
        Text(
            stringResource(R.string.shop_buy_title, name),
            style = DeshTheme.typography.titleLarge,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            if (item.kind == ShopItemKind.SHIELD) {
                stringResource(
                    R.string.shop_buy_shield_body,
                    localDigits(item.price),
                    localDigits(shop.shields),
                    localDigits(shop.shieldLimit),
                )
            } else {
                stringResource(R.string.shop_buy_frame_body, localDigits(item.price))
            },
            style = DeshTheme.typography.bodyLarge,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        DeshButton(stringResource(R.string.shop_buy_confirm), onBuy, Modifier.fillMaxWidth())
        DeshButton(
            stringResource(R.string.shop_cancel),
            onDismiss,
            Modifier.fillMaxWidth(),
            style = DeshButtonStyle.Ghost,
            size = DeshButtonSize.Medium,
        )
    }
}

@Composable
private fun NoticeDialog(notice: ShopNotice, onDismiss: () -> Unit) {
    val colors = DeshTheme.colors
    val (title, body) = when (notice) {
        is ShopNotice.NotEnoughCoins ->
            stringResource(R.string.shop_poor_title) to stringResource(R.string.shop_poor_body, localDigits(notice.missing))
        is ShopNotice.ShieldLimit ->
            stringResource(R.string.shop_limit_title) to stringResource(R.string.shop_limit_body, localDigits(notice.limit))
        is ShopNotice.Failed -> stringResource(R.string.shop_failed_title) to stringResource(
            if (notice.offline) R.string.social_offline_body else R.string.shop_failed_body,
        )
    }
    DeshDialog(onDismiss) {
        Mascot(if (notice is ShopNotice.Failed) MascotPose.Sad else MascotPose.Think, size = 120.dp)
        Text(
            title,
            style = DeshTheme.typography.titleLarge,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(body, style = DeshTheme.typography.bodyLarge, color = colors.textSecondary, textAlign = TextAlign.Center)
        DeshButton(stringResource(R.string.shop_ok), onDismiss, Modifier.fillMaxWidth())
    }
}

private const val FRAMES_PER_ROW = 3
