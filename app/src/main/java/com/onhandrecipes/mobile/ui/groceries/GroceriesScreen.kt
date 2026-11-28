package com.onhandrecipes.mobile.ui.groceries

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.onhandrecipes.mobile.data.repo.ShoppingListStore
import com.onhandrecipes.mobile.ui.components.Kicker
import com.onhandrecipes.mobile.ui.components.StatusBox

@Composable
fun GroceriesScreen(
    store: ShoppingListStore,
    modifier: Modifier = Modifier,
) {
    val items by store.items.collectAsState()
    var newItemText by remember { mutableStateOf("") }

    val uncheckedCount = items.count { !it.checked }
    val checkedCount = items.count { it.checked }

    fun submitNewItem() {
        if (newItemText.isNotBlank()) {
            store.add(newItemText)
            newItemText = ""
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Column(Modifier.padding(top = 8.dp, bottom = 4.dp)) {
                Kicker("Market run")
                Spacer(Modifier.height(10.dp))
                Text(
                    "Grocery list",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    if (items.isEmpty()) {
                        "Add ingredients straight from any recipe or jot down pantry staples here."
                    } else {
                        "$uncheckedCount item${if (uncheckedCount == 1) "" else "s"} left to pick up."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = newItemText,
                        onValueChange = { newItemText = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("grocery_add_input"),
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
                                "Add an item (e.g. olive oil)",
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { submitNewItem() }),
                    )
                    IconButton(
                        onClick = { submitNewItem() },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primary)
                            .testTag("grocery_add_button"),
                    ) {
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = "Add grocery item",
                            tint = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
            }
        }

        if (checkedCount > 0 || items.isNotEmpty()) {
            item {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (checkedCount > 0) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
                                .clickable { store.clearChecked() }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                .testTag("clear_checked_groceries"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Filled.DeleteSweep,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Clear checked ($checkedCount)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                    if (items.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
                                .clickable { store.clearAll() }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                .testTag("clear_all_groceries"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "Clear all",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        if (items.isEmpty()) {
            item {
                StatusBox(
                    title = "Your basket is empty",
                    body = "Open a recipe and tap Groceries on the ingredient list, or type items above.",
                    icon = Icons.Outlined.ShoppingBasket,
                )
            }
        } else {
            items(items, key = { it.id }) { item ->
                GroceryRow(
                    item = item,
                    onToggle = { store.toggleChecked(item.id) },
                    onRemove = { store.remove(item.id) },
                )
            }
        }
    }
}

@Composable
private fun GroceryRow(
    item: ShoppingListStore.GroceryItem,
    onToggle: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (item.checked) {
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
            )
            .border(
                1.dp,
                if (item.checked) {
                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                },
                RoundedCornerShape(16.dp),
            )
            .clickable { onToggle() }
            .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(if (item.checked) MaterialTheme.colorScheme.tertiary else Color.Transparent)
                .border(
                    1.5.dp,
                    if (item.checked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (item.checked) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiary,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    item.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (item.checked) {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                )
                if (item.measure.isNotBlank()) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        item.measure,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    )
                }
            }
            if (item.recipeName.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    "For ${item.recipeName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f),
                )
            }
        }
        IconButton(
            onClick = onRemove,
            modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Remove item",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
