package com.onhandrecipes.mobile.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onhandrecipes.mobile.data.model.RecipeDetail
import com.onhandrecipes.mobile.data.repo.RecipeRepository
import com.onhandrecipes.mobile.data.repo.toDetail
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Loads one recipe. [kind] is either "site" (a catalogue slug) or "api" (an id
 * returned by the ingredient finder).
 */
class DetailViewModel(
    private val repo: RecipeRepository,
    private val kind: String,
    private val key: String,
) : ViewModel() {

    sealed interface UiState {
        data object Loading : UiState
        data class Ready(val detail: RecipeDetail) : UiState
        data class Error(val message: String) : UiState
    }

    private val _state = MutableStateFlow<UiState>(UiState.Loading)
    val state: StateFlow<UiState> = _state.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.value = UiState.Loading
            val fromApi = if (kind == "api") repo.apiRecipe(key)?.toDetail() else null
            if (fromApi != null) {
                _state.value = UiState.Ready(fromApi)
                return@launch
            }
            runCatching { repo.detail(key) }
                .onSuccess { _state.value = UiState.Ready(it) }
                .onFailure {
                    _state.value = UiState.Error(it.message ?: "Could not load this recipe")
                }
        }
    }
}
