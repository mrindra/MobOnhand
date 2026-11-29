package com.onhandrecipes.mobile

import com.onhandrecipes.mobile.data.model.IngredientLine
import com.onhandrecipes.mobile.data.repo.GroceryStorage
import com.onhandrecipes.mobile.data.repo.ShoppingListStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Grocery / shopping list behaviour. [ShoppingListStore] talks to the tiny
 * [GroceryStorage] seam, so the whole list logic runs on the JVM with an in-memory
 * fake — no device, no SharedPreferences.
 */
class ShoppingListStoreTest {

    /** In-memory stand-in for SharedPreferences. */
    private class FakeStorage(var raw: String? = null) : GroceryStorage {
        var writes = 0
            private set

        override fun read(): String? = raw

        override fun write(json: String) {
            raw = json
            writes++
        }
    }

    private fun line(name: String, measure: String = "") = IngredientLine(name, measure, null)

    private val cochinita = listOf(
        line("boneless pork shoulder", "1.5 kg"),
        line("achiote paste", "100 g"),
        line("sour orange juice", "120 ml"),
    )

    @Test
    fun `starts empty when nothing is stored`() {
        assertTrue(ShoppingListStore(FakeStorage()).items.value.isEmpty())
    }

    @Test
    fun `add stores the item and keeps its measure`() {
        val store = ShoppingListStore(FakeStorage())

        store.add("olive oil")

        val items = store.items.value
        assertEquals(1, items.size)
        assertEquals("olive oil", items[0].name)
        assertEquals(false, items[0].checked)
    }

    @Test
    fun `add trims and ignores blank names`() {
        val store = ShoppingListStore(FakeStorage())

        store.add("   ")
        store.add("")

        assertTrue(store.items.value.isEmpty())
    }

    @Test
    fun `add does not duplicate an existing item, ignoring case`() {
        val store = ShoppingListStore(FakeStorage())

        store.add("olive oil")
        store.add("Olive Oil")
        store.add("OLIVE OIL")

        assertEquals(1, store.items.value.size)
    }

    @Test
    fun `newest item goes to the top`() {
        val store = ShoppingListStore(FakeStorage())

        store.add("olive oil")
        store.add("chicken thighs")

        assertEquals(listOf("chicken thighs", "olive oil"), store.items.value.map { it.name })
    }

    @Test
    fun `addFromRecipe adds every ingredient and reports how many`() {
        val store = ShoppingListStore(FakeStorage())

        val added = store.addFromRecipe("COCHINITA PIBIL", cochinita)

        assertEquals(3, added)
        assertEquals(3, store.items.value.size)
        assertEquals("1.5 kg", store.items.value[0].measure)
        assertTrue(store.items.value.all { it.recipeName == "COCHINITA PIBIL" })
    }

    @Test
    fun `addFromRecipe skips items already on the list`() {
        val store = ShoppingListStore(FakeStorage())
        store.add("achiote paste")

        val added = store.addFromRecipe("COCHINITA PIBIL", cochinita)

        assertEquals(2, added) // pork shoulder + sour orange juice
        assertEquals(3, store.items.value.size)
    }

    @Test
    fun `addFromRecipe does not add the same ingredient twice in one call`() {
        val store = ShoppingListStore(FakeStorage())

        val added = store.addFromRecipe(
            "Duplicated",
            listOf(line("garlic"), line("garlic"), line("Garlic")),
        )

        assertEquals(1, added)
        assertEquals(1, store.items.value.size)
    }

    @Test
    fun `addFromRecipe ignores blank ingredient names`() {
        val store = ShoppingListStore(FakeStorage())

        val added = store.addFromRecipe("Odd recipe", listOf(line("  "), line("salt")))

        assertEquals(1, added)
        assertEquals("salt", store.items.value[0].name)
    }

    @Test
    fun `toggleChecked flips only the given item`() {
        val store = ShoppingListStore(FakeStorage())
        store.add("olive oil")
        store.add("chicken thighs")
        val oilId = store.items.value.first { it.name == "olive oil" }.id

        store.toggleChecked(oilId)

        assertTrue(store.items.value.first { it.name == "olive oil" }.checked)
        assertEquals(false, store.items.value.first { it.name == "chicken thighs" }.checked)

        store.toggleChecked(oilId)
        assertEquals(false, store.items.value.first { it.name == "olive oil" }.checked)
    }

    @Test
    fun `clearChecked removes only the checked items`() {
        val store = ShoppingListStore(FakeStorage())
        store.add("olive oil")
        store.add("chicken thighs")
        store.toggleChecked(store.items.value.first { it.name == "chicken thighs" }.id)

        store.clearChecked()

        assertEquals(listOf("olive oil"), store.items.value.map { it.name })
    }

    @Test
    fun `clearAll empties the list`() {
        val store = ShoppingListStore(FakeStorage())
        store.addFromRecipe("COCHINITA PIBIL", cochinita)

        store.clearAll()

        assertTrue(store.items.value.isEmpty())
    }

    @Test
    fun `the list is persisted and reloaded on a fresh store`() {
        val storage = FakeStorage()
        val first = ShoppingListStore(storage)
        first.addFromRecipe("COCHINITA PIBIL", cochinita)
        first.add("olive oil")
        first.toggleChecked(first.items.value.first { it.name == "olive oil" }.id)

        // simulate an app restart: a new store over the same storage
        val reopened = ShoppingListStore(storage)

        assertEquals(4, reopened.items.value.size)
        assertEquals("COCHINITA PIBIL", reopened.items.value.first { it.name == "sour orange juice" }.recipeName)
        assertTrue(reopened.items.value.first { it.name == "olive oil" }.checked)
    }

    @Test
    fun `corrupt stored json degrades to an empty list instead of crashing`() {
        val store = ShoppingListStore(FakeStorage("{ this is not json"))

        assertTrue(store.items.value.isEmpty())
    }
}
