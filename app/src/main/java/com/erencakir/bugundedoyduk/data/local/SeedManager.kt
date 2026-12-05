package com.erencakir.bugundedoyduk.data.local

import android.content.Context
import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.RecipeSource
import kotlinx.coroutines.Dispatchers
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

    suspend fun seedIfNeeded() = withContext(Dispatchers.IO) {
        if (priceDao.count() == 0) {
            val rawPrices = context.assets.open("prices.json").bufferedReader().use { it.readText() }
            val dtos = json.decodeFromString<List<SeedPriceDto>>(rawPrices)
            priceDao.insertAll(
                dtos.map {
                    IngredientPriceEntity(
                        name = it.name,
                        unit = it.unit,
                        unitPriceTl = it.unitPriceTl,
                        updatedLabel = it.updatedLabel
                    )
                }
            )
        }

        if (recipeDao.countSeedRecipes() == 0) {
            val rawRecipes = context.assets.open("recipes.json").bufferedReader().use { it.readText() }
            val dtos = json.decodeFromString<List<SeedRecipeDto>>(rawRecipes)
            recipeDao.insertAll(
                dtos.map {
                    RecipeEntity(
                        id = it.id,
                        title = it.title,
                        description = it.description,
                        ingredientsJson = json.encodeToString(it.ingredients),
                        stepsJson = json.encodeToString(it.steps),
                        equipment = it.equipment,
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
        }
    }
}
