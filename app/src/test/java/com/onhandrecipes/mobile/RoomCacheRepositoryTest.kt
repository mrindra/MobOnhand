package com.onhandrecipes.mobile

import com.onhandrecipes.mobile.data.local.CachedCatalogueEntity
import com.onhandrecipes.mobile.data.local.CachedRecipeEntity
import com.onhandrecipes.mobile.data.local.RecipeCacheDao
import com.onhandrecipes.mobile.data.model.IngredientLine
import com.onhandrecipes.mobile.data.model.RecipeDetail
import com.onhandrecipes.mobile.data.model.RecipeSummary
import com.onhandrecipes.mobile.data.model.Step
import com.onhandrecipes.mobile.data.repo.RecipeRepository
import com.onhandrecipes.mobile.testing.MainDispatcherRule
import com.onhandrecipes.mobile.ui.detail.DetailViewModel
import com.onhandrecipes.mobile.ui.discover.DiscoverViewModel
import com.onhandrecipes.mobile.ui.saved.SavedViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class RoomCacheRepositoryTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private class InMemoryRecipeCacheDao : RecipeCacheDao {
        private val recipes = MutableStateFlow<Map<String, CachedRecipeEntity>>(emptyMap())
        private val catalogue = MutableStateFlow<List<CachedCatalogueEntity>>(emptyList())

        override fun observeRecentlyViewed(limit: Int): Flow<List<CachedRecipeEntity>> =
            recipes.map { map ->
                map.values.sortedByDescending { it.lastViewedAtMillis }.take(limit)
            }

        override suspend fun getRecipeByKey(cacheKey: String): CachedRecipeEntity? =
            recipes.value[cacheKey]

        override suspend fun getRecipeByRouteKey(routeKey: String): CachedRecipeEntity? =
            recipes.value.values.firstOrNull { it.routeKey == routeKey }

        override suspend fun upsertRecipe(entity: CachedRecipeEntity) {
            recipes.value = recipes.value + (entity.cacheKey to entity)
        }

        override suspend fun touchRecipeViewed(cacheKey: String, timestamp: Long) {
            val existing = recipes.value[cacheKey] ?: return
            recipes.value = recipes.value + (cacheKey to existing.copy(lastViewedAtMillis = timestamp))
        }

        override suspend fun deleteRecipe(cacheKey: String) {
            recipes.value = recipes.value - cacheKey
        }

        override suspend fun clearRecentlyViewed() {
            recipes.value = emptyMap()
        }

        override suspend fun getCatalogue(): List<CachedCatalogueEntity> = catalogue.value

        override suspend fun upsertCatalogue(items: List<CachedCatalogueEntity>) {
            val merged = LinkedHashMap<String, CachedCatalogueEntity>()
            catalogue.value.forEach { merged[it.slug] = it }
            items.forEach { merged[it.slug] = it }
            catalogue.value = merged.values.toList()
        }

        override suspend fun clearCatalogue() {
            catalogue.value = emptyList()
        }
    }

    private fun sampleDetail(id: String = "r1", slug: String = "pasta-r1", name: String = "GARLIC PASTA") =
        RecipeDetail(
            id = id,
            slug = slug,
            name = name,
            kicker = "Italy · Main dish",
            description = "Simple garlic olive oil pasta.",
            imageUrl = "https://onhandrecipes.blog/media/recipes/$id",
            kcal = "520 kcal",
            ingredientCount = 2,
            stepCount = 2,
            ingredients = listOf(
                IngredientLine("spaghetti", "200 g", "300 kcal"),
                IngredientLine("garlic", "4 cloves", null),
            ),
            steps = listOf(
                Step("01", "BOIL: Cook spaghetti until al dente."),
                Step("02", "TOSS: Warm sliced garlic in olive oil and toss."),
            ),
            sourceUrl = "https://onhandrecipes.blog/recipe/$slug",
        )

    @Test
    fun `CachedRecipeEntity round-trips RecipeDetail cleanly`() {
        val original = sampleDetail()
        val entity = CachedRecipeEntity.from(
            kind = "site",
            routeKey = original.slug,
            detail = original,
            viewedAtMillis = 12345L,
        )
        val restored = entity.toRecipeDetail()

        assertEquals(original.id, restored.id)
        assertEquals(original.slug, restored.slug)
        assertEquals(original.name, restored.name)
        assertEquals(original.kicker, restored.kicker)
        assertEquals(original.kcal, restored.kcal)
        assertEquals(original.ingredients, restored.ingredients)
        assertEquals(original.steps, restored.steps)
        assertEquals(12345L, entity.lastViewedAtMillis)
    }

    @Test
    fun `offline RecipeRepository detail falls back to Room cache when network fails`() =
        runTest(mainRule.dispatcher.scheduler) {
            val dao = InMemoryRecipeCacheDao()
            val detail = sampleDetail()
            dao.upsertRecipe(CachedRecipeEntity.from("site", detail.slug, detail, viewedAtMillis = 100L))

            val offlineRepo = object : RecipeRepository(cacheDao = dao) {
                override suspend fun detail(slug: String): RecipeDetail {
                    return cachedDetail("site", slug) ?: throw IOException("Offline")
                }
            }

            val loaded = offlineRepo.detail(detail.slug)
            assertEquals(detail.name, loaded.name)
            assertEquals(2, loaded.ingredients.size)
            val updated = dao.getRecipeByKey("site:${detail.slug}")
            assertNotNull(updated)
            assertTrue((updated?.lastViewedAtMillis ?: 0L) >= 100L)
        }

    @Test
    fun `RecipeRepository recordViewed and cachedDetail support api recipes offline`() =
        runTest(mainRule.dispatcher.scheduler) {
            val dao = InMemoryRecipeCacheDao()
            val repo = RecipeRepository(cacheDao = dao)
            val apiDetail = sampleDetail(id = "api-42", slug = "", name = "LEMON CHICKEN").copy(slug = "")

            repo.recordViewed("api", "api-42", apiDetail)
            val recent = repo.recentlyViewed.first()
            assertEquals(1, recent.size)
            assertEquals("api:api-42", recent.first().cacheKey)

            val restored = repo.cachedDetail("api", "api-42")
            assertNotNull(restored)
            assertEquals("LEMON CHICKEN", restored?.name)
            assertEquals("", restored?.slug)
        }

    @Test
    fun `DetailViewModel falls back to Room cache when offline for api recipe`() =
        runTest(mainRule.dispatcher.scheduler) {
            val dao = InMemoryRecipeCacheDao()
            val apiDetail = sampleDetail(id = "api-77", slug = "", name = "CRISPY TOFU")
            dao.upsertRecipe(CachedRecipeEntity.from("api", "api-77", apiDetail, viewedAtMillis = 500L))

            val offlineRepo = object : RecipeRepository(cacheDao = dao) {
                override suspend fun detail(slug: String): RecipeDetail {
                    throw IOException("No internet")
                }
            }

            val vm = DetailViewModel(offlineRepo, kind = "api", key = "api-77")
            advanceUntilIdle()

            val state = vm.state.value
            assertTrue("Expected Ready from Room cache, got $state", state is DetailViewModel.UiState.Ready)
            assertEquals("CRISPY TOFU", (state as DetailViewModel.UiState.Ready).detail.name)
        }

    @Test
    fun `SavedViewModel observes recentlyViewed and supports remove and clear`() =
        runTest(mainRule.dispatcher.scheduler) {
            val dao = InMemoryRecipeCacheDao()
            val repo = RecipeRepository(cacheDao = dao)
            val older = CachedRecipeEntity.from("site", "slug-old", sampleDetail("1", "slug-old", "OLD"), 100L)
            val newer = CachedRecipeEntity.from("site", "slug-new", sampleDetail("2", "slug-new", "NEW"), 200L)
            dao.upsertRecipe(older)
            dao.upsertRecipe(newer)

            val vm = SavedViewModel(favorites = null, repository = repo)
            backgroundScope.launch { vm.recentlyViewed.collect { } }
            advanceUntilIdle()

            assertEquals(listOf("NEW", "OLD"), vm.recentlyViewed.value.map { it.name })

            vm.removeRecent(older.cacheKey)
            advanceUntilIdle()
            assertEquals(listOf("NEW"), vm.recentlyViewed.value.map { it.name })

            vm.clearRecent()
            advanceUntilIdle()
            assertTrue(vm.recentlyViewed.value.isEmpty())
            assertNull(dao.getRecipeByKey(newer.cacheKey))
        }

    @Test
    fun `DiscoverViewModel exposes Room recentlyViewed stream`() =
        runTest(mainRule.dispatcher.scheduler) {
            val dao = InMemoryRecipeCacheDao()
            val summary = RecipeSummary("1", "slug-1", "SHAKSHUKA", "Food", "Middle East", "Eggs", "")
            dao.upsertCatalogue(listOf(CachedCatalogueEntity.from(summary, 50L)))
            dao.upsertRecipe(CachedRecipeEntity.from("site", "slug-1", sampleDetail("1", "slug-1", "SHAKSHUKA"), 300L))

            val offlineRepo = object : RecipeRepository(cacheDao = dao) {
                override suspend fun catalogue(forceRefresh: Boolean): List<RecipeSummary> {
                    return dao.getCatalogue().map { it.toSummary() }
                }
            }

            val vm = DiscoverViewModel(offlineRepo)
            backgroundScope.launch { vm.recentlyViewed.collect { } }
            advanceUntilIdle()

            assertTrue(vm.state.value is DiscoverViewModel.UiState.Ready)
            assertEquals(listOf("SHAKSHUKA"), vm.recentlyViewed.value.map { it.name })
        }
}
