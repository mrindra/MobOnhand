package com.onhandrecipes.mobile.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.onhandrecipes.mobile.data.model.ApiRecipe
import com.onhandrecipes.mobile.data.model.CUISINE_PRESETS
import com.onhandrecipes.mobile.data.model.PantryItem
import com.onhandrecipes.mobile.data.model.RECIPE_TYPES
import com.onhandrecipes.mobile.data.model.RecipeSummary
import com.onhandrecipes.mobile.ui.components.Kicker
import com.onhandrecipes.mobile.ui.components.Pill
import com.onhandrecipes.mobile.ui.components.PrimaryButton
import com.onhandrecipes.mobile.ui.components.RecipeCard
import com.onhandrecipes.mobile.ui.theme.Amber
import com.onhandrecipes.mobile.ui.theme.Cream
import com.onhandrecipes.mobile.ui.theme.CreamFaint
import com.onhandrecipes.mobile.ui.theme.CreamMuted
import com.onhandrecipes.mobile.ui.theme.Surface
import com.onhandrecipes.mobile.ui.theme.SurfaceVariant

@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onOpenRecipe: (slug: String) -> Unit,
    onOpenApiRecipe: (id: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val mode by viewModel.mode.collectAsState()
    val form by viewModel.form.collectAsState()
    val result by viewModel.result.collectAsState()
    val nameQuery by viewModel.nameQuery.collectAsState()
    val nameResult by viewModel.nameResult.collectAsState()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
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
                    color = Cream,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    when (mode) {
                        SearchViewModel.Mode.NAME ->
                            "Type a recipe name and we'll find it in the OnHandRecipes kitchen."
                        SearchViewModel.Mode.INGREDIENTS ->
                            "Pick a type, add the ingredients you have, and we'll find a recipe that fits."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = CreamMuted,
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill(
                        text = "Recipe name",
                        selected = mode == SearchViewModel.Mode.NAME,
                        onClick = { viewModel.setMode(SearchViewModel.Mode.NAME) },
                    )
                    Pill(
                        text = "Ingredients",
                        selected = mode == SearchViewModel.Mode.INGREDIENTS,
                        onClick = { viewModel.setMode(SearchViewModel.Mode.INGREDIENTS) },
                    )
                }
            }
        }

        when (mode) {
            /* ------------------------------------------------------------------ *
             *  Find by recipe name
             * ------------------------------------------------------------------ */
            SearchViewModel.Mode.NAME -> {
                item {
                    OutlinedTextField(
                        value = nameQuery,
                        onValueChange = viewModel::setNameQuery,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("e.g. gumbo, tiramisu, asado", color = CreamFaint) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Amber) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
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
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { viewModel.searchByName() },
                    )
                }

                when (val nr = nameResult) {
                    SearchViewModel.NameResult.Idle -> Unit

                    SearchViewModel.NameResult.Loading -> item {
                        Text(
                            "Looking for that recipe…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CreamMuted,
                        )
                    }

                    is SearchViewModel.NameResult.Failed -> item {
                        Text(
                            nr.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Amber,
                        )
                    }

                    is SearchViewModel.NameResult.Ok -> {
                        item { ResultsHeader(count = nr.recipes.size, title = "Recipes") }
                        if (nr.recipes.isEmpty()) {
                            item {
                                Text(
                                    "No recipe matches that name. Try a shorter word, or search by ingredients.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CreamMuted,
                                )
                            }
                        }
                        items(nr.recipes, key = { it.slug }) { item ->
                            SummaryResultRow(item = item, onClick = { onOpenRecipe(item.slug) })
                        }
                    }
                }
            }

            /* ------------------------------------------------------------------ *
             *  Find by ingredients
             * ------------------------------------------------------------------ */
            SearchViewModel.Mode.INGREDIENTS -> {
                item {
                    Column {
                        Kicker("Type", color = CreamFaint)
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
                        Kicker("Cuisine", color = CreamFaint)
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
                        Kicker("Your ingredients", color = CreamFaint)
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
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { viewModel.addItem() }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = Amber)
                            Spacer(Modifier.width(6.dp))
                            Text("Add ingredient", style = MaterialTheme.typography.labelLarge, color = Amber)
                        }
                        PrimaryButton(
                            text = if (result is SearchViewModel.Result.Loading) "Finding…" else "Find my recipe",
                            enabled = result !is SearchViewModel.Result.Loading,
                            onClick = { viewModel.search() },
                        )
                    }
                }

                when (val r = result) {
                    SearchViewModel.Result.Idle -> Unit

                    SearchViewModel.Result.Loading -> item {
                        Text(
                            "Searching the kitchen…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CreamMuted,
                        )
                    }

                    is SearchViewModel.Result.Ok -> {
                        item { ResultsHeader(count = r.recipes.size, title = "Matching recipes") }
                        if (r.recipes.isEmpty()) {
                            item { EmptyNote() }
                        }
                        items(r.recipes, key = { it.id }) { recipe ->
                            ApiRecipeCard(recipe = recipe, onClick = { onOpenApiRecipe(recipe.id) })
                        }
                    }

                    is SearchViewModel.Result.Problem -> {
                        item {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(SurfaceVariant)
                                    .padding(14.dp),
                            ) {
                                Column {
                                    Text(
                                        "The ingredient finder is unavailable right now",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Amber,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        r.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = CreamMuted,
                                    )
                                    if (r.fallback.isNotEmpty()) {
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            "Showing ${r.fallback.size} name match(es) from the catalogue instead.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = CreamFaint,
                                        )
                                    }
                                }
                            }
                        }
                        items(r.fallback, key = { it.slug }) { item ->
                            RecipeCard(item = item, onClick = { onOpenRecipe(item.slug) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultsHeader(count: Int, title: String) {
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = Cream)
        Text("$count", style = MaterialTheme.typography.labelLarge, color = CreamFaint)
    }
}

@Composable
private fun EmptyNote() {
    Text(
        "No recipes came back. Try fewer ingredients or a different type.",
        style = MaterialTheme.typography.bodyMedium,
        color = CreamMuted,
    )
}

@Composable
private fun IngredientRow(
    item: PantryItem,
    onChange: (PantryItem) -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = item.name,
            onValueChange = { onChange(item.copy(name = it)) },
            modifier = Modifier.weight(1f),
            placeholder = { Text("Ingredient", color = CreamFaint) },
            singleLine = true,
        )
        OutlinedTextField(
            value = item.quantity,
            onValueChange = { onChange(item.copy(quantity = it)) },
            modifier = Modifier.width(68.dp),
            placeholder = { Text("Qty", color = CreamFaint) },
            singleLine = true,
        )
        OutlinedTextField(
            value = item.unit,
            onValueChange = { onChange(item.copy(unit = it)) },
            modifier = Modifier.width(68.dp),
            placeholder = { Text("Unit", color = CreamFaint) },
            singleLine = true,
        )
        IconButton(onClick = onRemove) {
            Icon(Icons.Default.Close, contentDescription = "Remove", tint = CreamFaint)
        }
    }
}

/** Compact result row used by the "Recipe name" mode. */
@Composable
private fun SummaryResultRow(item: RecipeSummary, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Surface)
            .clickable { onClick() }
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AsyncImage(
            model = item.imageUrl,
            contentDescription = item.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(96.dp)
                .height(84.dp)
                .clip(RoundedCornerShape(12.dp)),
        )
        Column(Modifier.weight(1f)) {
            if (item.cuisineLine.isNotBlank()) {
                Text(
                    item.cuisineLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = Amber,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
            }
            Text(
                item.name,
                style = MaterialTheme.typography.titleMedium,
                color = Cream,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.type.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    item.type,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CreamFaint,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ApiRecipeCard(recipe: ApiRecipe, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Surface)
            .clickable { onClick() }
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AsyncImage(
            model = recipe.image,
            contentDescription = recipe.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(96.dp)
                .height(84.dp)
                .clip(RoundedCornerShape(12.dp)),
        )
        Column(Modifier.weight(1f)) {
            val line = listOf(recipe.cuisine, recipe.category)
                .filter { it.isNotBlank() }
                .joinToString(" · ")
            if (line.isNotBlank()) {
                Text(line, style = MaterialTheme.typography.labelSmall, color = Amber, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
            }
            Text(
                recipe.name,
                style = MaterialTheme.typography.titleMedium,
                color = Cream,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "${recipe.ingredients.size} ingredients · ${recipe.provider}",
                style = MaterialTheme.typography.bodyMedium,
                color = CreamFaint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Small helper so the ingredient list can be emitted as items with a stable key. */
private fun androidx.compose.foundation.lazy.LazyListScope.itemsIndexedIngredients(
    items: List<PantryItem>,
    content: @Composable (Int, PantryItem) -> Unit,
) {
    items.forEachIndexed { index, item ->
        item(key = "ing-$index") { content(index, item) }
    }
}
