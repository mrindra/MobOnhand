package com.onhandrecipes.mobile.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.onhandrecipes.mobile.data.model.IngredientLine
import com.onhandrecipes.mobile.data.model.RecipeDetail
import com.onhandrecipes.mobile.data.model.RecipeSummary
import com.onhandrecipes.mobile.data.model.Step
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

private val cacheJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }

/**
 * Persisted full recipe details cached on-device in Room so recently viewed
 * recipes remain browsable offline.
 */
@Entity(tableName = "cached_recipes")
data class CachedRecipeEntity(
    @PrimaryKey val cacheKey: String,
    val kind: String,
    val routeKey: String,
    val recipeId: String,
    val name: String,
    val kicker: String,
    val description: String,
    val imageUrl: String,
    val kcal: String,
    val ingredientCount: Int,
    val stepCount: Int,
    val ingredientsJson: String,
    val stepsJson: String,
    val sourceUrl: String?,
    val lastViewedAtMillis: Long,
    val cachedAtMillis: Long,
) {
    fun toRecipeDetail(): RecipeDetail {
        val ingredients = runCatching {
            cacheJson.decodeFromString(ListSerializer(IngredientLine.serializer()), ingredientsJson)
        }.getOrDefault(emptyList())
        val steps = runCatching {
            cacheJson.decodeFromString(ListSerializer(Step.serializer()), stepsJson)
        }.getOrDefault(emptyList())
        return RecipeDetail(
            id = recipeId,
            slug = if (kind == "site") routeKey else "",
            name = name,
            kicker = kicker,
            description = description,
            imageUrl = imageUrl,
            kcal = kcal,
            ingredientCount = ingredientCount,
            stepCount = stepCount,
            ingredients = ingredients,
            steps = steps,
            sourceUrl = sourceUrl,
        )
    }

    companion object {
        fun keyFor(kind: String, routeKey: String): String = "$kind:$routeKey"

        fun from(
            kind: String,
            routeKey: String,
            detail: RecipeDetail,
            viewedAtMillis: Long = System.currentTimeMillis(),
        ): CachedRecipeEntity = CachedRecipeEntity(
            cacheKey = keyFor(kind, routeKey),
            kind = kind,
            routeKey = routeKey,
            recipeId = detail.id,
            name = detail.name,
            kicker = detail.kicker,
            description = detail.description,
            imageUrl = detail.imageUrl,
            kcal = detail.kcal,
            ingredientCount = detail.ingredientCount,
            stepCount = detail.stepCount,
            ingredientsJson = cacheJson.encodeToString(
                ListSerializer(IngredientLine.serializer()),
                detail.ingredients,
            ),
            stepsJson = cacheJson.encodeToString(
                ListSerializer(Step.serializer()),
                detail.steps,
            ),
            sourceUrl = detail.sourceUrl,
            lastViewedAtMillis = viewedAtMillis,
            cachedAtMillis = viewedAtMillis,
        )
    }
}

/**
 * Persisted catalogue summary cards cached in Room so Discover and keyword
 * search can browse previously loaded recipes offline.
 */
@Entity(tableName = "cached_catalogue")
data class CachedCatalogueEntity(
    @PrimaryKey val slug: String,
    val id: String,
    val name: String,
    val type: String,
    val cuisineLine: String,
    val description: String,
    val imageUrl: String,
    val updatedAtMillis: Long,
) {
    fun toSummary(): RecipeSummary = RecipeSummary(
        id = id,
        slug = slug,
        name = name,
        type = type,
        cuisineLine = cuisineLine,
        description = description,
        imageUrl = imageUrl,
    )

    companion object {
        fun from(summary: RecipeSummary, now: Long = System.currentTimeMillis()): CachedCatalogueEntity =
            CachedCatalogueEntity(
                slug = summary.slug,
                id = summary.id,
                name = summary.name,
                type = summary.type,
                cuisineLine = summary.cuisineLine,
                description = summary.description,
                imageUrl = summary.imageUrl,
                updatedAtMillis = now,
            )
    }
}
