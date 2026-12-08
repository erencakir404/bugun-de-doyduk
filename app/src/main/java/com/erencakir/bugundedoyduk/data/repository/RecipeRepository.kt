package com.erencakir.bugundedoyduk.data.repository

import com.erencakir.bugundedoyduk.data.local.FavoriteDao
import com.erencakir.bugundedoyduk.data.local.FavoriteEntity
import com.erencakir.bugundedoyduk.data.local.RecipeDao
import com.erencakir.bugundedoyduk.data.local.SeedManager
import com.erencakir.bugundedoyduk.data.local.toDomain
import com.erencakir.bugundedoyduk.data.local.toEntity
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeSource
import com.erencakir.bugundedoyduk.data.price.PriceAutoSyncState
import com.erencakir.bugundedoyduk.data.price.PriceSource
import com.erencakir.bugundedoyduk.data.price.PriceSyncResult
import kotlinx.coroutines.flow.StateFlow
import com.erencakir.bugundedoyduk.data.remote.CommunityRecipeDataSource
import com.erencakir.bugundedoyduk.data.remote.CommunityResult
import com.erencakir.bugundedoyduk.domain.CostCalculator
import com.erencakir.bugundedoyduk.domain.RecipeWithCost
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class RecipeRepository(
    private val recipeDao: RecipeDao,
    private val favoriteDao: FavoriteDao,
    private val priceSource: PriceSource,
    private val seedManager: SeedManager,
    private val communityDataSource: CommunityRecipeDataSource
) {
    val isCommunityConfigured: Boolean
        get() = communityDataSource.isConfigured

    suspend fun ensureSeeded() {
        seedManager.seedIfNeeded()
    }

    val priceSyncState: StateFlow<PriceAutoSyncState>
        get() = priceSource.syncState

    fun setAutoPriceSyncEnabled(enabled: Boolean) {
        priceSource.setAutoSyncEnabled(enabled)
    }

    suspend fun autoSyncMarketPricesIfStale(
        maxAgeMs: Long = PriceSource.DEFAULT_AUTO_SYNC_INTERVAL_MS
    ): PriceSyncResult? = priceSource.autoSyncIfStale(maxAgeMs)

    suspend fun refreshMarketPrices(): PriceSyncResult =
        priceSource.refreshFromRemote(force = true)

    fun observePrices() = priceSource.observePrices()

    fun observeCatalogRecipes(): Flow<List<RecipeWithCost>> =
        observeRecipesBySource(RecipeSource.SEED)

    fun observeCommunityRecipes(): Flow<List<RecipeWithCost>> =
        observeRecipesBySource(RecipeSource.COMMUNITY)

    private fun observeRecipesBySource(source: RecipeSource): Flow<List<RecipeWithCost>> =
        combine(
            recipeDao.observeBySource(source.name),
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

    fun observeFavoriteCount(): Flow<Int> =
        favoriteDao.observeFavoriteCount()

    fun observeRecipesByAuthor(authorUid: String): Flow<List<RecipeWithCost>> =
        combine(
            recipeDao.observeByAuthorUid(authorUid),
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

    fun observeRecipeCountByAuthor(authorUid: String): Flow<Int> =
        recipeDao.observeCountByAuthorUid(authorUid)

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

    suspend fun refreshCommunityRecipes(): CommunityResult<Int> {
        return when (val result = communityDataSource.fetchLatestRecipes()) {
            is CommunityResult.Success -> {
                recipeDao.replaceCommunityRecipes(result.data.map { it.toEntity() })
                CommunityResult.Success(result.data.size)
            }
            is CommunityResult.Error -> result
            CommunityResult.NotConfigured -> CommunityResult.NotConfigured
        }
    }

    suspend fun shareRecipe(recipe: Recipe): CommunityResult<Recipe> {
        return when (val result = communityDataSource.submitRecipe(recipe)) {
            is CommunityResult.Success -> {
                recipeDao.insert(result.data.toEntity())
                result
            }
            is CommunityResult.Error -> result
            CommunityResult.NotConfigured -> {
                val now = System.currentTimeMillis()
                val localSaved = recipe.copy(
                    id = "community_local_$now",
                    source = RecipeSource.COMMUNITY,
                    createdAt = now
                )
                recipeDao.insert(localSaved.toEntity())
                CommunityResult.Success(localSaved)
            }
        }
    }
}
