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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.shareIn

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

    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val sharedPricesFlow: Flow<List<com.erencakir.bugundedoyduk.data.model.IngredientPrice>> =
        priceSource.observePrices()
            .flowOn(Dispatchers.Default)
            .shareIn(repoScope, SharingStarted.WhileSubscribed(10_000), replay = 1)

    private val sharedFavoriteIdsFlow: Flow<Set<String>> =
        combine(favoriteDao.observeFavoriteIds(), kotlinx.coroutines.flow.flowOf(Unit)) { ids, _ ->
            ids.toSet()
        }.flowOn(Dispatchers.Default)
            .shareIn(repoScope, SharingStarted.WhileSubscribed(10_000), replay = 1)

    // Tarif JSON çözümü + 12 market maliyet hesabı yalnızca tarif veya fiyat değiştiğinde 1 kez çalışır;
    // favori kalbine basıldığında yeniden JSON çözme veya CostCalculator hesabı YAPILMAZ (0 GC yükü).
    private fun observePricedBaseBySource(source: RecipeSource): Flow<List<RecipeWithCost>> =
        combine(
            recipeDao.observeBySource(source.name),
            sharedPricesFlow
        ) { entities, prices ->
            entities.map { entity ->
                val recipe = entity.toDomain()
                RecipeWithCost(
                    recipe = recipe,
                    cost = CostCalculator.calculate(recipe, prices),
                    isFavorite = false
                )
            }
        }.flowOn(Dispatchers.Default)
            .shareIn(repoScope, SharingStarted.WhileSubscribed(15_000), replay = 1)

    private val pricedCatalogBaseFlow: Flow<List<RecipeWithCost>> = observePricedBaseBySource(RecipeSource.SEED)
    private val pricedCommunityBaseFlow: Flow<List<RecipeWithCost>> = observePricedBaseBySource(RecipeSource.COMMUNITY)

    private val sharedCatalogFlow: Flow<List<RecipeWithCost>> =
        combine(pricedCatalogBaseFlow, sharedFavoriteIdsFlow) { base, favSet ->
            base.map { item ->
                val fav = item.recipe.id in favSet
                if (item.isFavorite == fav) item else item.copy(isFavorite = fav)
            }
        }.flowOn(Dispatchers.Default)
            .shareIn(repoScope, SharingStarted.WhileSubscribed(15_000), replay = 1)

    private val sharedCommunityFlow: Flow<List<RecipeWithCost>> =
        combine(pricedCommunityBaseFlow, sharedFavoriteIdsFlow) { base, favSet ->
            base.map { item ->
                val fav = item.recipe.id in favSet
                if (item.isFavorite == fav) item else item.copy(isFavorite = fav)
            }
        }.flowOn(Dispatchers.Default)
            .shareIn(repoScope, SharingStarted.WhileSubscribed(15_000), replay = 1)

    fun observePrices() = sharedPricesFlow

    fun observeCatalogRecipes(): Flow<List<RecipeWithCost>> = sharedCatalogFlow

    fun observeCommunityRecipes(): Flow<List<RecipeWithCost>> = sharedCommunityFlow

    fun observeFavoriteCount(): Flow<Int> =
        favoriteDao.observeFavoriteCount()

    fun observeRecipesByAuthor(authorUid: String): Flow<List<RecipeWithCost>> =
        combine(
            recipeDao.observeByAuthorUid(authorUid),
            sharedPricesFlow,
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
        }.flowOn(Dispatchers.Default)

    fun observeRecipeCountByAuthor(authorUid: String): Flow<Int> =
        recipeDao.observeCountByAuthorUid(authorUid)

    fun observeFavoriteRecipes(): Flow<List<RecipeWithCost>> =
        combine(
            sharedCatalogFlow,
            sharedCommunityFlow,
            sharedFavoriteIdsFlow
        ) { catalog, community, favSet ->
            if (favSet.isEmpty()) emptyList()
            else (catalog + community).filter { it.recipe.id in favSet }
        }.flowOn(Dispatchers.Default)

    fun observeRecipeDetail(recipeId: String): Flow<RecipeWithCost?> =
        combine(
            recipeDao.observeById(recipeId),
            sharedPricesFlow,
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
        }.flowOn(Dispatchers.Default)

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
