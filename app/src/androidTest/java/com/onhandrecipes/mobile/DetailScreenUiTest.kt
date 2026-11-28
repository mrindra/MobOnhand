package com.onhandrecipes.mobile

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.onhandrecipes.mobile.data.model.IngredientLine
import com.onhandrecipes.mobile.data.model.RecipeDetail
import com.onhandrecipes.mobile.data.model.Step
import com.onhandrecipes.mobile.data.repo.FavoritesStore
import com.onhandrecipes.mobile.data.repo.RecipeRepository
import com.onhandrecipes.mobile.ui.detail.DetailScreen
import com.onhandrecipes.mobile.ui.detail.DetailViewModel
import com.onhandrecipes.mobile.ui.theme.OnHandTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The recipe detail screen must offer the two research sections — "Inside the
 * ingredients" and "Food history" — and hand the recipe id to each.
 */
@RunWith(AndroidJUnit4::class)
class DetailScreenUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class OfflineRepository : RecipeRepository() {
        override suspend fun detail(slug: String) = RecipeDetail(
            id = RECIPE_ID,
            slug = slug,
            name = "ASADO (ARGENTINE GRILLED BEEF)",
            kicker = "Argentina · Main dish",
            description = "Grilled beef with chimichurri.",
            imageUrl = "",
            kcal = "1800",
            ingredientCount = 2,
            stepCount = 1,
            ingredients = listOf(
                IngredientLine("beef ribeye", "1 kg", "1200 kcal"),
                IngredientLine("chimichurri", "1 cup", null),
            ),
            steps = listOf(Step("01", "GRILL: Grill the beef over coals.")),
            sourceUrl = "https://example.com/asado",
        )
    }

    private fun render(
        onOpenIngredients: (String) -> Unit,
        onOpenHistory: (String) -> Unit,
    ) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val viewModel = DetailViewModel(OfflineRepository(), "site", "asado-slug")
        composeRule.setContent {
            OnHandTheme {
                DetailScreen(
                    viewModel = viewModel,
                    favorites = FavoritesStore(context),
                    onBack = {},
                    onOpenIngredients = onOpenIngredients,
                    onOpenHistory = onOpenHistory,
                )
            }
        }
    }

    @Test
    fun detail_offers_both_research_sections() {
        render(onOpenIngredients = {}, onOpenHistory = {})

        composeRule.onNodeWithText("Inside the ingredients").assertExists()
        composeRule.onNodeWithText("Food history").assertExists()
    }

    @Test
    fun the_website_and_source_buttons_are_removed() {
        render(onOpenIngredients = {}, onOpenHistory = {})

        composeRule.onAllNodesWithText("Open on the website").assertCountEquals(0)
        composeRule.onAllNodesWithText("Source").assertCountEquals(0)
    }

    @Test
    fun tapping_the_sections_passes_the_recipe_id() {
        var ingredientsId: String? = null
        var historyId: String? = null
        render(
            onOpenIngredients = { ingredientsId = it },
            onOpenHistory = { historyId = it },
        )

        composeRule.onNodeWithText("Inside the ingredients").performClick()
        assertEquals(RECIPE_ID, ingredientsId)

        composeRule.onNodeWithText("Food history").performClick()
        assertEquals(RECIPE_ID, historyId)
    }

    private companion object {
        const val RECIPE_ID = "bgc5ymhip4kl6pe"
    }
}
