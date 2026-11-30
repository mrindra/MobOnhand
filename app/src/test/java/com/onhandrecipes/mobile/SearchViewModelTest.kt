package com.onhandrecipes.mobile

import com.onhandrecipes.mobile.data.model.ApiIngredient
import com.onhandrecipes.mobile.data.model.ApiRecipe
import com.onhandrecipes.mobile.data.model.PantryItem
import com.onhandrecipes.mobile.data.remote.SearchApi
import com.onhandrecipes.mobile.testing.FakeRecipeRepository
import com.onhandrecipes.mobile.testing.MainDispatcherRule
import com.onhandrecipes.mobile.ui.search.SearchViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val apiRecipe = ApiRecipe(
        id = "meal-52772",
        name = "Teriyaki Chicken Casserole",
        image = "https://themealdb.com/x.jpg",
        cuisine = "Japanese",
        category = "Chicken",
        ingredients = listOf(ApiIngredient("soy sauce", "3/4 cup", "50")),
        instructions = "Preheat oven.\nMix sauce.",
        provider = "TheMealDB",
        source = "https://example.com/r",
    )

    /* ---------------- form state ---------------- */

    @Test
    fun `starts on the food type with a single blank ingredient row`() {
        val vm = SearchViewModel(FakeRecipeRepository())
        assertEquals("food", vm.form.value.type)
        assertEquals("all", vm.form.value.cuisine)
        assertEquals(1, vm.form.value.items.size)
        assertTrue(vm.result.value is SearchViewModel.Result.Idle)
    }

    @Test
    fun `type and cuisine are selectable`() {
        val vm = SearchViewModel(FakeRecipeRepository())
        vm.setType("cake")
        vm.setCuisine("Italian")
        assertEquals("cake", vm.form.value.type)
        assertEquals("Italian", vm.form.value.cuisine)
    }

    @Test
    fun `ingredient rows can be added, edited and removed`() {
        val vm = SearchViewModel(FakeRecipeRepository())

        vm.addItem()
        assertEquals(2, vm.form.value.items.size)

        vm.updateItem(0, PantryItem("chicken", "1", "kg"))
        assertEquals("chicken", vm.form.value.items[0].name)
        assertEquals("1", vm.form.value.items[0].quantity)

        vm.removeItem(1)
        assertEquals(1, vm.form.value.items.size)
    }

    @Test
    fun `removing the last ingredient row resets it instead of emptying the list`() {
        val vm = SearchViewModel(FakeRecipeRepository())
        vm.updateItem(0, PantryItem("chicken"))
        vm.removeItem(0)

        assertEquals(1, vm.form.value.items.size)
        assertEquals("", vm.form.value.items[0].name)
    }

    /* ---------------- search outcomes ---------------- */

    @Test
    fun `a successful search exposes the recipes`() = runTest(mainRule.dispatcher.scheduler) {
        val repo = FakeRecipeRepository(searchResult = SearchApi.Result.Ok(listOf(apiRecipe)))
        val vm = SearchViewModel(repo)
        vm.updateItem(0, PantryItem("chicken", "1", "kg"))

        vm.search()
        advanceUntilIdle()

        val result = vm.result.value
        assertTrue("expected Ok, was $result", result is SearchViewModel.Result.Ok)
        assertEquals(1, (result as SearchViewModel.Result.Ok).recipes.size)

        // the chosen type + the pantry were passed through
        assertEquals("food", repo.lastSearch!!.first)
        assertEquals("all", repo.lastSearch!!.second)
        assertEquals(listOf(PantryItem("chicken", "1", "kg")), repo.lastSearch!!.third)
    }

    @Test
    fun `ingredient search sends an empty recipeName alongside the pantry`() =
        runTest(mainRule.dispatcher.scheduler) {
            val repo = FakeRecipeRepository(searchResult = SearchApi.Result.Ok(listOf(apiRecipe)))
            val vm = SearchViewModel(repo)
            vm.updateItem(0, PantryItem("chicken", "1", "kg"))

            vm.search()
            advanceUntilIdle()

            // The deployed API answers 422 when recipeName is absent, so the field must
            // be sent as an empty string rather than omitted.
            assertEquals("", repo.lastRecipeName)
            assertEquals(listOf(PantryItem("chicken", "1", "kg")), repo.lastSearch!!.third)
        }

    @Test
    fun `a validation error keeps the server message and offers a catalogue fallback`() =
        runTest(mainRule.dispatcher.scheduler) {
            val repo = FakeRecipeRepository(
                searchResult = SearchApi.Result.Validation(
                    "Recipe name must be 80 characters or fewer.",
                ),
            )
            val vm = SearchViewModel(repo)
            vm.updateItem(0, PantryItem("asado"))

            vm.search()
            advanceUntilIdle()

            val result = vm.result.value
            assertTrue("expected Problem, was $result", result is SearchViewModel.Result.Problem)
            val problem = result as SearchViewModel.Result.Problem
            assertEquals("Recipe name must be 80 characters or fewer.", problem.message)
            // "asado" matches the sample catalogue entry by name
            assertEquals(
                listOf("ASADO (ARGENTINE GRILLED BEEF)"),
                problem.fallback.map { it.name },
            )
        }

    @Test
    fun `a network failure is reported as a problem`() = runTest(mainRule.dispatcher.scheduler) {
        val repo = FakeRecipeRepository(searchResult = SearchApi.Result.Failure("Network unavailable."))
        val vm = SearchViewModel(repo)
        vm.updateItem(0, PantryItem("chicken"))

        vm.search()
        advanceUntilIdle()

        val result = vm.result.value as SearchViewModel.Result.Problem
        assertEquals("Network unavailable.", result.message)
        assertTrue(result.fallback.isEmpty()) // nothing matches "chicken" in the sample
    }

    @Test
    fun `an empty pantry still searches and yields no fallback`() = runTest(mainRule.dispatcher.scheduler) {
        val repo = FakeRecipeRepository(searchResult = SearchApi.Result.Failure("boom"))
        val vm = SearchViewModel(repo)

        vm.search()
        advanceUntilIdle()

        val result = vm.result.value as SearchViewModel.Result.Problem
        assertNull(repo.lastSearch!!.third.firstOrNull())
        assertTrue(result.fallback.isEmpty())
    }

    /* ---------------- find by recipe name ---------------- */

    @Test
    fun `opens in the ingredients mode`() {
        val vm = SearchViewModel(FakeRecipeRepository())
        assertEquals(SearchViewModel.Mode.INGREDIENTS, vm.mode.value)
        assertTrue(vm.nameResult.value is SearchViewModel.NameResult.Idle)
    }

    @Test
    fun `name mode can be selected`() {
        val vm = SearchViewModel(FakeRecipeRepository())
        vm.setMode(SearchViewModel.Mode.NAME)
        assertEquals(SearchViewModel.Mode.NAME, vm.mode.value)
    }

    @Test
    fun `searching by name returns catalogue matches`() = runTest(mainRule.dispatcher.scheduler) {
        val vm = SearchViewModel(FakeRecipeRepository())
        vm.setMode(SearchViewModel.Mode.NAME)
        vm.setNameQuery("asado")

        vm.searchByName()
        advanceUntilIdle()

        val result = vm.nameResult.value
        assertTrue("expected Ok, was $result", result is SearchViewModel.NameResult.Ok)
        assertEquals(
            listOf("ASADO (ARGENTINE GRILLED BEEF)"),
            (result as SearchViewModel.NameResult.Ok).recipes.map { it.name },
        )
    }

    @Test
    fun `name search sends the query as recipeName with no ingredients`() =
        runTest(mainRule.dispatcher.scheduler) {
            val repo = FakeRecipeRepository()
            val vm = SearchViewModel(repo)
            vm.setMode(SearchViewModel.Mode.NAME)
            vm.setNameQuery("soto")

            vm.searchByName()
            advanceUntilIdle()

            // recipeName carries the text and ingredients must stay EMPTY — the deployed
            // API matches nothing when the name and ingredient modes are combined.
            assertEquals("soto", repo.lastRecipeName)
            assertTrue("expected no ingredients, was ${repo.lastSearch!!.third}", repo.lastSearch!!.third.isEmpty())
        }

    @Test
    fun `a name with no match returns an empty result, not an error`() =
        runTest(mainRule.dispatcher.scheduler) {
            val vm = SearchViewModel(FakeRecipeRepository())
            vm.setNameQuery("nothing like this")

            vm.searchByName()
            advanceUntilIdle()

            val result = vm.nameResult.value as SearchViewModel.NameResult.Ok
            assertTrue(result.recipes.isEmpty())
        }

    @Test
    fun `name search reports a failure when the catalogue is unreachable`() =
        runTest(mainRule.dispatcher.scheduler) {
            val vm = SearchViewModel(FakeRecipeRepository(catalogueFails = true))
            vm.setNameQuery("asado")

            vm.searchByName()
            advanceUntilIdle()

            val result = vm.nameResult.value
            assertTrue("expected Failed, was $result", result is SearchViewModel.NameResult.Failed)
        }

    @Test
    fun `the two modes keep independent results`() = runTest(mainRule.dispatcher.scheduler) {
        val repo = FakeRecipeRepository(searchResult = SearchApi.Result.Ok(listOf(apiRecipe)))
        val vm = SearchViewModel(repo)

        vm.search()
        advanceUntilIdle()
        assertTrue(vm.result.value is SearchViewModel.Result.Ok)
        assertTrue(vm.nameResult.value is SearchViewModel.NameResult.Idle)

        vm.setNameQuery("tiramisu")
        vm.searchByName()
        advanceUntilIdle()
        assertTrue(vm.nameResult.value is SearchViewModel.NameResult.Ok)
        assertTrue(vm.result.value is SearchViewModel.Result.Ok) // untouched
    }
}
