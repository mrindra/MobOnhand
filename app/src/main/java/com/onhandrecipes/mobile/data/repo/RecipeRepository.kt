package com.onhandrecipes.mobile.data.repo

import com.onhandrecipes.mobile.data.model.ApiRecipe
import com.onhandrecipes.mobile.data.model.FoodHistory
import com.onhandrecipes.mobile.data.model.IngredientLine
import com.onhandrecipes.mobile.data.model.InsideIngredients
import com.onhandrecipes.mobile.data.model.PantryItem
import com.onhandrecipes.mobile.data.model.RecipeDetail
import com.onhandrecipes.mobile.data.model.RecipeSummary
import com.onhandrecipes.mobile.data.model.Step
import com.onhandrecipes.mobile.data.remote.OnHandConfig
import com.onhandrecipes.mobile.data.remote.OnHandHtmlParser
import com.onhandrecipes.mobile.data.remote.OnHandHttp
import com.onhandrecipes.mobile.data.remote.SearchApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Request

/**
 * Single place the UI talks to. Reads the public site over HTTPS and keeps a
 * short-lived in-memory cache so tab switches are instant and offline-friendly.
 */
open class RecipeRepository(
    private val searchApi: SearchApi = SearchApi(),
) {

    private val catalogueMutex = Mutex()
    @Volatile private var catalogueCache: List<RecipeSummary>? = null

    private val detailCache = LinkedHashMap<String, RecipeDetail>()
    private val detailMutex = Mutex()
    private val apiCache = java.util.concurrent.ConcurrentHashMap<String, ApiRecipe>()

    /** The full recipe grid, cached after the first successful load. */
    open suspend fun catalogue(forceRefresh: Boolean = false): List<RecipeSummary> {
        catalogueCache?.takeIf { !forceRefresh }?.let { return it }
        return catalogueMutex.withLock {
            catalogueCache?.takeIf { !forceRefresh }?.let { return@withLock it }
            val html = fetchHtml(OnHandConfig.BASE_URL + "/recipes")
            val list = OnHandHtmlParser.parseCatalogue(html)
            if (list.isNotEmpty()) catalogueCache = list
            list
        }
    }

    open suspend fun detail(slug: String): RecipeDetail {
        detailMutex.withLock {
            detailCache[slug]?.let { return it }
        }
        val html = fetchHtml(OnHandConfig.BASE_URL + "/recipe/" + slug)
        val detail = OnHandHtmlParser.parseDetail(html, slug)
        detailMutex.withLock {
            if (detailCache.size > 60) detailCache.clear()
            detailCache[slug] = detail
        }
        return detail
    }

    open suspend fun search(type: String, cuisine: String, pantry: List<PantryItem>): SearchApi.Result {
        val result = searchApi.search(type, cuisine, pantry)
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

    private suspend fun fetchDocument(recipeId: String, field: String): String? =
        withContext(Dispatchers.IO) {
            if (recipeId.isBlank()) return@withContext null
            val url = "${OnHandConfig.BASE_URL}/media/recipes/$recipeId?field=$field"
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
     * Ranked **name** search over the catalogue: an exact name prefix ranks first,
     * then a name substring, then a cuisine or description match. Used by the
     * finder's "Recipe name" mode.
     */
    fun searchByName(all: List<RecipeSummary>, query: String, limit: Int = 40): List<RecipeSummary> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        fun rank(item: RecipeSummary): Int {
            val name = item.name.lowercase()
            return when {
                name.startsWith(q) -> 0
                name.contains(q) -> 1
                item.cuisineLine.lowercase().contains(q) -> 2
                item.description.lowercase().contains(q) -> 3
                else -> 4 // not a match
            }
        }
        return all
            .map { it to rank(it) }
            .filter { it.second < 4 }
            .sortedWith(compareBy({ it.second }, { it.first.name }))
            .map { it.first }
            .take(limit)
    }

    /** Offline-friendly filter over the cached catalogue (used when search is down). */
    fun filterCatalogue(all: List<RecipeSummary>, query: String, type: String?): List<RecipeSummary> {
        val q = query.trim().lowercase()
        return all.filter { item ->
            (type == null || item.type.equals(type, ignoreCase = true)) &&
                (q.isBlank() || item.name.lowercase().contains(q) ||
                    item.description.lowercase().contains(q) ||
                    item.cuisineLine.lowercase().contains(q))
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
