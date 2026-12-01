package com.onhandrecipes.mobile.testing

import com.onhandrecipes.mobile.data.model.FoodHistory
import com.onhandrecipes.mobile.data.model.HistoryEntry
import com.onhandrecipes.mobile.data.model.HistoryOrigin
import com.onhandrecipes.mobile.data.model.IngredientLine
import com.onhandrecipes.mobile.data.model.InsideIngredient
import com.onhandrecipes.mobile.data.model.InsideIngredients
import com.onhandrecipes.mobile.data.model.MoodMatch
import com.onhandrecipes.mobile.data.model.PantryItem
import com.onhandrecipes.mobile.data.model.RecipeDetail
import com.onhandrecipes.mobile.data.model.RecipeSummary
import com.onhandrecipes.mobile.data.model.Step
import com.onhandrecipes.mobile.data.remote.SearchApi
import com.onhandrecipes.mobile.data.repo.RecipeRepository
import java.io.IOException

/**
 * In-memory stand-in for [RecipeRepository] so ViewModel tests never touch the
 * network. Overrides the three network entry points; everything else (filtering,
 * the api cache) is the real implementation.
 */
class FakeRecipeRepository(
    var catalogueResult: List<RecipeSummary> = SAMPLE_CATALOGUE,
    var detailResult: RecipeDetail = SAMPLE_DETAIL,
    var searchResult: SearchApi.Result = SearchApi.Result.Ok(emptyList()),
    var catalogueFails: Boolean = false,
    var detailFails: Boolean = false,
    var insideResult: InsideIngredients? = SAMPLE_INSIDE,
    var historyResult: FoodHistory? = SAMPLE_HISTORY,
) : RecipeRepository() {

    var catalogueCalls = 0
        private set
    var lastSearch: Triple<String, String, List<PantryItem>>? = null
    var lastRecipeName: String? = null

    /** Every `type` passed to [search], so a test can prove all of them were asked. */
    val searchedTypes = mutableListOf<String>()

    override suspend fun catalogue(forceRefresh: Boolean): List<RecipeSummary> {
        catalogueCalls++
        if (catalogueFails) throw IOException("Could not reach onhandrecipes.blog")
        return catalogueResult
    }

    override suspend fun detail(slug: String): RecipeDetail {
        if (detailFails) throw IOException("HTTP 404 for /recipe/$slug")
        return detailResult
    }

    override suspend fun search(
        type: String,
        cuisine: String,
        pantry: List<PantryItem>,
        recipeName: String,
    ): SearchApi.Result {
        lastSearch = Triple(type, cuisine, pantry)
        lastRecipeName = recipeName
        searchedTypes += type
        return searchResult
    }

    override suspend fun insideIngredients(recipeId: String): InsideIngredients? = insideResult

    override suspend fun foodHistory(recipeId: String): FoodHistory? = historyResult

    companion object {
        val SAMPLE_CATALOGUE = listOf(
            RecipeSummary(
                id = "bgc5ymhip4kl6pe",
                slug = "asado-argentine-grilled-beef-bgc5ymhip4kl6pe",
                name = "ASADO (ARGENTINE GRILLED BEEF)",
                type = "Food",
                cuisineLine = "Argentina · Main dish",
                description = "Grilled beef with chimichurri.",
                imageUrl = "https://onhandrecipes.blog/media/recipes/bgc5ymhip4kl6pe",
            ),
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

        val SAMPLE_DETAIL = RecipeDetail(
            id = "bgc5ymhip4kl6pe",
            slug = "asado-argentine-grilled-beef-bgc5ymhip4kl6pe",
            name = "ASADO (ARGENTINE GRILLED BEEF)",
            kicker = "Argentina · Main dish · indulgent",
            description = "Grilled beef with chimichurri.",
            imageUrl = "https://onhandrecipes.blog/media/recipes/bgc5ymhip4kl6pe",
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

        val SAMPLE_INSIDE = InsideIngredients(
            title = "ASADO (ARGENTINE GRILLED BEEF)",
            intro = "A research guide to every ingredient in this recipe.",
            ingredients = listOf(
                InsideIngredient(
                    name = "BEEF RIBEYE",
                    whatItIs = "A well-marbled cut from the rib section.",
                    calories = "~291 kcal per 100g.",
                    goodFor = "Rich in protein and iron.",
                    badFor = "High in saturated fat.",
                    mood = "Weekend feast.",
                ),
                InsideIngredient(
                    name = "CHIMICHURRI",
                    whatItIs = "A parsley, garlic and vinegar sauce.",
                    calories = "~120 kcal per 100g.",
                    goodFor = "Adds freshness and cuts richness.",
                    badFor = "Salty if over-seasoned.",
                    mood = "Sunday grill.",
                ),
            ),
            notes = listOf("Calories assume four servings."),
            moodMatch = MoodMatch(whenToMake = listOf("A long weekend grill.")),
            sources = listOf("USDA FoodData Central."),
        )

        val SAMPLE_HISTORY = FoodHistory(
            title = "ASADO (ARGENTINE GRILLED BEEF)",
            origin = HistoryOrigin(
                country = "Argentina",
                details = listOf("Gauchos grilled beef over open fires on the pampas."),
            ),
            timeline = listOf(
                HistoryEntry(period = "16TH CENTURY", details = "Cattle arrive with the Spanish."),
                HistoryEntry(period = "19TH CENTURY", details = "Asado becomes a national ritual."),
            ),
            countryVariants = listOf(
                HistoryEntry(title = "URUGUAYAN ASADO", details = "Similar, with more offal."),
            ),
            talesLegends = listOf(
                HistoryEntry(title = "THE ASADOR", details = "The grill master rules the fire."),
            ),
            curiosities = listOf(
                HistoryEntry(title = "NO MARINADE", details = "Just salt, and lots of time."),
            ),
        )
    }
}
