package com.onhandrecipes.mobile.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.onhandrecipes.mobile.data.model.HistoryEntry
import com.onhandrecipes.mobile.ui.components.BulletLine
import com.onhandrecipes.mobile.ui.components.DocHeader
import com.onhandrecipes.mobile.ui.components.DocSectionTitle
import com.onhandrecipes.mobile.ui.components.DocTopBar
import com.onhandrecipes.mobile.ui.components.InfoChip
import com.onhandrecipes.mobile.ui.components.StatusBox

/**
 * "Food history" — where one dish comes from: its origin, a timeline of eras,
 * regional variants, tales and curiosities.
 * Data: `/media/recipes/<id>?field=food_history`.
 */
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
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
            HistoryViewModel.UiState.Loading -> item {
                StatusBox(
                    title = "Loading the food history…",
                    loading = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
                )
            }

            is HistoryViewModel.UiState.Error -> item {
                StatusBox(
                    title = "Couldn't load the food history",
                    body = s.message,
                    actionLabel = "Try again",
                    onAction = { viewModel.load() },
                    modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
                )
            }

            HistoryViewModel.UiState.Unavailable -> item {
                StatusBox(
                    title = "No history for this recipe yet",
                    body = "This recipe comes from a provider, so there is no researched " +
                        "food history for it.",
                    actionLabel = "Back to the recipe",
                    onAction = onBack,
                    modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
                )
            }

            is HistoryViewModel.UiState.Ready -> {
                val doc = s.doc
                item { DocHeader("Food history", doc.title) }
                doc.origin?.let { origin ->
                    item {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (origin.country.isNotBlank()) InfoChip(origin.country)
                            if (doc.timeline.isNotEmpty()) InfoChip("${doc.timeline.size} eras")
                        }
                    }
                    if (origin.details.isNotEmpty()) {
                        items(origin.details.size) { i -> BulletLine(origin.details[i]) }
                    }
                }

                if (doc.timeline.isNotEmpty()) {
                    item { DocSectionTitle("Timeline") }
                    items(doc.timeline.size) { i -> TimelineRow(doc.timeline[i], last = i == doc.timeline.lastIndex) }
                }
                if (doc.countryVariants.isNotEmpty()) {
                    item { DocSectionTitle("Regional variations") }
                    items(doc.countryVariants.size) { i -> EntryCard(doc.countryVariants[i]) }
                }
                if (doc.familySections.isNotEmpty()) {
                    item { DocSectionTitle("Family") }
                    items(doc.familySections.size) { i -> EntryCard(doc.familySections[i]) }
                }
                if (doc.talesLegends.isNotEmpty()) {
                    item { DocSectionTitle("Tales & legends") }
                    items(doc.talesLegends.size) { i -> EntryCard(doc.talesLegends[i]) }
                }
                if (doc.curiosities.isNotEmpty()) {
                    item { DocSectionTitle("Curiosities") }
                    items(doc.curiosities.size) { i -> EntryCard(doc.curiosities[i]) }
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

/** A timeline row: period label on the left rail, details on the right. */
@Composable
private fun TimelineRow(entry: HistoryEntry, last: Boolean) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .padding(top = 4.dp)
                    .size(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.secondary),
            )
            if (!last) {
                Box(
                    Modifier
                        .width(2.dp)
                        .height(64.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant),
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f).padding(bottom = 14.dp)) {
            if (entry.heading.isNotBlank()) {
                Text(
                    entry.heading,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
                Spacer(Modifier.height(5.dp))
            }
            Text(
                entry.details,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EntryCard(entry: HistoryEntry) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .padding(16.dp),
    ) {
        if (entry.heading.isNotBlank()) {
            Text(entry.heading, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(8.dp))
        }
        Text(entry.details, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
