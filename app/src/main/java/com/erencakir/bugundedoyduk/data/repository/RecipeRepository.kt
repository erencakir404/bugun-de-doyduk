package com.erencakir.bugundedoyduk.data.repository

import com.erencakir.bugundedoyduk.data.local.FavoriteDao
import com.erencakir.bugundedoyduk.data.local.FavoriteEntity
import com.erencakir.bugundedoyduk.data.local.RecipeDao
import com.erencakir.bugundedoyduk.data.local.SeedManager
import com.erencakir.bugundedoyduk.data.local.toDomain
import com.erencakir.bugundedoyduk.data.model.RecipeSource
import com.erencakir.bugundedoyduk.data.price.PriceSource
import com.erencakir.bugundedoyduk.domain.CostCalculator
import com.erencakir.bugundedoyduk.domain.RecipeWithCost
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class RecipeRepository(
    private val recipeDao: RecipeDao,
    private val favoriteDao: FavoriteDao,
    private val priceSource: PriceSource,
    private val seedManager: SeedManager
) {
    suspend fun ensureSeeded() {
        seedManager.seedIfNeeded()
    }

    fun observeCatalogRecipes(): Flow<List<RecipeWithCost>> =
        combine(
            recipeDao.observeBySource(RecipeSource.SEED.name),
            priceSource.observePrices(),
            favoriteDao.observeFavoriteIds()
        ) { entities, prices, favIds ->
            val favSet = favIds.toSet()
            entities.map { entity ->
                val recipe = entity.toDomain()
                RecipeWithCost(
                    recipe = recipe,
                    cost = CostCalculator.calculate(recipe, prices),
                    isFavorite = recipe.id in favSet
                )
            }
        }

    fun observeFavoriteRecipes(): Flow<List<RecipeWithCost>> =
        combine(
            recipeDao.observeAll(),
            priceSource.observePrices(),
            favoriteDao.observeFavoriteIds()
        ) { entities, prices, favIds ->
            val favSet = favIds.toSet()
            entities
                .filter { it.id in favSet }
                .map { entity ->
                    val recipe = entity.toDomain()
                    RecipeWithCost(
                        recipe = recipe,
                        cost = CostCalculator.calculate(recipe, prices),
                        isFavorite = true
                    )
                }
        }

    fun observeRecipeDetail(recipeId: String): Flow<RecipeWithCost?> =
        combine(
            recipeDao.observeById(recipeId),
            priceSource.observePrices(),
            favoriteDao.observeIsFavorite(recipeId)
        ) { entity, prices, isFav ->
            entity?.let {
                val recipe = it.toDomain()
                RecipeWithCost(
                    recipe = recipe,
                    cost = CostCalculator.calculate(recipe, prices),
                    isFavorite = isFav
                )
            }
        }

    suspend fun toggleFavorite(recipeId: String, currentlyFavorite: Boolean) {
        if (currentlyFavorite) {
            favoriteDao.removeFavorite(recipeId)
        } else {
            favoriteDao.addFavorite(FavoriteEntity(recipeId = recipeId, addedAt = System.currentTimeMillis()))
        }
    }
}
