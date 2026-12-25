package com.smartlab.deshbujhi.feature.map

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.MapRepository
import com.smartlab.deshbujhi.core.data.ProfileRepository
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.LightMap
import com.smartlab.deshbujhi.core.model.LightMove
import com.smartlab.deshbujhi.core.model.ProfileEdit
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** What the screen is there for right now. */
internal enum class MapPane {
    /** Looking around. */
    Look,

    /** The light of the round that was just played arrives. */
    Arrive,

    /** The player's district got a whole light. */
    Celebrate,

    /** Choosing the first district, or another one. */
    Choose,
}

internal sealed interface MapUiState {
    data object Loading : MapUiState

    data class Failed(val offline: Boolean) : MapUiState

    data class Ready(
        val shapes: List<DistrictShape>,
        val map: LightMap,
        val pane: MapPane,
        /** The light the last round gave, for [MapPane.Arrive]. */
        val added: Int = 0,
        /** The district the player tapped. */
        val selectedId: Int? = null,
        /** What moving to the tapped district would change; null until it is known. */
        val move: LightMove? = null,
        val saving: Boolean = false,
        val problem: MapProblem? = null,
    ) : MapUiState {
        val selected: DistrictShape? get() = shapes.firstOrNull { it.id == selectedId }
        val mine: DistrictShape? get() = shapes.firstOrNull { it.id == map.myDistrictId }
    }
}

internal enum class MapProblem { OFFLINE, FAILED }

/** [added] is the light of the round the player comes from, [choosing] opens the choice of a district. */
@HiltViewModel(assistedFactory = LightMapViewModel.Factory::class)
internal class LightMapViewModel @AssistedInject constructor(
    @Assisted private val added: Int,
    @Assisted private val choosing: Boolean,
    private val maps: MapRepository,
    private val profile: ProfileRepository,
    @param:ApplicationContext private val context: Context,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(added: Int, choosing: Boolean): LightMapViewModel
    }

    private val _state = MutableStateFlow<MapUiState>(MapUiState.Loading)
    val state: StateFlow<MapUiState> = _state.asStateFlow()

    private var previewJob: Job? = null

    init {
        load()
    }

    fun load() {
        _state.value = MapUiState.Loading
        viewModelScope.launch {
            _state.value = try {
                val shapes = withContext(Dispatchers.Default) { loadDistrictShapes(context) }
                val map = maps.map()
                MapUiState.Ready(shapes, map, firstPane(map), added)
            } catch (e: AppError) {
                MapUiState.Failed(offline = e is AppError.Offline)
            }
        }
    }

    private suspend fun firstPane(map: LightMap): MapPane = when {
        // A saved map can be looked at, but a district is chosen on the server.
        map.savedAtEpochMillis != null -> MapPane.Look
        choosing || map.myDistrictId == null -> MapPane.Choose
        added > 0 -> MapPane.Arrive
        else -> celebrateOrLook(map)
    }

    private suspend fun celebrateOrLook(map: LightMap): MapPane {
        if (!maps.hasNewLight(map)) return MapPane.Look
        map.mine?.let { maps.markCelebrated(it) }
        return MapPane.Celebrate
    }

    /** Goes on after the light has arrived. [onNothingMore] is called when there is no whole light to celebrate. */
    fun arrived(onNothingMore: () -> Unit) {
        val ready = _state.value as? MapUiState.Ready ?: return
        viewModelScope.launch {
            when (celebrateOrLook(ready.map)) {
                MapPane.Celebrate -> change { it.copy(pane = MapPane.Celebrate) }
                else -> onNothingMore()
            }
        }
    }

    fun select(districtId: Int?) {
        val ready = _state.value as? MapUiState.Ready ?: return
        if (ready.saving) return
        change { it.copy(selectedId = districtId, move = null) }
        previewJob?.cancel()
        if (ready.pane == MapPane.Choose && districtId != null && districtId != ready.map.myDistrictId) preview(districtId)
    }

    private fun preview(districtId: Int) {
        previewJob = viewModelScope.launch {
            try {
                val move = maps.previewMove(districtId)
                change { if (it.selectedId == districtId) it.copy(move = move) else it }
            } catch (e: AppError) {
                change { it.copy(problem = e.toProblem()) }
            }
        }
    }

    fun startChoosing() = change { it.copy(pane = MapPane.Choose, selectedId = null, move = null) }

    /** Back from the choice to the map. False when there is nothing to go back to. */
    fun stopChoosing(): Boolean {
        val ready = _state.value as? MapUiState.Ready ?: return false
        if (ready.pane != MapPane.Choose || choosing || ready.map.myDistrictId == null) return false
        change { it.copy(pane = MapPane.Look, selectedId = null, move = null) }
        return true
    }

    /** Gives the light of the player to the district they tapped. */
    fun confirmDistrict() {
        val ready = _state.value as? MapUiState.Ready ?: return
        val districtId = ready.selectedId ?: return
        if (ready.saving) return
        change { it.copy(saving = true) }
        viewModelScope.launch {
            try {
                profile.update(ProfileEdit(districtId = districtId))
                val map = maps.map()
                val arriving = added > 0 && ready.map.myDistrictId == null
                change {
                    it.copy(map = map, pane = if (arriving) MapPane.Arrive else MapPane.Look, selectedId = null, move = null, saving = false)
                }
            } catch (e: AppError) {
                change { it.copy(saving = false, problem = e.toProblem()) }
            }
        }
    }

    fun problemShown() = change { it.copy(problem = null) }

    private fun change(edit: (MapUiState.Ready) -> MapUiState.Ready) =
        _state.update { if (it is MapUiState.Ready) edit(it) else it }

    private fun AppError.toProblem() = if (this is AppError.Offline) MapProblem.OFFLINE else MapProblem.FAILED
}
