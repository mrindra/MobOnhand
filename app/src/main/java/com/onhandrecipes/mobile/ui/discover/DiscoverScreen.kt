package com.onhandrecipes.mobile.ui.discover

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.onhandrecipes.mobile.R
import com.onhandrecipes.mobile.data.local.CachedRecipeEntity
import com.onhandrecipes.mobile.data.model.ApiRecipe
import com.onhandrecipes.mobile.data.repo.FavoritesStore
import com.onhandrecipes.mobile.data.repo.toDetail
import com.onhandrecipes.mobile.ui.components.Kicker
import com.onhandrecipes.mobile.ui.components.Pill
import com.onhandrecipes.mobile.ui.components.RecipeCard
import com.onhandrecipes.mobile.ui.components.RecentlyViewedCard
import com.onhandrecipes.mobile.ui.components.StatusBox

private val FILTER_TYPES = listOf("Food", "Cake", "Pastry", "Drink")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(
    viewModel: DiscoverViewModel,
    onOpenRecipe: (slug: String) -> Unit,
    modifier: Modifier = Modifier,
    favorites: FavoritesStore? = null,
    onOpenApiRecipe: (id: String) -> Unit = {},
    onOpenFavorites: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {},
    isDarkTheme: Boolean = true,
    onToggleTheme: (() -> Unit)? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val visible by viewModel.visible.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val type by viewModel.type.collectAsStateWithLifecycle()
    val poolCount by viewModel.poolCount.collectAsStateWithLifecycle()
    val networkSearch by viewModel.networkSearch.collectAsStateWithLifecycle()
    val recentlyViewed by viewModel.recentlyViewed.collectAsStateWithLifecycle()
    val savedItems = favorites?.items?.collectAsStateWithLifecycle()?.value ?: emptyList()

    val gridState = rememberLazyGridState()
    val focusManager = LocalFocusManager.current
    val isRefreshing = state is DiscoverViewModel.UiState.Loading
    val pullState = rememberPullToRefreshState()

    val showFeaturedHero = query.isBlank() && type == null && visible.size > 2
    val featuredItem = if (showFeaturedHero) visible.first() else null
    val gridItems = if (showFeaturedHero) visible.drop(1) else visible

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { viewModel.load(force = true) },
        state = pullState,
        modifier = modifier.fillMaxSize(),
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 165.dp),
            state = gridState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 32.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.padding(top = 12.dp, bottom = 4.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Kicker("Your kitchen. Endless possibilities.", modifier = Modifier.weight(1f))
                        if (favorites != null) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
                                    .clickable { onOpenFavorites() }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("discover_my_favorites_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    Icons.Filled.Favorite,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = if (savedItems.isEmpty()) {
                                        stringResource(R.string.my_favorites_title)
                                    } else {
                                        "${stringResource(R.string.my_favorites_title)} (${savedItems.size})"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                        if (onToggleTheme != null) {
                            IconButton(
                                onClick = onToggleTheme,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("theme_toggle_button"),
                            ) {
                                Icon(
                                    imageVector = if (isDarkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                    contentDescription = stringResource(
                                        if (isDarkTheme) R.string.theme_switch_to_light else R.string.theme_switch_to_dark,
                                    ),
                                    tint = MaterialTheme.colorScheme.secondary,
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenPrivacyPolicy,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("discover_privacy_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Policy,
                                contentDescription = stringResource(R.string.privacy_policy_title),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Good food starts\nwith what's on hand.",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "A few ingredients, a world of possibilities. Filter by recipe name, " +
                            "cuisine, or comma-separated ingredients from the kitchen.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(18.dp))
                    OutlinedTextField(
                        value = query,
                        onValueChange = viewModel::setQuery,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("discover_search_input"),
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
                                "Keywords or ingredients (e.g. chicken, garlic)",
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.secondary) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(
                                    onClick = { viewModel.setQuery("") },
                                    modifier = Modifier.testTag("discover_clear_search"),
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Clear search",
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
                                viewModel.submitSearch()
                            },
                        ),
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Pill(text = "All", selected = type == null, onClick = { viewModel.setType(null) })
                        FILTER_TYPES.forEach { t ->
                            Pill(text = t, selected = type == t, onClick = { viewModel.setType(t) })
                        }
                    }

                    if (query.trim().length >= 2) {
                        Spacer(Modifier.height(14.dp))
                        NetworkIngredientResultsSection(
                            state = networkSearch,
                            savedItems = savedItems,
                            onToggleSave = favorites?.let { store ->
                                { recipe -> store.toggleDetail(recipe.toDetail(), "api") }
                            },
                            onRetry = { viewModel.submitSearch() },
                            onOpenApiRecipe = onOpenApiRecipe,
                        )
                    } else if (state is DiscoverViewModel.UiState.Ready &&
                        recentlyViewed.isNotEmpty() &&
                        query.isBlank() &&
                        type == null
                    ) {
                        Spacer(Modifier.height(16.dp))
                        DiscoverRecentlyViewedStrip(
                            entries = recentlyViewed,
                            onOpenEntry = { entry ->
                                if (entry.kind == "api") onOpenApiRecipe(entry.routeKey)
                                else onOpenRecipe(entry.routeKey)
                            },
                        )
                    }

                    Spacer(Modifier.height(18.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (query.isBlank()) "Recipe of the day" else "Catalogue keyword matches",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                if (query.isBlank() && type == null) {
                                    if (poolCount > 0) {
                                        "20 daily picks from $poolCount recipes"
                                    } else {
                                        "A fresh random pick, refreshed daily"
                                    }
                                } else {
                                    "Showing ${visible.size} of $poolCount matching recipes"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            )
                        }
                        IconButton(
                            onClick = viewModel::shuffle,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .testTag("discover_shuffle_button"),
                        ) {
                            Icon(
                                Icons.Default.Shuffle,
                                contentDescription = "Shuffle recipes",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            when (val s = state) {
                DiscoverViewModel.UiState.Loading -> item(span = { GridItemSpan(maxLineSpan) }) {
                    StatusBox(
                        title = "Loading the kitchen…",
                        body = "Warming up today's picks from onhandrecipes.blog.",
                        loading = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                is DiscoverViewModel.UiState.Error -> {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        StatusBox(
                            title = "Couldn't reach onhandrecipes.blog",
                            body = s.message,
                            icon = Icons.Outlined.CloudOff,
                            actionLabel = "Try again",
                            onAction = { viewModel.load(true) },
                        )
                    }
                    if (recentlyViewed.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            DiscoverRecentlyViewedStrip(
                                entries = recentlyViewed,
                                onOpenEntry = { entry ->
                                    if (entry.kind == "api") onOpenApiRecipe(entry.routeKey)
                                    else onOpenRecipe(entry.routeKey)
                                },
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }
                }

                is DiscoverViewModel.UiState.Ready -> {
                    val hasApiResults = (networkSearch as? DiscoverViewModel.NetworkSearchState.Ready)
                        ?.recipes?.isNotEmpty() == true
                    if (visible.isEmpty() && !hasApiResults) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            StatusBox(
                                title = "No recipes match",
                                body = "Try a different keyword, comma-separated ingredients, or clear the filters.",
                                icon = Icons.Outlined.SearchOff,
                                actionLabel = if (query.isNotBlank() || type != null) "Clear filters" else null,
                                onAction = {
                                    viewModel.setQuery("")
                                    if (type != null) viewModel.setType(type)
                                },
                            )
                        }
                    } else if (visible.isNotEmpty()) {
                        if (featuredItem != null) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "hero-${featuredItem.slug}") {
                                val isSaved = savedItems.any { it.slug == featuredItem.slug || it.id == featuredItem.id }
                                RecipeCard(
                                    item = featuredItem,
                                    featured = true,
                                    isSaved = isSaved,
                                    onToggleSave = favorites?.let { store ->
                                        {
                                            store.toggle(
                                                FavoritesStore.SavedRecipe(
                                                    id = featuredItem.id,
                                                    slug = featuredItem.slug,
                                                    name = featuredItem.name,
                                                    imageUrl = featuredItem.imageUrl,
                                                    type = featuredItem.type,
                                                    kind = "site",
                                                    kicker = featuredItem.cuisineLine,
                                                ),
                                            )
                                        }
                                    },
                                    onClick = { onOpenRecipe(featuredItem.slug) },
                                )
                            }
                        }

                        items(gridItems, key = { it.slug }) { item ->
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
private fun NetworkIngredientResultsSection(
    state: DiscoverViewModel.NetworkSearchState,
    savedItems: List<FavoritesStore.SavedRecipe>,
    onToggleSave: ((ApiRecipe) -> Unit)?,
    onRetry: () -> Unit,
    onOpenApiRecipe: (String) -> Unit,
) {
    when (state) {
        DiscoverViewModel.NetworkSearchState.Idle -> Unit
        DiscoverViewModel.NetworkSearchState.Loading -> {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = MaterialTheme.colorScheme.secondary,
                    strokeWidth = 2.dp,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "Checking kitchen API for ingredient matches…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        is DiscoverViewModel.NetworkSearchState.Ready -> {
            if (state.recipes.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Kicker("Ingredient matches (${state.recipes.size})")
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.recipes, key = { it.id }) { recipe ->
                            val isSaved = savedItems.any { it.id == recipe.id || it.routeKey == recipe.id }
                            DiscoverApiRecipeChipCard(
                                recipe = recipe,
                                isSaved = isSaved,
                                onToggleSave = onToggleSave?.let { toggle -> { toggle(recipe) } },
                                onClick = { onOpenApiRecipe(recipe.id) },
                            )
                        }
                    }
                }
            }
        }
        is DiscoverViewModel.NetworkSearchState.Unavailable -> {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                    .clickable { onRetry() }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    "Ingredient API: ${state.message}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.width(8.dp))
                Text("Retry", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
            }
        }
    }
}

@Composable
private fun DiscoverApiRecipeChipCard(
    recipe: ApiRecipe,
    isSaved: Boolean,
    onToggleSave: (() -> Unit)?,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .width(268.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(10.dp)
            .testTag("discover_api_recipe_${recipe.id}"),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(64.dp)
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
            if (recipe.image.isNotBlank()) {
                AsyncImage(
                    model = recipe.image,
                    contentDescription = recipe.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Column(Modifier.weight(1f)) {
            val sub = listOf(recipe.cuisine, recipe.category).filter { it.isNotBlank() }.joinToString(" · ")
            if (sub.isNotBlank()) {
                Text(
                    sub,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
            }
            Text(
                recipe.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${recipe.ingredients.size} ingredients",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                maxLines = 1,
            )
        }
        if (onToggleSave != null) {
            IconButton(
                onClick = onToggleSave,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("discover_api_save_${recipe.id}"),
            ) {
                Icon(
                    imageVector = if (isSaved) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = if (isSaved) "Remove from My Favorites" else "Add to My Favorites",
                    tint = if (isSaved) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun DiscoverRecentlyViewedStrip(
    entries: List<CachedRecipeEntity>,
    onOpenEntry: (CachedRecipeEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.testTag("discover_recently_viewed_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Kicker(stringResource(R.string.discover_recently_viewed_kicker))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(entries, key = { it.cacheKey }) { entry ->
                RecentlyViewedCard(
                    entry = entry,
                    onClick = { onOpenEntry(entry) },
                )
            }
        }
    }
}
