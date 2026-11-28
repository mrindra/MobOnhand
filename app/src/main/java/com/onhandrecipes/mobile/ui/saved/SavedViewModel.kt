package com.onhandrecipes.mobile.ui.saved

import androidx.lifecycle.ViewModel
import com.onhandrecipes.mobile.data.repo.FavoritesStore
import kotlinx.coroutines.flow.StateFlow

class SavedViewModel(private val favorites: FavoritesStore) : ViewModel() {
    val items: StateFlow<List<FavoritesStore.SavedRecipe>> = favorites.items

    fun remove(item: FavoritesStore.SavedRecipe) = favorites.toggle(item)
}
