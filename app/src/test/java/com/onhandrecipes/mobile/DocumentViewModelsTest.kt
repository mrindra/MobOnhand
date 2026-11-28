package com.onhandrecipes.mobile

import com.onhandrecipes.mobile.data.model.InsideIngredients
import com.onhandrecipes.mobile.testing.FakeRecipeRepository
import com.onhandrecipes.mobile.testing.MainDispatcherRule
import com.onhandrecipes.mobile.ui.history.HistoryViewModel
import com.onhandrecipes.mobile.ui.ingredients.IngredientsViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DocumentViewModelsTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    /* ---------------- inside the ingredients ---------------- */

    @Test
    fun `ingredients view model loads the guide`() = runTest(mainRule.dispatcher.scheduler) {
        val vm = IngredientsViewModel(FakeRecipeRepository(), "bgc5ymhip4kl6pe")
        advanceUntilIdle()

        val state = vm.state.value
        assertTrue("expected Ready, was $state", state is IngredientsViewModel.UiState.Ready)
        val doc = (state as IngredientsViewModel.UiState.Ready).doc
        assertEquals(2, doc.ingredients.size)
        assertEquals("BEEF RIBEYE", doc.ingredients.first().name)
    }

    @Test
    fun `ingredients view model reports unavailable when the recipe has no guide`() =
        runTest(mainRule.dispatcher.scheduler) {
            val vm = IngredientsViewModel(FakeRecipeRepository(insideResult = null), "meal-52772")
            advanceUntilIdle()

            assertTrue(vm.state.value is IngredientsViewModel.UiState.Unavailable)
        }

    @Test
    fun `ingredients view model treats an empty guide as unavailable`() =
        runTest(mainRule.dispatcher.scheduler) {
            val empty = InsideIngredients(title = "T", ingredients = emptyList())
            val vm = IngredientsViewModel(FakeRecipeRepository(insideResult = empty), "x")
            advanceUntilIdle()

            assertTrue(vm.state.value is IngredientsViewModel.UiState.Unavailable)
        }

    /* ---------------- food history ---------------- */

    @Test
    fun `history view model loads the history`() = runTest(mainRule.dispatcher.scheduler) {
        val vm = HistoryViewModel(FakeRecipeRepository(), "bgc5ymhip4kl6pe")
        advanceUntilIdle()

        val state = vm.state.value
        assertTrue("expected Ready, was $state", state is HistoryViewModel.UiState.Ready)
        val doc = (state as HistoryViewModel.UiState.Ready).doc
        assertEquals("Argentina", doc.origin!!.country)
        assertEquals(2, doc.timeline.size)
        assertEquals(1, doc.countryVariants.size)
    }

    @Test
    fun `history view model reports unavailable when the recipe has no history`() =
        runTest(mainRule.dispatcher.scheduler) {
            val vm = HistoryViewModel(FakeRecipeRepository(historyResult = null), "meal-52772")
            advanceUntilIdle()

            assertTrue(vm.state.value is HistoryViewModel.UiState.Unavailable)
        }
}
