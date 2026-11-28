package com.onhandrecipes.mobile.data.repo

import android.content.Context
import androidx.core.content.edit
import com.onhandrecipes.mobile.data.model.IngredientLine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Local grocery / shopping list persisted on-device in SharedPreferences.
 * Cooks can add ingredients directly from a recipe or enter custom pantry items.
 */
class ShoppingListStore(context: Context) {

    private val prefs = context.getSharedPreferences("onhand_shopping", Context.MODE_PRIVATE)

    private val _items = MutableStateFlow(load())
    val items: StateFlow<List<GroceryItem>> = _items.asStateFlow()

    data class GroceryItem(
        val id: String,
        val name: String,
        val measure: String = "",
        val recipeName: String = "",
        val checked: Boolean = false,
    )

    fun add(name: String, measure: String = "", recipeName: String = "") {
        val clean = name.trim()
        if (clean.isBlank()) return
        val current = _items.value
        val existing = current.indexOfFirst {
            it.name.equals(clean, ignoreCase = true) && it.recipeName == recipeName
        }
        val next = if (existing >= 0) {
            current
        } else {
            listOf(
                GroceryItem(
                    id = UUID.randomUUID().toString(),
                    name = clean,
                    measure = measure.trim(),
                    recipeName = recipeName.trim(),
                ),
            ) + current
        }
        update(next)
    }

    /** Adds all items not already present (case-insensitive) and returns how many were added. */
    fun addFromRecipe(recipeName: String, ingredients: List<IngredientLine>): Int {
        val current = _items.value
        val existingKeys = current.map { it.name.trim().lowercase() }.toMutableSet()
        val toAdd = mutableListOf<GroceryItem>()
        ingredients.forEach { line ->
            val key = line.name.trim().lowercase()
            if (key.isNotEmpty() && existingKeys.add(key)) {
                toAdd.add(
                    GroceryItem(
                        id = UUID.randomUUID().toString(),
                        name = line.name.trim(),
                        measure = line.measure.trim(),
                        recipeName = recipeName.trim(),
                    ),
                )
            }
        }
        if (toAdd.isNotEmpty()) {
            update(toAdd + current)
        }
        return toAdd.size
    }

    fun toggleChecked(id: String) {
        val next = _items.value.map {
            if (it.id == id) it.copy(checked = !it.checked) else it
        }
        update(next)
    }

    fun remove(id: String) {
        update(_items.value.filterNot { it.id == id })
    }

    fun clearChecked() {
        update(_items.value.filterNot { it.checked })
    }

    fun clearAll() {
        update(emptyList())
    }

    private fun update(next: List<GroceryItem>) {
        _items.value = next
        persist(next)
    }

    private fun load(): List<GroceryItem> = runCatching {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i)
                add(
                    GroceryItem(
                        id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                        name = o.optString("name"),
                        measure = o.optString("measure"),
                        recipeName = o.optString("recipeName"),
                        checked = o.optBoolean("checked", false),
                    ),
                )
            }
        }.filter { it.name.isNotBlank() }
    }.getOrDefault(emptyList())

    private fun persist(items: List<GroceryItem>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("measure", item.measure)
                    put("recipeName", item.recipeName)
                    put("checked", item.checked)
                },
            )
        }
        prefs.edit { putString(KEY, array.toString()) }
    }

    private companion object {
        const val KEY = "groceries_json"
    }
}
