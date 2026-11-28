package com.onhandrecipes.mobile.ui.discover

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.onhandrecipes.mobile.ui.components.Kicker
import com.onhandrecipes.mobile.ui.components.Pill
import com.onhandrecipes.mobile.ui.components.RecipeCard
import com.onhandrecipes.mobile.ui.components.StatusBox
import com.onhandrecipes.mobile.ui.theme.Amber
import com.onhandrecipes.mobile.ui.theme.Cream
import com.onhandrecipes.mobile.ui.theme.CreamMuted
import com.onhandrecipes.mobile.ui.theme.CreamFaint

private val FILTER_TYPES = listOf("Food", "Cake", "Pastry", "Drink")

@Composable
fun DiscoverScreen(
    viewModel: DiscoverViewModel,
    onOpenRecipe: (slug: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsState()
    val visible by viewModel.visible.collectAsState()
    val query by viewModel.query.collectAsState()
    val type by viewModel.type.collectAsState()

    val gridState = rememberLazyGridState()

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        state = gridState,
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.padding(top = 12.dp, bottom = 4.dp)) {
                Kicker("Your kitchen. Endless possibilities.")
                Spacer(Modifier.height(10.dp))
                Text(
                    "Good food starts\nwith what's on hand.",
                    style = MaterialTheme.typography.displaySmall,
                    color = Cream,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "A few ingredients, a world of possibilities. Twenty recipes picked for " +
                        "today from the OnHandRecipes kitchen — food, cake, pastry and drinks.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = CreamMuted,
                )
                Spacer(Modifier.height(18.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = viewModel::setQuery,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search by name or cuisine", color = CreamFaint) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Amber) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Pill(text = "All", selected = type == null, onClick = { viewModel.setType(null) })
                    FILTER_TYPES.forEach { t ->
                        Pill(text = t, selected = type == t, onClick = { viewModel.setType(t) })
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Recipe of the day",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Cream,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            if (query.isBlank() && type == null) {
                                "A fresh random pick, refreshed daily"
                            } else {
                                "Random pick from your filter"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = CreamFaint,
                        )
                    }
                    IconButton(onClick = viewModel::shuffle) {
                        Icon(
                            Icons.Default.Shuffle,
                            contentDescription = "Shuffle recipes",
                            tint = Amber,
                        )
                    }
                }
            }
        }

        when (val s = state) {
            DiscoverViewModel.UiState.Loading -> item(span = { GridItemSpan(maxLineSpan) }) {
                StatusBox(title = "Loading the kitchen…", loading = true, modifier = Modifier.fillMaxWidth())
            }

            is DiscoverViewModel.UiState.Error -> item(span = { GridItemSpan(maxLineSpan) }) {
                StatusBox(
                    title = "Couldn't reach onhandrecipes.blog",
                    body = s.message,
                    actionLabel = "Try again",
                    onAction = { viewModel.load(true) },
                )
            }

            is DiscoverViewModel.UiState.Ready -> {
                if (visible.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        StatusBox(
                            title = "No recipes match",
                            body = "Try a different name or clear the filters.",
                        )
                    }
                } else {
                    items(visible, key = { it.slug }) { item ->
                        RecipeCard(item = item, onClick = { onOpenRecipe(item.slug) })
                    }
                }
            }
        }
    }
}
