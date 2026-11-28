package com.onhandrecipes.mobile.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.onhandrecipes.mobile.data.model.IngredientLine
import com.onhandrecipes.mobile.data.model.RecipeDetail
import com.onhandrecipes.mobile.data.model.Step
import com.onhandrecipes.mobile.data.repo.FavoritesStore
import com.onhandrecipes.mobile.ui.components.Kicker
import com.onhandrecipes.mobile.ui.components.PrimaryButton
import com.onhandrecipes.mobile.ui.components.StatusBox
import com.onhandrecipes.mobile.ui.theme.Amber
import com.onhandrecipes.mobile.ui.theme.Cream
import com.onhandrecipes.mobile.ui.theme.CreamFaint
import com.onhandrecipes.mobile.ui.theme.CreamMuted
import com.onhandrecipes.mobile.ui.theme.Outline
import com.onhandrecipes.mobile.ui.theme.Surface
import com.onhandrecipes.mobile.ui.theme.SurfaceVariant

@Composable
fun DetailScreen(
    viewModel: DetailViewModel,
    favorites: FavoritesStore,
    onBack: () -> Unit,
    onOpenIngredients: (recipeId: String) -> Unit,
    onOpenHistory: (recipeId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsState()
    val saved by favorites.items.collectAsState()

    val detail = (state as? DetailViewModel.UiState.Ready)?.detail
    val isSaved = detail != null && saved.any { it.slug == detail.slug }

    Column(modifier.fillMaxWidth()) {
        // top bar
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Cream)
            }
            Spacer(Modifier.weight(1f))
            if (detail != null) {
                IconButton(onClick = {
                    favorites.toggle(
                        FavoritesStore.SavedRecipe(
                            id = detail.id,
                            slug = detail.slug,
                            name = detail.name,
                            imageUrl = detail.imageUrl,
                            type = "",
                        ),
                    )
                }) {
                    Icon(
                        if (isSaved) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (isSaved) "Remove from saved" else "Save",
                        tint = if (isSaved) Amber else Cream,
                    )
                }
            }
        }

        when (val s = state) {
            DetailViewModel.UiState.Loading -> StatusBox(
                title = "Loading recipe…",
                loading = true,
                modifier = Modifier.fillMaxWidth().padding(top = 60.dp),
            )

            is DetailViewModel.UiState.Error -> StatusBox(
                title = "Couldn't load this recipe",
                body = s.message,
                actionLabel = "Try again",
                onAction = { viewModel.load() },
                modifier = Modifier.fillMaxWidth().padding(top = 60.dp),
            )

            is DetailViewModel.UiState.Ready -> DetailBody(
                detail = s.detail,
                onOpenIngredients = { onOpenIngredients(s.detail.id) },
                onOpenHistory = { onOpenHistory(s.detail.id) },
            )
        }
    }
}

@Composable
private fun DetailBody(
    detail: RecipeDetail,
    onOpenIngredients: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                AsyncImage(
                    model = detail.imageUrl,
                    contentDescription = detail.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp),
                )
                Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                    if (detail.kicker.isNotBlank()) {
                        Kicker(detail.kicker)
                        Spacer(Modifier.height(10.dp))
                    }
                    Text(detail.name, style = MaterialTheme.typography.displaySmall, color = Cream)
                    if (detail.description.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            detail.description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = CreamMuted,
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (detail.kcal.isNotBlank()) MetaChip("${detail.kcal} kcal")
                        MetaChip("${detail.ingredientCount} ingredients")
                        MetaChip("${detail.stepCount} steps")
                    }
                }
            }
        }

        item {
            // The recipe's own research documents — the two sections of the site.
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PrimaryButton(
                    text = "Inside the ingredients",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenIngredients,
                )
                PrimaryButton(
                    text = "Food history",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenHistory,
                )
            }
        }

        if (detail.ingredients.isNotEmpty()) {
            item { DividerLabel("What you'll need") }
            items(detail.ingredients.size) { index ->
                IngredientRowLine(detail.ingredients[index])
            }
        }

        if (detail.steps.isNotEmpty()) {
            item { DividerLabel("Let's make it") }
            items(detail.steps.size) { index ->
                StepRow(detail.steps[index])
            }
        }
    }
}

/** LazyListScope.items(int) shim with a stable key. */
private fun androidx.compose.foundation.lazy.LazyListScope.items(
    count: Int,
    content: @Composable (Int) -> Unit,
) {
    repeat(count) { index -> item(key = "i-$index") { content(index) } }
}

@Composable
private fun MetaChip(text: String) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(SurfaceVariant)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = CreamMuted)
    }
}

@Composable
private fun DividerLabel(text: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) {
        HorizontalDivider(color = Outline)
        Spacer(Modifier.height(12.dp))
        Text(text, style = MaterialTheme.typography.headlineSmall, color = Cream)
    }
}

@Composable
private fun IngredientRowLine(line: IngredientLine) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier
                .padding(top = 7.dp)
                .size(6.dp)
                .clip(RoundedCornerShape(50))
                .background(Amber),
        )
        Spacer(Modifier.width(12.dp))
        Text(line.name, style = MaterialTheme.typography.bodyLarge, color = Cream, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End) {
            if (line.measure.isNotBlank()) {
                Text(line.measure, style = MaterialTheme.typography.bodyMedium, color = CreamMuted)
            }
            if (line.kcal != null) {
                Text(line.kcal, style = MaterialTheme.typography.labelSmall, color = CreamFaint)
            }
        }
    }
}

@Composable
private fun StepRow(step: Step) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(50))
                .background(Surface)
                .padding(1.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                step.number.ifBlank { "•" },
                style = MaterialTheme.typography.labelLarge,
                color = Amber,
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            step.text,
            style = MaterialTheme.typography.bodyLarge,
            color = Cream,
            modifier = Modifier.weight(1f),
        )
    }
}
