package com.onhandrecipes.mobile

import com.onhandrecipes.mobile.data.model.ApiIngredient
import com.onhandrecipes.mobile.data.model.ApiRecipe
import com.onhandrecipes.mobile.data.model.PantryItem
import com.onhandrecipes.mobile.data.remote.SearchApi
import com.onhandrecipes.mobile.testing.FakeRecipeRepository
import com.onhandrecipes.mobile.testing.MainDispatcherRule
import com.onhandrecipes.mobile.ui.discover.DiscoverViewModel
import com.onhandrecipes.mobile.ui.search.SearchViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class UnifiedSearchBarTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val apiMatch = ApiRecipe(
        id = "meal-101",
        name = "Garlic Butter Chicken",
        image = "https://example.com/chicken.jpg",
        cuisine = "French",
        category = "Chicken",
        ingredients = listOf(ApiIngredient("chicken", "500 g"), ApiIngredient("garlic", "3 cloves")),
        instructions = "Sear chicken with garlic.",
        provider = "TheMealDB",
    )

    @Test
    fun `parses comma and space separated search queries into pantry items`() {
        val repo = FakeRecipeRepository()
        assertEquals(
            listOf(PantryItem("chicken"), PantryItem("garlic"), PantryItem("lemon")),
            repo.parseIngredientTerms("chicken, garlic, lemon"),
        )
        assertEquals(
            listOf(PantryItem("egg"), PantryItem("tomato")),
            repo.parseIngredientTerms("egg tomato"),
        )
        assertTrue(repo.parseIngredientTerms("   ").isEmpty())
    }

    @Test
    fun `discover search bar queries network api with parsed ingredients`() =
        runTest(mainRule.dispatcher.scheduler) {
            val repo = FakeRecipeRepository(searchResult = SearchApi.Result.Ok(listOf(apiMatch)))
            val vm = DiscoverViewModel(repo)
            advanceUntilIdle()

            vm.setQuery("chicken, garlic")
            vm.submitSearch()
            advanceUntilIdle()

            val netState = vm.networkSearch.value
            assertTrue("expected Ready, was $netState", netState is DiscoverViewModel.NetworkSearchState.Ready)
            assertEquals(1, (netState as DiscoverViewModel.NetworkSearchState.Ready).recipes.size)
            assertEquals(listOf(PantryItem("chicken"), PantryItem("garlic")), repo.lastSearch?.third)
        }

    @Test
    fun `search screen keyword bar returns both catalogue and network ingredient matches`() =
        runTest(mainRule.dispatcher.scheduler) {
            val repo = FakeRecipeRepository(searchResult = SearchApi.Result.Ok(listOf(apiMatch)))
            val vm = SearchViewModel(repo)
            vm.setMode(SearchViewModel.Mode.NAME)
            vm.setNameQuery("asado, garlic")

            vm.searchByName()
            advanceUntilIdle()

            assertTrue(vm.nameResult.value is SearchViewModel.NameResult.Ok)
            assertEquals(1, vm.nameApiMatches.value.size)
            assertEquals("Garlic Butter Chicken", vm.nameApiMatches.value.first().name)
        }
}
