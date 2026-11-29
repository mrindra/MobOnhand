package com.onhandrecipes.mobile.data.repo

import android.content.Context
import androidx.core.content.edit
import com.onhandrecipes.mobile.data.model.IngredientLine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.util.UUID

/**
 * The tiny slice of `SharedPreferences` this store needs. Kept intentionally minimal so
 * the store can be unit-tested on the JVM with an in-memory fake instead of a device.
 */
interface GroceryStorage {
    fun read(): String?
    fun write(json: String)
}

/**
 * Local grocery / shopping list persisted on-device in SharedPreferences.
 * Cooks can add ingredients directly from a recipe or enter custom pantry items.
 *
 * Serialisation uses kotlinx.serialization (like the rest of the data layer) rather than
 * `org.json`, which is stubbed out in JVM unit tests.
 */
class ShoppingListStore(private val storage: GroceryStorage) {

    /** Production wiring: SharedPreferences-backed. */
    constructor(context: Context) : this(
        object : GroceryStorage {
            private val prefs =
                context.getSharedPreferences("onhand_shopping", Context.MODE_PRIVATE)

            override fun read(): String? = prefs.getString(KEY, null)

            override fun write(json: String) {
                prefs.edit { putString(KEY, json) }
            }
        },
    )

    private val _items = MutableStateFlow(load())
    val items: StateFlow<List<GroceryItem>> = _items.asStateFlow()

    @Serializable
    data class GroceryItem(
        val id: String = "",
        val name: String = "",
        val measure: String = "",
        val recipeName: String = "",
        val checked: Boolean = false,
    )

    fun add(name: String, measure: String = "", recipeName: String = "") {
        val clean = name.trim()
        if (clean.isBlank()) return
        val current = _items.value
        val existing = current.indexOfFirst {
            it.name.equals(clean, ignoreCase = true) && it.recipeName == recipeName.trim()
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
        val raw = storage.read() ?: return emptyList()
        json.decodeFromString(ListSerializer(GroceryItem.serializer()), raw)
            .filter { it.name.isNotBlank() }
            .map { if (it.id.isBlank()) it.copy(id = UUID.randomUUID().toString()) else it }
    }.getOrDefault(emptyList())

    private fun persist(items: List<GroceryItem>) {
        storage.write(json.encodeToString(ListSerializer(GroceryItem.serializer()), items))
    }

    private companion object {
        const val KEY = "groceries_json"
        val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    }
}
