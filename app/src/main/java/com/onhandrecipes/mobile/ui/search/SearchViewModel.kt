package com.onhandrecipes.mobile.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onhandrecipes.mobile.data.model.ApiRecipe
import com.onhandrecipes.mobile.data.model.PantryItem
import com.onhandrecipes.mobile.data.model.RecipeSummary
import com.onhandrecipes.mobile.data.repo.RecipeRepository
import com.onhandrecipes.mobile.data.remote.SearchApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * The finder has two modes:
 *  * [Mode.NAME] — type a recipe name and match it against the catalogue (works offline).
 *  * [Mode.INGREDIENTS] — the pantry search that asks the site's API.
 */
class SearchViewModel(private val repo: RecipeRepository) : ViewModel() {

    enum class Mode { NAME, INGREDIENTS }

    data class Form(
        val type: String = "food",
        val cuisine: String = "all",
        val items: List<PantryItem> = listOf(PantryItem("")),
    )

    sealed interface Result {
        data object Idle : Result
        data object Loading : Result
        data class Ok(val recipes: List<ApiRecipe>) : Result
        /** The finder could not answer — [fallback] holds a local name match. */
        data class Problem(val message: String, val fallback: List<RecipeSummary>) : Result
    }

    sealed interface NameResult {
        data object Idle : NameResult
        data object Loading : NameResult
        data class Ok(val recipes: List<RecipeSummary>) : NameResult
        data class Failed(val message: String) : NameResult
    }

    private val _mode = MutableStateFlow(Mode.INGREDIENTS)
    val mode: StateFlow<Mode> = _mode.asStateFlow()

    private val _form = MutableStateFlow(Form())
    val form: StateFlow<Form> = _form.asStateFlow()

    private val _result = MutableStateFlow<Result>(Result.Idle)
    val result: StateFlow<Result> = _result.asStateFlow()

    private val _nameQuery = MutableStateFlow("")
    val nameQuery: StateFlow<String> = _nameQuery.asStateFlow()

    private val _nameResult = MutableStateFlow<NameResult>(NameResult.Idle)
    val nameResult: StateFlow<NameResult> = _nameResult.asStateFlow()

    fun setMode(mode: Mode) { _mode.value = mode }

    fun setNameQuery(value: String) { _nameQuery.value = value }

    /* ---------------- ingredient finder ---------------- */

    fun setType(type: String) { _form.value = _form.value.copy(type = type) }
    fun setCuisine(cuisine: String) { _form.value = _form.value.copy(cuisine = cuisine) }

    fun updateItem(index: Int, item: PantryItem) {
        val items = _form.value.items.toMutableList()
        if (index in items.indices) {
            items[index] = item
            _form.value = _form.value.copy(items = items)
        }
    }

    fun addItem() { _form.value = _form.value.copy(items = _form.value.items + PantryItem("")) }

    fun removeItem(index: Int) {
        val items = _form.value.items.toMutableList()
        if (items.size <= 1) {
            items[0] = PantryItem("")
        } else if (index in items.indices) {
            items.removeAt(index)
        }
        _form.value = _form.value.copy(items = items)
    }

    fun search() {
        val form = _form.value
        val pantry = form.items.filter { it.name.isNotBlank() }
        viewModelScope.launch {
            _result.value = Result.Loading
            when (val outcome = repo.search(form.type, form.cuisine, pantry)) {
                is SearchApi.Result.Ok -> _result.value = Result.Ok(outcome.recipes)
                is SearchApi.Result.Validation,
                is SearchApi.Result.Failure -> {
                    val message = when (outcome) {
                        is SearchApi.Result.Validation -> outcome.message
                        is SearchApi.Result.Failure -> outcome.message
                    }
                    val fallback = localFallback(pantry)
                    _result.value = Result.Problem(message, fallback)
                }
            }
        }
    }

    /** When the API is unhappy, match the typed ingredients against the cached catalogue. */
    private suspend fun localFallback(pantry: List<PantryItem>): List<RecipeSummary> {
        if (pantry.isEmpty()) return emptyList()
        val all = runCatching { repo.catalogue() }.getOrDefault(emptyList())
        val terms = pantry.map { it.name.trim().lowercase() }.filter { it.isNotEmpty() }
        return all.filter { summary ->
            val haystack = (summary.name + " " + summary.description).lowercase()
            terms.any { haystack.contains(it) }
        }
    }

    /* ---------------- name finder ---------------- */

    /** "Find my recipe" in [Mode.NAME]: match the typed name against the catalogue. */
    fun searchByName() {
        val query = _nameQuery.value
        viewModelScope.launch {
            _nameResult.value = NameResult.Loading
            runCatching { repo.catalogue() }
                .onSuccess { all ->
                    _nameResult.value = NameResult.Ok(repo.searchByName(all, query))
                }
                .onFailure {
                    _nameResult.value = NameResult.Failed(
                        it.message ?: "Could not reach onhandrecipes.blog",
                    )
                }
        }
    }
}
