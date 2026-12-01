package com.onhandrecipes.mobile

import com.onhandrecipes.mobile.data.model.RecipeSummary
import com.onhandrecipes.mobile.testing.FakeRecipeRepository
import com.onhandrecipes.mobile.testing.MainDispatcherRule
import com.onhandrecipes.mobile.ui.discover.DiscoverViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DiscoverViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    @Test
    fun `loads the catalogue into the ready state`() = runTest(mainRule.dispatcher.scheduler) {
        val vm = DiscoverViewModel(FakeRecipeRepository())
        advanceUntilIdle()

        val state = vm.state.value
        assertTrue("expected Ready, was $state", state is DiscoverViewModel.UiState.Ready)
        assertEquals(2, (state as DiscoverViewModel.UiState.Ready).all.size)
        assertEquals(2, vm.totalCount.value)
    }

    @Test
    fun `surfaces an error state when the catalogue fails`() = runTest(mainRule.dispatcher.scheduler) {
        val vm = DiscoverViewModel(FakeRecipeRepository(catalogueFails = true))
        advanceUntilIdle()

        val state = vm.state.value
        assertTrue("expected Error, was $state", state is DiscoverViewModel.UiState.Error)
        assertEquals(
            "Could not reach onhandrecipes.blog",
            (state as DiscoverViewModel.UiState.Error).message,
        )
    }

    @Test
    fun `retry after a failure reloads`() = runTest(mainRule.dispatcher.scheduler) {
        val repo = FakeRecipeRepository(catalogueFails = true)
        val vm = DiscoverViewModel(repo)
        advanceUntilIdle()
        assertTrue(vm.state.value is DiscoverViewModel.UiState.Error)

        repo.catalogueFails = false
        vm.load(force = true)
        advanceUntilIdle()

        assertTrue(vm.state.value is DiscoverViewModel.UiState.Ready)
        assertTrue(repo.catalogueCalls >= 2)
    }

    @Test
    fun `filters the visible list by query`() = runTest(mainRule.dispatcher.scheduler) {
        val vm = DiscoverViewModel(FakeRecipeRepository())
        backgroundScope.launch { vm.visible.collect { } }
        advanceUntilIdle()

        vm.setQuery("asado")
        advanceUntilIdle()
        assertEquals(listOf("ASADO (ARGENTINE GRILLED BEEF)"), vm.visible.value.map { it.name })

        vm.setQuery("coffee")
        advanceUntilIdle()
        assertEquals(listOf("TIRAMISU"), vm.visible.value.map { it.name })

        vm.setQuery("")
        advanceUntilIdle()
        assertEquals(2, vm.visible.value.size)
    }

    @Test
    fun `filters the visible list by type and toggles off when tapped twice`() =
        runTest(mainRule.dispatcher.scheduler) {
            val vm = DiscoverViewModel(FakeRecipeRepository())
            backgroundScope.launch { vm.visible.collect { } }
            advanceUntilIdle()

            vm.setType("Cake")
            advanceUntilIdle()
            assertEquals(listOf("TIRAMISU"), vm.visible.value.map { it.name })

            vm.setType("Cake") // tapping the active chip clears the filter
            advanceUntilIdle()
            assertEquals(2, vm.visible.value.size)
        }

    @Test
    fun `filterCatalogue matches description and cuisine as well as name`() {
        val repo = FakeRecipeRepository()
        val all: List<RecipeSummary> = FakeRecipeRepository.SAMPLE_CATALOGUE

        assertEquals(1, repo.filterCatalogue(all, "grilled", null).size)   // description
        assertEquals(1, repo.filterCatalogue(all, "italy", null).size)     // cuisine line
        assertEquals(1, repo.filterCatalogue(all, "", "Cake").size)        // type only
        assertEquals(2, repo.filterCatalogue(all, "", null).size)          // no filters
    }

    /* ---------------- "Recipe of the day" random selection ---------------- */

    private fun bigCatalogue(size: Int): List<RecipeSummary> = (1..size).map { i ->
        RecipeSummary(
            id = "id$i",
            slug = "slug-$i",
            name = "RECIPE $i",
            type = if (i % 2 == 0) "Food" else "Cake",
            cuisineLine = "Testland · Main dish",
            description = "Description $i",
            imageUrl = "https://onhandrecipes.blog/media/recipes/id$i",
        )
    }

    private fun sampleViewModel(repo: FakeRecipeRepository, seed: Long = 42L) =
        DiscoverViewModel(repo, dailySeed = { seed })

    @Test
    fun `shows at most twenty recipes even when the kitchen is bigger`() =
        runTest(mainRule.dispatcher.scheduler) {
            val vm = sampleViewModel(FakeRecipeRepository(catalogueResult = bigCatalogue(50)))
            backgroundScope.launch { vm.visible.collect { } }
            advanceUntilIdle()

            assertEquals(DiscoverViewModel.SELECTION_SIZE, vm.visible.value.size)
            assertEquals(20, vm.visible.value.size)
            assertEquals(50, vm.poolCount.value)
        }

    @Test
    fun `the selection is stable for a given day and filter`() =
        runTest(mainRule.dispatcher.scheduler) {
            val repo = FakeRecipeRepository(catalogueResult = bigCatalogue(50))
            val first = sampleViewModel(repo, seed = 42L)
            val second = sampleViewModel(repo, seed = 42L)
            val nextDay = sampleViewModel(repo, seed = 43L)
            backgroundScope.launch { first.visible.collect { } }
            backgroundScope.launch { second.visible.collect { } }
            backgroundScope.launch { nextDay.visible.collect { } }
            advanceUntilIdle()

            assertEquals(
                first.visible.value.map { it.slug },
                second.visible.value.map { it.slug },
            )
            assertNotEquals(
                first.visible.value.map { it.slug },
                nextDay.visible.value.map { it.slug },
            )
        }

    @Test
    fun `shuffle re-rolls the selection`() = runTest(mainRule.dispatcher.scheduler) {
        val vm = sampleViewModel(FakeRecipeRepository(catalogueResult = bigCatalogue(50)))
        backgroundScope.launch { vm.visible.collect { } }
        advanceUntilIdle()
        val before = vm.visible.value.map { it.slug }

        vm.shuffle()
        advanceUntilIdle()

        assertEquals(20, vm.visible.value.size)
        assertNotEquals(before, vm.visible.value.map { it.slug })
        assertEquals(1, vm.shuffleCount.value)
    }

    @Test
    fun `a type filter samples twenty from that type only`() =
        runTest(mainRule.dispatcher.scheduler) {
            val vm = sampleViewModel(FakeRecipeRepository(catalogueResult = bigCatalogue(50)))
            backgroundScope.launch { vm.visible.collect { } }
            advanceUntilIdle()

            vm.setType("Cake")
            advanceUntilIdle()

            assertEquals(25, vm.poolCount.value) // odd numbers 1..49 are cakes
            assertEquals(20, vm.visible.value.size)
            assertTrue(vm.visible.value.all { it.type == "Cake" })
        }

    @Test
    fun `a small pool is returned whole rather than padded`() =
        runTest(mainRule.dispatcher.scheduler) {
            val vm = sampleViewModel(FakeRecipeRepository(catalogueResult = bigCatalogue(8)))
            backgroundScope.launch { vm.visible.collect { } }
            advanceUntilIdle()

            assertEquals(8, vm.visible.value.size)
        }

    @Test
    fun `a search with no type chip selected asks the API for every type`() =
        runTest(mainRule.dispatcher.scheduler) {
            val repo = FakeRecipeRepository()
            val vm = DiscoverViewModel(repo)
            advanceUntilIdle()

            vm.setQuery("caipirinha")
            vm.submitSearch()
            advanceUntilIdle()

            // The API requires a concrete type and rejects "all". Pinning this to "food"
            // hid every drink, cake and pastry from the search box — "caipirinha" returned
            // nothing until the Drink chip was tapped first.
            assertEquals(
                setOf("food", "cake", "pastry", "drink"),
                repo.searchedTypes.toSet(),
            )
        }

    @Test
    fun `a search with a type chip selected only asks that type`() =
        runTest(mainRule.dispatcher.scheduler) {
            val repo = FakeRecipeRepository()
            val vm = DiscoverViewModel(repo)
            advanceUntilIdle()

            vm.setType("Drink")
            vm.setQuery("caipirinha")
            vm.submitSearch()
            advanceUntilIdle()

            assertEquals(listOf("drink"), repo.searchedTypes)
        }
}
