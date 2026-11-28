package com.onhandrecipes.mobile.ui.cookbooks

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.res.ResourcesCompat
import com.onhandrecipes.mobile.R
import com.onhandrecipes.mobile.data.model.Cookbook
import com.onhandrecipes.mobile.data.model.CookbookRecipeEntry
import com.onhandrecipes.mobile.data.model.InteriorTemplate
import com.onhandrecipes.mobile.data.model.RecipeDetail
import com.onhandrecipes.mobile.data.repo.RecipeRepository
import com.onhandrecipes.mobile.data.repo.toDetail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Generates a multi-page printable/shareable PDF from a [Cookbook], honoring its
 * selected [CoverTemplate] artwork and [InteriorTemplate] typography & palette.
 */
object CookbookPdfExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 44f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2

    suspend fun export(
        context: Context,
        cookbook: Cookbook,
        repository: RecipeRepository,
    ): File = withContext(Dispatchers.IO) {
        // Resolve full recipe details before rendering pages
        val resolved = cookbook.recipes.map { entry ->
            val detail = entry.cachedDetail ?: runCatching {
                if (entry.routeKind == "api") {
                    repository.apiRecipe(entry.routeKey)?.toDetail()
                } else {
                    repository.detail(entry.routeKey)
                }
            }.getOrNull()
            entry to detail
        }

        val serifTypeface = ResourcesCompat.getFont(context, R.font.fraunces) ?: Typeface.SERIF
        val sansTypeface = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.SANS_SERIF
        val interior = cookbook.interiorTemplate

        val doc = PdfDocument()
        var pageNum = 1

        // ---- Page 1: Cover ----
        val coverPageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum++).create()
        val coverPage = doc.startPage(coverPageInfo)
        drawCoverPage(context, coverPage.canvas, cookbook, serifTypeface, sansTypeface)
        doc.finishPage(coverPage)

        // ---- Page 2: Table of Contents & Dedication ----
        val tocPageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum++).create()
        val tocPage = doc.startPage(tocPageInfo)
        drawTocPage(tocPage.canvas, cookbook, resolved, interior, serifTypeface, sansTypeface, pageNum - 1)
        doc.finishPage(tocPage)

        // ---- Pages 3..N: Recipes ----
        resolved.forEachIndexed { idx, (entry, detail) ->
            pageNum = drawRecipePages(
                doc = doc,
                startPageNum = pageNum,
                chapterIndex = idx + 1,
                entry = entry,
                detail = detail,
                interior = interior,
                serif = serifTypeface,
                sans = sansTypeface,
            )
        }

        val outDir = File(context.cacheDir, "cookbooks").apply { mkdirs() }
        val safeTitle = cookbook.title.lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifBlank { "cookbook" }
        val outFile = File(outDir, "$safeTitle.pdf")
        FileOutputStream(outFile).use { stream -> doc.writeTo(stream) }
        doc.close()
        outFile
    }

    private fun drawCoverPage(
        context: Context,
        canvas: Canvas,
        cookbook: Cookbook,
        serif: Typeface,
        sans: Typeface,
    ) {
        val cover = cookbook.coverTemplate
        val bmp = BitmapFactory.decodeResource(context.resources, cover.drawableRes)
        if (bmp != null) {
            val dest = Rect(0, 0, PAGE_WIDTH, PAGE_HEIGHT)
            canvas.drawBitmap(bmp, null, dest, null)
            bmp.recycle()
        }

        // Subtle scrim behind title area so text always reads crisply
        val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (cover.isLightBackground) 0xCCFAF6EE.toInt() else 0xB80B141E.toInt()
        }
        val boxRect = RectF(64f, 168f, PAGE_WIDTH - 64f, 470f)
        canvas.drawRoundRect(boxRect, 18f, 18f, scrimPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            color = cover.accentColorHex.toInt()
        }
        canvas.drawRoundRect(boxRect, 18f, 18f, borderPaint)

        val kickerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(sans, Typeface.BOLD)
            textSize = 11f
            letterSpacing = 0.18f
            textAlign = Paint.Align.CENTER
            color = cover.accentColorHex.toInt()
        }
        canvas.drawText("ONHAND RECIPES · COOKBOOK", PAGE_WIDTH / 2f, 212f, kickerPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(serif, Typeface.BOLD)
            textSize = 32f
            textAlign = Paint.Align.CENTER
            color = cover.titleColorHex.toInt()
        }
        var y = drawCenteredWrappedText(
            canvas,
            cookbook.title.ifBlank { "My Kitchen Cookbook" },
            PAGE_WIDTH / 2f,
            262f,
            CONTENT_WIDTH - 96f,
            40f,
            titlePaint,
        )

        if (cookbook.subtitle.isNotBlank()) {
            y += 10f
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = sans
                textSize = 14f
                textAlign = Paint.Align.CENTER
                color = cover.subtitleColorHex.toInt()
            }
            y = drawCenteredWrappedText(
                canvas,
                cookbook.subtitle,
                PAGE_WIDTH / 2f,
                y,
                CONTENT_WIDTH - 108f,
                20f,
                subPaint,
            )
        }

        val footerText = buildList {
            if (cookbook.author.isNotBlank()) add(cookbook.author)
            add("${cookbook.recipes.size} Recipe${if (cookbook.recipes.size == 1) "" else "s"}")
        }.joinToString("  •  ")

        val authorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(sans, Typeface.BOLD)
            textSize = 11f
            textAlign = Paint.Align.CENTER
            color = cover.accentColorHex.toInt()
        }
        canvas.drawText(footerText.uppercase(), PAGE_WIDTH / 2f, 442f, authorPaint)
    }

    private fun drawTocPage(
        canvas: Canvas,
        cookbook: Cookbook,
        resolved: List<Pair<CookbookRecipeEntry, RecipeDetail?>>,
        interior: InteriorTemplate,
        serif: Typeface,
        sans: Typeface,
        pageNumber: Int,
    ) {
        drawPageBackdrop(canvas, interior)

        val headingFace = if (interior.useSerifHeadings) serif else sans
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(sans, Typeface.BOLD)
            textSize = 10f
            letterSpacing = 0.16f
            color = interior.accentColorHex.toInt()
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(headingFace, Typeface.BOLD)
            textSize = 26f
            color = interior.textColorHex.toInt()
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sans
            textSize = 12f
            color = interior.mutedColorHex.toInt()
        }
        val itemTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(headingFace, Typeface.BOLD)
            textSize = 14f
            color = interior.textColorHex.toInt()
        }
        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = interior.borderColorHex.toInt()
            strokeWidth = 1f
        }

        var y = 66f
        canvas.drawText("CONTENTS", MARGIN, y, accentPaint)
        y += 28f
        canvas.drawText(cookbook.title.ifBlank { "My Cookbook" }, MARGIN, y, titlePaint)
        y += 18f

        if (cookbook.dedication.isNotBlank()) {
            val boxTop = y + 10f
            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = interior.cardBgHex.toInt() }
            canvas.drawRoundRect(RectF(MARGIN, boxTop, PAGE_WIDTH - MARGIN, boxTop + 62f), 10f, 10f, cardPaint)
            drawWrappedText(
                canvas,
                "“${cookbook.dedication}”",
                MARGIN + 14f,
                boxTop + 24f,
                CONTENT_WIDTH - 28f,
                16f,
                bodyPaint,
            )
            y = boxTop + 82f
        } else {
            y += 16f
        }

        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, rulePaint)
        y += 26f

        resolved.take(18).forEachIndexed { idx, (entry, detail) ->
            val num = "%02d".format(idx + 1)
            canvas.drawText(num, MARGIN, y, accentPaint)
            canvas.drawText(entry.name.take(48), MARGIN + 30f, y, itemTitlePaint)
            val meta = listOf(
                detail?.kicker?.ifBlank { entry.kicker } ?: entry.kicker,
                detail?.kcal?.takeIf { it.isNotBlank() }?.let { "$it kcal" } ?: "",
            ).filter { it.isNotBlank() }.joinToString(" · ")
            if (meta.isNotBlank()) {
                y += 15f
                canvas.drawText(meta.take(64), MARGIN + 30f, y, bodyPaint)
            }
            y += 14f
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, rulePaint)
            y += 20f
        }

        drawPageFooter(canvas, interior, sans, pageNumber)
    }

    private fun drawRecipePages(
        doc: PdfDocument,
        startPageNum: Int,
        chapterIndex: Int,
        entry: CookbookRecipeEntry,
        detail: RecipeDetail?,
        interior: InteriorTemplate,
        serif: Typeface,
        sans: Typeface,
    ): Int {
        var pageNum = startPageNum
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
        var canvas = page.canvas
        drawPageBackdrop(canvas, interior)

        val headingFace = if (interior.useSerifHeadings) serif else sans
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(sans, Typeface.BOLD)
            textSize = 10f
            letterSpacing = 0.14f
            color = interior.accentColorHex.toInt()
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(headingFace, Typeface.BOLD)
            textSize = 23f
            color = interior.textColorHex.toInt()
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(headingFace, Typeface.BOLD)
            textSize = 15f
            color = interior.textColorHex.toInt()
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sans
            textSize = 11f
            color = interior.textColorHex.toInt()
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sans
            textSize = 10.5f
            color = interior.mutedColorHex.toInt()
        }
        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = interior.borderColorHex.toInt()
            strokeWidth = 1f
        }

        var y = 62f
        val kicker = detail?.kicker?.ifBlank { entry.kicker } ?: entry.kicker
        canvas.drawText("RECIPE ${"%02d".format(chapterIndex)}  ·  ${kicker.uppercase()}".take(64), MARGIN, y, accentPaint)
        y += 26f
        y = drawWrappedText(canvas, detail?.name ?: entry.name, MARGIN, y, CONTENT_WIDTH, 28f, titlePaint)
        y += 6f

        if (detail != null) {
            val stats = listOfNotNull(
                detail.kcal.takeIf { it.isNotBlank() }?.let { "$it kcal" },
                "${detail.ingredientCount} ingredients",
                "${detail.stepCount} steps",
            ).joinToString("  •  ")
            canvas.drawText(stats, MARGIN, y, mutedPaint)
            y += 16f

            if (detail.description.isNotBlank()) {
                y = drawWrappedText(canvas, detail.description, MARGIN, y + 4f, CONTENT_WIDTH, 15f, mutedPaint)
                y += 10f
            }

            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, rulePaint)
            y += 22f

            fun newPageIfNeeded(requiredHeight: Float) {
                if (y + requiredHeight > PAGE_HEIGHT - 56f) {
                    drawPageFooter(canvas, interior, sans, pageNum)
                    doc.finishPage(page)
                    pageNum++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                    canvas = page.canvas
                    drawPageBackdrop(canvas, interior)
                    y = 60f
                }
            }

            if (detail.ingredients.isNotEmpty()) {
                canvas.drawText("Ingredients", MARGIN, y, sectionPaint)
                y += 18f
                detail.ingredients.forEach { ing ->
                    newPageIfNeeded(20f)
                    val line = if (ing.measure.isNotBlank()) "•  ${ing.name} — ${ing.measure}" else "•  ${ing.name}"
                    y = drawWrappedText(canvas, line, MARGIN + 6f, y, CONTENT_WIDTH - 12f, 15f, bodyPaint)
                    y += 3f
                }
                y += 12f
            }

            if (detail.steps.isNotEmpty()) {
                newPageIfNeeded(36f)
                canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, rulePaint)
                y += 22f
                canvas.drawText("Method", MARGIN, y, sectionPaint)
                y += 18f
                detail.steps.forEachIndexed { stepIdx, step ->
                    val label = step.number.ifBlank { "${stepIdx + 1}" }
                    val lines = wrapText("$label.  ${step.text}", CONTENT_WIDTH, bodyPaint)
                    newPageIfNeeded(lines.size * 15f + 10f)
                    lines.forEach { l ->
                        canvas.drawText(l, MARGIN, y, bodyPaint)
                        y += 15f
                    }
                    y += 7f
                }
            }
        } else {
            y += 14f
            canvas.drawText("Saved summary entry (open online once to cache full steps).", MARGIN, y, mutedPaint)
        }

        drawPageFooter(canvas, interior, sans, pageNum)
        doc.finishPage(page)
        return pageNum + 1
    }

    private fun drawPageBackdrop(canvas: Canvas, interior: InteriorTemplate) {
        canvas.drawColor(interior.pageBgHex.toInt())
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = interior.borderColorHex.toInt()
        }
        canvas.drawRect(24f, 24f, PAGE_WIDTH - 24f, PAGE_HEIGHT - 24f, framePaint)
    }

    private fun drawPageFooter(canvas: Canvas, interior: InteriorTemplate, sans: Typeface, pageNum: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sans
            textSize = 9.5f
            textAlign = Paint.Align.CENTER
            color = interior.mutedColorHex.toInt()
        }
        canvas.drawText("OnHand Recipes  ·  Page $pageNum", PAGE_WIDTH / 2f, PAGE_HEIGHT - 34f, paint)
    }

    private fun drawCenteredWrappedText(
        canvas: Canvas,
        text: String,
        centerX: Float,
        startY: Float,
        maxWidth: Float,
        lineHeight: Float,
        paint: Paint,
    ): Float {
        var y = startY
        wrapText(text, maxWidth, paint).forEach { line ->
            canvas.drawText(line, centerX, y, paint)
            y += lineHeight
        }
        return y
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        startY: Float,
        maxWidth: Float,
        lineHeight: Float,
        paint: Paint,
    ): Float {
        var y = startY
        wrapText(text, maxWidth, paint).forEach { line ->
            canvas.drawText(line, x, y, paint)
            y += lineHeight
        }
        return y
    }

    private fun wrapText(text: String, maxWidth: Float, paint: Paint): List<String> {
        val words = text.trim().split(Regex("\\s+"))
        if (words.isEmpty()) return emptyList()
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        words.forEach { word ->
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) lines.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }
}
