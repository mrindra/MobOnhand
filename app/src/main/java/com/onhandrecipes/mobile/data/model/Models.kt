package com.onhandrecipes.mobile.data.model

import kotlinx.serialization.Serializable
import com.onhandrecipes.mobile.data.remote.OnHandConfig

/* ------------------------------------------------------------------ *
 *  Search API  (POST https://onhandrecipes.blog/api/recipes)
 * ------------------------------------------------------------------ */

@Serializable
data class ApiIngredient(
    val name: String = "",
    val measure: String = "",
    val calorie: String? = null,
)

@Serializable
data class ApiRecipe(
    val id: String = "",
    val name: String = "",
    val image: String = "",
    val cuisine: String = "",
    val country: String = "",
    val category: String = "",
    val mood: String = "",
    val ingredients: List<ApiIngredient> = emptyList(),
    val instructions: String = "",
    val source: String = "",
    val video: String = "",
    val provider: String = "",
    val insideIngredients: String = "",
    val foodHistory: String = "",
) {
    /**
     * The API returns a site-relative path (`/media/recipes/<id>?v=...`), which Coil
     * cannot resolve — it needs an absolute URL. Normalise once here so no consumer
     * has to remember to do it.
     */
    val absoluteImage: String get() = OnHandConfig.absolute(image)
}

@Serializable
data class SearchResponse(
    val recipes: List<ApiRecipe> = emptyList(),
    val requestId: String? = null,
    val searched: Boolean = false,
)

/* ------------------------------------------------------------------ *
 *  Catalogue + detail (parsed from the public site)
 * ------------------------------------------------------------------ */

data class RecipeSummary(
    val id: String,
    val slug: String,
    val name: String,
    val type: String,
    val cuisineLine: String,
    val description: String,
    val imageUrl: String,
)

@Serializable
data class IngredientLine(
    val name: String,
    val measure: String,
    val kcal: String?,
)

@Serializable
data class Step(
    val number: String,
    val text: String,
)

@Serializable
data class RecipeDetail(
    val id: String,
    val slug: String,
    val name: String,
    val kicker: String,
    val description: String,
    val imageUrl: String,
    val kcal: String,
    val ingredientCount: Int,
    val stepCount: Int,
    val ingredients: List<IngredientLine>,
    val steps: List<Step>,
    val sourceUrl: String?,
)

/** A pantry line the user adds to the finder. */
data class PantryItem(
    val name: String,
    val quantity: String = "",
    val unit: String = "",
)

val RECIPE_TYPES = listOf("food", "cake", "pastry", "drink")

/** Sensible cuisine presets (the API accepts any area name, or "all"). */
val CUISINE_PRESETS = listOf(
    "all", "Italian", "Mexican", "French", "Indian", "Thai", "Japanese",
    "Chinese", "Greek", "Spanish", "American", "British", "Turkish", "Moroccan",
)
