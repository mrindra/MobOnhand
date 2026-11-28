package com.onhandrecipes.mobile.ui.cookbooks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.onhandrecipes.mobile.data.model.Cookbook
import com.onhandrecipes.mobile.data.model.CookbookRecipeEntry
import com.onhandrecipes.mobile.data.model.CoverTemplate
import com.onhandrecipes.mobile.data.model.InteriorTemplate
import com.onhandrecipes.mobile.data.model.RecipeSummary
import com.onhandrecipes.mobile.data.repo.CookbooksStore
import com.onhandrecipes.mobile.data.repo.FavoritesStore
import com.onhandrecipes.mobile.data.repo.RecipeRepository
import com.onhandrecipes.mobile.data.repo.toDetail
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * ViewModel for creating or editing a custom multi-recipe cookbook with
 * selectable cover and interior templates.
 */
class CookbookCreatorViewModel(
    private val repository: RecipeRepository,
    private val favorites: FavoritesStore,
    private val cookbooksStore: CookbooksStore,
    private val editingCookbookId: String?,
) : ViewModel() {

    private val existingBook = editingCookbookId?.let { cookbooksStore.getById(it) }

    private val _title = MutableStateFlow(existingBook?.title ?: "")
    val title: StateFlow<String> = _title.asStateFlow()

    private val _subtitle = MutableStateFlow(existingBook?.subtitle ?: "")
    val subtitle: StateFlow<String> = _subtitle.asStateFlow()

    private val _author = MutableStateFlow(existingBook?.author ?: "")
    val author: StateFlow<String> = _author.asStateFlow()

    private val _dedication = MutableStateFlow(existingBook?.dedication ?: "")
    val dedication: StateFlow<String> = _dedication.asStateFlow()

    private val _coverTemplate = MutableStateFlow(
        existingBook?.coverTemplate ?: CoverTemplate.MIDNIGHT_BISTRO,
    )
    val coverTemplate: StateFlow<CoverTemplate> = _coverTemplate.asStateFlow()

    private val _interiorTemplate = MutableStateFlow(
        existingBook?.interiorTemplate ?: InteriorTemplate.CLASSIC_EDITORIAL,
    )
    val interiorTemplate: StateFlow<InteriorTemplate> = _interiorTemplate.asStateFlow()

    private val _selectedRecipes = MutableStateFlow(existingBook?.recipes ?: emptyList())
    val selectedRecipes: StateFlow<List<CookbookRecipeEntry>> = _selectedRecipes.asStateFlow()

    private val _cataloguePool = MutableStateFlow<List<RecipeSummary>>(emptyList())
    val cataloguePool: StateFlow<List<RecipeSummary>> = _cataloguePool.asStateFlow()

    private val _catalogueLoading = MutableStateFlow(false)
    val catalogueLoading: StateFlow<Boolean> = _catalogueLoading.asStateFlow()

    private val _recipeFilter = MutableStateFlow("")
    val recipeFilter: StateFlow<String> = _recipeFilter.asStateFlow()

    val savedRecipes: StateFlow<List<FavoritesStore.SavedRecipe>> = favorites.items

    val isEditing: Boolean = existingBook != null

    init {
        loadCatalogue()
    }

    fun loadCatalogue() {
        viewModelScope.launch {
            _catalogueLoading.value = true
            runCatching { repository.catalogue() }
                .onSuccess { _cataloguePool.value = it }
            _catalogueLoading.value = false
        }
    }

    fun setTitle(value: String) { _title.value = value }
    fun setSubtitle(value: String) { _subtitle.value = value }
    fun setAuthor(value: String) { _author.value = value }
    fun setDedication(value: String) { _dedication.value = value }
    fun setCoverTemplate(template: CoverTemplate) { _coverTemplate.value = template }
    fun setInteriorTemplate(template: InteriorTemplate) { _interiorTemplate.value = template }
    fun setRecipeFilter(query: String) { _recipeFilter.value = query }

    fun toggleSavedRecipe(saved: FavoritesStore.SavedRecipe) {
        val entry = CookbookRecipeEntry(
            id = saved.id,
            slug = saved.slug,
            kind = saved.routeKind,
            name = saved.name,
            kicker = saved.kicker,
            imageUrl = saved.imageUrl,
            type = saved.type,
            cachedDetail = favorites.getCachedDetail(saved.routeKind, saved.routeKey),
        )
        toggleEntry(entry)
    }

    fun toggleCatalogueRecipe(summary: RecipeSummary) {
        val entry = CookbookRecipeEntry(
            id = summary.id,
            slug = summary.slug,
            kind = "site",
            name = summary.name,
            kicker = summary.cuisineLine,
            imageUrl = summary.imageUrl,
            type = summary.type,
            cachedDetail = favorites.getCachedDetail("site", summary.slug),
        )
        toggleEntry(entry)
    }

    private fun toggleEntry(entry: CookbookRecipeEntry) {
        val current = _selectedRecipes.value
        _selectedRecipes.value = if (current.any { it.uniqueKey == entry.uniqueKey }) {
            current.filterNot { it.uniqueKey == entry.uniqueKey }
        } else {
            current + entry
        }
    }

    fun moveRecipeUp(index: Int) {
        val list = _selectedRecipes.value.toMutableList()
        if (index in 1 until list.size) {
            val item = list.removeAt(index)
            list.add(index - 1, item)
            _selectedRecipes.value = list
        }
    }

    fun moveRecipeDown(index: Int) {
        val list = _selectedRecipes.value.toMutableList()
        if (index in 0 until list.lastIndex) {
            val item = list.removeAt(index)
            list.add(index + 1, item)
            _selectedRecipes.value = list
        }
    }

    fun removeRecipeAt(index: Int) {
        val list = _selectedRecipes.value.toMutableList()
        if (index in list.indices) {
            list.removeAt(index)
            _selectedRecipes.value = list
        }
    }

    /** Saves the cookbook and returns its ID, while prefetching full recipe details for offline reading & PDF export. */
    fun saveCookbook(): String {
        val bookId = existingBook?.id ?: UUID.randomUUID().toString()
        val finalTitle = _title.value.trim().ifBlank { "My Kitchen Cookbook" }
        val cookbook = Cookbook(
            id = bookId,
            title = finalTitle,
            subtitle = _subtitle.value.trim(),
            author = _author.value.trim(),
            dedication = _dedication.value.trim(),
            coverTemplateId = _coverTemplate.value.id,
            interiorTemplateId = _interiorTemplate.value.id,
            recipes = _selectedRecipes.value,
        )
        cookbooksStore.upsert(cookbook)

        // Prefetch full details for offline reading & PDF generation
        viewModelScope.launch {
            cookbook.recipes.forEach { entry ->
                if (entry.cachedDetail == null) {
                    val fetched = runCatching {
                        if (entry.routeKind == "api") {
                            repository.apiRecipe(entry.routeKey)?.toDetail()
                        } else {
                            repository.detail(entry.routeKey)
                        }
                    }.getOrNull()
                    if (fetched != null) {
                        cookbooksStore.cacheRecipeDetail(bookId, entry.uniqueKey, fetched)
                    }
                }
            }
        }
        return bookId
    }
}
