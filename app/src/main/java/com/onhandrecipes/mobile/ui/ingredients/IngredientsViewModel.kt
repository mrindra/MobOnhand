package com.onhandrecipes.mobile.ui.ingredients

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onhandrecipes.mobile.data.model.InsideIngredients
import com.onhandrecipes.mobile.data.repo.RecipeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** "Inside the ingredients" for one recipe. */
class IngredientsViewModel(
    private val repo: RecipeRepository,
    private val recipeId: String,
) : ViewModel() {

    sealed interface UiState {
        data object Loading : UiState
        data class Ready(val doc: InsideIngredients) : UiState
        /** The recipe has no ingredient document (e.g. a provider recipe). */
        data object Unavailable : UiState
        data class Error(val message: String) : UiState
    }

    private val _state = MutableStateFlow<UiState>(UiState.Loading)
    val state: StateFlow<UiState> = _state.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.value = UiState.Loading
            runCatching { repo.insideIngredients(recipeId) }
                .onSuccess { doc ->
                    _state.value = if (doc == null || doc.ingredients.isEmpty()) {
                        UiState.Unavailable
                    } else {
                        UiState.Ready(doc)
                    }
                }
                .onFailure {
                    _state.value = UiState.Error(it.message ?: "Could not load the ingredient guide")
                }
        }
    }
}
