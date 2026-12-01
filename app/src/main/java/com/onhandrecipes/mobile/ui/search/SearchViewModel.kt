package com.onhandrecipes.mobile.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onhandrecipes.mobile.data.model.ApiRecipe
import com.onhandrecipes.mobile.data.model.PantryItem
import com.onhandrecipes.mobile.data.model.RecipeSummary
import com.onhandrecipes.mobile.data.remote.SearchApi
import com.onhandrecipes.mobile.data.repo.RecipeRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * The finder has two modes:
 *  * [Mode.NAME] — type recipe keywords or comma-separated ingredients to match both
 *    the catalogue and the live `POST /api/recipes` ingredient finder.
 *  * [Mode.INGREDIENTS] — the structured pantry search that asks the site's API.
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

    private val _nameApiMatches = MutableStateFlow<List<ApiRecipe>>(emptyList())
    val nameApiMatches: StateFlow<List<ApiRecipe>> = _nameApiMatches.asStateFlow()

    fun setMode(mode: Mode) { _mode.value = mode }

    fun setNameQuery(value: String) {
        _nameQuery.value = value
        if (value.isBlank()) {
            _nameApiMatches.value = emptyList()
        }
    }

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
            when (val outcome = repo.search(form.type, form.cuisine, pantry, recipeName = "")) {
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

    /* ---------------- keyword & ingredient bar finder ---------------- */

    /**
     * "Find my recipe" in [Mode.NAME]: searches both the catalogue by keywords
     * and the live `POST /api/recipes` endpoint by parsed ingredient terms.
     */
    fun searchByName() {
        val query = _nameQuery.value
        viewModelScope.launch {
            _nameResult.value = NameResult.Loading
            val pantryTerms = repo.parseIngredientTerms(query)
            val apiDeferred = if (query.isNotBlank()) {
                // name mode: recipeName carries the text, ingredients stay empty.
                // Search every type — the API rejects "all", and pinning this to "food"
                // hid every drink, cake and pastry from a name search.
                async { repo.searchEveryType("all", emptyList(), recipeName = query) }
            } else {
                null
            }
            val catalogueOutcome = runCatching { repo.catalogue() }
            val apiOutcome = apiDeferred?.await()
            val apiRecipes = (apiOutcome as? SearchApi.Result.Ok)?.recipes ?: emptyList()
            _nameApiMatches.value = apiRecipes

            catalogueOutcome
                .onSuccess { all ->
                    _nameResult.value = NameResult.Ok(repo.searchByName(all, query))
                }
                .onFailure {
                    if (apiRecipes.isNotEmpty()) {
                        _nameResult.value = NameResult.Ok(emptyList())
                    } else {
                        _nameResult.value = NameResult.Failed(
                            it.message ?: "Could not reach onhandrecipes.blog",
                        )
                    }
                }
        }
    }
}
