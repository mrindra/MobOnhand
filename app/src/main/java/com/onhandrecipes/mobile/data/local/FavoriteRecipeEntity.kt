package com.onhandrecipes.mobile.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.onhandrecipes.mobile.data.model.RecipeDetail
import com.onhandrecipes.mobile.data.repo.FavoritesStore
import kotlinx.serialization.json.Json

private val favoriteJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }

/**
 * Room entity representing a user-bookmarked recipe in the "My Favorites" collection.
 * Includes an optional serialized [RecipeDetail] snapshot for guaranteed offline viewing.
 */
@Entity(tableName = "favorite_recipes")
data class FavoriteRecipeEntity(
    @PrimaryKey val uniqueKey: String,
    val id: String,
    val slug: String,
    val name: String,
    val imageUrl: String,
    val type: String,
    val kind: String,
    val kicker: String,
    val cachedDetailJson: String,
    val favoritedAtMillis: Long,
) {
    fun toSavedRecipe(): FavoritesStore.SavedRecipe = FavoritesStore.SavedRecipe(
        id = id,
        slug = slug,
        name = name,
        imageUrl = imageUrl,
        type = type,
        kind = kind,
        kicker = kicker,
        cachedDetailJson = cachedDetailJson,
        favoritedAtMillis = favoritedAtMillis,
    )

    fun toRecipeDetailOrNull(): RecipeDetail? {
        if (cachedDetailJson.isBlank()) return null
        return runCatching {
            favoriteJson.decodeFromString(RecipeDetail.serializer(), cachedDetailJson)
        }.getOrNull()
    }

    companion object {
        fun fromSavedRecipe(
            item: FavoritesStore.SavedRecipe,
            favoritedAtMillis: Long = item.favoritedAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
        ): FavoriteRecipeEntity = FavoriteRecipeEntity(
            uniqueKey = item.uniqueKey,
            id = item.id,
            slug = item.slug,
            name = item.name,
            imageUrl = item.imageUrl,
            type = item.type,
            kind = item.kind.ifBlank { "site" },
            kicker = item.kicker,
            cachedDetailJson = item.cachedDetailJson,
            favoritedAtMillis = favoritedAtMillis,
        )
    }
}
