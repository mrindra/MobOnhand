package com.onhandrecipes.mobile.data.repo

import android.content.Context
import androidx.core.content.edit
import com.onhandrecipes.mobile.data.model.Cookbook
import com.onhandrecipes.mobile.data.model.RecipeDetail
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * On-device persistence for user-created multi-recipe cookbooks and their
 * selected cover & interior templates.
 */
class CookbooksStore(context: Context) {

    private val prefs = context.getSharedPreferences("onhand_cookbooks", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val _cookbooks = MutableStateFlow(load())
    val cookbooks: StateFlow<List<Cookbook>> = _cookbooks.asStateFlow()

    fun getById(id: String): Cookbook? = _cookbooks.value.firstOrNull { it.id == id }

    fun upsert(cookbook: Cookbook) {
        val current = _cookbooks.value.filterNot { it.id == cookbook.id }
        val updated = listOf(cookbook.copy(updatedAtMillis = System.currentTimeMillis())) + current
        update(updated)
    }

    fun delete(id: String) {
        update(_cookbooks.value.filterNot { it.id == id })
    }

    fun cacheRecipeDetail(cookbookId: String, uniqueKey: String, detail: RecipeDetail) {
        val current = _cookbooks.value
        var changed = false
        val next = current.map { book ->
            if (book.id != cookbookId) {
                book
            } else {
                val updatedRecipes = book.recipes.map { entry ->
                    if (entry.uniqueKey == uniqueKey && entry.cachedDetail == null) {
                        changed = true
                        entry.copy(cachedDetail = detail)
                    } else {
                        entry
                    }
                }
                if (changed) book.copy(recipes = updatedRecipes) else book
            }
        }
        if (changed) update(next)
    }

    private fun update(next: List<Cookbook>) {
        _cookbooks.value = next
        persist(next)
    }

    private fun load(): List<Cookbook> = runCatching {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        json.decodeFromString(ListSerializer(Cookbook.serializer()), raw)
    }.getOrDefault(emptyList())

    private fun persist(list: List<Cookbook>) {
        val raw = runCatching {
            json.encodeToString(ListSerializer(Cookbook.serializer()), list)
        }.getOrNull() ?: return
        prefs.edit { putString(KEY, raw) }
    }

    private companion object {
        const val KEY = "cookbooks_json"
    }
}
