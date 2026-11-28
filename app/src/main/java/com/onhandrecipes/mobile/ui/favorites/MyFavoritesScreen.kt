package com.onhandrecipes.mobile.ui.favorites

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.onhandrecipes.mobile.R
import com.onhandrecipes.mobile.data.model.RecipeSummary
import com.onhandrecipes.mobile.ui.components.Kicker
import com.onhandrecipes.mobile.ui.components.Pill
import com.onhandrecipes.mobile.ui.components.RecipeCard
import com.onhandrecipes.mobile.ui.components.StatusBox
import kotlinx.coroutines.launch

private val FAVORITE_FILTER_TYPES = listOf("Food", "Cake", "Pastry", "Drink")

@Composable
fun MyFavoritesScreen(
    viewModel: MyFavoritesViewModel,
    onBack: () -> Unit,
    onOpenRecipe: (kind: String, key: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val allFavorites by viewModel.allFavorites.collectAsStateWithLifecycle()
    val filtered by viewModel.filteredFavorites.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val selectedType by viewModel.selectedType.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var confirmClear by remember { mutableStateOf(false) }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text(stringResource(R.string.my_favorites_clear_dialog_title)) },
            text = { Text(stringResource(R.string.my_favorites_clear_dialog_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClear = false
                        viewModel.clearAll()
                    },
                    modifier = Modifier.testTag("confirm_clear_favorites_button"),
                ) {
                    Text(stringResource(R.string.my_favorites_clear_confirm), color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text(stringResource(R.string.cancel_action), color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("my_favorites_back_button"),
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Spacer(Modifier.width(4.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.my_favorites_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "${allFavorites.size} bookmarked recipe${if (allFavorites.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (allFavorites.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            val nextOrder = if (sortOrder == MyFavoritesViewModel.SortOrder.RECENT) {
                                MyFavoritesViewModel.SortOrder.NAME
                            } else {
                                MyFavoritesViewModel.SortOrder.RECENT
                            }
                            viewModel.setSortOrder(nextOrder)
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("my_favorites_sort_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Sort,
                            contentDescription = "Sort: ${sortOrder.label}",
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    IconButton(
                        onClick = { confirmClear = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("my_favorites_clear_all_button"),
                    ) {
                        Icon(
                            Icons.Default.DeleteSweep,
                            contentDescription = "Clear My Favorites",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 165.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Filled.Favorite,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Kicker(stringResource(R.string.my_favorites_kicker))
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    stringResource(R.string.my_favorites_hero_body),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        if (allFavorites.isNotEmpty()) {
                            OutlinedTextField(
                                value = query,
                                onValueChange = viewModel::setQuery,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("my_favorites_search_input"),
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
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                    )
                                },
                                trailingIcon = {
                                    if (query.isNotEmpty()) {
                                        IconButton(onClick = { viewModel.setQuery("") }) {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = "Clear search",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                            )

                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Pill(
                                    text = "All",
                                    selected = selectedType == null,
                                    onClick = { viewModel.setType(null) },
                                )
                                FAVORITE_FILTER_TYPES.forEach { t ->
                                    Pill(
                                        text = t,
                                        selected = selectedType == t,
                                        onClick = { viewModel.setType(t) },
                                    )
                                }
                            }
                        }
                    }
                }

                if (allFavorites.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        StatusBox(
                            title = stringResource(R.string.my_favorites_empty_title),
                            body = stringResource(R.string.my_favorites_empty_body),
                            icon = Icons.Outlined.FavoriteBorder,
                            modifier = Modifier.testTag("my_favorites_empty_state"),
                        )
                    }
                } else if (filtered.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        StatusBox(
                            title = stringResource(R.string.my_favorites_no_matches_title),
                            body = stringResource(R.string.my_favorites_no_matches_body),
                            icon = Icons.Outlined.SearchOff,
                            actionLabel = "Clear filters",
                            onAction = {
                                viewModel.setQuery("")
                                if (selectedType != null) viewModel.setType(selectedType)
                            },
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
                                description = if (saved.hasOfflineSnapshot) "Saved for offline reading" else "",
                                imageUrl = saved.imageUrl,
                            ),
                            isSaved = true,
                            onToggleSave = {
                                viewModel.toggleFavorite(saved)
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    val result = snackbarHostState.showSnackbar(
                                        message = "Removed ${saved.name} from My Favorites",
                                        actionLabel = "Undo",
                                        duration = SnackbarDuration.Short,
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        viewModel.restoreFavorite(saved)
                                    }
                                }
                            },
                            onClick = { onOpenRecipe(saved.routeKind, saved.routeKey) },
                        )
                    }
                }
            }
        }
    }
}
