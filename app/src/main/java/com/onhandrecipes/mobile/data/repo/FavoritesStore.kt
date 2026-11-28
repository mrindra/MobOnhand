package com.onhandrecipes.mobile.data.repo

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

/**
 * Saved recipes, kept on-device in SharedPreferences (no extra dependency, no
 * network). Stores the summary fields needed to render the Saved tab offline.
 */
class FavoritesStore(context: Context) {

    private val prefs = context.getSharedPreferences("onhand_favorites", Context.MODE_PRIVATE)

    private val _items = MutableStateFlow(load())
    val items: StateFlow<List<SavedRecipe>> = _items.asStateFlow()

    data class SavedRecipe(
        val id: String,
        val slug: String,
        val name: String,
        val imageUrl: String,
        val type: String,
    )

    fun toggle(item: SavedRecipe) {
        val current = _items.value
        val next = if (current.any { it.slug == item.slug }) {
            current.filterNot { it.slug == item.slug }
        } else {
            listOf(item) + current
        }
        _items.value = next
        persist(next)
    }

    fun isSaved(slug: String): Boolean = _items.value.any { it.slug == slug }

    private fun load(): List<SavedRecipe> = runCatching {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i)
                add(
                    SavedRecipe(
                        id = o.optString("id"),
                        slug = o.optString("slug"),
                        name = o.optString("name"),
                        imageUrl = o.optString("imageUrl"),
                        type = o.optString("type"),
                    ),
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun persist(items: List<SavedRecipe>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                org.json.JSONObject().apply {
                    put("id", item.id)
                    put("slug", item.slug)
                    put("name", item.name)
                    put("imageUrl", item.imageUrl)
                    put("type", item.type)
                },
            )
        }
        prefs.edit().putString(KEY, array.toString()).apply()
    }

    private companion object {
        const val KEY = "items_json"
    }
}
