package com.erencakir.bugundedoyduk.data.repository

import com.erencakir.bugundedoyduk.data.local.ShoppingListDao
import com.erencakir.bugundedoyduk.data.local.ShoppingListItemEntity
import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import com.erencakir.bugundedoyduk.data.model.RecipeSource
import com.erencakir.bugundedoyduk.data.price.PriceSource
import com.erencakir.bugundedoyduk.domain.CostCalculator
import com.erencakir.bugundedoyduk.domain.IngredientCostLine
import com.erencakir.bugundedoyduk.domain.MarketTotals
import com.erencakir.bugundedoyduk.domain.TurkishText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.shareIn
import kotlin.math.roundToInt

data class ShoppingBasketEntry(
    val key: String,
    val name: String,
    val amount: Double,
    val unit: String,
    val isChecked: Boolean,
    val sourceRecipeTitle: String,
    val costLine: IngredientCostLine?
)

data class ShoppingBasketSummary(
    val entries: List<ShoppingBasketEntry>,
    val marketTotals: MarketTotals?,
    val uncheckedCount: Int
)

class ShoppingListRepository(
    private val dao: ShoppingListDao,
    private val priceSource: PriceSource
) {
    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val sharedBasketFlow: Flow<ShoppingBasketSummary> = combine(
        dao.observeAll(),
        priceSource.observePrices()
    ) { entities, prices ->
        if (entities.isEmpty()) {
            return@combine ShoppingBasketSummary(emptyList(), null, 0)
        }
        val syntheticRecipe = Recipe(
            id = "shopping_basket",
            title = "Alışveriş Listem",
            description = "",
            ingredients = entities.map { IngredientItem(it.name, it.amount, it.unit) },
            steps = emptyList(),
            equipment = EquipmentType.PISIRMESIZ,
            category = RecipeCategory.YEMEK,
            portions = 1,
            prepMinutes = 1,
            proteinGrams = 0,
            kcal = 0,
            isSporcu = false,
            source = RecipeSource.SEED,
            authorName = "",
            createdAt = 0L
        )
        val breakdown = CostCalculator.calculate(syntheticRecipe, prices)
        val entries = entities.mapIndexed { idx, entity ->
            ShoppingBasketEntry(
                key = entity.normalizedKey,
                name = entity.name,
                amount = entity.amount,
                unit = entity.unit,
                isChecked = entity.isChecked,
                sourceRecipeTitle = entity.sourceRecipeTitle,
                costLine = breakdown.lines.getOrNull(idx)
            )
        }
        ShoppingBasketSummary(
            entries = entries,
            marketTotals = breakdown.marketTotals,
            uncheckedCount = entries.count { !it.isChecked }
        )
    }.flowOn(Dispatchers.Default)
        .shareIn(repoScope, SharingStarted.WhileSubscribed(10_000), replay = 1)

    fun observeUncheckedCount(): Flow<Int> = dao.observeUncheckedCount()

    fun observeBasket(): Flow<ShoppingBasketSummary> = sharedBasketFlow

    suspend fun addRecipeIngredients(recipe: Recipe): Int {
        return addIngredientsSubset(recipe, recipe.ingredients)
    }

    suspend fun addMissingIngredients(recipe: Recipe, missingNames: Set<String>): Int {
        val normalizedMissing = missingNames.map { TurkishText.foldForSearch(it) }.toSet()
        val subset = recipe.ingredients.filter { TurkishText.foldForSearch(it.name) in normalizedMissing }
        return addIngredientsSubset(recipe, subset.ifEmpty { recipe.ingredients })
    }

    private suspend fun addIngredientsSubset(recipe: Recipe, items: List<IngredientItem>): Int {
        val now = System.currentTimeMillis()
        var addedCount = 0
        items.forEach { ing ->
            val key = "${TurkishText.normalize(ing.name)}::${TurkishText.normalize(ing.unit)}"
            val existing = dao.findByKey(key)
            val newAmount = if (existing != null) {
                ((existing.amount + ing.amount) * 10.0).roundToInt() / 10.0
            } else {
                ing.amount
            }
            val mergedSource = if (existing != null && existing.sourceRecipeTitle.isNotBlank() &&
                !existing.sourceRecipeTitle.contains(recipe.title)
            ) {
                "${existing.sourceRecipeTitle}, ${recipe.title}".take(90)
            } else {
                recipe.title
            }
            dao.upsert(
                ShoppingListItemEntity(
                    normalizedKey = key,
                    name = ing.name,
                    amount = newAmount,
                    unit = ing.unit,
                    isChecked = false,
                    sourceRecipeTitle = mergedSource,
                    updatedAt = now
                )
            )
            addedCount += 1
        }
        return addedCount
    }

    suspend fun addDirectProducts(products: List<com.erencakir.bugundedoyduk.data.model.IngredientPrice>): Int {
        val now = System.currentTimeMillis()
        var added = 0
        products.forEach { p ->
            val defaultAmt = if (p.packageUnits > 0.0) p.packageUnits else 1.0
            val key = "${TurkishText.normalize(p.name)}::${TurkishText.normalize(p.unit)}"
            val existing = dao.findByKey(key)
            val newAmount = if (existing != null) {
                ((existing.amount + defaultAmt) * 10.0).roundToInt() / 10.0
            } else {
                defaultAmt
            }
            dao.upsert(
                ShoppingListItemEntity(
                    normalizedKey = key,
                    name = p.name,
                    amount = newAmount,
                    unit = p.unit,
                    isChecked = false,
                    sourceRecipeTitle = existing?.sourceRecipeTitle?.takeIf { it.isNotBlank() } ?: "Hızlı Ekleme",
                    updatedAt = now
                )
            )
            added += 1
        }
        return added
    }

    suspend fun toggleChecked(key: String, checked: Boolean) {
        dao.setChecked(key, checked)
    }

    suspend fun removeItem(key: String) {
        dao.deleteByKey(key)
    }

    suspend fun clearAll() {
        dao.clearAll()
    }
}
