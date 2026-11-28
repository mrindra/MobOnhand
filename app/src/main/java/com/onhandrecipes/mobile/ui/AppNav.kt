package com.onhandrecipes.mobile.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.onhandrecipes.mobile.OnHandApplication
import com.onhandrecipes.mobile.ui.detail.DetailScreen
import com.onhandrecipes.mobile.ui.detail.DetailViewModel
import com.onhandrecipes.mobile.ui.discover.DiscoverScreen
import com.onhandrecipes.mobile.ui.discover.DiscoverViewModel
import com.onhandrecipes.mobile.ui.history.HistoryScreen
import com.onhandrecipes.mobile.ui.history.HistoryViewModel
import com.onhandrecipes.mobile.ui.ingredients.IngredientsScreen
import com.onhandrecipes.mobile.ui.ingredients.IngredientsViewModel
import com.onhandrecipes.mobile.ui.saved.SavedScreen
import com.onhandrecipes.mobile.ui.saved.SavedViewModel
import com.onhandrecipes.mobile.ui.search.SearchScreen
import com.onhandrecipes.mobile.ui.search.SearchViewModel
import com.onhandrecipes.mobile.ui.theme.Amber
import com.onhandrecipes.mobile.ui.theme.CreamFaint
import com.onhandrecipes.mobile.ui.theme.Surface

private object Routes {
    const val DISCOVER = "discover"
    const val SEARCH = "search"
    const val SAVED = "saved"
    const val DETAIL = "detail/{kind}/{key}"
    const val INGREDIENTS = "ingredients/{recipeId}"
    const val HISTORY = "history/{recipeId}"
    fun detail(kind: String, key: String) = "detail/$kind/$key"
    fun ingredients(recipeId: String) = "ingredients/$recipeId"
    fun history(recipeId: String) = "history/$recipeId"
}

@Composable
fun AppNav() {
    val context = LocalContext.current
    val app = context.applicationContext as OnHandApplication
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val showBottomBar = currentRoute == Routes.DISCOVER ||
        currentRoute == Routes.SEARCH ||
        currentRoute == Routes.SAVED

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = Surface) {
                    NavigationBarItem(
                        selected = currentRoute == Routes.DISCOVER,
                        onClick = { navController.navigateToTab(Routes.DISCOVER) },
                        icon = { Icon(Icons.Filled.Explore, contentDescription = null) },
                        label = { Text("Discover") },
                        colors = navItemColors(),
                    )
                    NavigationBarItem(
                        selected = currentRoute == Routes.SEARCH,
                        onClick = { navController.navigateToTab(Routes.SEARCH) },
                        icon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        label = { Text("Find") },
                        colors = navItemColors(),
                    )
                    NavigationBarItem(
                        selected = currentRoute == Routes.SAVED,
                        onClick = { navController.navigateToTab(Routes.SAVED) },
                        icon = { Icon(Icons.Filled.FavoriteBorder, contentDescription = null) },
                        label = { Text("Saved") },
                        colors = navItemColors(),
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.DISCOVER,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Routes.DISCOVER) {
                val vm: DiscoverViewModel = viewModel(
                    factory = SimpleVmFactory { DiscoverViewModel(app.repository) },
                )
                DiscoverScreen(
                    viewModel = vm,
                    onOpenRecipe = { slug -> navController.navigate(Routes.detail("site", slug)) },
                )
            }

            composable(Routes.SEARCH) {
                val vm: SearchViewModel = viewModel(
                    factory = SimpleVmFactory { SearchViewModel(app.repository) },
                )
                SearchScreen(
                    viewModel = vm,
                    onOpenRecipe = { slug -> navController.navigate(Routes.detail("site", slug)) },
                    onOpenApiRecipe = { id -> navController.navigate(Routes.detail("api", id)) },
                )
            }

            composable(Routes.SAVED) {
                val vm: SavedViewModel = viewModel(
                    factory = SimpleVmFactory { SavedViewModel(app.favorites) },
                )
                SavedScreen(
                    viewModel = vm,
                    onOpenRecipe = { slug -> navController.navigate(Routes.detail("site", slug)) },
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
                    factory = SimpleVmFactory { DetailViewModel(app.repository, kind, key) },
                )
                DetailScreen(
                    viewModel = vm,
                    favorites = app.favorites,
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
        }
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
    selectedIconColor = Color.White,
    selectedTextColor = Color.White,
    indicatorColor = MaterialTheme.colorScheme.primary,
    unselectedIconColor = CreamFaint,
    unselectedTextColor = CreamFaint,
)
