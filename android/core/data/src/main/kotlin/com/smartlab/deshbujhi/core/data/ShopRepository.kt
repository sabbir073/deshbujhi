package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.Shop
import com.smartlab.deshbujhi.core.model.ShopItem
import com.smartlab.deshbujhi.core.model.ShopItemKind
import com.smartlab.deshbujhi.core.network.PlayApi
import com.smartlab.deshbujhi.core.network.apiCall
import com.smartlab.deshbujhi.core.network.dto.ShopDto
import com.smartlab.deshbujhi.core.network.dto.WearFrameRequest
import javax.inject.Inject
import javax.inject.Singleton

/** The coin shop: streak shields and profile frames, paid for with coins won in the game. */
@Singleton
class ShopRepository @Inject internal constructor(
    private val api: PlayApi,
    private val session: SessionRepository,
) {
    suspend fun shop(): Shop = apiCall { api.shop() }.toModel()

    /** Buys an item and returns the shop as it is afterwards. */
    suspend fun buy(itemKey: String): Shop = apiCall { api.buyShopItem(itemKey) }.toModel().also { refreshPlayer() }

    /** Wears a frame the player owns. A null key takes the frame off. */
    suspend fun wearFrame(itemKey: String?): Shop =
        apiCall { api.wearFrame(WearFrameRequest(itemKey)) }.toModel().also { refreshPlayer() }

    /** The purchase is done whether or not the profile reloads, so a failure here is not the shop's. */
    private suspend fun refreshPlayer() {
        try {
            session.refreshPlayer()
        } catch (_: AppError) {
            // The home screen reloads the player when it comes back into view.
        }
    }

    private fun ShopDto.toModel() = Shop(
        coins = coins,
        shields = shields,
        shieldLimit = shieldLimit,
        // An item of a kind this version does not know is left out of the shop.
        items = items.mapNotNull { dto ->
            val kind = ShopItemKind.entries.firstOrNull { it.name.equals(dto.kind, ignoreCase = true) }
                ?: return@mapNotNull null
            ShopItem(
                key = dto.key,
                kind = kind,
                price = dto.price,
                quantity = dto.quantity,
                color = dto.color,
                bestValue = dto.bestValue,
                owned = dto.owned,
                equipped = dto.equipped,
            )
        },
    )
}
