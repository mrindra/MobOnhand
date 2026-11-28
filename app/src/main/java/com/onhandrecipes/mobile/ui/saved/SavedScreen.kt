package com.onhandrecipes.mobile.ui.saved

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.onhandrecipes.mobile.data.model.RecipeSummary
import com.onhandrecipes.mobile.ui.components.Kicker
import com.onhandrecipes.mobile.ui.components.RecipeCard
import com.onhandrecipes.mobile.ui.components.StatusBox
import com.onhandrecipes.mobile.ui.theme.Cream
import com.onhandrecipes.mobile.ui.theme.CreamMuted

@Composable
fun SavedScreen(
    viewModel: SavedViewModel,
    onOpenRecipe: (slug: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val items by viewModel.items.collectAsState()

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.padding(top = 8.dp, bottom = 8.dp)) {
                Kicker("Kept for later")
                Spacer(Modifier.height(10.dp))
                Text("Your cookbook", style = MaterialTheme.typography.displaySmall, color = Cream)
                Spacer(Modifier.height(8.dp))
                Text(
                    if (items.isEmpty()) {
                        "Recipes you save appear here — even without a connection."
                    } else {
                        "${items.size} saved recipe${if (items.size == 1) "" else "s"}. Tap one to open the full method."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = CreamMuted,
                )
            }
        }

        if (items.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                StatusBox(
                    title = "Nothing saved yet",
                    body = "Open any recipe and tap the heart to keep it here.",
                )
            }
        } else {
            items(items, key = { it.slug }) { saved ->
                RecipeCard(
                    item = RecipeSummary(
                        id = saved.id,
                        slug = saved.slug,
                        name = saved.name,
                        type = saved.type,
                        cuisineLine = "",
                        description = "",
                        imageUrl = saved.imageUrl,
                    ),
                    onClick = { onOpenRecipe(saved.slug) },
                )
            }
        }
    }
}
