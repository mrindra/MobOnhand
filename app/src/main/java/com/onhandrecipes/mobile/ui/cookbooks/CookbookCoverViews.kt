package com.onhandrecipes.mobile.ui.cookbooks

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onhandrecipes.mobile.data.model.CoverTemplate
import com.onhandrecipes.mobile.data.model.InteriorTemplate
import com.onhandrecipes.mobile.ui.theme.FrauncesFontFamily
import com.onhandrecipes.mobile.ui.theme.PlusJakartaSansFontFamily

/**
 * Tactile 3:4 hardcover cookbook preview with spine crease highlight, generated
 * cover artwork, and live title/subtitle/author overlay.
 */
@Composable
fun CookbookCoverView(
    cover: CoverTemplate,
    title: String,
    subtitle: String,
    author: String,
    recipeCount: Int,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 16.dp, bottomEnd = 16.dp)
    val titleColor = Color(cover.titleColorHex)
    val subtitleColor = Color(cover.subtitleColorHex)
    val accentColor = Color(cover.accentColorHex)
    val scrimColor = Color(cover.badgeBgHex)

    Box(
        modifier = modifier
            .aspectRatio(0.75f)
            .clip(shape)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.8f),
                shape = shape,
            )
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
    ) {
        Image(
            painter = painterResource(id = cover.drawableRes),
            contentDescription = cover.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Realistic book spine shadow along left edge
        Box(
            Modifier
                .fillMaxHeight()
                .width(if (compact) 12.dp else 18.dp)
                .align(Alignment.CenterStart)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.45f),
                            Color.White.copy(alpha = 0.14f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )

        // Framed typographic plate in the center-upper region
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = if (compact) 14.dp else 28.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(scrimColor)
                .border(1.dp, accentColor.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                .padding(horizontal = if (compact) 12.dp else 22.dp, vertical = if (compact) 14.dp else 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "ONHAND EDITION",
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 8.sp else 10.sp,
                letterSpacing = 1.6.sp,
                color = accentColor,
                maxLines = 1,
            )
            Spacer(Modifier.height(if (compact) 6.dp else 10.dp))
            Text(
                text = title.ifBlank { "Untitled Cookbook" },
                fontFamily = FrauncesFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 16.sp else 26.sp,
                lineHeight = if (compact) 20.sp else 32.sp,
                color = titleColor,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank() && !compact) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = subtitle,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = subtitleColor,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(if (compact) 8.dp else 14.dp))
            val byline = buildList {
                if (author.isNotBlank()) add(author)
                add("$recipeCount recipe${if (recipeCount == 1) "" else "s"}")
            }.joinToString(" · ")
            Text(
                text = byline,
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = if (compact) 9.sp else 11.sp,
                color = accentColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (selected) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}

/**
 * Miniature interactive page preview card for selecting an Inside-the-Book
 * layout template.
 */
@Composable
fun InteriorTemplatePreviewCard(
    template: InteriorTemplate,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    width: Dp = 178.dp,
) {
    val pageBg = Color(template.pageBgHex)
    val cardBg = Color(template.cardBgHex)
    val ink = Color(template.textColorHex)
    val muted = Color(template.mutedColorHex)
    val accent = Color(template.accentColorHex)
    val border = Color(template.borderColorHex)
    val headingFont: FontFamily = if (template.useSerifHeadings) FrauncesFontFamily else PlusJakartaSansFontFamily

    Column(
        modifier = modifier
            .width(width)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(18.dp),
            )
            .clickable { onClick() }
            .padding(10.dp),
    ) {
        // Miniature book page specimen
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(pageBg)
                .border(1.dp, border, RoundedCornerShape(10.dp))
                .padding(10.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "RECIPE 01",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.sp,
                    letterSpacing = 1.sp,
                    color = accent,
                )
                if (selected) {
                    Box(
                        Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.size(11.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Herb Roast Chicken",
                fontFamily = headingFont,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = border)
            Spacer(Modifier.height(6.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(cardBg)
                    .padding(6.dp),
            ) {
                Text("• 1 whole chicken", fontSize = 8.5.sp, color = ink, maxLines = 1)
                Text("• 3 sprigs rosemary", fontSize = 8.5.sp, color = muted, maxLines = 1)
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("1", fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = pageBg)
                }
                Spacer(Modifier.width(5.dp))
                Text("Roast until crisp.", fontSize = 8.5.sp, color = muted, maxLines = 1)
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            template.title,
            style = MaterialTheme.typography.titleMedium,
            color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            template.description,
            style = MaterialTheme.typography.bodyMedium,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
