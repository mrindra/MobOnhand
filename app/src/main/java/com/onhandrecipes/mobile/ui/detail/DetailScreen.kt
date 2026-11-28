package com.onhandrecipes.mobile.ui.detail

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.onhandrecipes.mobile.data.model.IngredientLine
import com.onhandrecipes.mobile.data.model.RecipeDetail
import com.onhandrecipes.mobile.data.model.Step
import com.onhandrecipes.mobile.data.repo.FavoritesStore
import com.onhandrecipes.mobile.data.repo.ShoppingListStore
import com.onhandrecipes.mobile.ui.components.Kicker
import com.onhandrecipes.mobile.ui.components.Pill
import com.onhandrecipes.mobile.ui.components.PrimaryButton
import com.onhandrecipes.mobile.ui.components.StatusBox
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SCALE_OPTIONS = listOf(0.5 to "½×", 1.0 to "1×", 2.0 to "2×", 3.0 to "3×")

@Composable
fun DetailScreen(
    viewModel: DetailViewModel,
    favorites: FavoritesStore,
    onBack: () -> Unit,
    onOpenIngredients: (recipeId: String) -> Unit,
    onOpenHistory: (recipeId: String) -> Unit,
    modifier: Modifier = Modifier,
    kind: String = "site",
    shoppingList: ShoppingListStore? = null,
) {
    val state by viewModel.state.collectAsState()
    val saved by favorites.items.collectAsState()
    val context = LocalContext.current
    val view = LocalView.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val detail = (state as? DetailViewModel.UiState.Ready)?.detail
    val isSaved = detail != null && saved.any {
        (detail.slug.isNotBlank() && it.slug == detail.slug) ||
            (detail.id.isNotBlank() && it.id == detail.id)
    }

    var keepScreenOn by remember { mutableStateOf(false) }
    DisposableEffect(keepScreenOn, view) {
        view.keepScreenOn = keepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    // Built-in multi-timer kitchen countdown state
    var timers by remember { mutableStateOf<List<KitchenTimer>>(emptyList()) }
    var selectedTimerId by remember { mutableStateOf<String?>(null) }
    var showTimerSheet by remember { mutableStateOf(false) }

    val hasRunningTimer = timers.any { it.isRunning && it.remainingSeconds > 0 }
    LaunchedEffect(hasRunningTimer) {
        if (!hasRunningTimer) return@LaunchedEffect
        while (true) {
            delay(1000L)
            val (nextTimers, newlyFinished) = KitchenTimerEngine.tick(timers)
            timers = nextTimers
            if (newlyFinished.isNotEmpty()) {
                playTimerFinishedAlert(context)
                val labels = newlyFinished.joinToString(", ") { it.label }
                scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar("Timer finished: $labels")
                }
            }
            if (nextTimers.none { it.isRunning && it.remainingSeconds > 0 }) break
        }
    }

    if (showTimerSheet && detail != null) {
        KitchenTimerSheet(
            steps = detail.steps,
            timers = timers,
            onStartTimer = { label, stepNum, seconds ->
                val (next, id) = KitchenTimerEngine.startOrRestart(
                    timers = timers,
                    label = label,
                    stepNumber = stepNum,
                    durationSeconds = seconds,
                )
                timers = next
                selectedTimerId = id
            },
            onTogglePlay = { id -> timers = KitchenTimerEngine.togglePlayPause(timers, id) },
            onAdjustSeconds = { id, delta -> timers = KitchenTimerEngine.adjustSeconds(timers, id, delta) },
            onReset = { id -> timers = KitchenTimerEngine.reset(timers, id) },
            onDismiss = { id ->
                timers = KitchenTimerEngine.dismiss(timers, id)
                if (selectedTimerId == id) selectedTimerId = timers.firstOrNull()?.id
            },
            onClose = { showTimerSheet = false },
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            AnimatedVisibility(
                visible = timers.isNotEmpty(),
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                KitchenTimerBottomBar(
                    timers = timers,
                    selectedTimerId = selectedTimerId,
                    onSelectTimer = { selectedTimerId = it },
                    onTogglePlay = { id -> timers = KitchenTimerEngine.togglePlayPause(timers, id) },
                    onAdjustSeconds = { id, delta -> timers = KitchenTimerEngine.adjustSeconds(timers, id, delta) },
                    onReset = { id -> timers = KitchenTimerEngine.reset(timers, id) },
                    onDismiss = { id ->
                        timers = KitchenTimerEngine.dismiss(timers, id)
                        if (selectedTimerId == id) selectedTimerId = timers.firstOrNull()?.id
                    },
                    onExpandSheet = { showTimerSheet = true },
                )
            }
        },
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Top bar with Back, Kitchen Timer, Cook Mode, Share, and Favorite
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("detail_back_button"),
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Spacer(Modifier.weight(1f))
                if (detail != null) {
                    IconButton(
                        onClick = { showTimerSheet = true },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("detail_timer_button"),
                    ) {
                        if (timers.isNotEmpty()) {
                            val hasFinished = timers.any { it.isFinished }
                            BadgedBox(
                                badge = {
                                    Badge(
                                        containerColor = if (hasFinished) {
                                            MaterialTheme.colorScheme.tertiary
                                        } else {
                                            MaterialTheme.colorScheme.secondary
                                        },
                                        contentColor = if (hasFinished) {
                                            MaterialTheme.colorScheme.onTertiary
                                        } else {
                                            MaterialTheme.colorScheme.onSecondary
                                        },
                                    ) {
                                        Text(timers.size.toString())
                                    }
                                },
                            ) {
                                Icon(
                                    Icons.Filled.Timer,
                                    contentDescription = "Kitchen timers (${timers.size} active)",
                                    tint = MaterialTheme.colorScheme.secondary,
                                )
                            }
                        } else {
                            Icon(
                                Icons.Filled.Timer,
                                contentDescription = "Open kitchen timers",
                                tint = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            keepScreenOn = !keepScreenOn
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (keepScreenOn) "Cook Mode on — screen stays awake" else "Cook Mode off",
                                )
                            }
                        },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("cook_mode_button"),
                    ) {
                        Icon(
                            if (keepScreenOn) Icons.Filled.LightMode else Icons.Outlined.LightMode,
                            contentDescription = if (keepScreenOn) "Disable Cook Mode" else "Keep screen awake while cooking",
                            tint = if (keepScreenOn) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    IconButton(
                        onClick = {
                            val shareText = buildShareText(detail)
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, detail.name)
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share recipe"))
                        },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("share_recipe_button"),
                    ) {
                        Icon(
                            Icons.Filled.Share,
                            contentDescription = "Share recipe",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    IconButton(
                        onClick = {
                            val wasSaved = isSaved
                            favorites.toggleDetail(detail, kind)
                            scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                snackbarHostState.showSnackbar(
                                    if (wasSaved) "Removed from My Favorites" else "Saved to My Favorites",
                                )
                            }
                        },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("detail_save_button"),
                    ) {
                        Icon(
                            if (isSaved) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = if (isSaved) "Remove from My Favorites" else "Add to My Favorites",
                            tint = if (isSaved) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
            }

            when (val s = state) {
                DetailViewModel.UiState.Loading -> StatusBox(
                    title = "Loading recipe…",
                    loading = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 48.dp),
                )

                is DetailViewModel.UiState.Error -> StatusBox(
                    title = "Couldn't load this recipe",
                    body = s.message,
                    actionLabel = "Try again",
                    onAction = { viewModel.load() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 48.dp),
                )

                is DetailViewModel.UiState.Ready -> DetailBody(
                    detail = s.detail,
                    timers = timers,
                    onOpenIngredients = { onOpenIngredients(s.detail.id) },
                    onOpenHistory = { onOpenHistory(s.detail.id) },
                    onStartStepTimer = { stepNumber, seconds ->
                        val label = "Step $stepNumber"
                        val id = KitchenTimerEngine.stepTimerId(stepNumber, seconds)
                        val (next, startedId) = KitchenTimerEngine.startOrRestart(
                            timers = timers,
                            label = label,
                            stepNumber = stepNumber,
                            durationSeconds = seconds,
                            id = id,
                        )
                        timers = next
                        selectedTimerId = startedId
                    },
                    onToggleTimer = { id ->
                        timers = KitchenTimerEngine.togglePlayPause(timers, id)
                        selectedTimerId = id
                    },
                    onOpenTimerSheet = { showTimerSheet = true },
                    onAddToGroceries = shoppingList?.let { store ->
                        { items ->
                            val added = store.addFromRecipe(s.detail.name, items)
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    if (added > 0) {
                                        "Added $added ingredient${if (added == 1) "" else "s"} to Groceries"
                                    } else {
                                        "All ingredients are already in Groceries"
                                    },
                                )
                            }
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun DetailBody(
    detail: RecipeDetail,
    timers: List<KitchenTimer>,
    onOpenIngredients: () -> Unit,
    onOpenHistory: () -> Unit,
    onStartStepTimer: (stepNumber: String, seconds: Int) -> Unit,
    onToggleTimer: (timerId: String) -> Unit,
    onOpenTimerSheet: () -> Unit,
    onAddToGroceries: ((List<IngredientLine>) -> Unit)?,
) {
    var scaleMultiplier by remember(detail.id, detail.slug) { mutableDoubleStateOf(1.0) }
    var checkedIngredients by remember(detail.id, detail.slug) { mutableStateOf(emptySet<Int>()) }
    var completedSteps by remember(detail.id, detail.slug) { mutableStateOf(emptySet<Int>()) }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    MaterialTheme.colorScheme.surfaceContainerHighest,
                                ),
                            ),
                        ),
                ) {
                    Icon(
                        Icons.Outlined.RestaurantMenu,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(44.dp).align(Alignment.Center),
                    )
                    if (detail.imageUrl.isNotBlank()) {
                        AsyncImage(
                            model = detail.imageUrl,
                            contentDescription = detail.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Box(
                        Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    0.45f to Color.Transparent,
                                    1f to Color(0xB80B1622),
                                ),
                            ),
                    )
                }
                Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                    if (detail.kicker.isNotBlank()) {
                        Kicker(detail.kicker)
                        Spacer(Modifier.height(10.dp))
                    }
                    Text(
                        detail.name,
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (detail.description.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            detail.description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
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
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PrimaryButton(
                    text = "Inside the ingredients",
                    modifier = Modifier.weight(1f).testTag("inside_ingredients_button"),
                    onClick = onOpenIngredients,
                )
                PrimaryButton(
                    text = "Food history",
                    modifier = Modifier.weight(1f).testTag("food_history_button"),
                    onClick = onOpenHistory,
                )
            }
        }

        if (detail.ingredients.isNotEmpty()) {
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(14.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "What you'll need",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                "${checkedIngredients.size} of ${detail.ingredients.size} prepped · Tap to check off",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                            )
                        }
                        if (onAddToGroceries != null) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
                                    .clickable {
                                        val remaining = detail.ingredients.filterIndexed { idx, _ ->
                                            idx !in checkedIngredients
                                        }.map { line ->
                                            line.copy(measure = RecipeCookingUtils.scaleMeasure(line.measure, scaleMultiplier))
                                        }
                                        onAddToGroceries(remaining.ifEmpty { detail.ingredients })
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("add_to_groceries_button"),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Filled.AddShoppingCart,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "Groceries",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Kicker("Scale", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f))
                        Spacer(Modifier.width(4.dp))
                        SCALE_OPTIONS.forEach { (factor, label) ->
                            Pill(
                                text = label,
                                selected = scaleMultiplier == factor,
                                onClick = { scaleMultiplier = factor },
                            )
                        }
                    }
                }
            }
            items(detail.ingredients.size) { index ->
                val line = detail.ingredients[index]
                val scaledMeasure = RecipeCookingUtils.scaleMeasure(line.measure, scaleMultiplier)
                IngredientRowLine(
                    line = line.copy(measure = scaledMeasure),
                    checked = index in checkedIngredients,
                    onToggle = {
                        checkedIngredients = if (index in checkedIngredients) {
                            checkedIngredients - index
                        } else {
                            checkedIngredients + index
                        }
                    },
                )
            }
        }

        if (detail.steps.isNotEmpty()) {
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(14.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Let's make it",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                "${completedSteps.size} of ${detail.steps.size} steps done · Tap a step as you cook",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
                                .clickable { onOpenTimerSheet() }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("steps_open_timer_sheet_button"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Filled.Timer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (timers.isEmpty()) "Timer" else "Timers (${timers.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                }
            }
            items(detail.steps.size) { index ->
                val step = detail.steps[index]
                val stepNum = step.number.ifBlank { "${index + 1}" }
                val stepTimers = remember(step.text) {
                    RecipeCookingUtils.extractStepTimers(step.text)
                }
                StepRow(
                    step = step,
                    stepNum = stepNum,
                    completed = index in completedSteps,
                    stepTimers = stepTimers,
                    activeTimers = timers,
                    onToggleComplete = {
                        completedSteps = if (index in completedSteps) {
                            completedSteps - index
                        } else {
                            completedSteps + index
                        }
                    },
                    onStartTimer = { seconds -> onStartStepTimer(stepNum, seconds) },
                    onToggleTimer = onToggleTimer,
                )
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
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun IngredientRowLine(
    line: IngredientLine,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 3.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (checked) {
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
            )
            .border(
                1.dp,
                if (checked) {
                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                },
                RoundedCornerShape(14.dp),
            )
            .clickable { onToggle() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (checked) MaterialTheme.colorScheme.tertiary else Color.Transparent)
                .border(
                    1.5.dp,
                    if (checked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            line.name,
            style = MaterialTheme.typography.bodyLarge,
            color = if (checked) {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End) {
            if (line.measure.isNotBlank()) {
                Text(
                    line.measure,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (checked) {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            if (line.kcal != null) {
                Text(
                    line.kcal,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepRow(
    step: Step,
    stepNum: String,
    completed: Boolean,
    stepTimers: List<RecipeCookingUtils.StepTimerSuggestion>,
    activeTimers: List<KitchenTimer>,
    onToggleComplete: () -> Unit,
    onStartTimer: (Int) -> Unit,
    onToggleTimer: (String) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (completed) {
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
            )
            .border(
                1.dp,
                if (completed) {
                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                },
                RoundedCornerShape(16.dp),
            )
            .clickable { onToggleComplete() }
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(
                        if (completed) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (completed) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiary,
                        modifier = Modifier.size(16.dp),
                    )
                } else {
                    Text(
                        step.number.ifBlank { "•" },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Text(
                step.text,
                style = MaterialTheme.typography.bodyLarge,
                color = if (completed) {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.weight(1f),
            )
        }
        if (stepTimers.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            FlowRow(
                modifier = Modifier.padding(start = 42.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                stepTimers.forEach { suggestion ->
                    val timerId = KitchenTimerEngine.stepTimerId(stepNum, suggestion.durationSeconds)
                    val active = activeTimers.firstOrNull { it.id == timerId }
                    val borderColor = when {
                        active?.isFinished == true -> MaterialTheme.colorScheme.tertiary
                        active != null -> MaterialTheme.colorScheme.secondary
                        else -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
                    }
                    val bgColor = when {
                        active?.isFinished == true -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)
                        active != null -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                    val contentColor = if (active?.isFinished == true) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.secondary
                    }

                    Row(
                        Modifier
                            .clip(RoundedCornerShape(50))
                            .background(bgColor)
                            .border(1.dp, borderColor, RoundedCornerShape(50))
                            .clickable {
                                if (active == null || active.isFinished) {
                                    onStartTimer(suggestion.durationSeconds)
                                } else {
                                    onToggleTimer(active.id)
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("step_${stepNum}_timer_${suggestion.durationSeconds}"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = when {
                                active == null -> Icons.Filled.Timer
                                active.isFinished -> Icons.Filled.Replay
                                active.isRunning -> Icons.Filled.Pause
                                else -> Icons.Filled.PlayArrow
                            },
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = when {
                                active == null -> "Start ${suggestion.displayLabel} timer"
                                active.isFinished -> "Done! Restart ${suggestion.displayLabel}"
                                active.isRunning -> "${RecipeCookingUtils.formatCountdown(active.remainingSeconds)} · Pause"
                                else -> "${RecipeCookingUtils.formatCountdown(active.remainingSeconds)} · Resume"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = contentColor,
                        )
                    }
                }
            }
        }
    }
}

private fun buildShareText(detail: RecipeDetail): String = buildString {
    appendLine(detail.name)
    if (detail.kicker.isNotBlank()) appendLine(detail.kicker)
    appendLine()
    if (detail.ingredients.isNotEmpty()) {
        appendLine("Ingredients:")
        detail.ingredients.forEach { ing ->
            val measure = if (ing.measure.isNotBlank()) " (${ing.measure})" else ""
            appendLine("• ${ing.name}$measure")
        }
        appendLine()
    }
    if (detail.steps.isNotEmpty()) {
        appendLine("Method:")
        detail.steps.forEachIndexed { idx, step ->
            val num = step.number.ifBlank { "${idx + 1}" }
            appendLine("$num. ${step.text}")
        }
    }
}
