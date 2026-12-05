package com.smartlab.deshbujhi.feature.social

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.ShopRepository
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.ErrorCodes
import com.smartlab.deshbujhi.core.model.Shop
import com.smartlab.deshbujhi.core.model.ShopItem
import com.smartlab.deshbujhi.core.model.ShopItemKind
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Why the shop could not do what the player asked. */
sealed interface ShopNotice {
    /** The item costs [missing] coins more than the player has. */
    data class NotEnoughCoins(val missing: Int) : ShopNotice

    /** The pack would take the player past the [limit] of shields. */
    data class ShieldLimit(val limit: Int) : ShopNotice

    data class Failed(val offline: Boolean) : ShopNotice
}

data class ShopUiState(
    val shop: Shelf<Shop> = Shelf.Loading,
    /** The item the player is asked to confirm buying. */
    val confirming: ShopItem? = null,
    /** True while a purchase or a change of frame is on its way. */
    val busy: Boolean = false,
    val notice: ShopNotice? = null,
)

@HiltViewModel
class ShopViewModel @Inject constructor(
    private val repository: ShopRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ShopUiState())
    val state: StateFlow<ShopUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    fun load() {
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            val current = _state.value.shop
            if (current !is Shelf.Ready) _state.update { it.copy(shop = Shelf.Loading) }
            val loaded = try {
                Shelf.Ready(repository.shop())
            } catch (e: AppError) {
                current as? Shelf.Ready ?: Shelf.Failed(offline = e is AppError.Offline)
            }
            _state.update { it.copy(shop = loaded) }
        }
    }

    /** A tap on an item: a frame the player owns is put on or taken off, anything else is offered for sale. */
    fun pick(item: ShopItem) {
        val shop = (_state.value.shop as? Shelf.Ready)?.value ?: return
        when {
            _state.value.busy -> Unit
            item.owned -> change { repository.wearFrame(item.key.takeUnless { item.equipped }) }
            item.kind == ShopItemKind.SHIELD && shop.shields + item.quantity > shop.shieldLimit ->
                _state.update { it.copy(notice = ShopNotice.ShieldLimit(shop.shieldLimit)) }
            shop.coins < item.price ->
                _state.update { it.copy(notice = ShopNotice.NotEnoughCoins(item.price - shop.coins)) }
            else -> _state.update { it.copy(confirming = item) }
        }
    }

    fun buyConfirmed() {
        val item = _state.value.confirming ?: return
        _state.update { it.copy(confirming = null) }
        change { repository.buy(item.key) }
    }

    fun dismiss() = _state.update { it.copy(confirming = null, notice = null) }

    private fun change(request: suspend () -> Shop) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                val shop = request()
                _state.update { it.copy(shop = Shelf.Ready(shop), busy = false) }
            } catch (e: AppError) {
                _state.update { it.copy(busy = false, notice = noticeFor(e)) }
                // The wallet on screen was out of date, so the shop is read again.
                if (e is AppError.Server) load()
            }
        }
    }

    private fun noticeFor(error: AppError): ShopNotice {
        val shop = (_state.value.shop as? Shelf.Ready)?.value
        val code = (error as? AppError.Server)?.code
        return when {
            code == ErrorCodes.SHIELD_LIMIT && shop != null -> ShopNotice.ShieldLimit(shop.shieldLimit)
            else -> ShopNotice.Failed(offline = error is AppError.Offline)
        }
    }
}
