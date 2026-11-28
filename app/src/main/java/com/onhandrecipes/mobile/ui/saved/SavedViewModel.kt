package com.onhandrecipes.mobile.ui.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onhandrecipes.mobile.data.local.CachedRecipeEntity
import com.onhandrecipes.mobile.data.repo.FavoritesStore
import com.onhandrecipes.mobile.data.repo.RecipeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SavedViewModel(
    favorites: FavoritesStore? = null,
    private val repository: RecipeRepository? = null,
) : ViewModel() {

    val items: StateFlow<List<FavoritesStore.SavedRecipe>> =
        favorites?.items ?: MutableStateFlow<List<FavoritesStore.SavedRecipe>>(emptyList()).asStateFlow()

    val recentlyViewed: StateFlow<List<CachedRecipeEntity>> =
        (repository?.recentlyViewed ?: emptyFlow())
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList(),
            )

    fun removeRecent(cacheKey: String) {
        val repo = repository ?: return
        viewModelScope.launch { repo.removeRecentlyViewed(cacheKey) }
    }

    fun clearRecent() {
        val repo = repository ?: return
        viewModelScope.launch { repo.clearRecentlyViewed() }
    }
}
