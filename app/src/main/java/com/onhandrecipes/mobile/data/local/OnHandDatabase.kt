package com.onhandrecipes.mobile.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CachedRecipeEntity::class,
        CachedCatalogueEntity::class,
        FavoriteRecipeEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class OnHandDatabase : RoomDatabase() {

    abstract fun recipeCacheDao(): RecipeCacheDao

    abstract fun favoriteRecipeDao(): FavoriteRecipeDao

    companion object {
        @Volatile
        private var INSTANCE: OnHandDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `favorite_recipes` (
                        `uniqueKey` TEXT NOT NULL,
                        `id` TEXT NOT NULL,
                        `slug` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `imageUrl` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `kind` TEXT NOT NULL,
                        `kicker` TEXT NOT NULL,
                        `cachedDetailJson` TEXT NOT NULL,
                        `favoritedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`uniqueKey`)
                    )
                    """.trimIndent(),
                )
            }
        }

        fun getInstance(context: Context): OnHandDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    OnHandDatabase::class.java,
                    "onhand_recipes.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
