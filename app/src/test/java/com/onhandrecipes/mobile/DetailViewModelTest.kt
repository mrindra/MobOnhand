package com.onhandrecipes.mobile

import com.onhandrecipes.mobile.data.model.ApiIngredient
import com.onhandrecipes.mobile.data.model.ApiRecipe
import com.onhandrecipes.mobile.data.repo.toDetail
import com.onhandrecipes.mobile.testing.FakeRecipeRepository
import com.onhandrecipes.mobile.testing.MainDispatcherRule
import com.onhandrecipes.mobile.ui.detail.DetailViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DetailViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    @Test
    fun `loads a site recipe by slug`() = runTest(mainRule.dispatcher.scheduler) {
        val vm = DetailViewModel(FakeRecipeRepository(), "site", "asado-argentine-grilled-beef-bgc5ymhip4kl6pe")
        advanceUntilIdle()

        val state = vm.state.value
        assertTrue("expected Ready, was $state", state is DetailViewModel.UiState.Ready)
        val detail = (state as DetailViewModel.UiState.Ready).detail
        assertEquals("ASADO (ARGENTINE GRILLED BEEF)", detail.name)
        assertEquals(2, detail.ingredients.size)
        assertEquals("1800", detail.kcal)
    }

    @Test
    fun `reports an error when the recipe cannot be loaded`() = runTest(mainRule.dispatcher.scheduler) {
        val vm = DetailViewModel(
            FakeRecipeRepository(detailFails = true),
            "site",
            "does-not-exist",
        )
        advanceUntilIdle()

        val state = vm.state.value
        assertTrue("expected Error, was $state", state is DetailViewModel.UiState.Error)
        assertTrue((state as DetailViewModel.UiState.Error).message.contains("404"))
    }

    @Test
    fun `an unknown api id falls through to the site loader`() = runTest(mainRule.dispatcher.scheduler) {
        val vm = DetailViewModel(FakeRecipeRepository(), "api", "meal-999")
        advanceUntilIdle()

        // the fake's api cache is empty, so it resolves via detail(slug)
        assertTrue(vm.state.value is DetailViewModel.UiState.Ready)
    }

    /* ---------------- the ApiRecipe -> RecipeDetail mapper ---------------- */

    @Test
    fun `mapper splits instructions into numbered steps and sums calories`() {
        val recipe = ApiRecipe(
            id = "meal-52772",
            name = "Teriyaki Chicken Casserole",
            image = "https://themealdb.com/x.jpg",
            cuisine = "Japanese",
            category = "Chicken",
            ingredients = listOf(
                ApiIngredient("soy sauce", "3/4 cup", "50"),
                ApiIngredient("chicken", "1 kg", "1200"),
                ApiIngredient("salt", "to taste", null),
            ),
            instructions = "  Preheat oven.  \n\nMix the sauce.\r\nBake for 30 minutes.",
            source = "https://example.com/r",
        )

        val detail = recipe.toDetail()

        assertEquals("Teriyaki Chicken Casserole", detail.name)
        assertEquals("Japanese · Chicken", detail.kicker)
        assertEquals("1250", detail.kcal)                 // 50 + 1200, blank calories ignored
        assertEquals(3, detail.ingredientCount)
        assertEquals(3, detail.stepCount)                 // blank line dropped
        assertEquals("01", detail.steps[0].number)
        assertEquals("Preheat oven.", detail.steps[0].text)
        assertEquals("03", detail.steps[2].number)
        assertEquals("50 kcal", detail.ingredients[0].kcal)
        assertNull(detail.ingredients[2].kcal)
        assertEquals("https://example.com/r", detail.sourceUrl)
    }

    @Test
    fun `mapper omits a source when the api returns none`() {
        val detail = ApiRecipe(name = "Plain", instructions = "Do it.").toDetail()
        assertNull(detail.sourceUrl)
        assertEquals("", detail.kcal)
        assertEquals(1, detail.stepCount)
    }
}
