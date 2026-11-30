package com.onhandrecipes.mobile.data.repo

import com.onhandrecipes.mobile.data.model.ApiRecipe
import com.onhandrecipes.mobile.data.model.IngredientLine
import com.onhandrecipes.mobile.data.model.RecipeDetail
import com.onhandrecipes.mobile.data.model.Step

/**
 * Search results come back as JSON from `POST /api/recipes`; the detail screen
 * speaks [RecipeDetail]. This adapts one to the other so a tapped search result
 * opens the same UI as a recipe from the catalogue.
 */
fun ApiRecipe.toDetail(): RecipeDetail {
    val stepTexts = instructions
        .split(Regex("\\r?\\n"))
        .map { it.trim() }
        .filter { it.isNotEmpty() }

    val steps = stepTexts.mapIndexed { index, text ->
        Step(number = "%02d".format(index + 1), text = text)
    }

    val totalKcal = ingredients.mapNotNull { it.calorie?.toDoubleOrNull() }.sum().toInt()

    return RecipeDetail(
        id = id,
        slug = "",
        name = name.ifBlank { "Recipe" },
        kicker = listOf(cuisine, category)
            .filter { it.isNotBlank() }
            .joinToString(" · "),
        description = "",
        imageUrl = absoluteImage,
        kcal = if (totalKcal > 0) totalKcal.toString() else "",
        ingredientCount = ingredients.size,
        stepCount = steps.size,
        ingredients = ingredients.map {
            IngredientLine(
                name = it.name,
                measure = it.measure,
                kcal = it.calorie?.takeIf { c -> c.isNotBlank() }?.let { c -> "$c kcal" },
            )
        },
        steps = steps,
        sourceUrl = source.takeIf { it.isNotBlank() },
    )
}
