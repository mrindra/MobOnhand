package com.onhandrecipes.mobile

import android.app.Application
import com.onhandrecipes.mobile.data.local.OnHandDatabase
import com.onhandrecipes.mobile.data.repo.CookbooksStore
import com.onhandrecipes.mobile.data.repo.FavoritesStore
import com.onhandrecipes.mobile.data.repo.RecipeRepository
import com.onhandrecipes.mobile.data.repo.ShoppingListStore
import com.onhandrecipes.mobile.data.repo.ThemeStore

/** Minimal manual DI: Room database + repository + local stores for the whole app. */
class OnHandApplication : Application() {

    lateinit var database: OnHandDatabase
        private set

    lateinit var repository: RecipeRepository
        private set

    lateinit var favorites: FavoritesStore
        private set

    lateinit var shoppingList: ShoppingListStore
        private set

    lateinit var cookbooks: CookbooksStore
        private set

    lateinit var themeStore: ThemeStore
        private set

    override fun onCreate() {
        super.onCreate()
        database = OnHandDatabase.getInstance(this)
        repository = RecipeRepository(cacheDao = database.recipeCacheDao())
        favorites = FavoritesStore(this, database.favoriteRecipeDao())
        shoppingList = ShoppingListStore(this)
        cookbooks = CookbooksStore(this)
        themeStore = ThemeStore(this)
    }
}
