package com.onhandrecipes.mobile

import com.onhandrecipes.mobile.data.model.ApiRecipe
import com.onhandrecipes.mobile.data.remote.OnHandHtmlParser
import com.onhandrecipes.mobile.data.repo.toDetail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OnHandHtmlParserTest {

    private val catalogueHtml = """
        <ul class="recipes-grid">
          <li>
            <a class="recipe-card-link" href="/recipe/pancit-canton-filipino-stir-fried-noodles-vxcl91owmf4tf3j">
              <article class="recipe-card">
                <div class="recipe-card-photo">
                  <img src="/media/recipes/vxcl91owmf4tf3j?v=pancit_canton.jpg" alt="PANCIT CANTON"/>
                  <span class="recipe-card-type">Food</span>
                </div>
                <div class="recipe-card-body">
                  <span class="recipe-card-cuisine">Philippines · Main dish</span>
                  <h2>PANCIT CANTON (FILIPINO STIR-FRIED NOODLES)</h2>
                  <p>A Filipino stir-fry of dry egg noodles with pork and shrimp.</p>
                </div>
              </article>
            </a>
          </li>
        </ul>
    """.trimIndent()

    private val detailHtml = """
        <main>
          <div class="recipe-page-head-copy">
            <span class="section-kicker">Philippines · Main dish · indulgent</span>
            <h1>PANCIT CANTON (FILIPINO STIR-FRIED NOODLES)</h1>
            <p>A Filipino stir-fry of dry egg noodles with pork, shrimp and vegetables.</p>
            <div class="recipe-page-meta"><span>2505 kcal</span><span>14 ingredients</span><span>6 steps</span></div>
          </div>
          <img src="/media/recipes/vxcl91owmf4tf3j?v=pancit_canton.jpg" alt="PANCIT CANTON"/>
          <section class="recipe-page-ingredients">
            <h2>What you'll need</h2>
            <ul>
              <li><span>dried egg canton noodles</span><strong>250 g · 960 kcal</strong></li>
              <li><span>salt and ground pepper</span><strong>as needed</strong></li>
            </ul>
          </section>
          <section class="recipe-page-method">
            <h2>Let's make it</h2>
            <ol>
              <li><span>01</span><p>SOAK THE NOODLES: Soak the noodles in warm water.</p></li>
              <li><span>02</span><p>START THE WOK: Heat the wok over high heat.</p></li>
            </ol>
          </section>
          <div class="recipe-page-links">
            <a class="recipe-page-link" href="https://cookingwithkurt.com/recipes/pancit-canton">Original source</a>
          </div>
        </main>
    """.trimIndent()

    @Test
    fun `parses the catalogue grid`() {
        val items = OnHandHtmlParser.parseCatalogue(catalogueHtml)

        assertEquals(1, items.size)
        val first = items.first()
        assertEquals("pancit-canton-filipino-stir-fried-noodles-vxcl91owmf4tf3j", first.slug)
        assertEquals("vxcl91owmf4tf3j", first.id)
        assertEquals("PANCIT CANTON (FILIPINO STIR-FRIED NOODLES)", first.name)
        assertEquals("Food", first.type)
        assertEquals("Philippines · Main dish", first.cuisineLine)
        assertTrue(first.imageUrl.startsWith("https://onhandrecipes.blog/media/recipes/"))
    }

    @Test
    fun `parses a recipe detail page`() {
        val detail = OnHandHtmlParser.parseDetail(
            detailHtml,
            slug = "pancit-canton-filipino-stir-fried-noodles-vxcl91owmf4tf3j",
        )

        assertEquals("PANCIT CANTON (FILIPINO STIR-FRIED NOODLES)", detail.name)
        assertEquals("Philippines · Main dish · indulgent", detail.kicker)
        assertEquals("2505", detail.kcal)
        assertEquals(2, detail.ingredients.size)
        assertEquals("dried egg canton noodles", detail.ingredients[0].name)
        assertEquals("250 g", detail.ingredients[0].measure)
        assertEquals("960 kcal", detail.ingredients[0].kcal)
        assertNull(detail.ingredients[1].kcal)
        assertEquals(2, detail.steps.size)
        assertEquals("01", detail.steps[0].number)
        assertTrue(detail.steps[0].text.startsWith("SOAK THE NOODLES"))
        assertEquals("https://cookingwithkurt.com/recipes/pancit-canton", detail.sourceUrl)
    }

    @Test
    fun `API search results resolve their relative image path to an absolute URL`() {
        // The endpoint returns "/media/recipes/<id>?v=...", which Coil cannot load —
        // the card silently fell back to a placeholder until this was resolved.
        val recipe = ApiRecipe(
            id = "internal-abc",
            name = "SOTO BETAWI",
            image = "/media/recipes/rujx1zqjarrqod2?v=soto.jpg",
        )
        assertEquals(
            "https://onhandrecipes.blog/media/recipes/rujx1zqjarrqod2?v=soto.jpg",
            recipe.absoluteImage,
        )
        // the mapper feeding the detail screen must use the same resolved URL
        assertEquals(recipe.absoluteImage, recipe.toDetail().imageUrl)
    }

    @Test
    fun `an already-absolute API image is left untouched`() {
        val recipe = ApiRecipe(image = "https://cdn.example.com/a.jpg")
        assertEquals("https://cdn.example.com/a.jpg", recipe.absoluteImage)
    }
}
