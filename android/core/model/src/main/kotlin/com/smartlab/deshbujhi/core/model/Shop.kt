package com.smartlab.deshbujhi.core.model

enum class ShopItemKind { SHIELD, FRAME }

/** One thing the coin shop sells, as this player sees it. */
data class ShopItem(
    val key: String,
    val kind: ShopItemKind,
    /** In coins. */
    val price: Int,
    /** Streak shields in a pack. */
    val quantity: Int,
    /** The key of the ring a frame draws. */
    val color: String,
    val bestValue: Boolean,
    /** True for a frame the player has bought. */
    val owned: Boolean,
    /** True for the frame the player wears. */
    val equipped: Boolean,
)

/** The shop with the player's wallet. */
data class Shop(
    val coins: Int,
    val shields: Int,
    /** The most streak shields a player can hold. */
    val shieldLimit: Int,
    val items: List<ShopItem>,
) {
    val shieldPacks: List<ShopItem> get() = items.filter { it.kind == ShopItemKind.SHIELD }
    val frames: List<ShopItem> get() = items.filter { it.kind == ShopItemKind.FRAME }
}
