package com.onhandrecipes.mobile.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.onhandrecipes.mobile.data.model.ApiRecipe
import com.onhandrecipes.mobile.data.model.CUISINE_PRESETS
import com.onhandrecipes.mobile.data.model.PantryItem
import com.onhandrecipes.mobile.data.model.RECIPE_TYPES
import com.onhandrecipes.mobile.data.model.RecipeSummary
import com.onhandrecipes.mobile.data.repo.FavoritesStore
import com.onhandrecipes.mobile.data.repo.toDetail
import com.onhandrecipes.mobile.ui.components.Kicker
import com.onhandrecipes.mobile.ui.components.Pill
import com.onhandrecipes.mobile.ui.components.PrimaryButton
import com.onhandrecipes.mobile.ui.components.RecipeCard
import com.onhandrecipes.mobile.ui.components.StatusBox

private val QUICK_STAPLES = listOf(
    "Chicken", "Eggs", "Garlic", "Tomato", "Pasta", "Rice", "Onion", "Butter",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onOpenRecipe: (slug: String) -> Unit,
    onOpenApiRecipe: (id: String) -> Unit,
    modifier: Modifier = Modifier,
    favorites: FavoritesStore? = null,
) {
    val mode by viewModel.mode.collectAsStateWithLifecycle()
    val form by viewModel.form.collectAsStateWithLifecycle()
    val result by viewModel.result.collectAsStateWithLifecycle()
    val nameQuery by viewModel.nameQuery.collectAsStateWithLifecycle()
    val nameResult by viewModel.nameResult.collectAsStateWithLifecycle()
    val nameApiMatches by viewModel.nameApiMatches.collectAsStateWithLifecycle()
    val savedItems = favorites?.items?.collectAsStateWithLifecycle()?.value ?: emptyList()
    val focusManager = LocalFocusManager.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // ---- header + mode switch ----
        item {
            Column {
                Kicker("A little inspiration")
                Spacer(Modifier.height(10.dp))
                Text(
                    "What's in your kitchen?",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    when (mode) {
                        SearchViewModel.Mode.NAME ->
                            "Type a recipe name or comma-separated ingredients and we'll search the OnHandRecipes kitchen."
                        SearchViewModel.Mode.INGREDIENTS ->
                            "Pick a type, add the ingredients you have, and we'll find a recipe that fits."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill(
                        text = "Recipe name",
                        selected = mode == SearchViewModel.Mode.NAME,
                        onClick = { viewModel.setMode(SearchViewModel.Mode.NAME) },
                        modifier = Modifier.testTag("mode_name_pill"),
                    )
                    Pill(
                        text = "Ingredients",
                        selected = mode == SearchViewModel.Mode.INGREDIENTS,
                        onClick = { viewModel.setMode(SearchViewModel.Mode.INGREDIENTS) },
                        modifier = Modifier.testTag("mode_ingredients_pill"),
                    )
                }
            }
        }

        when (mode) {
            SearchViewModel.Mode.NAME -> {
                item {
                    OutlinedTextField(
                        value = nameQuery,
                        onValueChange = viewModel::setNameQuery,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("name_search_input"),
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
                                "e.g. gumbo, tiramisu, or chicken, garlic",
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            )
                        },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                        trailingIcon = {
                            if (nameQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setNameQuery("") }) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Clear",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                focusManager.clearFocus()
                                viewModel.searchByName()
                            },
                        ),
                    )
                }

                item {
                    PrimaryButton(
                        text = if (nameResult is SearchViewModel.NameResult.Loading) {
                            "Finding…"
                        } else {
                            "Find my recipe"
                        },
                        enabled = nameResult !is SearchViewModel.NameResult.Loading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("find_by_name_button"),
                        onClick = {
                            focusManager.clearFocus()
                            viewModel.searchByName()
                        },
                    )
                }

                when (val nr = nameResult) {
                    SearchViewModel.NameResult.Idle -> Unit

                    SearchViewModel.NameResult.Loading -> item {
                        StatusBox(title = "Looking for that recipe…", loading = true)
                    }

                    is SearchViewModel.NameResult.Failed -> item {
                        StatusBox(
                            title = "Search unavailable",
                            body = nr.message,
                            actionLabel = "Try again",
                            onAction = { viewModel.searchByName() },
                        )
                    }

                    is SearchViewModel.NameResult.Ok -> {
                        if (nameApiMatches.isNotEmpty()) {
                            item { ResultsHeader(count = nameApiMatches.size, title = "Ingredient matches") }
                            items(nameApiMatches, key = { "api-${it.id}" }) { recipe ->
                                val isSaved = savedItems.any { it.id == recipe.id || it.routeKey == recipe.id }
                                ApiRecipeCard(
                                    recipe = recipe,
                                    isSaved = isSaved,
                                    onToggleSave = favorites?.let { store ->
                                        { store.toggleDetail(recipe.toDetail(), "api") }
                                    },
                                    onClick = { onOpenApiRecipe(recipe.id) },
                                )
                            }
                        }
                        item { ResultsHeader(count = nr.recipes.size, title = "Recipes") }
                        if (nr.recipes.isEmpty() && nameApiMatches.isEmpty()) {
                            item {
                                Text(
                                    "No recipe matches that query. Try a shorter keyword, comma-separated ingredients, or the Ingredients tab.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        items(nr.recipes, key = { it.slug }) { item ->
                            val isSaved = savedItems.any { it.slug == item.slug || it.id == item.id }
                            SummaryResultRow(
                                item = item,
                                isSaved = isSaved,
                                onToggleSave = favorites?.let { store ->
                                    {
                                        store.toggle(
                                            FavoritesStore.SavedRecipe(
                                                id = item.id,
                                                slug = item.slug,
                                                name = item.name,
                                                imageUrl = item.imageUrl,
                                                type = item.type,
                                                kind = "site",
                                                kicker = item.cuisineLine,
                                            ),
                                        )
                                    }
                                },
                                onClick = { onOpenRecipe(item.slug) },
                            )
                        }
                    }
                }
            }

            SearchViewModel.Mode.INGREDIENTS -> {
                item {
                    Column {
                        Kicker("Type", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RECIPE_TYPES.forEach { t ->
                                Pill(
                                    text = t.replaceFirstChar { it.uppercase() },
                                    selected = form.type == t,
                                    onClick = { viewModel.setType(t) },
                                )
                            }
                        }
                    }
                }

                item {
                    Column {
                        Kicker("Cuisine", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(CUISINE_PRESETS) { c ->
                                Pill(
                                    text = if (c == "all") "Any" else c,
                                    selected = form.cuisine == c,
                                    onClick = { viewModel.setCuisine(c) },
                                )
                            }
                        }
                    }
                }

                item {
                    Column {
                        Kicker("Your ingredients", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                    }
                }

                itemsIndexedIngredients(form.items) { index, item ->
                    IngredientRow(
                        item = item,
                        onChange = { viewModel.updateItem(index, it) },
                        onRemove = { viewModel.removeItem(index) },
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { viewModel.addItem() }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("add_ingredient_button"),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "Add ingredient",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                            PrimaryButton(
                                text = if (result is SearchViewModel.Result.Loading) "Finding…" else "Find my recipe",
                                enabled = result !is SearchViewModel.Result.Loading,
                                modifier = Modifier.testTag("find_by_ingredients_button"),
                                onClick = {
                                    focusManager.clearFocus()
                                    viewModel.search()
                                },
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Kicker("Quick pantry staples", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val existing = form.items.map { it.name.trim().lowercase() }.toSet()
                                QUICK_STAPLES.forEach { staple ->
                                    val alreadyAdded = existing.contains(staple.lowercase())
                                    QuickStapleChip(
                                        label = staple,
                                        selected = alreadyAdded,
                                        onClick = {
                                            if (!alreadyAdded) {
                                                val blankIdx = form.items.indexOfFirst { it.name.isBlank() }
                                                if (blankIdx >= 0) {
                                                    viewModel.updateItem(blankIdx, PantryItem(staple))
                                                } else {
                                                    viewModel.addItem()
                                                    viewModel.updateItem(form.items.size, PantryItem(staple))
                                                }
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                when (val r = result) {
                    SearchViewModel.Result.Idle -> Unit

                    SearchViewModel.Result.Loading -> item {
                        StatusBox(title = "Searching the kitchen…", loading = true)
                    }

                    is SearchViewModel.Result.Ok -> {
                        item { ResultsHeader(count = r.recipes.size, title = "Matching recipes") }
                        if (r.recipes.isEmpty()) {
                            item { EmptyNote() }
                        }
                        items(r.recipes, key = { it.id }) { recipe ->
                            val isSaved = savedItems.any { it.id == recipe.id || it.routeKey == recipe.id }
                            ApiRecipeCard(
                                recipe = recipe,
                                isSaved = isSaved,
                                onToggleSave = favorites?.let { store ->
                                    { store.toggleDetail(recipe.toDetail(), "api") }
                                },
                                onClick = { onOpenApiRecipe(recipe.id) },
                            )
                        }
                    }

                    is SearchViewModel.Result.Problem -> {
                        item {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                                    .padding(16.dp),
                            ) {
                                Column {
                                    Text(
                                        "The ingredient finder is unavailable right now",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        r.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (r.fallback.isNotEmpty()) {
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            "Showing ${r.fallback.size} name match(es) from the catalogue instead.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                        )
                                    }
                                }
                            }
                        }
                        items(r.fallback, key = { it.slug }) { item ->
                            val isSaved = savedItems.any { it.slug == item.slug || it.id == item.id }
                            RecipeCard(
                                item = item,
                                isSaved = isSaved,
                                onToggleSave = favorites?.let { store ->
                                    {
                                        store.toggle(
                                            FavoritesStore.SavedRecipe(
                                                id = item.id,
                                                slug = item.slug,
                                                name = item.name,
                                                imageUrl = item.imageUrl,
                                                type = item.type,
                                                kind = "site",
                                                kicker = item.cuisineLine,
                                            ),
                                        )
                                    }
                                },
                                onClick = { onOpenRecipe(item.slug) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickStapleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
            )
            .border(
                1.dp,
                if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                RoundedCornerShape(50),
            )
            .clickable(enabled = !selected) { onClick() }
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (selected) "✓ $label" else "+ $label",
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ResultsHeader(count: Int, title: String) {
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
        Text("$count", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun EmptyNote() {
    StatusBox(
        title = "No recipes came back",
        body = "Try fewer ingredients, a different cuisine, or another recipe type.",
    )
}

@Composable
private fun IngredientRow(
    item: PantryItem,
    onChange: (PantryItem) -> Unit,
    onRemove: () -> Unit,
) {
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        focusedBorderColor = MaterialTheme.colorScheme.secondary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    )
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = item.name,
            onValueChange = { onChange(item.copy(name = it)) },
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            placeholder = {
                Text("Ingredient", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
            },
            singleLine = true,
        )
        OutlinedTextField(
            value = item.quantity,
            onValueChange = { onChange(item.copy(quantity = it)) },
            modifier = Modifier.width(68.dp),
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            placeholder = {
                Text("Qty", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
            },
            singleLine = true,
        )
        OutlinedTextField(
            value = item.unit,
            onValueChange = { onChange(item.copy(unit = it)) },
            modifier = Modifier.width(68.dp),
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            placeholder = {
                Text("Unit", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
            },
            singleLine = true,
        )
        IconButton(
            onClick = onRemove,
            modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Remove",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SummaryResultRow(
    item: RecipeSummary,
    isSaved: Boolean = false,
    onToggleSave: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(96.dp)
                .height(84.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.RestaurantMenu,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(24.dp),
            )
            AsyncImage(
                model = item.imageUrl,
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Column(Modifier.weight(1f)) {
            if (item.cuisineLine.isNotBlank()) {
                Text(
                    item.cuisineLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
            }
            Text(
                item.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.type.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    item.type,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    maxLines = 1,
                )
            }
        }
        if (onToggleSave != null) {
            IconButton(
                onClick = onToggleSave,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("search_save_toggle_${item.slug}"),
            ) {
                Icon(
                    imageVector = if (isSaved) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = if (isSaved) "Remove from My Favorites" else "Add to My Favorites",
                    tint = if (isSaved) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ApiRecipeCard(
    recipe: ApiRecipe,
    isSaved: Boolean = false,
    onToggleSave: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(96.dp)
                .height(84.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.RestaurantMenu,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(24.dp),
            )
            AsyncImage(
                model = recipe.absoluteImage,
                contentDescription = recipe.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Column(Modifier.weight(1f)) {
            val line = listOf(recipe.cuisine, recipe.category)
                .filter { it.isNotBlank() }
                .joinToString(" · ")
            if (line.isNotBlank()) {
                Text(
                    line,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
            }
            Text(
                recipe.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "${recipe.ingredients.size} ingredients · ${recipe.provider}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (onToggleSave != null) {
            IconButton(
                onClick = onToggleSave,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("search_api_save_toggle_${recipe.id}"),
            ) {
                Icon(
                    imageVector = if (isSaved) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = if (isSaved) "Remove from My Favorites" else "Add to My Favorites",
                    tint = if (isSaved) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.itemsIndexedIngredients(
    items: List<PantryItem>,
    content: @Composable (Int, PantryItem) -> Unit,
) {
    items.forEachIndexed { index, item ->
        item(key = "ing-$index") { content(index, item) }
    }
}
