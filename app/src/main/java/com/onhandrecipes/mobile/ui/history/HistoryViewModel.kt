package com.onhandrecipes.mobile.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onhandrecipes.mobile.data.model.FoodHistory
import com.onhandrecipes.mobile.data.repo.RecipeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** "Food history" for one recipe. */
class HistoryViewModel(
    private val repo: RecipeRepository,
    private val recipeId: String,
) : ViewModel() {

    sealed interface UiState {
        data object Loading : UiState
        data class Ready(val doc: FoodHistory) : UiState
        /** The recipe has no history document (e.g. a provider recipe). */
        data object Unavailable : UiState
        data class Error(val message: String) : UiState
    }

    private val _state = MutableStateFlow<UiState>(UiState.Loading)
    val state: StateFlow<UiState> = _state.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.value = UiState.Loading
            runCatching { repo.foodHistory(recipeId) }
                .onSuccess { doc ->
                    val empty = doc == null || (
                        doc.origin == null && doc.timeline.isEmpty() &&
                            doc.countryVariants.isEmpty() && doc.talesLegends.isEmpty() &&
                            doc.curiosities.isEmpty()
                        )
                    _state.value = if (empty) UiState.Unavailable else UiState.Ready(doc)
                }
                .onFailure {
                    _state.value = UiState.Error(it.message ?: "Could not load the food history")
                }
        }
    }
}
