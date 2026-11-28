package com.onhandrecipes.mobile.ui.saved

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onhandrecipes.mobile.R
import com.onhandrecipes.mobile.data.model.RecipeSummary
import com.onhandrecipes.mobile.data.repo.CookbooksStore
import com.onhandrecipes.mobile.data.repo.FavoritesStore
import com.onhandrecipes.mobile.data.repo.ThemeMode
import com.onhandrecipes.mobile.data.repo.ThemeStore
import com.onhandrecipes.mobile.ui.components.Kicker
import com.onhandrecipes.mobile.ui.components.Pill
import com.onhandrecipes.mobile.ui.components.RecipeCard
import com.onhandrecipes.mobile.ui.components.RecentlyViewedCard
import com.onhandrecipes.mobile.ui.components.StatusBox
import com.onhandrecipes.mobile.ui.cookbooks.CookbookCoverView

@Composable
fun SavedScreen(
    viewModel: SavedViewModel,
    onOpenRecipe: (kind: String, key: String) -> Unit,
    modifier: Modifier = Modifier,
    favorites: FavoritesStore? = null,
    cookbooksStore: CookbooksStore? = null,
    themeStore: ThemeStore? = null,
    onCreateCookbook: () -> Unit = {},
    onOpenCookbook: (cookbookId: String) -> Unit = {},
    onOpenFavorites: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {},
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val recentlyViewed by viewModel.recentlyViewed.collectAsStateWithLifecycle()
    val cookbooks = cookbooksStore?.cookbooks?.collectAsStateWithLifecycle()?.value ?: emptyList()
    val currentThemeMode = themeStore?.mode?.collectAsStateWithLifecycle()?.value ?: ThemeMode.SYSTEM
    var filterQuery by remember { mutableStateOf("") }

    val filtered = remember(items, filterQuery) {
        val q = filterQuery.trim().lowercase()
        if (q.isEmpty()) items else items.filter {
            it.name.lowercase().contains(q) || it.kicker.lowercase().contains(q)
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 165.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // ---- Custom Cookbooks Shelf ----
        if (cookbooksStore != null) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.padding(top = 8.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Kicker("Custom editions")
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "My cookbooks",
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.primary)
                                .clickable { onCreateCookbook() }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("new_cookbook_button"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Filled.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "New book",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))

                    if (cookbooks.isEmpty()) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                                .clickable { onCreateCookbook() }
                                .padding(16.dp)
                                .testTag("create_first_cookbook_card"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Design your own cookbook",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    "Bundle multiple recipes, pick a cover & interior template, and export as PDF.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(cookbooks, key = { it.id }) { book ->
                                Column(Modifier.width(146.dp)) {
                                    CookbookCoverView(
                                        cover = book.coverTemplate,
                                        title = book.title,
                                        subtitle = book.subtitle,
                                        author = book.author,
                                        recipeCount = book.recipes.size,
                                        compact = true,
                                        onClick = { onOpenCookbook(book.id) },
                                        modifier = Modifier.fillMaxWidth().testTag("cookbook_card_${book.id}"),
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        book.interiorTemplate.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }
            }
        }

        // ---- Recently Viewed Offline Cache (Room) ----
        if (recentlyViewed.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.padding(top = 4.dp, bottom = 8.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Kicker(stringResource(R.string.recently_viewed_kicker))
                            Spacer(Modifier.height(6.dp))
                            Text(
                                stringResource(R.string.recently_viewed_title),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        TextButton(
                            onClick = viewModel::clearRecent,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("clear_recently_viewed_button"),
                        ) {
                            Text(
                                stringResource(R.string.recently_viewed_clear),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        pluralStringResource(R.plurals.recently_viewed_subtitle, recentlyViewed.size, recentlyViewed.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(recentlyViewed, key = { it.cacheKey }) { entry ->
                            RecentlyViewedCard(
                                entry = entry,
                                onClick = { onOpenRecipe(entry.kind, entry.routeKey) },
                                onRemove = { viewModel.removeRecent(entry.cacheKey) },
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
        }

        // ---- My Favorites Collection Header ----
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.padding(top = 4.dp, bottom = 4.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Kicker(stringResource(R.string.my_favorites_kicker))
                        Spacer(Modifier.height(6.dp))
                        Text(
                            stringResource(R.string.my_favorites_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    TextButton(
                        onClick = onOpenFavorites,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("open_my_favorites_button"),
                    ) {
                        Text(
                            stringResource(R.string.my_favorites_open_collection),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    if (items.isEmpty()) {
                        stringResource(R.string.my_favorites_empty_body)
                    } else {
                        "${items.size} bookmarked recipe${if (items.size == 1) "" else "s"} in My Favorites. Tap one to open the full method."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (items.size > 2) {
                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        value = filterQuery,
                        onValueChange = { filterQuery = it },
                        modifier = Modifier.fillMaxWidth().testTag("saved_filter_input"),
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
                                stringResource(R.string.my_favorites_search_hint),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        },
                        trailingIcon = {
                            if (filterQuery.isNotEmpty()) {
                                IconButton(onClick = { filterQuery = "" }) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Clear",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        },
                        singleLine = true,
                    )
                }
            }
        }

        if (items.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                StatusBox(
                    title = "Nothing saved yet",
                    body = "Open any recipe and tap the heart to keep it in your offline library.",
                    icon = Icons.Outlined.BookmarkBorder,
                )
            }
        } else if (filtered.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                StatusBox(
                    title = "No matching saved recipes",
                    body = "Try another word or clear your filter.",
                    actionLabel = "Clear filter",
                    onAction = { filterQuery = "" },
                )
            }
        } else {
            items(filtered, key = { it.uniqueKey }) { saved ->
                RecipeCard(
                    item = RecipeSummary(
                        id = saved.id,
                        slug = saved.routeKey,
                        name = saved.name,
                        type = saved.type,
                        cuisineLine = saved.kicker,
                        description = "",
                        imageUrl = saved.imageUrl,
                    ),
                    isSaved = true,
                    onToggleSave = favorites?.let { store -> { store.toggle(saved) } },
                    onClick = { onOpenRecipe(saved.routeKind, saved.routeKey) },
                )
            }
        }

        // ---- Appearance / Theme Switcher ----
        if (themeStore != null) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                        .padding(16.dp)
                        .testTag("saved_theme_switcher_card"),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DarkMode,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.theme_appearance_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.theme_appearance_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            Pill(
                                text = mode.label,
                                selected = currentThemeMode == mode,
                                onClick = { themeStore.setMode(mode) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_mode_${mode.key}"),
                            )
                        }
                    }
                }
            }
        }

        // ---- Privacy & Data Safety ----
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 12.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    .clickable { onOpenPrivacyPolicy() }
                    .padding(16.dp)
                    .testTag("saved_privacy_policy_card"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Policy,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.privacy_policy_row_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.privacy_policy_row_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
