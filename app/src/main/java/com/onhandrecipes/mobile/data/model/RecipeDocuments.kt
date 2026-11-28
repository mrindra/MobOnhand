package com.onhandrecipes.mobile.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/* ------------------------------------------------------------------ *
 *  "Inside the ingredients" document
 *  GET /media/recipes/<id>?field=inside_ingredients
 * ------------------------------------------------------------------ */

@Serializable
data class InsideIngredients(
    val title: String = "",
    val intro: String = "",
    val ingredients: List<InsideIngredient> = emptyList(),
    val notes: List<String> = emptyList(),
    @SerialName("mood_match") val moodMatch: MoodMatch? = null,
    val sources: List<String> = emptyList(),
)

@Serializable
data class InsideIngredient(
    val name: String = "",
    @SerialName("what_it_is") val whatItIs: String = "",
    val calories: String = "",
    @SerialName("good_for") val goodFor: String = "",
    @SerialName("bad_for") val badFor: String = "",
    val mood: String = "",
)

@Serializable
data class MoodMatch(
    @SerialName("when_to_make") val whenToMake: List<String> = emptyList(),
)

/* ------------------------------------------------------------------ *
 *  "Food history" document
 *  GET /media/recipes/<id>?field=food_history
 * ------------------------------------------------------------------ */

@Serializable
data class FoodHistory(
    val title: String = "",
    val origin: HistoryOrigin? = null,
    @SerialName("history_timeline") val timeline: List<HistoryEntry> = emptyList(),
    @SerialName("family_sections") val familySections: List<HistoryEntry> = emptyList(),
    @SerialName("country_variants") val countryVariants: List<HistoryEntry> = emptyList(),
    @SerialName("tales_legends") val talesLegends: List<HistoryEntry> = emptyList(),
    val curiosities: List<HistoryEntry> = emptyList(),
    val sources: List<String> = emptyList(),
)

/** Timeline rows carry a [period]; the other sections carry a [title]. */
@Serializable
data class HistoryEntry(
    val period: String? = null,
    val title: String? = null,
    val details: String = "",
) {
    /** Whichever heading this entry has. */
    val heading: String get() = period?.takeIf { it.isNotBlank() } ?: title.orEmpty()
}

@Serializable
data class HistoryOrigin(
    val country: String = "",
    @SerialName("origin_details") val details: List<String> = emptyList(),
)
