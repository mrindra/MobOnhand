package com.onhandrecipes.mobile.ui.cookbooks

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.onhandrecipes.mobile.data.model.CoverTemplate
import com.onhandrecipes.mobile.data.model.InteriorTemplate
import com.onhandrecipes.mobile.ui.components.Kicker
import com.onhandrecipes.mobile.ui.components.PrimaryButton

@Composable
fun CookbookCreatorScreen(
    viewModel: CookbookCreatorViewModel,
    onBack: () -> Unit,
    onSaved: (cookbookId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val title by viewModel.title.collectAsState()
    val subtitle by viewModel.subtitle.collectAsState()
    val author by viewModel.author.collectAsState()
    val dedication by viewModel.dedication.collectAsState()
    val selectedCover by viewModel.coverTemplate.collectAsState()
    val selectedInterior by viewModel.interiorTemplate.collectAsState()
    val selectedRecipes by viewModel.selectedRecipes.collectAsState()
    val savedRecipes by viewModel.savedRecipes.collectAsState()
    val cataloguePool by viewModel.cataloguePool.collectAsState()
    val catalogueLoading by viewModel.catalogueLoading.collectAsState()
    val recipeFilter by viewModel.recipeFilter.collectAsState()

    val selectedKeys = remember(selectedRecipes) { selectedRecipes.map { it.uniqueKey }.toSet() }

    val filteredCatalogue = remember(cataloguePool, recipeFilter) {
        val q = recipeFilter.trim().lowercase()
        val list = if (q.isEmpty()) cataloguePool else cataloguePool.filter {
            it.name.lowercase().contains(q) ||
                it.cuisineLine.lowercase().contains(q) ||
                it.type.lowercase().contains(q)
        }
        list.take(40)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(1.dp, MaterialTheme.colorScheme.outline)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "${selectedRecipes.size} recipe${if (selectedRecipes.size == 1) "" else "s"} selected",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        "${selectedCover.title} · ${selectedInterior.title}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(12.dp))
                PrimaryButton(
                    text = if (viewModel.isEditing) "Save changes" else "Publish book",
                    enabled = selectedRecipes.isNotEmpty(),
                    modifier = Modifier.testTag("publish_cookbook_button"),
                    onClick = {
                        val id = viewModel.saveCookbook()
                        onSaved(id)
                    },
                )
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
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
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (viewModel.isEditing) "Edit cookbook" else "Cookbook studio",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }

            // ---- 1. Book Details ----
            item {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Kicker("1 · Book details")
                    Text(
                        "Title & dedication",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    StudioField(
                        value = title,
                        onValueChange = viewModel::setTitle,
                        placeholder = "Book title (e.g. Sunday Family Table)",
                        testTag = "cookbook_title_input",
                    )
                    StudioField(
                        value = subtitle,
                        onValueChange = viewModel::setSubtitle,
                        placeholder = "Subtitle (optional)",
                    )
                    StudioField(
                        value = author,
                        onValueChange = viewModel::setAuthor,
                        placeholder = "Author / Kitchen name (optional)",
                    )
                    StudioField(
                        value = dedication,
                        onValueChange = viewModel::setDedication,
                        placeholder = "Opening note or dedication (optional)",
                        singleLine = false,
                    )
                }
            }

            // ---- 2. Cover Template Picker ----
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        Kicker("2 · Cover template")
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Choose a book cover",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            "Previewed live with your title and recipe count.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        )
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(CoverTemplate.entries, key = { it.id }) { cover ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.width(154.dp),
                            ) {
                                CookbookCoverView(
                                    cover = cover,
                                    title = title.ifBlank { "My Kitchen Cookbook" },
                                    subtitle = subtitle,
                                    author = author,
                                    recipeCount = selectedRecipes.size,
                                    compact = true,
                                    selected = selectedCover == cover,
                                    onClick = { viewModel.setCoverTemplate(cover) },
                                    modifier = Modifier.fillMaxWidth().testTag("cover_template_${cover.id}"),
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    cover.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selectedCover == cover) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.onBackground
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    cover.tagline,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // ---- 3. Inside-the-Book Layout Template Picker ----
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        Kicker("3 · Inside the book")
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Choose a page layout",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            "Styles the table of contents, recipe pages, and exported PDF.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        )
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(InteriorTemplate.entries, key = { it.id }) { tpl ->
                            InteriorTemplatePreviewCard(
                                template = tpl,
                                selected = selectedInterior == tpl,
                                onClick = { viewModel.setInteriorTemplate(tpl) },
                                modifier = Modifier.testTag("interior_template_${tpl.id}"),
                            )
                        }
                    }
                }
            }

            // ---- 4. Selected Chapter Order ----
            if (selectedRecipes.isNotEmpty()) {
                item {
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        Kicker("4 · Book chapters (${selectedRecipes.size})")
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Order of recipes",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
                itemsIndexed(selectedRecipes, key = { _, e -> "sel-${e.uniqueKey}" }) { index, entry ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f),
                                RoundedCornerShape(14.dp),
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "%02d".format(index + 1),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            entry.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { viewModel.moveRecipeUp(index) },
                            enabled = index > 0,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                Icons.Filled.ArrowUpward,
                                contentDescription = "Move up",
                                tint = if (index > 0) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                },
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(
                            onClick = { viewModel.moveRecipeDown(index) },
                            enabled = index < selectedRecipes.lastIndex,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                Icons.Filled.ArrowDownward,
                                contentDescription = "Move down",
                                tint = if (index < selectedRecipes.lastIndex) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                },
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(
                            onClick = { viewModel.removeRecipeAt(index) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "Remove",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            // ---- 5. Pick Recipes (Saved + Catalogue) ----
            item {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Kicker("5 · Select recipes")
                    Text(
                        "Pick recipes to include",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        "Select one or more recipes from your Saved list or the OnHandRecipes kitchen.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                    )
                }
            }

            if (savedRecipes.isNotEmpty()) {
                item {
                    Text(
                        "From your saved recipes",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                items(savedRecipes, key = { "saved-${it.uniqueKey}" }) { saved ->
                    val isSelected = selectedKeys.contains(saved.uniqueKey)
                    SelectableRecipeRow(
                        name = saved.name,
                        meta = saved.kicker.ifBlank { saved.type },
                        imageUrl = saved.imageUrl,
                        selected = isSelected,
                        onToggle = { viewModel.toggleSavedRecipe(saved) },
                    )
                }
            }

            item {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "From the kitchen catalogue",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    OutlinedTextField(
                        value = recipeFilter,
                        onValueChange = viewModel::setRecipeFilter,
                        modifier = Modifier.fillMaxWidth().testTag("cookbook_recipe_filter"),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.secondary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        placeholder = {
                            Text(
                                "Search recipes to add (e.g. pasta, cake)",
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            )
                        },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                        trailingIcon = {
                            if (recipeFilter.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setRecipeFilter("") }) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Clear",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                    )
                                }
                            }
                        },
                        singleLine = true,
                    )
                }
            }

            if (catalogueLoading && cataloguePool.isEmpty()) {
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(20.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.secondary,
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Loading kitchen catalogue…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                items(filteredCatalogue, key = { "cat-${it.slug}" }) { item ->
                    val key = "site:${item.slug}"
                    val isSelected = selectedKeys.contains(key)
                    SelectableRecipeRow(
                        name = item.name,
                        meta = listOf(item.type, item.cuisineLine).filter { it.isNotBlank() }.joinToString(" · "),
                        imageUrl = item.imageUrl,
                        selected = isSelected,
                        onToggle = { viewModel.toggleCatalogueRecipe(item) },
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    singleLine: Boolean = true,
    testTag: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedBorderColor = MaterialTheme.colorScheme.secondary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        ),
        placeholder = {
            Text(
                placeholder,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
            )
        },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 2,
    )
}

@Composable
private fun SelectableRecipeRow(
    name: String,
    meta: String,
    imageUrl: String,
    selected: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surface)
            .border(
                1.dp,
                if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                RoundedCornerShape(16.dp),
            )
            .clickable { onToggle() }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.RestaurantMenu,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(20.dp),
            )
            if (imageUrl.isNotBlank()) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (meta.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    meta,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(if (selected) MaterialTheme.colorScheme.secondary else Color.Transparent)
                .border(
                    1.5.dp,
                    if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
