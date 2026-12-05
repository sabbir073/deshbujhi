package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.model.Office
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Office cards a round has just won and the player has not been shown yet.
 * They wait here until the player is back on the main screen, which announces them one by one.
 */
@Singleton
class RewardInbox @Inject constructor() {
    private val _offices = MutableStateFlow<List<Office>>(emptyList())
    val offices: StateFlow<List<Office>> = _offices.asStateFlow()

    internal fun add(won: List<Office>) {
        if (won.isNotEmpty()) _offices.update { waiting -> waiting + won.filter { new -> waiting.none { it.key == new.key } } }
    }

    /** The player has seen the card of [key]. */
    fun seen(key: String) = _offices.update { waiting -> waiting.filterNot { it.key == key } }
}
