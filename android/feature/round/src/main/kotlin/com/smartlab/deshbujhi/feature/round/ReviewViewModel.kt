package com.smartlab.deshbujhi.feature.round

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.PlayRepository
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.ReviewQuestion
import com.smartlab.deshbujhi.core.model.RoundResult
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ReviewUiState {
    data object Loading : ReviewUiState

    data class Failed(val offline: Boolean) : ReviewUiState

    /** [questions] has the wrong answers first, each group in the order it was asked. */
    data class Ready(val result: RoundResult, val questions: List<ReviewQuestion>) : ReviewUiState
}

@HiltViewModel(assistedFactory = ReviewViewModel.Factory::class)
class ReviewViewModel @AssistedInject constructor(
    @Assisted private val attemptId: String,
    private val play: PlayRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(attemptId: String): ReviewViewModel
    }

    private val _state = MutableStateFlow<ReviewUiState>(ReviewUiState.Loading)
    val state: StateFlow<ReviewUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        _state.value = ReviewUiState.Loading
        viewModelScope.launch {
            _state.value = try {
                val review = play.review(attemptId)
                // sortedBy is stable, so the asked order survives inside each group.
                ReviewUiState.Ready(review.result, review.questions.sortedBy { it.correct })
            } catch (e: AppError) {
                ReviewUiState.Failed(offline = e is AppError.Offline)
            }
        }
    }
}
