package com.onhandrecipes.mobile.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RecipeCacheDao {

    @Query("SELECT * FROM cached_recipes ORDER BY lastViewedAtMillis DESC LIMIT :limit")
    fun observeRecentlyViewed(limit: Int = 30): Flow<List<CachedRecipeEntity>>

    @Query("SELECT * FROM cached_recipes WHERE cacheKey = :cacheKey LIMIT 1")
    suspend fun getRecipeByKey(cacheKey: String): CachedRecipeEntity?

    @Query("SELECT * FROM cached_recipes WHERE routeKey = :routeKey LIMIT 1")
    suspend fun getRecipeByRouteKey(routeKey: String): CachedRecipeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecipe(entity: CachedRecipeEntity)

    @Query("UPDATE cached_recipes SET lastViewedAtMillis = :timestamp WHERE cacheKey = :cacheKey")
    suspend fun touchRecipeViewed(cacheKey: String, timestamp: Long)

    @Query("DELETE FROM cached_recipes WHERE cacheKey = :cacheKey")
    suspend fun deleteRecipe(cacheKey: String)

    @Query("DELETE FROM cached_recipes")
    suspend fun clearRecentlyViewed()

    @Query("SELECT * FROM cached_catalogue")
    suspend fun getCatalogue(): List<CachedCatalogueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCatalogue(items: List<CachedCatalogueEntity>)

    @Query("DELETE FROM cached_catalogue")
    suspend fun clearCatalogue()
}
