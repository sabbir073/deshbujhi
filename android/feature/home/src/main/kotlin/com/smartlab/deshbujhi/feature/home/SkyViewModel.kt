package com.smartlab.deshbujhi.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.ProfileRepository
import com.smartlab.deshbujhi.core.data.SkyRepository
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.District
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The page that asks where the sky of the player is. */
data class SkyPlaceUiState(
    /** False while it asks for the place of the phone, true while a district is picked by hand. */
    val choosing: Boolean = false,
    /** The phone was asked but did not know its place, or is outside the country. */
    val notFound: Boolean = false,
    val searching: Boolean = false,
    /** Null while the districts load. */
    val districts: List<District>? = null,
    val selectedId: Int? = null,
    val failed: Boolean = false,
    val offline: Boolean = false,
    val done: Boolean = false,
)

/** What the player does with the living sky: its sheet, and where it is. */
@HiltViewModel
class SkyViewModel @Inject constructor(
    private val sky: SkyRepository,
    private val profile: ProfileRepository,
) : ViewModel() {

    private val _place = MutableStateFlow(SkyPlaceUiState())
    val place: StateFlow<SkyPlaceUiState> = _place.asStateFlow()

    /** Keeps the weather fresh for as long as it is called, which is while the screen is in front. */
    suspend fun keepFresh() {
        while (true) {
            sky.refresh()
            delay(REFRESH_EVERY)
        }
    }

    fun setOn(on: Boolean) {
        viewModelScope.launch { sky.setOn(on) }
    }

    /** The player let the app use the rough position of the phone. */
    fun followPhone() {
        if (_place.value.searching) return
        _place.update { it.copy(searching = true) }
        viewModelScope.launch {
            val found = sky.followPhone()
            _place.update { it.copy(searching = false, done = found) }
            if (!found) choose(notFound = true)
        }
    }

    fun choose(notFound: Boolean = false) {
        _place.update { it.copy(choosing = true, notFound = notFound) }
        loadDistricts()
    }

    fun loadDistricts() {
        viewModelScope.launch {
            _place.update { it.copy(failed = false) }
            try {
                val districts = profile.districts()
                _place.update { state ->
                    state.copy(
                        districts = districts,
                        selectedId = state.selectedId ?: sky.sky.value.place.districtId.takeIf { id -> districts.any { it.id == id } },
                    )
                }
            } catch (e: AppError) {
                _place.update { it.copy(failed = true, offline = e is AppError.Offline) }
            }
        }
    }

    fun select(districtId: Int) = _place.update { it.copy(selectedId = districtId) }

    fun keepSelected() {
        val state = _place.value
        val district = state.districts?.firstOrNull { it.id == state.selectedId } ?: return
        viewModelScope.launch {
            sky.pick(district)
            _place.update { it.copy(done = true) }
        }
    }

    /** Back from the page. A player who never answered is not asked again. */
    fun leave() {
        if (_place.value.choosing) {
            _place.update { it.copy(choosing = false, notFound = false) }
            return
        }
        viewModelScope.launch {
            if (sky.sky.value.askPlace) sky.useProfile()
            _place.update { it.copy(done = true) }
        }
    }

    private companion object {
        /** How often to look whether it is time to ask again. The repository knows when that is. */
        val REFRESH_EVERY = 5.minutes
    }
}
