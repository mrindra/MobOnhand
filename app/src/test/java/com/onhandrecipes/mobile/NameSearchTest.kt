package com.onhandrecipes.mobile

import com.onhandrecipes.mobile.data.model.RecipeSummary
import com.onhandrecipes.mobile.data.repo.RecipeRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** "Find my recipe" by name — the ranked search over the catalogue. */
class NameSearchTest {

    private val repo = RecipeRepository()

    private fun recipe(
        name: String,
        cuisine: String = "Testland · Main dish",
        description: String = "",
    ) = RecipeSummary(
        id = name,
        slug = name.lowercase().replace(" ", "-"),
        name = name,
        type = "Food",
        cuisineLine = cuisine,
        description = description,
        imageUrl = "",
    )

    @Test
    fun `a blank query returns nothing`() {
        assertTrue(repo.searchByName(listOf(recipe("BEEF STEW")), "   ").isEmpty())
    }

    @Test
    fun `finds a recipe by a partial name`() {
        val all = listOf(recipe("TIRAMISU"), recipe("GUMBO (LOUISIANA OKRA AND SAUSAGE STEW)"))
        assertEquals(listOf("TIRAMISU"), repo.searchByName(all, "tiram").map { it.name })
    }

    @Test
    fun `ranks name prefix above substring above cuisine then description`() {
        val all = listOf(
            recipe("SOMETHING ELSE", description = "a beef dish"),   // rank 3
            recipe("ZZ BEEF STEW"),                                   // rank 1
            recipe("BEEF BOURGUIGNON"),                               // rank 0
            recipe("BEEF"),                                           // rank 0
            recipe("UNRELATED", cuisine = "beef country"),            // rank 2
        )

        assertEquals(
            listOf("BEEF", "BEEF BOURGUIGNON", "ZZ BEEF STEW", "UNRELATED", "SOMETHING ELSE"),
            repo.searchByName(all, "beef").map { it.name },
        )
    }

    @Test
    fun `an unknown term matches nothing`() {
        assertTrue(repo.searchByName(listOf(recipe("ASADO")), "zzzz").isEmpty())
    }

    @Test
    fun `honours the limit`() {
        val all = (1..20).map { recipe("BEEF DISH $it") }
        assertEquals(5, repo.searchByName(all, "beef", limit = 5).size)
    }

    @Test
    fun `is case insensitive`() {
        val all = listOf(recipe("PANCIT CANTON"))
        assertEquals(1, repo.searchByName(all, "pancit canton").size)
        assertEquals(1, repo.searchByName(all, "PANCIT CANTON").size)
    }
}
