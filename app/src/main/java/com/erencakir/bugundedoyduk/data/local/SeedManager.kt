package com.erencakir.bugundedoyduk.data.local

import android.content.Context
import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import com.erencakir.bugundedoyduk.data.model.RecipeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
private data class SeedRecipeDto(
    val id: String,
    val title: String,
    val description: String,
    val ingredients: List<IngredientItem>,
    val steps: List<String>,
    val equipment: String,
    val category: String = RecipeCategory.YEMEK.name,
    val portions: Int,
    val prepMinutes: Int,
    val proteinGrams: Int,
    val kcal: Int,
    val isSporcu: Boolean,
    val authorName: String,
    val createdAt: Long
)

@Serializable
private data class SeedPriceDto(
    val name: String,
    val unit: String,
    val unitPriceTl: Double,
    val updatedLabel: String
)

class SeedManager(
    private val context: Context,
    private val recipeDao: RecipeDao,
    private val priceDao: PriceDao
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val mutex = Mutex()
    private val prefs by lazy {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    suspend fun seedIfNeeded() = withContext(Dispatchers.IO) {
        mutex.withLock {
            val savedVersion = prefs.getInt(KEY_SEED_VERSION, 0)
            val needsSeed = savedVersion < CURRENT_SEED_VERSION ||
                priceDao.count() == 0 ||
                recipeDao.countSeedRecipes() == 0

            if (!needsSeed) return@withLock

            val rawPrices = context.assets.open("prices.json").bufferedReader().use { it.readText() }
            val priceDtos = json.decodeFromString<List<SeedPriceDto>>(rawPrices)
            priceDao.insertAll(
                priceDtos.map {
                    IngredientPriceEntity(
                        name = it.name,
                        unit = it.unit,
                        unitPriceTl = it.unitPriceTl,
                        updatedLabel = it.updatedLabel
                    )
                }
            )

            val rawRecipes = context.assets.open("recipes.json").bufferedReader().use { it.readText() }
            val recipeDtos = json.decodeFromString<List<SeedRecipeDto>>(rawRecipes)
            recipeDao.insertAll(
                recipeDtos.map {
                    RecipeEntity(
                        id = it.id,
                        title = it.title,
                        description = it.description,
                        ingredientsJson = json.encodeToString(it.ingredients),
                        stepsJson = json.encodeToString(it.steps),
                        equipment = it.equipment,
                        category = it.category,
                        portions = it.portions,
                        prepMinutes = it.prepMinutes,
                        proteinGrams = it.proteinGrams,
                        kcal = it.kcal,
                        isSporcu = it.isSporcu,
                        source = RecipeSource.SEED.name,
                        authorName = it.authorName,
                        createdAt = it.createdAt
                    )
                }
            )

            prefs.edit().putInt(KEY_SEED_VERSION, CURRENT_SEED_VERSION).apply()
        }
    }

    companion object {
        private const val PREFS_NAME = "bugunde_doyduk_seed"
        private const val KEY_SEED_VERSION = "seed_version"
        private const val CURRENT_SEED_VERSION = 3
    }
}
