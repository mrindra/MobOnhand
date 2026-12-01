package com.onhandrecipes.mobile

import com.onhandrecipes.mobile.data.model.FoodHistory
import com.onhandrecipes.mobile.data.model.HistoryEntry
import com.onhandrecipes.mobile.data.model.InsideIngredients
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Decodes real documents captured from
 * `/media/recipes/<id>?field=inside_ingredients` and `?field=food_history`,
 * so the serialization model is proven against the live payload shape.
 */
class RecipeDocumentsTest {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private fun resource(name: String): String =
        javaClass.classLoader!!.getResourceAsStream(name)!!.bufferedReader().readText()

    @Test
    fun `parses a real inside-ingredients document`() {
        val doc = json.decodeFromString(
            InsideIngredients.serializer(),
            resource("inside_ingredients_real.json"),
        )

        assertEquals("PANCIT CANTON (FILIPINO STIR-FRIED NOODLES)", doc.title)
        assertTrue(doc.intro.isNotBlank())
        assertEquals(12, doc.ingredients.size)

        val first = doc.ingredients.first()
        assertEquals("EGG CANTON NOODLES", first.name)
        assertTrue(first.whatItIs.isNotBlank())
        assertTrue(first.calories.contains("kcal"))
        assertTrue(first.goodFor.isNotBlank())
        assertTrue(first.badFor.isNotBlank())
        assertTrue(first.mood.isNotBlank())

        assertEquals(3, doc.notes.size)
        assertEquals(3, doc.moodMatch!!.whenToMake.size)
        assertTrue(doc.sources.isNotEmpty())
    }

    @Test
    fun `parses a real food-history document`() {
        val doc = json.decodeFromString(
            FoodHistory.serializer(),
            resource("food_history_real.json"),
        )

        assertEquals("PANCIT CANTON (FILIPINO STIR-FRIED NOODLES)", doc.title)

        val origin = doc.origin!!
        assertEquals("Philippines", origin.country)
        assertEquals(3, origin.details.size)

        assertEquals(4, doc.timeline.size)
        assertEquals("BEFORE THE SPANISH ARRIVED", doc.timeline.first().heading)
        assertTrue(doc.timeline.first().details.isNotBlank())

        assertEquals(3, doc.countryVariants.size)
        assertEquals("PANCIT BIHON", doc.countryVariants.first().heading)
        assertEquals(2, doc.talesLegends.size)
        assertEquals(4, doc.curiosities.size)
    }

    @Test
    fun `an entry heading prefers the timeline period and falls back to the title`() {
        assertEquals(
            "16TH CENTURY",
            HistoryEntry(period = "16TH CENTURY", details = "y").heading,
        )
        assertEquals(
            "URUGUAYAN ASADO",
            HistoryEntry(title = "URUGUAYAN ASADO", details = "x").heading,
        )
    }

    @Test
    fun `a search-result id is stripped to the bare media id`() {
        // Search results carry an "internal-" prefixed id, but the media endpoint serves
        // the bare one. Requesting /media/recipes/internal-<id> is a 404, so the document
        // looked missing and the screen claimed the recipe "comes from a provider".
        val repo = com.onhandrecipes.mobile.testing.FakeRecipeRepository()

        assertEquals("40cyshv3s0cs32w", repo.mediaIdOf("internal-40cyshv3s0cs32w"))
        // a bare id (what site recipes already carry) is untouched
        assertEquals("40cyshv3s0cs32w", repo.mediaIdOf("40cyshv3s0cs32w"))
        assertEquals("", repo.mediaIdOf(""))
    }

    @Test
    fun `unknown fields do not break decoding`() {
        val payload = """{"title":"T","ingredients":[],"something_new":123}"""
        val doc = json.decodeFromString(InsideIngredients.serializer(), payload)
        assertEquals("T", doc.title)
        assertTrue(doc.ingredients.isEmpty())
    }
}
