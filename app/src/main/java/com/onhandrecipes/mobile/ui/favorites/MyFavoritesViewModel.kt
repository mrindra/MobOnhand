package com.onhandrecipes.mobile.ui.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onhandrecipes.mobile.data.repo.FavoritesStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * ViewModel for the dedicated **"My Favorites"** collection screen, backed by
 * the Room-persisted [FavoritesStore].
 */
class MyFavoritesViewModel(
    private val favorites: FavoritesStore,
) : ViewModel() {

    enum class SortOrder(val label: String) {
        RECENT("Recent"),
        NAME("A–Z"),
    }

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _selectedType = MutableStateFlow<String?>(null)
    val selectedType: StateFlow<String?> = _selectedType.asStateFlow()

    private val _sortOrder = MutableStateFlow(SortOrder.RECENT)
    val sortOrder: StateFlow<SortOrder> = _sortOrder.asStateFlow()

    val allFavorites: StateFlow<List<FavoritesStore.SavedRecipe>> =
        favorites.favoritesFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = favorites.items.value,
        )

    val filteredFavorites: StateFlow<List<FavoritesStore.SavedRecipe>> =
        combine(allFavorites, _query, _selectedType, _sortOrder) { list, q, type, sort ->
            val trimmed = q.trim().lowercase()
            val filtered = list.filter { item ->
                val typeMatches = type == null || item.type.equals(type, ignoreCase = true)
                if (!typeMatches) return@filter false
                if (trimmed.isEmpty()) return@filter true
                item.name.lowercase().contains(trimmed) ||
                    item.kicker.lowercase().contains(trimmed) ||
                    item.type.lowercase().contains(trimmed)
            }
            when (sort) {
                SortOrder.RECENT -> filtered.sortedByDescending { it.favoritedAtMillis }
                SortOrder.NAME -> filtered.sortedBy { it.name.lowercase() }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = favorites.items.value,
        )

    fun setQuery(value: String) {
        _query.value = value
    }

    fun setType(type: String?) {
        _selectedType.value = if (_selectedType.value == type) null else type
    }

    fun setSortOrder(order: SortOrder) {
        _sortOrder.value = order
    }

    fun toggleFavorite(item: FavoritesStore.SavedRecipe) {
        favorites.toggle(item)
    }

    fun restoreFavorite(item: FavoritesStore.SavedRecipe) {
        favorites.addOrRestore(item)
    }

    fun clearAll() {
        favorites.clearAll()
    }
}
