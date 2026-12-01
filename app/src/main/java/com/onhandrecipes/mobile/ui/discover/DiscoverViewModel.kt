package com.onhandrecipes.mobile.ui.discover

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onhandrecipes.mobile.data.local.CachedRecipeEntity
import com.onhandrecipes.mobile.data.model.ApiRecipe
import com.onhandrecipes.mobile.data.model.RecipeSummary
import com.onhandrecipes.mobile.data.remote.SearchApi
import com.onhandrecipes.mobile.data.repo.RecipeRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Discover shows **"Recipe of the day"** — a random selection of [SELECTION_SIZE]
 * recipes rather than the whole catalogue. The pick is seeded by the date, so it
 * stays the same for a day (and for a given type/search), and [shuffle] re-rolls it.
 *
 * Typing into the search bar both filters the loaded catalogue by keyword instantly
 * and queries `POST /api/recipes` via [RecipeRepository.search] to surface recipes
 * matching ingredients over the network.
 */
class DiscoverViewModel(
    private val repo: RecipeRepository,
    /** Seed source for today's pick. Injectable so tests are deterministic. */
    private val dailySeed: () -> Long = { LocalDate.now().toEpochDay() },
) : ViewModel() {

    sealed interface UiState {
        data object Loading : UiState
        data class Ready(val all: List<RecipeSummary>) : UiState
        data class Error(val message: String) : UiState
    }

    sealed interface NetworkSearchState {
        data object Idle : NetworkSearchState
        data object Loading : NetworkSearchState
        data class Ready(val query: String, val recipes: List<ApiRecipe>) : NetworkSearchState
        data class Unavailable(val message: String) : NetworkSearchState
    }

    private val _state = MutableStateFlow<UiState>(UiState.Loading)
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _type = MutableStateFlow<String?>(null)
    val type: StateFlow<String?> = _type.asStateFlow()

    /** Bumped by [shuffle]; part of the selection seed so a tap re-rolls the picks. */
    private val _shuffle = MutableStateFlow(0)
    val shuffleCount: StateFlow<Int> = _shuffle.asStateFlow()

    private val _networkSearch = MutableStateFlow<NetworkSearchState>(NetworkSearchState.Idle)
    val networkSearch: StateFlow<NetworkSearchState> = _networkSearch.asStateFlow()

    val recentlyViewed: StateFlow<List<CachedRecipeEntity>> =
        repo.recentlyViewed.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    private var networkSearchJob: Job? = null

    /**
     * The random selection: filter the catalogue by the search box + type chip,
     * then take up to [SELECTION_SIZE] with a stable seed.
     */
    val visible: StateFlow<List<RecipeSummary>> =
        combine(_state, _query, _type, _shuffle) { state, query, type, shuffle ->
            val all = (state as? UiState.Ready)?.all ?: emptyList()
            val pool = repo.filterCatalogue(all, query, type)
            repo.sample(pool, SELECTION_SIZE, seedFor(query, type, shuffle))
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** How many recipes the current filter could draw from (the whole kitchen when unfiltered). */
    val poolCount: StateFlow<Int> =
        combine(_state, _query, _type) { state, query, type ->
            val all = (state as? UiState.Ready)?.all ?: emptyList()
            repo.filterCatalogue(all, query, type).size
        }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    /** Total recipes in the kitchen; kept hot so any reader sees the real value. */
    val totalCount: StateFlow<Int> =
        _state.combine(_query) { s, _ -> (s as? UiState.Ready)?.all?.size ?: 0 }
            .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    init { load() }

    fun load(force: Boolean = false) {
        viewModelScope.launch {
            _state.value = UiState.Loading
            runCatching { repo.catalogue(force) }
                .onSuccess { _state.value = UiState.Ready(it) }
                .onFailure {
                    _state.value = UiState.Error(
                        it.message ?: "Could not reach onhandrecipes.blog",
                    )
                }
        }
    }

    fun setQuery(value: String) {
        _query.value = value
        scheduleNetworkSearch(value, immediate = false)
    }

    fun setType(value: String?) {
        _type.value = if (_type.value == value) null else value
        if (_query.value.trim().length >= 2) {
            scheduleNetworkSearch(_query.value, immediate = false)
        }
    }

    /** Immediately runs the ingredient/keyword search against `POST /api/recipes`. */
    fun submitSearch() {
        scheduleNetworkSearch(_query.value, immediate = true)
    }

    /** Re-roll today's selection. */
    fun shuffle() { _shuffle.value += 1 }

    private fun scheduleNetworkSearch(rawQuery: String, immediate: Boolean) {
        networkSearchJob?.cancel()
        val trimmed = rawQuery.trim()
        if (trimmed.length < 2) {
            _networkSearch.value = NetworkSearchState.Idle
            return
        }
        val pantry = repo.parseIngredientTerms(trimmed)
        if (pantry.isEmpty()) {
            _networkSearch.value = NetworkSearchState.Idle
            return
        }
        val apiType = _type.value?.lowercase()
        networkSearchJob = viewModelScope.launch {
            if (!immediate) delay(450L)
            _networkSearch.value = NetworkSearchState.Loading
            // The box takes a recipe name or a comma-separated ingredient list. A name
            // query must go through recipeName with NO ingredients — the deployed API
            // treats the two modes as mutually exclusive and mixing them matches nothing.
            val looksLikeName = !trimmed.contains(',')
            // With no chip selected this must cover EVERY type. The API rejects "all", so
            // defaulting to "food" silently hid every drink, cake and pastry from the box
            // (searching "caipirinha" returned nothing until Drink was tapped first).
            val outcome = if (looksLikeName) {
                if (apiType == null) {
                    repo.searchEveryType("all", emptyList(), recipeName = trimmed)
                } else {
                    repo.search(apiType, "all", emptyList(), recipeName = trimmed)
                }
            } else {
                if (apiType == null) repo.searchEveryType("all", pantry) else repo.search(apiType, "all", pantry)
            }
            when (outcome) {
                is SearchApi.Result.Ok ->
                    _networkSearch.value = NetworkSearchState.Ready(trimmed, outcome.recipes)
                is SearchApi.Result.Validation ->
                    _networkSearch.value = NetworkSearchState.Unavailable(outcome.message)
                is SearchApi.Result.Failure ->
                    _networkSearch.value = NetworkSearchState.Unavailable(outcome.message)
            }
        }
    }

    private fun seedFor(query: String, type: String?, shuffle: Int): Long =
        dailySeed() * 1_000_003L +
            (query.trim().lowercase() + "|" + (type ?: "all")).hashCode().toLong() +
            shuffle * 7919L

    companion object {
        /** How many recipes "Recipe of the day" shows. */
        const val SELECTION_SIZE = 20
    }
}
