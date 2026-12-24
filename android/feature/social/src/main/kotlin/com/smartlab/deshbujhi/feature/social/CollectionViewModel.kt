package com.smartlab.deshbujhi.feature.social

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.CollectionRepository
import com.smartlab.deshbujhi.core.data.SessionRepository
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.BadgeList
import com.smartlab.deshbujhi.core.model.OfficeList
import com.smartlab.deshbujhi.core.model.Player
import com.smartlab.deshbujhi.core.model.WonComment
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CollectionTab { POSTCARDS, BADGES, OFFICES }

/** One list of the collection as it loads. */
sealed interface Shelf<out T> {
    data object Loading : Shelf<Nothing>

    data class Failed(val offline: Boolean) : Shelf<Nothing>

    data class Ready<T>(val value: T) : Shelf<T>
}

data class CollectionUiState(
    val tab: CollectionTab = CollectionTab.POSTCARDS,
    val badges: Shelf<BadgeList> = Shelf.Loading,
    val offices: Shelf<OfficeList> = Shelf.Loading,
    val comments: Shelf<List<WonComment>> = Shelf.Loading,
)

/** The Collection tab: the player's badges, office cards and comment cards. */
@HiltViewModel
class CollectionViewModel @Inject constructor(
    private val collection: CollectionRepository,
    session: SessionRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(CollectionUiState())
    val state: StateFlow<CollectionUiState> = _state.asStateFlow()

    /** Whose picture is on the stamp of a postcard. */
    val player: StateFlow<Player?> = session.player

    private var badgesJob: Job? = null
    private var officesJob: Job? = null
    private var commentsJob: Job? = null

    fun select(tab: CollectionTab) = _state.update { it.copy(tab = tab) }

    /** Loads the three lists again. Called every time the tab comes into view. */
    fun load() {
        if (badgesJob?.isActive != true) {
            badgesJob = viewModelScope.launch {
                val loaded = reload(_state.value.badges) { collection.badges() }
                _state.update { it.copy(badges = loaded) }
            }
        }
        if (officesJob?.isActive != true) {
            officesJob = viewModelScope.launch {
                val loaded = reload(_state.value.offices) { collection.offices() }
                _state.update { it.copy(offices = loaded) }
            }
        }
        if (commentsJob?.isActive != true) {
            commentsJob = viewModelScope.launch {
                val loaded = reload(_state.value.comments) { collection.commentCards() }
                _state.update { it.copy(comments = loaded) }
            }
        }
    }

    /** A list that is already on screen stays there while it refreshes, and when the refresh fails. */
    private suspend fun <T> reload(current: Shelf<T>, fetch: suspend () -> T): Shelf<T> {
        if (current !is Shelf.Ready) _state.update { it.showLoading(current) }
        return try {
            Shelf.Ready(fetch())
        } catch (e: AppError) {
            current as? Shelf.Ready ?: Shelf.Failed(offline = e is AppError.Offline)
        }
    }

    private fun CollectionUiState.showLoading(failed: Shelf<*>): CollectionUiState = when {
        badges === failed -> copy(badges = Shelf.Loading)
        offices === failed -> copy(offices = Shelf.Loading)
        comments === failed -> copy(comments = Shelf.Loading)
        else -> this
    }
}
