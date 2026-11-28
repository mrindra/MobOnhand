package com.onhandrecipes.mobile.ui.cookbooks

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil3.compose.AsyncImage
import com.onhandrecipes.mobile.data.model.Cookbook
import com.onhandrecipes.mobile.data.model.CookbookRecipeEntry
import com.onhandrecipes.mobile.data.model.InteriorTemplate
import com.onhandrecipes.mobile.data.model.RecipeDetail
import com.onhandrecipes.mobile.data.repo.CookbooksStore
import com.onhandrecipes.mobile.data.repo.RecipeRepository
import com.onhandrecipes.mobile.data.repo.toDetail
import com.onhandrecipes.mobile.ui.components.StatusBox
import com.onhandrecipes.mobile.ui.theme.FrauncesFontFamily
import com.onhandrecipes.mobile.ui.theme.PlusJakartaSansFontFamily
import kotlinx.coroutines.launch

/**
 * Interactive multi-page Cookbook Reader:
 *  - Page 0: Full-bleed Cover rendered with the selected CoverTemplate
 *  - Page 1: Dedication & Table of Contents rendered with the selected InteriorTemplate
 *  - Pages 2..N: Individual Recipe pages rendered with the selected InteriorTemplate
 * Supports live swipe navigation, TOC jump links, editing, deletion, and PDF export.
 */
@Composable
fun CookbookReaderScreen(
    cookbookId: String,
    cookbooksStore: CookbooksStore,
    repository: RecipeRepository,
    onBack: () -> Unit,
    onEdit: (cookbookId: String) -> Unit,
    onOpenRecipeDetail: (kind: String, key: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val books by cookbooksStore.cookbooks.collectAsState()
    val cookbook = books.firstOrNull { it.id == cookbookId }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var exportingPdf by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (cookbook == null) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
        ) { inner ->
            Column(Modifier.fillMaxSize().padding(inner)) {
                IconButton(onClick = onBack, modifier = Modifier.padding(8.dp)) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                StatusBox(
                    title = "Cookbook not found",
                    body = "This cookbook may have been removed.",
                    actionLabel = "Go back",
                    onAction = onBack,
                    modifier = Modifier.padding(20.dp),
                )
            }
        }
        return
    }

    val totalPages = 2 + cookbook.recipes.size
    val pagerState = rememberPagerState(pageCount = { totalPages })

    // Lazily populate missing recipe details in background while viewing the book
    LaunchedEffect(cookbook.id, cookbook.recipes.size) {
        cookbook.recipes.forEach { entry ->
            if (entry.cachedDetail == null) {
                val fetched = runCatching {
                    if (entry.routeKind == "api") {
                        repository.apiRecipe(entry.routeKey)?.toDetail()
                    } else {
                        repository.detail(entry.routeKey)
                    }
                }.getOrNull()
                if (fetched != null) {
                    cookbooksStore.cacheRecipeDetail(cookbook.id, entry.uniqueKey, fetched)
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Delete cookbook?", color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Text(
                    "Remove \"${cookbook.title}\"? Your individual saved recipes won't be deleted.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    cookbooksStore.delete(cookbook.id)
                    onBack()
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                }
            },
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Top bar
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        cookbook.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val pageLabel = when (pagerState.currentPage) {
                        0 -> "Front cover"
                        1 -> "Contents"
                        else -> "Recipe ${pagerState.currentPage - 1} of ${cookbook.recipes.size}"
                    }
                    Text(
                        pageLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
                IconButton(
                    onClick = {
                        if (!exportingPdf) {
                            scope.launch {
                                exportingPdf = true
                                runCatching { CookbookPdfExporter.export(context, cookbook, repository) }
                                    .onSuccess { pdfFile ->
                                        val uri = FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.fileprovider",
                                            pdfFile,
                                        )
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/pdf"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            putExtra(Intent.EXTRA_SUBJECT, cookbook.title)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Export cookbook PDF"))
                                    }
                                    .onFailure {
                                        snackbarHostState.showSnackbar("Could not export PDF: ${it.message}")
                                    }
                                exportingPdf = false
                            }
                        }
                    },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("export_cookbook_pdf"),
                ) {
                    if (exportingPdf) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.secondary,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            Icons.Filled.PictureAsPdf,
                            contentDescription = "Export PDF",
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
                IconButton(
                    onClick = { onEdit(cookbook.id) },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("edit_cookbook_button"),
                ) {
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = "Edit cookbook",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                IconButton(
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("delete_cookbook_button"),
                ) {
                    Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = "Delete cookbook",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                pageSpacing = 12.dp,
            ) { page ->
                when (page) {
                    0 -> CoverBookPage(
                        cookbook = cookbook,
                        onOpenContents = {
                            scope.launch { pagerState.animateScrollToPage(1) }
                        },
                    )
                    1 -> TableOfContentsPage(
                        cookbook = cookbook,
                        interior = cookbook.interiorTemplate,
                        onSelectRecipe = { recipeIndex ->
                            scope.launch { pagerState.animateScrollToPage(2 + recipeIndex) }
                        },
                    )
                    else -> {
                        val recipeIndex = page - 2
                        val entry = cookbook.recipes[recipeIndex]
                        RecipeBookPage(
                            chapterNumber = recipeIndex + 1,
                            totalChapters = cookbook.recipes.size,
                            entry = entry,
                            interior = cookbook.interiorTemplate,
                            repository = repository,
                            onDetailLoaded = { detail ->
                                cookbooksStore.cacheRecipeDetail(cookbook.id, entry.uniqueKey, detail)
                            },
                            onOpenInteractive = { onOpenRecipeDetail(entry.routeKind, entry.routeKey) },
                        )
                    }
                }
            }

            // Bottom page pips
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(totalPages) { idx ->
                    val active = pagerState.currentPage == idx
                    Box(
                        Modifier
                            .padding(horizontal = 3.dp)
                            .size(if (active) 10.dp else 7.dp)
                            .clip(CircleShape)
                            .background(if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline)
                            .clickable { scope.launch { pagerState.animateScrollToPage(idx) } },
                    )
                }
            }
        }
    }
}

@Composable
private fun CoverBookPage(
    cookbook: Cookbook,
    onOpenContents: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CookbookCoverView(
            cover = cookbook.coverTemplate,
            title = cookbook.title,
            subtitle = cookbook.subtitle,
            author = cookbook.author,
            recipeCount = cookbook.recipes.size,
            compact = false,
            onClick = onOpenContents,
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .weight(1f, fill = false),
        )
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
                .clickable { onOpenContents() }
                .padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Swipe or tap to open",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary,
            )
            Spacer(Modifier.width(6.dp))
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun TableOfContentsPage(
    cookbook: Cookbook,
    interior: InteriorTemplate,
    onSelectRecipe: (Int) -> Unit,
) {
    val pageBg = Color(interior.pageBgHex)
    val cardBg = Color(interior.cardBgHex)
    val ink = Color(interior.textColorHex)
    val muted = Color(interior.mutedColorHex)
    val accent = Color(interior.accentColorHex)
    val border = Color(interior.borderColorHex)
    val headingFont: FontFamily = if (interior.useSerifHeadings) FrauncesFontFamily else PlusJakartaSansFontFamily

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(18.dp))
            .background(pageBg)
            .border(1.dp, border, RoundedCornerShape(18.dp)),
        contentPadding = PaddingValues(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Text(
                    "TABLE OF CONTENTS",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.6.sp,
                    color = accent,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    cookbook.title,
                    fontFamily = headingFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    lineHeight = 32.sp,
                    color = ink,
                )
                if (cookbook.author.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Curated by ${cookbook.author}",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 13.sp,
                        color = muted,
                    )
                }
            }
        }

        if (cookbook.dedication.isNotBlank()) {
            item {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(cardBg)
                        .border(1.dp, border, RoundedCornerShape(12.dp))
                        .padding(14.dp),
                ) {
                    Text(
                        "“${cookbook.dedication}”",
                        fontFamily = headingFont,
                        fontStyle = FontStyle.Italic,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = muted,
                    )
                }
            }
        }

        item { HorizontalDivider(color = border) }

        itemsIndexed(cookbook.recipes, key = { idx, e -> "toc-$idx-${e.uniqueKey}" }) { index, entry ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(cardBg.copy(alpha = 0.65f))
                    .clickable { onSelectRecipe(index) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "%02d".format(index + 1),
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = accent,
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        entry.name,
                        fontFamily = headingFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (entry.kicker.isNotBlank()) {
                        Text(
                            entry.kicker,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 12.sp,
                            color = muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun RecipeBookPage(
    chapterNumber: Int,
    totalChapters: Int,
    entry: CookbookRecipeEntry,
    interior: InteriorTemplate,
    repository: RecipeRepository,
    onDetailLoaded: (RecipeDetail) -> Unit,
    onOpenInteractive: () -> Unit,
) {
    val pageBg = Color(interior.pageBgHex)
    val cardBg = Color(interior.cardBgHex)
    val ink = Color(interior.textColorHex)
    val muted = Color(interior.mutedColorHex)
    val accent = Color(interior.accentColorHex)
    val border = Color(interior.borderColorHex)
    val headingFont: FontFamily = if (interior.useSerifHeadings) FrauncesFontFamily else PlusJakartaSansFontFamily

    var detail by remember(entry.uniqueKey, entry.cachedDetail) { mutableStateOf(entry.cachedDetail) }
    var loading by remember(entry.uniqueKey) { mutableStateOf(entry.cachedDetail == null) }

    LaunchedEffect(entry.uniqueKey) {
        if (detail == null) {
            loading = true
            val loaded = runCatching {
                if (entry.routeKind == "api") {
                    repository.apiRecipe(entry.routeKey)?.toDetail()
                } else {
                    repository.detail(entry.routeKey)
                }
            }.getOrNull()
            if (loaded != null) {
                detail = loaded
                onDetailLoaded(loaded)
            }
            loading = false
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(18.dp))
            .background(pageBg)
            .border(1.dp, border, RoundedCornerShape(18.dp)),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "RECIPE ${"%02d".format(chapterNumber)} OF ${"%02d".format(totalChapters)}",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.4.sp,
                        color = accent,
                    )
                    Text(
                        "Cook mode →",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onOpenInteractive() }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(cardBg),
                ) {
                    Icon(
                        Icons.Outlined.RestaurantMenu,
                        contentDescription = null,
                        tint = border,
                        modifier = Modifier.size(36.dp).align(Alignment.Center),
                    )
                    val imgUrl = detail?.imageUrl?.ifBlank { entry.imageUrl } ?: entry.imageUrl
                    if (imgUrl.isNotBlank()) {
                        AsyncImage(
                            model = imgUrl,
                            contentDescription = entry.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                val kicker = detail?.kicker?.ifBlank { entry.kicker } ?: entry.kicker
                if (kicker.isNotBlank()) {
                    Text(
                        kicker.uppercase(),
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 1.3.sp,
                        color = accent,
                    )
                    Spacer(Modifier.height(4.dp))
                }
                Text(
                    detail?.name ?: entry.name,
                    fontFamily = headingFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    lineHeight = 29.sp,
                    color = ink,
                )
                if (!detail?.description.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        detail?.description.orEmpty(),
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = muted,
                    )
                }
            }
        }

        if (loading) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 20.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = accent, strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Loading full recipe…", fontSize = 13.sp, color = muted)
                }
            }
        } else if (detail != null) {
            val d = detail!!
            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(cardBg)
                        .border(1.dp, border, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        "Ingredients",
                        fontFamily = headingFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = ink,
                    )
                    HorizontalDivider(color = border)
                    d.ingredients.forEach { line ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                "•  ${line.name}",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 14.sp,
                                color = ink,
                                modifier = Modifier.weight(1f),
                            )
                            if (line.measure.isNotBlank()) {
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    line.measure,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 13.sp,
                                    color = muted,
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    "Method",
                    fontFamily = headingFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = ink,
                )
            }

            itemsIndexed(d.steps, key = { idx, _ -> "step-$idx" }) { idx, step ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Box(
                        Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            step.number.ifBlank { "${idx + 1}" },
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = pageBg,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        step.text,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = ink,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
