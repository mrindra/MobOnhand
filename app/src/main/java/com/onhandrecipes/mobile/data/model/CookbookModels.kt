package com.onhandrecipes.mobile.data.model

import androidx.annotation.DrawableRes
import com.onhandrecipes.mobile.R
import kotlinx.serialization.Serializable

/**
 * Cover templates for custom user-created cookbooks, pairing pre-bundled
 * editorial cover artwork with harmonized typography colors.
 */
enum class CoverTemplate(
    val id: String,
    val title: String,
    val tagline: String,
    @DrawableRes val drawableRes: Int,
    val titleColorHex: Long,
    val subtitleColorHex: Long,
    val accentColorHex: Long,
    val badgeBgHex: Long,
    val isLightBackground: Boolean,
) {
    MIDNIGHT_BISTRO(
        id = "midnight_bistro",
        title = "Midnight Bistro",
        tagline = "Navy linen & gold botanicals",
        drawableRes = R.drawable.img_cover_bistro_1795864171895,
        titleColorHex = 0xFFF4EFE6,
        subtitleColorHex = 0xFFD9CFB8,
        accentColorHex = 0xFFE0A338,
        badgeBgHex = 0xCC0B1622,
        isLightBackground = false,
    ),
    TERRACOTTA_KITCHEN(
        id = "terracotta_kitchen",
        title = "Terracotta Kitchen",
        tagline = "Warm clay & market harvest",
        drawableRes = R.drawable.img_cover_terracotta_1795864173221,
        titleColorHex = 0xFFFBF5EC,
        subtitleColorHex = 0xFFF2DEC8,
        accentColorHex = 0xFFF7D186,
        badgeBgHex = 0xCC7A2814,
        isLightBackground = false,
    ),
    BOTANICAL_LINEN(
        id = "botanical_linen",
        title = "Botanical Linen",
        tagline = "Cream parchment & wild herbs",
        drawableRes = R.drawable.img_cover_botanical_1795864173062,
        titleColorHex = 0xFF1F2B24,
        subtitleColorHex = 0xFF4A5A4E,
        accentColorHex = 0xFF3E6B4C,
        badgeBgHex = 0xCCF4EFE6,
        isLightBackground = true,
    ),
    SAFFRON_SPICE(
        id = "saffron_spice",
        title = "Saffron Spice",
        tagline = "Espresso cloth & gilded mosaic",
        drawableRes = R.drawable.img_cover_saffron_1795864174332,
        titleColorHex = 0xFFF7EEDB,
        subtitleColorHex = 0xFFE0C89B,
        accentColorHex = 0xFFE0A338,
        badgeBgHex = 0xCC1F1512,
        isLightBackground = false,
    ),
    ;

    companion object {
        fun fromId(id: String): CoverTemplate =
            entries.firstOrNull { it.id == id } ?: MIDNIGHT_BISTRO
    }
}

/**
 * Inside-the-book layout templates that style the Table of Contents, recipe pages,
 * and exported PDF pages.
 */
enum class InteriorTemplate(
    val id: String,
    val title: String,
    val description: String,
    val pageBgHex: Long,
    val cardBgHex: Long,
    val textColorHex: Long,
    val mutedColorHex: Long,
    val accentColorHex: Long,
    val borderColorHex: Long,
    val useSerifHeadings: Boolean,
) {
    CLASSIC_EDITORIAL(
        id = "classic_editorial",
        title = "Classic Editorial",
        description = "Warm ivory pages, serif headings & ruled dividers",
        pageBgHex = 0xFFF7F2E8,
        cardBgHex = 0xFFEDE4D3,
        textColorHex = 0xFF1E242B,
        mutedColorHex = 0xFF5A6068,
        accentColorHex = 0xFFB84528,
        borderColorHex = 0xFFD5C8B2,
        useSerifHeadings = true,
    ),
    MODERN_MINIMAL(
        id = "modern_minimal",
        title = "Modern Minimal",
        description = "Crisp gallery white, clean sans type & airy spacing",
        pageBgHex = 0xFFFAFAFA,
        cardBgHex = 0xFFF0F2F5,
        textColorHex = 0xFF11161C,
        mutedColorHex = 0xFF5F6973,
        accentColorHex = 0xFF0B1622,
        borderColorHex = 0xFFE0E4EA,
        useSerifHeadings = false,
    ),
    RUSTIC_CARD(
        id = "rustic_card",
        title = "Rustic Recipe Card",
        description = "Toasted linen paper, framed boxes & cozy accents",
        pageBgHex = 0xFFEFE6D6,
        cardBgHex = 0xFFE5D8C1,
        textColorHex = 0xFF2B1F17,
        mutedColorHex = 0xFF6B5647,
        accentColorHex = 0xFFC8502D,
        borderColorHex = 0xFFC7B293,
        useSerifHeadings = true,
    ),
    CHEFS_NOTEBOOK(
        id = "chefs_notebook",
        title = "Chef's Notebook",
        description = "Signature dark navy slate, saffron highlights & prep grid",
        pageBgHex = 0xFF0E1A2A,
        cardBgHex = 0xFF16273E,
        textColorHex = 0xFFF4EFE6,
        mutedColorHex = 0xFFC0B8AA,
        accentColorHex = 0xFFE0A338,
        borderColorHex = 0xFF283E5D,
        useSerifHeadings = true,
    ),
    ;

    companion object {
        fun fromId(id: String): InteriorTemplate =
            entries.firstOrNull { it.id == id } ?: CLASSIC_EDITORIAL
    }
}

@Serializable
data class CookbookRecipeEntry(
    val id: String,
    val slug: String,
    val kind: String = "site",
    val name: String,
    val kicker: String = "",
    val imageUrl: String = "",
    val type: String = "",
    val cachedDetail: RecipeDetail? = null,
) {
    val uniqueKey: String
        get() = if (kind == "api" || slug.isBlank()) "api:${id.ifBlank { name }}" else "site:$slug"

    val routeKey: String
        get() = if (kind == "api" || slug.isBlank()) id else slug

    val routeKind: String
        get() = if (kind == "api" || slug.isBlank()) "api" else "site"
}

@Serializable
data class Cookbook(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val author: String = "",
    val dedication: String = "",
    val coverTemplateId: String = CoverTemplate.MIDNIGHT_BISTRO.id,
    val interiorTemplateId: String = InteriorTemplate.CLASSIC_EDITORIAL.id,
    val recipes: List<CookbookRecipeEntry> = emptyList(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
) {
    val coverTemplate: CoverTemplate
        get() = CoverTemplate.fromId(coverTemplateId)

    val interiorTemplate: InteriorTemplate
        get() = InteriorTemplate.fromId(interiorTemplateId)
}
