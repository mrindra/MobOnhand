package com.onhandrecipes.mobile

import com.onhandrecipes.mobile.data.model.Cookbook
import com.onhandrecipes.mobile.data.model.CookbookRecipeEntry
import com.onhandrecipes.mobile.data.model.CoverTemplate
import com.onhandrecipes.mobile.data.model.InteriorTemplate
import com.onhandrecipes.mobile.testing.FakeRecipeRepository
import com.onhandrecipes.mobile.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CookbookModelsTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    @Test
    fun `cover and interior templates resolve by id with safe fallback`() {
        assertEquals(CoverTemplate.BOTANICAL_LINEN, CoverTemplate.fromId("botanical_linen"))
        assertEquals(CoverTemplate.MIDNIGHT_BISTRO, CoverTemplate.fromId("unknown"))

        assertEquals(InteriorTemplate.CHEFS_NOTEBOOK, InteriorTemplate.fromId("chefs_notebook"))
        assertEquals(InteriorTemplate.CLASSIC_EDITORIAL, InteriorTemplate.fromId("unknown"))
    }

    @Test
    fun `cookbook holds multiple recipes with unique keys for site and api entries`() =
        runTest(mainRule.dispatcher.scheduler) {
            val entries = FakeRecipeRepository.SAMPLE_CATALOGUE.map {
                CookbookRecipeEntry(
                    id = it.id,
                    slug = it.slug,
                    kind = "site",
                    name = it.name,
                    kicker = it.cuisineLine,
                    imageUrl = it.imageUrl,
                    type = it.type,
                )
            } + CookbookRecipeEntry(
                id = "meal-52772",
                slug = "",
                kind = "api",
                name = "Teriyaki Chicken",
            )

            val book = Cookbook(
                id = "book-1",
                title = "Weekend Favorites",
                coverTemplateId = CoverTemplate.SAFFRON_SPICE.id,
                interiorTemplateId = InteriorTemplate.RUSTIC_CARD.id,
                recipes = entries,
            )

            advanceUntilIdle()
            assertEquals(3, book.recipes.size)
            assertEquals(CoverTemplate.SAFFRON_SPICE, book.coverTemplate)
            assertEquals(InteriorTemplate.RUSTIC_CARD, book.interiorTemplate)
            assertTrue(book.recipes.map { it.uniqueKey }.distinct().size == 3)
        }
}
