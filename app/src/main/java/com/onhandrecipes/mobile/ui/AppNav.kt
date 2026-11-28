package com.onhandrecipes.mobile.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.onhandrecipes.mobile.OnHandApplication
import com.onhandrecipes.mobile.ui.cookbooks.CookbookCreatorScreen
import com.onhandrecipes.mobile.ui.cookbooks.CookbookCreatorViewModel
import com.onhandrecipes.mobile.ui.cookbooks.CookbookReaderScreen
import com.onhandrecipes.mobile.ui.detail.DetailScreen
import com.onhandrecipes.mobile.ui.detail.DetailViewModel
import com.onhandrecipes.mobile.ui.discover.DiscoverScreen
import com.onhandrecipes.mobile.ui.discover.DiscoverViewModel
import com.onhandrecipes.mobile.ui.favorites.MyFavoritesScreen
import com.onhandrecipes.mobile.ui.favorites.MyFavoritesViewModel
import com.onhandrecipes.mobile.ui.groceries.GroceriesScreen
import com.onhandrecipes.mobile.ui.history.HistoryScreen
import com.onhandrecipes.mobile.ui.history.HistoryViewModel
import com.onhandrecipes.mobile.ui.ingredients.IngredientsScreen
import com.onhandrecipes.mobile.ui.ingredients.IngredientsViewModel
import com.onhandrecipes.mobile.ui.privacy.PrivacyPolicyScreen
import com.onhandrecipes.mobile.ui.saved.SavedScreen
import com.onhandrecipes.mobile.ui.saved.SavedViewModel
import com.onhandrecipes.mobile.ui.search.SearchScreen
import com.onhandrecipes.mobile.ui.search.SearchViewModel

private object Routes {
    const val DISCOVER = "discover"
    const val SEARCH = "search"
    const val SAVED = "saved"
    const val FAVORITES = "favorites"
    const val GROCERIES = "groceries"
    const val DETAIL = "detail/{kind}/{key}"
    const val INGREDIENTS = "ingredients/{recipeId}"
    const val HISTORY = "history/{recipeId}"
    const val COOKBOOK_CREATOR = "cookbook/create?id={cookbookId}"
    const val COOKBOOK_READER = "cookbook/read/{cookbookId}"
    const val PRIVACY = "privacy"

    fun detail(kind: String, key: String) = "detail/$kind/$key"
    fun ingredients(recipeId: String) = "ingredients/$recipeId"
    fun history(recipeId: String) = "history/$recipeId"
    fun cookbookCreator(cookbookId: String? = null) =
        if (cookbookId.isNullOrBlank()) "cookbook/create" else "cookbook/create?id=$cookbookId"
    fun cookbookReader(cookbookId: String) = "cookbook/read/$cookbookId"
}

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val TOP_TABS = listOf(
    NavTab(Routes.DISCOVER, "Discover", Icons.Filled.Explore, Icons.Outlined.Explore),
    NavTab(Routes.SEARCH, "Find", Icons.Filled.Search, Icons.Outlined.Search),
    NavTab(Routes.SAVED, "Saved", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
    NavTab(Routes.GROCERIES, "Groceries", Icons.Filled.ShoppingBasket, Icons.Outlined.ShoppingBasket),
)

@Composable
fun AppNav(isDarkTheme: Boolean = isSystemInDarkTheme()) {
    val context = LocalContext.current
    val app = context.applicationContext as OnHandApplication
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val groceries by app.shoppingList.items.collectAsState()
    val pendingGroceries = groceries.count { !it.checked }

    val showTopNav = currentRoute == Routes.DISCOVER ||
        currentRoute == Routes.SEARCH ||
        currentRoute == Routes.SAVED ||
        currentRoute == Routes.GROCERIES

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showTopNav && !useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        TOP_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navController.navigateToTab(tab.route) },
                                icon = {
                                    TabIcon(
                                        tab = tab,
                                        selected = selected,
                                        badgeCount = if (tab.route == Routes.GROCERIES) pendingGroceries else 0,
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = navItemColors(),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (showTopNav && useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        TOP_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navController.navigateToTab(tab.route) },
                                icon = {
                                    TabIcon(
                                        tab = tab,
                                        selected = selected,
                                        badgeCount = if (tab.route == Routes.GROCERIES) pendingGroceries else 0,
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = railItemColors(),
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.DISCOVER,
                    modifier = Modifier.weight(1f).fillMaxSize(),
                ) {
                    composable(Routes.DISCOVER) {
                        val vm: DiscoverViewModel = viewModel(
                            factory = SimpleVmFactory { DiscoverViewModel(app.repository) },
                        )
                        DiscoverScreen(
                            viewModel = vm,
                            favorites = app.favorites,
                            onOpenRecipe = { slug -> navController.navigate(Routes.detail("site", slug)) },
                            onOpenApiRecipe = { id -> navController.navigate(Routes.detail("api", id)) },
                            onOpenFavorites = { navController.navigate(Routes.FAVORITES) },
                            onOpenPrivacyPolicy = { navController.navigate(Routes.PRIVACY) },
                            isDarkTheme = isDarkTheme,
                            onToggleTheme = { app.themeStore.toggleLightDark(isDarkTheme) },
                        )
                    }

                    composable(Routes.SEARCH) {
                        val vm: SearchViewModel = viewModel(
                            factory = SimpleVmFactory { SearchViewModel(app.repository) },
                        )
                        SearchScreen(
                            viewModel = vm,
                            favorites = app.favorites,
                            onOpenRecipe = { slug -> navController.navigate(Routes.detail("site", slug)) },
                            onOpenApiRecipe = { id -> navController.navigate(Routes.detail("api", id)) },
                        )
                    }

                    composable(Routes.SAVED) {
                        val vm: SavedViewModel = viewModel(
                            factory = SimpleVmFactory { SavedViewModel(app.favorites, app.repository) },
                        )
                        SavedScreen(
                            viewModel = vm,
                            favorites = app.favorites,
                            cookbooksStore = app.cookbooks,
                            themeStore = app.themeStore,
                            onOpenRecipe = { kind, key -> navController.navigate(Routes.detail(kind, key)) },
                            onCreateCookbook = { navController.navigate(Routes.cookbookCreator()) },
                            onOpenCookbook = { id -> navController.navigate(Routes.cookbookReader(id)) },
                            onOpenFavorites = { navController.navigate(Routes.FAVORITES) },
                            onOpenPrivacyPolicy = { navController.navigate(Routes.PRIVACY) },
                        )
                    }

                    composable(Routes.FAVORITES) {
                        val vm: MyFavoritesViewModel = viewModel(
                            factory = SimpleVmFactory { MyFavoritesViewModel(app.favorites) },
                        )
                        MyFavoritesScreen(
                            viewModel = vm,
                            onBack = { navController.popBackStack() },
                            onOpenRecipe = { kind, key -> navController.navigate(Routes.detail(kind, key)) },
                        )
                    }

                    composable(Routes.GROCERIES) {
                        GroceriesScreen(store = app.shoppingList)
                    }

                    composable(
                        route = Routes.COOKBOOK_CREATOR,
                        arguments = listOf(
                            navArgument("cookbookId") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            },
                        ),
                    ) { entry ->
                        val cookbookId = entry.arguments?.getString("cookbookId")
                        val vm: CookbookCreatorViewModel = viewModel(
                            key = "cookbook-creator-${cookbookId ?: "new"}",
                            factory = SimpleVmFactory {
                                CookbookCreatorViewModel(
                                    repository = app.repository,
                                    favorites = app.favorites,
                                    cookbooksStore = app.cookbooks,
                                    editingCookbookId = cookbookId,
                                )
                            },
                        )
                        CookbookCreatorScreen(
                            viewModel = vm,
                            onBack = { navController.popBackStack() },
                            onSaved = { savedId ->
                                navController.popBackStack()
                                if (cookbookId == null) {
                                    navController.navigate(Routes.cookbookReader(savedId))
                                }
                            },
                        )
                    }

                    composable(
                        route = Routes.COOKBOOK_READER,
                        arguments = listOf(navArgument("cookbookId") { type = NavType.StringType }),
                    ) { entry ->
                        val cookbookId = entry.arguments?.getString("cookbookId").orEmpty()
                        CookbookReaderScreen(
                            cookbookId = cookbookId,
                            cookbooksStore = app.cookbooks,
                            repository = app.repository,
                            onBack = { navController.popBackStack() },
                            onEdit = { id -> navController.navigate(Routes.cookbookCreator(id)) },
                            onOpenRecipeDetail = { kind, key -> navController.navigate(Routes.detail(kind, key)) },
                        )
                    }

                    composable(
                        route = Routes.DETAIL,
                        arguments = listOf(
                            navArgument("kind") { type = NavType.StringType },
                            navArgument("key") { type = NavType.StringType },
                        ),
                    ) { entry ->
                        val kind = entry.arguments?.getString("kind").orEmpty()
                        val key = entry.arguments?.getString("key").orEmpty()
                        val vm: DetailViewModel = viewModel(
                            key = "detail-$kind-$key",
                            factory = SimpleVmFactory {
                                DetailViewModel(
                                    repo = app.repository,
                                    kind = kind,
                                    key = key,
                                    offlineLookup = app.favorites::getCachedDetail,
                                )
                            },
                        )
                        DetailScreen(
                            viewModel = vm,
                            favorites = app.favorites,
                            kind = kind,
                            shoppingList = app.shoppingList,
                            onBack = { navController.popBackStack() },
                            onOpenIngredients = { id -> navController.navigate(Routes.ingredients(id)) },
                            onOpenHistory = { id -> navController.navigate(Routes.history(id)) },
                        )
                    }

                    composable(
                        route = Routes.INGREDIENTS,
                        arguments = listOf(navArgument("recipeId") { type = NavType.StringType }),
                    ) { entry ->
                        val recipeId = entry.arguments?.getString("recipeId").orEmpty()
                        val vm: IngredientsViewModel = viewModel(
                            key = "ingredients-$recipeId",
                            factory = SimpleVmFactory { IngredientsViewModel(app.repository, recipeId) },
                        )
                        IngredientsScreen(viewModel = vm, onBack = { navController.popBackStack() })
                    }

                    composable(
                        route = Routes.HISTORY,
                        arguments = listOf(navArgument("recipeId") { type = NavType.StringType }),
                    ) { entry ->
                        val recipeId = entry.arguments?.getString("recipeId").orEmpty()
                        val vm: HistoryViewModel = viewModel(
                            key = "history-$recipeId",
                            factory = SimpleVmFactory { HistoryViewModel(app.repository, recipeId) },
                        )
                        HistoryScreen(viewModel = vm, onBack = { navController.popBackStack() })
                    }

                    composable(Routes.PRIVACY) {
                        PrivacyPolicyScreen(onBack = { navController.popBackStack() })
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIcon(tab: NavTab, selected: Boolean, badgeCount: Int) {
    val iconVector = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                ) {
                    Text(if (badgeCount > 99) "99+" else badgeCount.toString())
                }
            },
        ) {
            Icon(iconVector, contentDescription = null)
        }
    } else {
        Icon(iconVector, contentDescription = null)
    }
}

private fun androidx.navigation.NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun navItemColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
    selectedTextColor = MaterialTheme.colorScheme.onSurface,
    indicatorColor = MaterialTheme.colorScheme.primary,
    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
private fun railItemColors() = NavigationRailItemDefaults.colors(
    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
    selectedTextColor = MaterialTheme.colorScheme.onSurface,
    indicatorColor = MaterialTheme.colorScheme.primary,
    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
)
