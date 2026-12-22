package com.erencakir.bugundedoyduk.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface RecipeDao {
    @Query("SELECT * FROM recipes ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<RecipeEntity>>

    @Query("SELECT * FROM recipes WHERE source = :source ORDER BY createdAt DESC")
    fun observeBySource(source: String): Flow<List<RecipeEntity>>

    @Query("SELECT * FROM recipes WHERE authorUid = :authorUid ORDER BY createdAt DESC")
    fun observeByAuthorUid(authorUid: String): Flow<List<RecipeEntity>>

    @Query("SELECT COUNT(*) FROM recipes WHERE authorUid = :authorUid")
    fun observeCountByAuthorUid(authorUid: String): Flow<Int>

    @Query("SELECT * FROM recipes WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<RecipeEntity?>

    @Query("SELECT COUNT(*) FROM recipes WHERE source = 'SEED'")
    suspend fun countSeedRecipes(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(recipes: List<RecipeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(recipe: RecipeEntity)

    @Query("DELETE FROM recipes WHERE source = 'COMMUNITY'")
    suspend fun clearCommunityRecipes()

    @Transaction
    suspend fun replaceCommunityRecipes(recipes: List<RecipeEntity>) {
        clearCommunityRecipes()
        insertAll(recipes)
    }
}

@Dao
interface FavoriteDao {
    @Query("SELECT recipeId FROM favorites ORDER BY addedAt DESC")
    fun observeFavoriteIds(): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM favorites")
    fun observeFavoriteCount(): Flow<Int>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE recipeId = :recipeId)")
    fun observeIsFavorite(recipeId: String): Flow<Boolean>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(entity: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE recipeId = :recipeId")
    suspend fun removeFavorite(recipeId: String)
}

@Dao
interface PriceDao {
    @Query("SELECT * FROM ingredient_prices")
    fun observeAll(): Flow<List<IngredientPriceEntity>>

    @Query("SELECT * FROM ingredient_prices")
    suspend fun getAll(): List<IngredientPriceEntity>

    @Query("SELECT COUNT(*) FROM ingredient_prices")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(prices: List<IngredientPriceEntity>)
}

@Dao
interface UserAccountDao {
    @Query("SELECT * FROM user_accounts")
    suspend fun getAll(): List<UserAccountEntity>

    @Query("SELECT * FROM user_accounts WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun findByEmail(email: String): UserAccountEntity?

    @Query("SELECT * FROM user_accounts WHERE uid = :uid LIMIT 1")
    suspend fun findByUid(uid: String): UserAccountEntity?

    @Query("SELECT * FROM user_accounts WHERE uid = :uid LIMIT 1")
    fun observeByUid(uid: String): Flow<UserAccountEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(account: UserAccountEntity)

    @Query("DELETE FROM user_accounts WHERE uid = :uid")
    suspend fun deleteByUid(uid: String)
}

@Dao
interface CommentDao {
    @Query("SELECT * FROM recipe_comments WHERE recipeId = :recipeId ORDER BY createdAt DESC")
    fun observeForRecipe(recipeId: String): Flow<List<RecipeCommentEntity>>

    @Query("SELECT COUNT(*) FROM recipe_comments WHERE authorUid = :authorUid")
    fun observeCountByAuthorUid(authorUid: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(comment: RecipeCommentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(comments: List<RecipeCommentEntity>)

    @Query("DELETE FROM recipe_comments WHERE id = :commentId")
    suspend fun deleteById(commentId: String)

    @Query("DELETE FROM recipe_comments WHERE recipeId = :recipeId")
    suspend fun clearForRecipe(recipeId: String)

    @Transaction
    suspend fun replaceForRecipe(recipeId: String, comments: List<RecipeCommentEntity>) {
        clearForRecipe(recipeId)
        insertAll(comments)
    }
}

@Dao
interface ShoppingListDao {
    @Query("SELECT * FROM shopping_list_items ORDER BY isChecked ASC, updatedAt DESC")
    fun observeAll(): Flow<List<ShoppingListItemEntity>>

    @Query("SELECT COUNT(*) FROM shopping_list_items WHERE isChecked = 0")
    fun observeUncheckedCount(): Flow<Int>

    @Query("SELECT * FROM shopping_list_items WHERE normalizedKey = :key LIMIT 1")
    suspend fun findByKey(key: String): ShoppingListItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ShoppingListItemEntity)

    @Query("UPDATE shopping_list_items SET isChecked = :checked WHERE normalizedKey = :key")
    suspend fun setChecked(key: String, checked: Boolean)

    @Query("DELETE FROM shopping_list_items WHERE normalizedKey = :key")
    suspend fun deleteByKey(key: String)

    @Query("DELETE FROM shopping_list_items")
    suspend fun clearAll()
}
