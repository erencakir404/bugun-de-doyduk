package com.erencakir.bugundedoyduk.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        RecipeEntity::class,
        FavoriteEntity::class,
        IngredientPriceEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun recipeDao(): RecipeDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun priceDao(): PriceDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE recipes ADD COLUMN category TEXT NOT NULL DEFAULT 'YEMEK'"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE ingredient_prices ADD COLUMN bimPriceTl REAL NOT NULL DEFAULT 0.0"
                )
                db.execSQL(
                    "ALTER TABLE ingredient_prices ADD COLUMN sokPriceTl REAL NOT NULL DEFAULT 0.0"
                )
                db.execSQL(
                    "ALTER TABLE ingredient_prices ADD COLUMN a101PriceTl REAL NOT NULL DEFAULT 0.0"
                )
                db.execSQL(
                    "ALTER TABLE ingredient_prices ADD COLUMN kcalPerUnit REAL NOT NULL DEFAULT 0.0"
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE ingredient_prices ADD COLUMN packageLabel TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE ingredient_prices ADD COLUMN packageUnits REAL NOT NULL DEFAULT 1.0"
                )
                db.execSQL(
                    "ALTER TABLE ingredient_prices ADD COLUMN bimPackagePriceTl REAL NOT NULL DEFAULT 0.0"
                )
                db.execSQL(
                    "ALTER TABLE ingredient_prices ADD COLUMN sokPackagePriceTl REAL NOT NULL DEFAULT 0.0"
                )
                db.execSQL(
                    "ALTER TABLE ingredient_prices ADD COLUMN a101PackagePriceTl REAL NOT NULL DEFAULT 0.0"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "bugunde_doyduk.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
