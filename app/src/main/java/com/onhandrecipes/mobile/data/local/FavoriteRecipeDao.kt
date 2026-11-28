package com.onhandrecipes.mobile.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteRecipeDao {

    @Query("SELECT * FROM favorite_recipes ORDER BY favoritedAtMillis DESC")
    fun observeFavorites(): Flow<List<FavoriteRecipeEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_recipes WHERE uniqueKey = :uniqueKey)")
    fun observeIsFavorite(uniqueKey: String): Flow<Boolean>

    @Query("SELECT * FROM favorite_recipes WHERE uniqueKey = :uniqueKey LIMIT 1")
    suspend fun getFavorite(uniqueKey: String): FavoriteRecipeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFavorite(entity: FavoriteRecipeEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(entities: List<FavoriteRecipeEntity>)

    @Query("DELETE FROM favorite_recipes WHERE uniqueKey = :uniqueKey")
    suspend fun deleteFavorite(uniqueKey: String)

    @Query("DELETE FROM favorite_recipes")
    suspend fun clearFavorites()
}
