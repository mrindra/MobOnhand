package com.onhandrecipes.mobile.data.repo

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.onhandrecipes.mobile.data.local.FavoriteRecipeDao
import com.onhandrecipes.mobile.data.local.FavoriteRecipeEntity
import com.onhandrecipes.mobile.data.local.OnHandDatabase
import com.onhandrecipes.mobile.data.model.RecipeDetail
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import org.json.JSONArray

/**
 * Repository for bookmarked recipes in the **"My Favorites"** collection,
 * persisted in the Room database (`favorite_recipes` table) with an optional
 * serialized [RecipeDetail] snapshot so favorites open reliably even offline.
 */
class FavoritesStore(
    private val dao: FavoriteRecipeDao,
    private val legacyPrefs: SharedPreferences? = null,
    ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {

    constructor(
        context: Context,
        dao: FavoriteRecipeDao = OnHandDatabase.getInstance(context).favoriteRecipeDao(),
    ) : this(
        dao = dao,
        legacyPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
    )

    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val writeMutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val _items = MutableStateFlow<List<SavedRecipe>>(emptyList())
    val items: StateFlow<List<SavedRecipe>> = _items.asStateFlow()

    /** Direct reactive Room [Flow] of bookmarked recipes ordered newest first. */
    val favoritesFlow: Flow<List<SavedRecipe>> =
        dao.observeFavorites().map { rows -> rows.map { it.toSavedRecipe() } }

    data class SavedRecipe(
        val id: String,
        val slug: String,
        val name: String,
        val imageUrl: String,
        val type: String,
        val kind: String = "site",
        val kicker: String = "",
        val cachedDetailJson: String = "",
        val favoritedAtMillis: Long = 0L,
    ) {
        val uniqueKey: String
            get() = if (kind == "api" || slug.isBlank()) "api:${id.ifBlank { name }}" else "site:$slug"

        val routeKey: String
            get() = if (kind == "api" || slug.isBlank()) id else slug

        val routeKind: String
            get() = if (kind == "api" || slug.isBlank()) "api" else "site"

        val hasOfflineSnapshot: Boolean
            get() = cachedDetailJson.isNotBlank()
    }

    init {
        scope.launch {
            migrateLegacyPrefsIfNeeded()
            dao.observeFavorites().collect { rows ->
                _items.value = rows.map { it.toSavedRecipe() }
            }
        }
    }

    fun toggle(item: SavedRecipe) {
        val now = System.currentTimeMillis()
        val current = _items.value
        val existing = current.firstOrNull { it.uniqueKey == item.uniqueKey }
        val next = if (existing != null) {
            current.filterNot { it.uniqueKey == item.uniqueKey }
        } else {
            val stamped = item.copy(favoritedAtMillis = now)
            listOf(stamped) + current
        }
        _items.value = next

        scope.launch {
            writeMutex.withLock {
                val inDb = dao.getFavorite(item.uniqueKey)
                if (inDb != null) {
                    dao.deleteFavorite(item.uniqueKey)
                } else {
                    dao.upsertFavorite(FavoriteRecipeEntity.fromSavedRecipe(item, now))
                }
            }
        }
    }

    fun addOrRestore(item: SavedRecipe) {
        val stamp = item.favoritedAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
        val stamped = item.copy(favoritedAtMillis = stamp)
        val current = _items.value.filterNot { it.uniqueKey == stamped.uniqueKey }
        _items.value = listOf(stamped) + current

        scope.launch {
            writeMutex.withLock {
                dao.upsertFavorite(FavoriteRecipeEntity.fromSavedRecipe(stamped, stamp))
            }
        }
    }

    fun removeByKey(uniqueKey: String) {
        _items.value = _items.value.filterNot { it.uniqueKey == uniqueKey }
        scope.launch {
            writeMutex.withLock {
                dao.deleteFavorite(uniqueKey)
            }
        }
    }

    fun clearAll() {
        _items.value = emptyList()
        scope.launch {
            writeMutex.withLock {
                dao.clearFavorites()
            }
        }
    }

    fun toggleDetail(detail: RecipeDetail, kind: String) {
        val serialized = runCatching { json.encodeToString(RecipeDetail.serializer(), detail) }.getOrDefault("")
        toggle(
            SavedRecipe(
                id = detail.id,
                slug = detail.slug,
                name = detail.name,
                imageUrl = detail.imageUrl,
                type = "",
                kind = kind,
                kicker = detail.kicker,
                cachedDetailJson = serialized,
            ),
        )
    }

    fun isSaved(slug: String): Boolean = _items.value.any { it.slug == slug || it.id == slug }

    fun isSaved(kind: String, key: String): Boolean =
        _items.value.any { it.routeKind == kind && it.routeKey == key }

    fun getCachedDetail(kind: String, key: String): RecipeDetail? {
        val saved = _items.value.firstOrNull {
            (it.routeKind == kind && it.routeKey == key) || it.slug == key || it.id == key
        } ?: return null
        if (saved.cachedDetailJson.isBlank()) return null
        return runCatching {
            json.decodeFromString(RecipeDetail.serializer(), saved.cachedDetailJson)
        }.getOrNull()
    }

    private suspend fun migrateLegacyPrefsIfNeeded() {
        val prefs = legacyPrefs ?: return
        if (prefs.getBoolean(MIGRATED_KEY, false)) return
        val legacyItems = loadLegacyPrefs(prefs)
        if (legacyItems.isNotEmpty()) {
            val baseTime = System.currentTimeMillis()
            val entities = legacyItems.mapIndexed { idx, item ->
                // Preserve original newest-first order
                FavoriteRecipeEntity.fromSavedRecipe(item, baseTime - idx)
            }
            writeMutex.withLock {
                dao.insertAllIgnore(entities)
            }
        }
        prefs.edit { putBoolean(MIGRATED_KEY, true) }
    }

    private fun loadLegacyPrefs(prefs: SharedPreferences): List<SavedRecipe> = runCatching {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i)
                add(
                    SavedRecipe(
                        id = o.optString("id"),
                        slug = o.optString("slug"),
                        name = o.optString("name"),
                        imageUrl = o.optString("imageUrl"),
                        type = o.optString("type"),
                        kind = o.optString("kind", "site").ifBlank { "site" },
                        kicker = o.optString("kicker"),
                        cachedDetailJson = o.optString("cachedDetailJson"),
                    ),
                )
            }
        }
    }.getOrDefault(emptyList())

    private companion object {
        const val PREFS_NAME = "onhand_favorites"
        const val KEY = "items_json"
        const val MIGRATED_KEY = "migrated_to_room_v1"
    }
}
