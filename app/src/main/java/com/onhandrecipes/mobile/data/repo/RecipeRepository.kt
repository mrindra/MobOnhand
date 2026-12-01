package com.onhandrecipes.mobile.data.repo

import com.onhandrecipes.mobile.data.local.CachedCatalogueEntity
import com.onhandrecipes.mobile.data.local.CachedRecipeEntity
import com.onhandrecipes.mobile.data.local.RecipeCacheDao
import com.onhandrecipes.mobile.data.model.ApiRecipe
import com.onhandrecipes.mobile.data.model.FoodHistory
import com.onhandrecipes.mobile.data.model.InsideIngredients
import com.onhandrecipes.mobile.data.model.PantryItem
import com.onhandrecipes.mobile.data.model.RecipeDetail
import com.onhandrecipes.mobile.data.model.RECIPE_TYPES
import com.onhandrecipes.mobile.data.model.RecipeSummary
import com.onhandrecipes.mobile.data.remote.OnHandConfig
import com.onhandrecipes.mobile.data.remote.OnHandHtmlParser
import com.onhandrecipes.mobile.data.remote.OnHandHttp
import com.onhandrecipes.mobile.data.remote.SearchApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Request

/**
 * Single place the UI talks to. Reads the public site over HTTPS, keeps an
 * in-memory cache for instant tab switches, and persists viewed recipes &
 * catalogue summaries in Room for offline browsing.
 */
open class RecipeRepository(
    private val searchApi: SearchApi = SearchApi(),
    private val cacheDao: RecipeCacheDao? = null,
) {

    private val catalogueMutex = Mutex()
    @Volatile private var catalogueCache: List<RecipeSummary>? = null

    private val detailCache = LinkedHashMap<String, RecipeDetail>()
    private val detailMutex = Mutex()
    private val apiCache = java.util.concurrent.ConcurrentHashMap<String, ApiRecipe>()

    /** Reactive stream of most recently viewed recipes stored locally in Room. */
    open val recentlyViewed: Flow<List<CachedRecipeEntity>> =
        cacheDao?.observeRecentlyViewed() ?: emptyFlow()

    /** The full recipe grid, cached in memory and backed by Room when offline. */
    open suspend fun catalogue(forceRefresh: Boolean = false): List<RecipeSummary> {
        catalogueCache?.takeIf { !forceRefresh }?.let { return it }
        return catalogueMutex.withLock {
            catalogueCache?.takeIf { !forceRefresh }?.let { return@withLock it }
            try {
                val html = fetchHtml(OnHandConfig.BASE_URL + "/recipes")
                val list = OnHandHtmlParser.parseCatalogue(html)
                if (list.isNotEmpty()) {
                    catalogueCache = list
                    cacheDao?.let { dao ->
                        val now = System.currentTimeMillis()
                        dao.upsertCatalogue(list.map { CachedCatalogueEntity.from(it, now) })
                    }
                }
                list
            } catch (networkError: Throwable) {
                val offlineList = cacheDao?.getCatalogue()?.map { it.toSummary() }.orEmpty()
                if (offlineList.isNotEmpty()) {
                    catalogueCache = offlineList
                    offlineList
                } else {
                    throw networkError
                }
            }
        }
    }

    /** Loads one site recipe over HTTPS, caches it in Room, and falls back to Room when offline. */
    open suspend fun detail(slug: String): RecipeDetail {
        detailMutex.withLock {
            detailCache[slug]?.let { cached ->
                cacheDao?.touchRecipeViewed(
                    CachedRecipeEntity.keyFor("site", slug),
                    System.currentTimeMillis(),
                )
                return cached
            }
        }
        return try {
            val html = fetchHtml(OnHandConfig.BASE_URL + "/recipe/" + slug)
            val detail = OnHandHtmlParser.parseDetail(html, slug)
            detailMutex.withLock {
                if (detailCache.size > 60) detailCache.clear()
                detailCache[slug] = detail
            }
            cacheDao?.upsertRecipe(CachedRecipeEntity.from("site", slug, detail))
            detail
        } catch (networkError: Throwable) {
            val offline = cacheDao?.let { dao ->
                dao.getRecipeByKey(CachedRecipeEntity.keyFor("site", slug))
                    ?: dao.getRecipeByRouteKey(slug)
            }
            if (offline != null) {
                cacheDao?.touchRecipeViewed(offline.cacheKey, System.currentTimeMillis())
                val restored = offline.toRecipeDetail()
                detailMutex.withLock { detailCache[slug] = restored }
                restored
            } else {
                throw networkError
            }
        }
    }

    open suspend fun recordViewed(kind: String, routeKey: String, detail: RecipeDetail) {
        cacheDao?.upsertRecipe(CachedRecipeEntity.from(kind, routeKey, detail))
    }

    open suspend fun cachedDetail(kind: String, routeKey: String): RecipeDetail? {
        val entity = cacheDao?.let { dao ->
            dao.getRecipeByKey(CachedRecipeEntity.keyFor(kind, routeKey))
                ?: dao.getRecipeByRouteKey(routeKey)
        } ?: return null
        cacheDao?.touchRecipeViewed(entity.cacheKey, System.currentTimeMillis())
        return entity.toRecipeDetail()
    }

    open suspend fun removeRecentlyViewed(cacheKey: String) {
        cacheDao?.deleteRecipe(cacheKey)
    }

    open suspend fun clearRecentlyViewed() {
        cacheDao?.clearRecentlyViewed()
    }

    /**
     * A type-agnostic search. The API requires a concrete type and rejects `"all"`
     * ("Choose Food, Cake, Pastry, or Drink."), so asking without a type filter means
     * asking [RECIPE_TYPES] times and merging — otherwise every drink, cake and pastry
     * is invisible from the search box unless the matching chip is selected first.
     *
     * Results are deduped by id. If every request fails, the first error is returned so
     * the caller can still show a sensible message.
     */
    open suspend fun searchEveryType(
        cuisine: String,
        pantry: List<PantryItem>,
        recipeName: String = "",
    ): SearchApi.Result {
        val outcomes = coroutineScope {
            RECIPE_TYPES.map { type ->
                async { search(type, cuisine, pantry, recipeName) }
            }.awaitAll()
        }
        val successes = outcomes.filterIsInstance<SearchApi.Result.Ok>()
        if (successes.isEmpty()) {
            return outcomes.firstOrNull() ?: SearchApi.Result.Failure("Search failed.")
        }
        return SearchApi.Result.Ok(successes.flatMap { it.recipes }.distinctBy { it.id })
    }

    open suspend fun search(
        type: String,
        cuisine: String,
        pantry: List<PantryItem>,
        recipeName: String = "",
    ): SearchApi.Result {
        val result = searchApi.search(type, cuisine, pantry, recipeName)
        if (result is SearchApi.Result.Ok) {
            result.recipes.forEach { apiCache[it.id] = it }
        }
        return result
    }

    /** Recipe from a search result, resolved by the API id the search returned. */
    fun apiRecipe(id: String): ApiRecipe? = apiCache[id]

    /* ---------------- per-recipe research documents ---------------- */

    private val docsJson = kotlinx.serialization.json.Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    /**
     * "Inside the ingredients" for one recipe
     * (`/media/recipes/<id>?field=inside_ingredients`). Null when the recipe has
     * no document (e.g. a TheMealDB result) or the payload cannot be parsed.
     */
    open suspend fun insideIngredients(recipeId: String): InsideIngredients? =
        fetchDocument(recipeId, "inside_ingredients")?.let { body ->
            runCatching {
                docsJson.decodeFromString(InsideIngredients.serializer(), body)
            }.getOrNull()
        }

    /** "Food history" for one recipe (`/media/recipes/<id>?field=food_history`). */
    open suspend fun foodHistory(recipeId: String): FoodHistory? =
        fetchDocument(recipeId, "food_history")?.let { body ->
            runCatching {
                docsJson.decodeFromString(FoodHistory.serializer(), body)
            }.getOrNull()
        }

    /**
     * The media endpoint serves **bare** recipe ids, but search results carry an
     * `internal-` prefixed one. `/media/recipes/internal-<id>` is a 404, so requesting a
     * document with the raw search id made it look like the recipe had no research —
     * the screen then claimed it "comes from a provider". Site recipes parse a bare id
     * out of the image URL, which is why only the search path was affected.
     */
    internal fun mediaIdOf(recipeId: String): String = recipeId.removePrefix("internal-")

    private suspend fun fetchDocument(recipeId: String, field: String): String? =
        withContext(Dispatchers.IO) {
            if (recipeId.isBlank()) return@withContext null
            val url = "${OnHandConfig.BASE_URL}/media/recipes/${mediaIdOf(recipeId)}?field=$field"
            runCatching {
                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "application/json")
                    .build()
                OnHandHttp.client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) null else response.body.string()
                }
            }.getOrNull()
        }

    /**
     * Deterministic random sample: the same [seed] always yields the same selection,
     * which is what keeps "Recipe of the day" stable for a whole day while the user
     * can still re-roll it (see `DiscoverViewModel.shuffle`).
     */
    fun sample(items: List<RecipeSummary>, count: Int, seed: Long): List<RecipeSummary> =
        if (items.size <= count) items else items.shuffled(java.util.Random(seed)).take(count)

    /**
     * Parses a free-form search bar string (e.g. `"chicken, garlic, lemon"` or
     * `"egg tomato"`) into [PantryItem] entries for `POST /api/recipes`.
     */
    fun parseIngredientTerms(rawQuery: String): List<PantryItem> {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return emptyList()
        val hasExplicitSeparator = trimmed.contains(',') || trimmed.contains(';') || trimmed.contains('\n')
        val tokens = if (hasExplicitSeparator) {
            trimmed.split(Regex("[,;\\n]+"))
        } else {
            trimmed.split(Regex("\\s+"))
        }
        return tokens
            .map { it.trim().trim(',', ';', '.') }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .take(10)
            .map { PantryItem(name = it) }
    }

    /**
     * Ranked **name** search over the catalogue: an exact name prefix ranks first,
     * then a name substring, then a cuisine or description match, then multi-word
     * keyword matches across fields. Used by the finder's "Recipe name" mode.
     */
    fun searchByName(all: List<RecipeSummary>, query: String, limit: Int = 40): List<RecipeSummary> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        val tokens = q.split(Regex("[,;\\s]+")).filter { it.isNotBlank() }
        fun rank(item: RecipeSummary): Int {
            val name = item.name.lowercase()
            val cuisine = item.cuisineLine.lowercase()
            val desc = item.description.lowercase()
            return when {
                name.startsWith(q) -> 0
                name.contains(q) -> 1
                cuisine.contains(q) -> 2
                desc.contains(q) -> 3
                tokens.size > 1 && tokens.all { t ->
                    name.contains(t) || cuisine.contains(t) || desc.contains(t)
                } -> 4
                else -> 5 // not a match
            }
        }
        return all
            .map { it to rank(it) }
            .filter { it.second < 5 }
            .sortedWith(compareBy({ it.second }, { it.first.name }))
            .map { it.first }
            .take(limit)
    }

    /** Offline-friendly keyword/type filter over the cached catalogue. */
    fun filterCatalogue(all: List<RecipeSummary>, query: String, type: String?): List<RecipeSummary> {
        val q = query.trim().lowercase()
        val tokens = q.split(Regex("[,;\\s]+")).filter { it.isNotBlank() }
        return all.filter { item ->
            val typeOk = type == null || item.type.equals(type, ignoreCase = true)
            if (!typeOk) return@filter false
            if (q.isBlank()) return@filter true
            val haystack = (item.name + " " + item.description + " " + item.cuisineLine).lowercase()
            haystack.contains(q) || (tokens.size > 1 && tokens.all { haystack.contains(it) })
        }
    }

    private suspend fun fetchHtml(url: String): String = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(url).header("Accept", "text/html").build()
        OnHandHttp.client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw java.io.IOException("HTTP ${response.code} for $url")
            }
            val html = response.body.string()
            if (html.isBlank()) throw java.io.IOException("Empty response for $url")
            html
        }
    }
}
