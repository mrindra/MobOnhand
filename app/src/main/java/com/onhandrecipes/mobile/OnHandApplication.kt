package com.onhandrecipes.mobile

import android.app.Application
import com.onhandrecipes.mobile.data.repo.FavoritesStore
import com.onhandrecipes.mobile.data.repo.RecipeRepository

/** Minimal manual DI: one repository + one favorites store for the whole app. */
class OnHandApplication : Application() {

    lateinit var repository: RecipeRepository
        private set

    lateinit var favorites: FavoritesStore
        private set

    override fun onCreate() {
        super.onCreate()
        repository = RecipeRepository()
        favorites = FavoritesStore(this)
    }
}
