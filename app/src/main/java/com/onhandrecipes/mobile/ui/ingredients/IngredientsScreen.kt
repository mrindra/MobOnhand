package com.onhandrecipes.mobile.ui.ingredients

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.onhandrecipes.mobile.data.model.InsideIngredient
import com.onhandrecipes.mobile.ui.components.BulletLine
import com.onhandrecipes.mobile.ui.components.DocHeader
import com.onhandrecipes.mobile.ui.components.DocSectionTitle
import com.onhandrecipes.mobile.ui.components.DocTopBar
import com.onhandrecipes.mobile.ui.components.InfoChip
import com.onhandrecipes.mobile.ui.components.LabeledField
import com.onhandrecipes.mobile.ui.components.StatusBox

/**
 * "Inside the ingredients" — the research guide for one recipe: what every
 * ingredient is, its calories, what it is good for and bad for, and the mood it
 * supports. Data: `/media/recipes/<id>?field=inside_ingredients`.
 */
@Composable
fun IngredientsScreen(
    viewModel: IngredientsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsState()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item { DocTopBar(onBack = onBack) }

        when (val s = state) {
            IngredientsViewModel.UiState.Loading -> item {
                StatusBox(
                    title = "Loading the ingredient guide…",
                    loading = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
                )
            }

            is IngredientsViewModel.UiState.Error -> item {
                StatusBox(
                    title = "Couldn't load the ingredient guide",
                    body = s.message,
                    actionLabel = "Try again",
                    onAction = { viewModel.load() },
                    modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
                )
            }

            IngredientsViewModel.UiState.Unavailable -> item {
                StatusBox(
                    title = "No ingredient guide for this recipe",
                    body = "This recipe comes from a provider, so it has no researched " +
                        "ingredient breakdown yet.",
                    actionLabel = "Back to the recipe",
                    onAction = onBack,
                    modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
                )
            }

            is IngredientsViewModel.UiState.Ready -> {
                val doc = s.doc
                item { DocHeader("Inside the ingredients", doc.title, doc.intro) }
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        InfoChip("${doc.ingredients.size} ingredients")
                        if (doc.notes.isNotEmpty()) InfoChip("${doc.notes.size} notes")
                    }
                }
                items(doc.ingredients.size) { index ->
                    IngredientCard(doc.ingredients[index])
                }
                if (doc.notes.isNotEmpty()) {
                    item { DocSectionTitle("Notes") }
                    items(doc.notes.size) { i -> BulletLine(doc.notes[i]) }
                }
                val whenToMake = doc.moodMatch?.whenToMake.orEmpty()
                if (whenToMake.isNotEmpty()) {
                    item { DocSectionTitle("When to make it") }
                    items(whenToMake.size) { i -> BulletLine(whenToMake[i]) }
                }
                if (doc.sources.isNotEmpty()) {
                    item { DocSectionTitle("Sources") }
                    items(doc.sources.size) { i ->
                        BulletLine(
                            doc.sources[i],
                            accent = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IngredientCard(ingredient: InsideIngredient) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .padding(16.dp),
    ) {
        Text(
            ingredient.name,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (ingredient.calories.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            InfoChip(ingredient.calories)
        }
        LabeledField("What it is", ingredient.whatItIs)
        LabeledField("Good for", ingredient.goodFor, accent = MaterialTheme.colorScheme.tertiary)
        LabeledField("Bad for", ingredient.badFor, accent = MaterialTheme.colorScheme.primary)
        LabeledField("Mood", ingredient.mood)
    }
}
