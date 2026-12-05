package com.smartlab.deshbujhi.feature.social

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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
import com.smartlab.deshbujhi.core.designsystem.component.DeshButton
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonSize
import com.smartlab.deshbujhi.core.designsystem.component.DeshButtonStyle
import com.smartlab.deshbujhi.core.designsystem.component.DeshDialog
import com.smartlab.deshbujhi.core.designsystem.component.DeshTopBar
import com.smartlab.deshbujhi.core.designsystem.component.FrameArt
import com.smartlab.deshbujhi.core.designsystem.component.FrameRing
import com.smartlab.deshbujhi.core.designsystem.component.Mascot
import com.smartlab.deshbujhi.core.designsystem.component.MascotPose
import com.smartlab.deshbujhi.core.designsystem.component.pressEdge
import com.smartlab.deshbujhi.core.designsystem.component.softShadow
import com.smartlab.deshbujhi.core.designsystem.localDigits
import com.smartlab.deshbujhi.core.designsystem.localGrouped
import com.smartlab.deshbujhi.core.model.Shop
import com.smartlab.deshbujhi.core.model.ShopItem
import com.smartlab.deshbujhi.core.model.ShopItemKind

private val BalanceShape = RoundedCornerShape(24.dp)
private val ItemShape = RoundedCornerShape(20.dp)
private val IconShape = RoundedCornerShape(16.dp)
private val PriceEdge = Color(0xFF3B24B8)
private val BalanceTop = Color(0xFF6A4BFF)
private val BalanceBottom = Color(0xFF2A1B7A)

/**
 * The gradient of the balance card. The design turns it 161 degrees, so on this wide card
 * it runs almost from top to bottom, as a CSS gradient of that angle would.
 */
private fun balanceBrush(size: Size): Brush {
    val angle = Math.toRadians(BALANCE_GRADIENT_DEGREES)
    val across = kotlin.math.sin(angle).toFloat()
    val down = -kotlin.math.cos(angle).toFloat()
    val half = (kotlin.math.abs(size.width * across) + kotlin.math.abs(size.height * down)) / 2
    val centre = Offset(size.width / 2, size.height / 2)
    return Brush.linearGradient(
        BALANCE_GRADIENT_START to BalanceTop,
        BALANCE_GRADIENT_END to BalanceBottom,
        start = Offset(centre.x - across * half, centre.y - down * half),
        end = Offset(centre.x + across * half, centre.y + down * half),
    )
}

/** The coin shop: streak shields and profile frames, bought with the coins won in the game. */
@Composable
fun ShopRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ShopViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }

    Column(modifier.fillMaxSize().background(DeshTheme.colors.canvas).safeDrawingPadding()) {
        DeshTopBar(stringResource(R.string.shop_title), onBack, stringResource(R.string.office_back))
        ShelfContent(state.shop, viewModel::load) { shop ->
            ShopContent(shop, onPick = viewModel::pick)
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
private fun ShopContent(shop: Shop, onPick: (ShopItem) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Balance(shop.coins)
        if (shop.shieldPacks.isNotEmpty()) {
            SectionTitle(stringResource(R.string.shop_section_shields))
            shop.shieldPacks.forEach { pack -> ShieldPackRow(pack, onClick = { onPick(pack) }) }
        }
        if (shop.frames.isNotEmpty()) {
            SectionTitle(stringResource(R.string.shop_section_frames))
            // Three frames share a row, as the design lays them out.
            shop.frames.chunked(FRAMES_PER_ROW).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { frame -> FrameCard(frame, onClick = { onPick(frame) }, Modifier.weight(1f)) }
                    repeat(FRAMES_PER_ROW - row.size) { Box(Modifier.weight(1f)) }
                }
            }
        }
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(BalanceShape)
            .drawBehind { drawRect(balanceBrush(size)) }
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            Modifier.weight(1f).semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                stringResource(R.string.shop_your_coins),
                style = DeshTheme.typography.bodySmall,
                color = Color.White.copy(alpha = LABEL_ALPHA),
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(
                    painterResource(DeshIcons.PaidFilled),
                    contentDescription = null,
                    tint = DeshTheme.colors.gold,
                    modifier = Modifier.size(28.dp),
                )
                Text(localGrouped(coins.toLong()), style = DeshTheme.typography.display, color = Color.White, maxLines = 1)
            }
        }
        Mascot(MascotPose.Default, size = 90.dp)
    }
}

@Composable
private fun ShieldPackRow(pack: ShopItem, onClick: () -> Unit) {
    val colors = DeshTheme.colors
    val price = stringResource(R.string.shop_price_description, localDigits(pack.price))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .softShadow(ItemShape)
            .clip(ItemShape)
            .background(colors.surface)
            .then(if (pack.bestValue) Modifier.border(2.dp, colors.gold, ItemShape) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(14.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(56.dp).background(colors.infoSoft, IconShape), contentAlignment = Alignment.Center) {
            Icon(painterResource(DeshIcons.ShieldFilled), null, tint = colors.info, modifier = Modifier.size(32.dp))
        }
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
                color = if (pack.bestValue) colors.goldStrong else colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            modifier = Modifier
                .padding(bottom = 4.dp)
                .pressEdge(PriceEdge, 4.dp, PRICE_CORNER)
                .background(colors.primary, Radius.full)
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .semantics { contentDescription = price },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(painterResource(DeshIcons.PaidFilled), null, tint = colors.gold, modifier = Modifier.size(18.dp))
            Text(localDigits(pack.price), style = DeshTheme.typography.labelLarge, color = colors.textOnPrimary)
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
            .softShadow(ItemShape)
            .clip(ItemShape)
            .background(colors.surface)
            .then(if (item.equipped) Modifier.border(2.dp, colors.primary, ItemShape) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(12.dp)
            .semantics(mergeDescendants = true) { contentDescription = name },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FrameRing(art, 64.dp)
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
            Box(Modifier.size(56.dp).background(colors.infoSoft, IconShape), contentAlignment = Alignment.Center) {
                Icon(painterResource(DeshIcons.ShieldFilled), null, tint = colors.info, modifier = Modifier.size(32.dp))
            }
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
private const val LABEL_ALPHA = 0.8f
private const val BALANCE_GRADIENT_DEGREES = 160.9
private const val BALANCE_GRADIENT_START = 0.143f
private const val BALANCE_GRADIENT_END = 0.857f
private val PRICE_CORNER = 999.dp
