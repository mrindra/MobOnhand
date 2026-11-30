package com.onhandrecipes.mobile

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.onhandrecipes.mobile.data.model.PantryItem
import com.onhandrecipes.mobile.data.model.RecipeSummary
import com.onhandrecipes.mobile.data.remote.SearchApi
import com.onhandrecipes.mobile.data.repo.RecipeRepository
import com.onhandrecipes.mobile.ui.search.SearchScreen
import com.onhandrecipes.mobile.ui.search.SearchViewModel
import com.onhandrecipes.mobile.ui.theme.OnHandTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Renders the finder screen with an offline repository and drives its controls. */
@RunWith(AndroidJUnit4::class)
class SearchScreenUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class OfflineRepository : RecipeRepository() {
        /** A tiny catalogue so the name finder has something to match. */
        override suspend fun catalogue(forceRefresh: Boolean): List<RecipeSummary> = listOf(
            RecipeSummary(
                id = "9f2k1abc",
                slug = "tiramisu-italian-9f2k1abc",
                name = "TIRAMISU",
                type = "Cake",
                cuisineLine = "Italy · Dessert",
                description = "Coffee and mascarpone cake.",
                imageUrl = "https://onhandrecipes.blog/media/recipes/9f2k1abc",
            ),
        )

        override suspend fun search(
            type: String,
            cuisine: String,
            pantry: List<PantryItem>,
            recipeName: String,
        ): SearchApi.Result = SearchApi.Result.Validation("Recipe name must be 80 characters or fewer.")
    }

    private fun render(): SearchViewModel {
        val viewModel = SearchViewModel(OfflineRepository())
        composeRule.setContent {
            OnHandTheme {
                SearchScreen(
                    viewModel = viewModel,
                    onOpenRecipe = {},
                    onOpenApiRecipe = {},
                )
            }
        }
        return viewModel
    }

    @Test
    fun finder_renders_its_controls() {
        render()
        composeRule.onNodeWithText("What's in your kitchen?", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("TYPE").assertIsDisplayed()
        composeRule.onNodeWithText("Food").assertIsDisplayed()
        composeRule.onNodeWithText("Ingredient").assertIsDisplayed()
    }

    @Test
    fun tapping_a_type_pill_updates_the_form() {
        val viewModel = render()
        composeRule.onNodeWithText("Cake").performClick()
        assertEquals("cake", viewModel.form.value.type)
    }

    @Test
    fun add_ingredient_appends_a_row() {
        val viewModel = render()
        assertEquals(1, viewModel.form.value.items.size)
        composeRule.onAllNodesWithText("Ingredient").assertCountEquals(1)

        // the finder fits on one screen, so the control is already visible
        composeRule.onNodeWithText("Add ingredient").performClick()

        assertEquals(2, viewModel.form.value.items.size)
        composeRule.onAllNodesWithText("Ingredient").assertCountEquals(2)
    }

    @Test
    fun searching_shows_the_graceful_fallback_banner() {
        val viewModel = render()
        composeRule.onNodeWithText("Find my recipe").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            viewModel.result.value is SearchViewModel.Result.Problem
        }
        composeRule.onNodeWithText("The ingredient finder is unavailable right now").assertIsDisplayed()
    }

    /* ---------------- find by recipe name ---------------- */

    @Test
    fun name_mode_switches_the_finder() {
        val viewModel = render()

        composeRule.onNodeWithText("Recipe name").performClick()

        assertEquals(SearchViewModel.Mode.NAME, viewModel.mode.value)
        // the ingredient form is gone, the name field is there
        composeRule.onAllNodesWithText("YOUR INGREDIENTS").assertCountEquals(0)
        composeRule.onNodeWithText("Find my recipe").assertExists()
    }

    @Test
    fun name_mode_finds_a_recipe_by_name() {
        val viewModel = render()

        composeRule.onNodeWithText("Recipe name").performClick()
        composeRule.onNode(hasSetTextAction()).performTextInput("tiramisu")
        composeRule.onNodeWithText("Find my recipe").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            viewModel.nameResult.value is SearchViewModel.NameResult.Ok
        }
        composeRule.onNodeWithText("TIRAMISU").assertExists()
    }

    @Test
    fun switching_back_restores_the_ingredient_form() {
        val viewModel = render()

        composeRule.onNodeWithText("Recipe name").performClick()
        composeRule.onNodeWithText("Ingredients").performClick()

        assertEquals(SearchViewModel.Mode.INGREDIENTS, viewModel.mode.value)
        composeRule.onNodeWithText("YOUR INGREDIENTS").assertExists()
    }
}
