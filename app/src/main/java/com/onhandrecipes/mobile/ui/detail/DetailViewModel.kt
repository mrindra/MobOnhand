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
 * returned by the ingredient finder). Persists viewed recipes to Room via
 * [RecipeRepository] and falls back to Room or [offlineLookup] when offline.
 */
class DetailViewModel(
    private val repo: RecipeRepository,
    private val kind: String,
    private val key: String,
    private val offlineLookup: ((kind: String, key: String) -> RecipeDetail?)? = null,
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
            if (kind == "api") {
                val fromApi = repo.apiRecipe(key)?.toDetail()
                if (fromApi != null) {
                    repo.recordViewed("api", key, fromApi)
                    _state.value = UiState.Ready(fromApi)
                    return@launch
                }
                val fromRoom = repo.cachedDetail("api", key)
                if (fromRoom != null) {
                    _state.value = UiState.Ready(fromRoom)
                    return@launch
                }
                val offlineApi = offlineLookup?.invoke(kind, key)
                if (offlineApi != null) {
                    repo.recordViewed("api", key, offlineApi)
                    _state.value = UiState.Ready(offlineApi)
                    return@launch
                }
            }
            runCatching { repo.detail(key) }
                .onSuccess { _state.value = UiState.Ready(it) }
                .onFailure { error ->
                    val offline = offlineLookup?.invoke(kind, key)
                    if (offline != null) {
                        repo.recordViewed(kind, key, offline)
                        _state.value = UiState.Ready(offline)
                    } else {
                        _state.value = UiState.Error(error.message ?: "Could not load this recipe")
                    }
                }
        }
    }
}
