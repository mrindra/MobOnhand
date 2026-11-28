package com.onhandrecipes.mobile

import com.onhandrecipes.mobile.data.local.FavoriteRecipeDao
import com.onhandrecipes.mobile.data.local.FavoriteRecipeEntity
import com.onhandrecipes.mobile.data.model.IngredientLine
import com.onhandrecipes.mobile.data.model.RecipeDetail
import com.onhandrecipes.mobile.data.model.Step
import com.onhandrecipes.mobile.data.repo.FavoritesStore
import com.onhandrecipes.mobile.testing.MainDispatcherRule
import com.onhandrecipes.mobile.ui.favorites.MyFavoritesViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MyFavoritesRoomTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private class InMemoryFavoriteRecipeDao : FavoriteRecipeDao {
        private val rows = MutableStateFlow<Map<String, FavoriteRecipeEntity>>(emptyMap())

        override fun observeFavorites(): Flow<List<FavoriteRecipeEntity>> =
            rows.map { map -> map.values.sortedByDescending { it.favoritedAtMillis } }

        override fun observeIsFavorite(uniqueKey: String): Flow<Boolean> =
            rows.map { map -> map.containsKey(uniqueKey) }

        override suspend fun getFavorite(uniqueKey: String): FavoriteRecipeEntity? =
            rows.value[uniqueKey]

        override suspend fun upsertFavorite(entity: FavoriteRecipeEntity) {
            rows.value = rows.value + (entity.uniqueKey to entity)
        }

        override suspend fun insertAllIgnore(entities: List<FavoriteRecipeEntity>) {
            val next = rows.value.toMutableMap()
            entities.forEach { entity ->
                if (!next.containsKey(entity.uniqueKey)) {
                    next[entity.uniqueKey] = entity
                }
            }
            rows.value = next
        }

        override suspend fun deleteFavorite(uniqueKey: String) {
            rows.value = rows.value - uniqueKey
        }

        override suspend fun clearFavorites() {
            rows.value = emptyMap()
        }
    }

    private fun sampleDetail(id: String = "f1", slug: String = "shakshuka-f1", name: String = "SHAKSHUKA") =
        RecipeDetail(
            id = id,
            slug = slug,
            name = name,
            kicker = "Middle East · Breakfast",
            description = "Poached eggs in spiced tomato sauce.",
            imageUrl = "https://onhandrecipes.blog/media/recipes/$id",
            kcal = "380 kcal",
            ingredientCount = 2,
            stepCount = 1,
            ingredients = listOf(
                IngredientLine("eggs", "4", null),
                IngredientLine("tomatoes", "400 g", null),
            ),
            steps = listOf(Step("01", "SIMMER: Simmer tomatoes and poach eggs.")),
            sourceUrl = null,
        )

    @Test
    fun `FavoritesStore toggles recipes in Room DAO and emits via Flow`() =
        runTest(mainRule.dispatcher.scheduler) {
            val dao = InMemoryFavoriteRecipeDao()
            val store = FavoritesStore(dao = dao, ioDispatcher = mainRule.dispatcher)
            val recipe = FavoritesStore.SavedRecipe(
                id = "1",
                slug = "tiramisu-1",
                name = "TIRAMISU",
                imageUrl = "",
                type = "Cake",
                kind = "site",
                kicker = "Italy · Dessert",
            )

            store.toggle(recipe)
            advanceUntilIdle()

            assertTrue(store.isSaved("site", "tiramisu-1"))
            assertTrue(dao.observeIsFavorite("site:tiramisu-1").first())
            assertEquals(listOf("TIRAMISU"), store.favoritesFlow.first().map { it.name })

            store.toggle(recipe)
            advanceUntilIdle()

            assertFalse(store.isSaved("site", "tiramisu-1"))
            assertNull(dao.getFavorite("site:tiramisu-1"))
        }

    @Test
    fun `FavoritesStore toggleDetail persists offline RecipeDetail snapshot in Room`() =
        runTest(mainRule.dispatcher.scheduler) {
            val dao = InMemoryFavoriteRecipeDao()
            val store = FavoritesStore(dao = dao, ioDispatcher = mainRule.dispatcher)
            val detail = sampleDetail()

            store.toggleDetail(detail, "site")
            advanceUntilIdle()

            val stored = dao.getFavorite("site:${detail.slug}")
            assertNotNull(stored)
            assertEquals("SHAKSHUKA", stored?.toRecipeDetailOrNull()?.name)

            val restored = store.getCachedDetail("site", detail.slug)
            assertNotNull(restored)
            assertEquals(2, restored?.ingredients?.size)
        }

    @Test
    fun `MyFavoritesViewModel filters by query and type and sorts cleanly`() =
        runTest(mainRule.dispatcher.scheduler) {
            val dao = InMemoryFavoriteRecipeDao()
            dao.upsertFavorite(
                FavoriteRecipeEntity.fromSavedRecipe(
                    FavoritesStore.SavedRecipe("1", "ziti-1", "BAKED ZITI", "", "Food", "site", "Italy"),
                    favoritedAtMillis = 100L,
                ),
            )
            dao.upsertFavorite(
                FavoriteRecipeEntity.fromSavedRecipe(
                    FavoritesStore.SavedRecipe("2", "apple-tart-2", "APPLE TART", "", "Pastry", "site", "France"),
                    favoritedAtMillis = 200L,
                ),
            )
            dao.upsertFavorite(
                FavoriteRecipeEntity.fromSavedRecipe(
                    FavoritesStore.SavedRecipe("3", "matcha-3", "ICED MATCHA", "", "Drink", "site", "Japan"),
                    favoritedAtMillis = 300L,
                ),
            )

            val store = FavoritesStore(dao = dao, ioDispatcher = mainRule.dispatcher)
            val vm = MyFavoritesViewModel(store)
            backgroundScope.launch { vm.allFavorites.collect { } }
            backgroundScope.launch { vm.filteredFavorites.collect { } }
            advanceUntilIdle()

            // Default sort: RECENT (newest favoritedAtMillis first)
            assertEquals(
                listOf("ICED MATCHA", "APPLE TART", "BAKED ZITI"),
                vm.filteredFavorites.value.map { it.name },
            )

            // Sort A-Z
            vm.setSortOrder(MyFavoritesViewModel.SortOrder.NAME)
            advanceUntilIdle()
            assertEquals(
                listOf("APPLE TART", "BAKED ZITI", "ICED MATCHA"),
                vm.filteredFavorites.value.map { it.name },
            )

            // Filter by type
            vm.setType("Pastry")
            advanceUntilIdle()
            assertEquals(listOf("APPLE TART"), vm.filteredFavorites.value.map { it.name })

            // Tapping the active type clears it
            vm.setType("Pastry")
            advanceUntilIdle()
            assertEquals(3, vm.filteredFavorites.value.size)

            // Search by cuisine/kicker
            vm.setQuery("italy")
            advanceUntilIdle()
            assertEquals(listOf("BAKED ZITI"), vm.filteredFavorites.value.map { it.name })

            // Clear query & restore via Undo helper
            vm.setQuery("")
            advanceUntilIdle()
            val apple = vm.filteredFavorites.value.first { it.name == "APPLE TART" }
            vm.toggleFavorite(apple)
            advanceUntilIdle()
            assertEquals(2, vm.filteredFavorites.value.size)

            vm.restoreFavorite(apple)
            advanceUntilIdle()
            assertEquals(3, vm.filteredFavorites.value.size)
        }
}
