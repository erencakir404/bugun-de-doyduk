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
        IngredientPriceEntity::class,
        UserAccountEntity::class,
        RecipeCommentEntity::class,
        ShoppingListItemEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun recipeDao(): RecipeDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun priceDao(): PriceDao
    abstract fun userAccountDao(): UserAccountDao
    abstract fun commentDao(): CommentDao
    abstract fun shoppingListDao(): ShoppingListDao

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

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE recipes ADD COLUMN authorUid TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE recipes ADD COLUMN voiceNotePath TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE ingredient_prices ADD COLUMN marketOffersJson TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS user_accounts (
                        uid TEXT NOT NULL PRIMARY KEY,
                        email TEXT NOT NULL,
                        passwordHash TEXT NOT NULL,
                        displayName TEXT NOT NULL,
                        username TEXT NOT NULL,
                        university TEXT NOT NULL,
                        bio TEXT NOT NULL,
                        avatarColorIndex INTEGER NOT NULL,
                        isEmailVerified INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS recipe_comments (
                        id TEXT NOT NULL PRIMARY KEY,
                        recipeId TEXT NOT NULL,
                        authorUid TEXT NOT NULL,
                        authorName TEXT NOT NULL,
                        rating INTEGER NOT NULL,
                        text TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_recipe_comments_recipeId ON recipe_comments(recipeId)"
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS shopping_list_items (
                        normalizedKey TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        amount REAL NOT NULL,
                        unit TEXT NOT NULL,
                        isChecked INTEGER NOT NULL,
                        sourceRecipeTitle TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE recipes ADD COLUMN photoBase64 TEXT NOT NULL DEFAULT ''"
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
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
