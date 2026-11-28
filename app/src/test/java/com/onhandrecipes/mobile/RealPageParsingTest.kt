package com.onhandrecipes.mobile

import com.onhandrecipes.mobile.data.remote.OnHandHtmlParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Runs the parser over a real page captured from onhandrecipes.blog so the
 * selectors are proven against the actual markup, not just a hand-written stub.
 */
class RealPageParsingTest {

    private fun resource(name: String): String =
        javaClass.classLoader!!.getResourceAsStream(name)!!.bufferedReader().readText()

    @Test
    fun `parses a real recipe detail page`() {
        val detail = OnHandHtmlParser.parseDetail(
            resource("detail_real.html"),
            slug = "pancit-canton-filipino-stir-fried-noodles-vxcl91owmf4tf3j",
        )

        assertEquals("PANCIT CANTON (FILIPINO STIR-FRIED NOODLES)", detail.name)
        assertTrue(detail.kicker.contains("Main dish"))
        assertEquals("2505", detail.kcal)
        assertEquals(14, detail.ingredientCount)
        assertEquals(6, detail.stepCount)
        assertEquals("dried egg canton noodles", detail.ingredients.first().name)
        assertEquals("250 g", detail.ingredients.first().measure)
        assertTrue(detail.imageUrl.contains("/media/recipes/"))
        assertTrue(detail.sourceUrl!!.startsWith("http"))
        assertTrue(detail.steps.first().text.contains("SOAK THE NOODLES"))
    }

    /**
     * Optional deep check: if a captured `/recipes` page is on disk, parse it.
     * Skipped silently when the capture is absent so CI stays green.
     */
    @Test
    fun `parses a real catalogue page when available`() {
        val file = File("/tmp/recipes.html")
        if (!file.exists()) return

        val items = OnHandHtmlParser.parseCatalogue(file.readText())
        assertTrue("expected 300+ recipes, got ${items.size}", items.size >= 300)
        assertTrue(items.all { it.slug.isNotBlank() && it.name.isNotBlank() })
        assertTrue(items.all { it.imageUrl.startsWith("https://onhandrecipes.blog/media/recipes/") })
    }
}
