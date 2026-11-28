package com.onhandrecipes.mobile.data.remote

import com.onhandrecipes.mobile.data.model.IngredientLine
import com.onhandrecipes.mobile.data.model.RecipeDetail
import com.onhandrecipes.mobile.data.model.RecipeSummary
import com.onhandrecipes.mobile.data.model.Step
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

/**
 * Parses the public, server-rendered pages of onhandrecipes.blog.
 *
 *  * `/recipes`      -> the full catalogue grid (351+ recipes)
 *  * `/recipe/<slug>` -> one recipe: photo, meta, ingredients, method, links
 *
 * Kept as pure string -> model functions so they can be unit-tested without a
 * network connection.
 */
object OnHandHtmlParser {

    private val MEDIA_ID = Regex("/media/recipes/([^?\"']+)")

    /* ---------------------------------------------------------------- *
     *  Catalogue
     * ---------------------------------------------------------------- */
    fun parseCatalogue(html: String, baseUrl: String = OnHandConfig.BASE_URL): List<RecipeSummary> {
        val doc = Jsoup.parse(html, baseUrl)
        return doc.select("a.recipe-card-link").mapNotNull { link ->
            val href = link.attr("href")
            if (!href.startsWith("/recipe/")) return@mapNotNull null
            val slug = href.removePrefix("/recipe/").trim('/')
            val card = link.selectFirst("article.recipe-card") ?: link
            val img = card.selectFirst(".recipe-card-photo img")
            val imgSrc = img?.attr("src") ?: ""
            val id = MEDIA_ID.find(imgSrc)?.groupValues?.get(1)
                ?: slug.substringAfterLast('-')
            RecipeSummary(
                id = id,
                slug = slug,
                name = card.selectFirst("h2")?.text()?.trim().orEmpty(),
                type = card.selectFirst(".recipe-card-type")?.text()?.trim().orEmpty(),
                cuisineLine = card.selectFirst(".recipe-card-cuisine")?.text()?.trim().orEmpty(),
                description = card.selectFirst(".recipe-card-body p")?.text()?.trim().orEmpty(),
                imageUrl = absolute(imgSrc, baseUrl),
            )
        }.filter { it.name.isNotBlank() }
    }

    /* ---------------------------------------------------------------- *
     *  Detail
     * ---------------------------------------------------------------- */
    fun parseDetail(html: String, slug: String, baseUrl: String = OnHandConfig.BASE_URL): RecipeDetail {
        val doc = Jsoup.parse(html, baseUrl)

        val head = doc.selectFirst(".recipe-page-head-copy")
        val kicker = head?.selectFirst(".section-kicker")?.text()?.trim().orEmpty()
        val name = (head?.selectFirst("h1")?.text() ?: doc.selectFirst("h1")?.text()).orEmpty().trim()
        val description = head?.selectFirst("p")?.text()?.trim().orEmpty()

        val metaText = doc.selectFirst(".recipe-page-meta")?.text().orEmpty()
        val kcal = Regex("([\\d,]+)\\s*kcal", RegexOption.IGNORE_CASE)
            .find(metaText)?.groupValues?.get(1).orEmpty()

        val ingredients = parseIngredients(doc)
        val steps = parseSteps(doc)

        val imageEl = doc.selectFirst("img[src*=/media/recipes/]")
        val imageUrl = absolute(imageEl?.attr("src").orEmpty(), baseUrl)

        val sourceUrl = doc.select("a.recipe-page-link, a").firstOrNull { el ->
            el.text().contains("Original source", ignoreCase = true)
        }?.let { absOrNull(it, baseUrl) }

        val id = MEDIA_ID.find(imageUrl)?.groupValues?.get(1) ?: slug.substringAfterLast('-')

        return RecipeDetail(
            id = id,
            slug = slug,
            name = name.ifBlank { "Recipe" },
            kicker = kicker,
            description = description,
            imageUrl = imageUrl,
            kcal = kcal,
            ingredientCount = ingredients.size,
            stepCount = steps.size,
            ingredients = ingredients,
            steps = steps,
            sourceUrl = sourceUrl,
        )
    }

    private fun parseIngredients(doc: Document): List<IngredientLine> =
        doc.select(".recipe-page-ingredients li").mapNotNull { li ->
            val name = li.selectFirst("span")?.text()?.trim().orEmpty()
            if (name.isBlank()) return@mapNotNull null
            val strong = li.selectFirst("strong")?.text()?.trim().orEmpty()
            // "250 g · 960 kcal"  |  "as needed"
            val parts = strong.split("·").map { it.trim() }.filter { it.isNotEmpty() }
            val measure = parts.firstOrNull().orEmpty()
            val kcalPart = parts.firstOrNull { it.contains("kcal", ignoreCase = true) }
            IngredientLine(name = name, measure = measure, kcal = kcalPart)
        }

    private fun parseSteps(doc: Document): List<Step> =
        doc.select(".recipe-page-method li").mapNotNull { li ->
            val text = li.selectFirst("p")?.text()?.trim()
                ?: li.text().trim().takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            Step(number = li.selectFirst("span")?.text()?.trim().orEmpty(), text = text)
        }

    private fun absOrNull(el: Element, baseUrl: String): String? {
        val href = el.absUrl("href").ifBlank { el.attr("href") }
        return when {
            href.startsWith("http") -> href
            href.startsWith("/") -> baseUrl.trimEnd('/') + href
            else -> null
        }
    }

    private fun absolute(src: String, baseUrl: String): String = when {
        src.isBlank() -> ""
        src.startsWith("http") -> src
        src.startsWith("//") -> "https:$src"
        else -> baseUrl.trimEnd('/') + "/" + src.trimStart('/')
    }.substringBefore("#")
}
