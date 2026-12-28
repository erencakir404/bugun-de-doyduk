package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.MarketOption
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import kotlin.math.roundToInt

enum class MealSlot(val label: String, val emoji: String) {
    BREAKFAST("Kahvaltı", "🥐"),
    LUNCH("Öğle Yemeği", "🥗"),
    DINNER("Akşam Yemeği", "🍲"),
    SNACK("Atıştırmalık", "🍰"),
    MAIN("Ana Öğün", "🍽")
}

enum class MealPlanScope(
    val label: String,
    val shortLabel: String,
    val slots: List<MealSlot>
) {
    SINGLE_MEAL("Tek Öğün", "1 Öğün", listOf(MealSlot.MAIN)),
    TWO_MEALS("Kahvaltı + Akşam", "2 Öğün", listOf(MealSlot.BREAKFAST, MealSlot.DINNER)),
    FULL_DAY("Tam Gün (3 Öğün)", "3 Öğün", listOf(MealSlot.BREAKFAST, MealSlot.LUNCH, MealSlot.DINNER)),
    FULL_DAY_SNACK(
        "Tam Gün + Atıştırmalık",
        "4 Öğün",
        listOf(MealSlot.BREAKFAST, MealSlot.LUNCH, MealSlot.DINNER, MealSlot.SNACK)
    )
}

data class PlannedMeal(
    val slot: MealSlot,
    val item: RecipeWithCost,
    val scaledPortions: Int,
    val scaledCostTl: Double,
    val scaledKcal: Int,
    val scaledProteinGrams: Int
)

sealed class BudgetMenuResult {
    data class Success(
        val budgetTl: Double,
        val meals: List<PlannedMeal>,
        val totalCostTl: Double,
        val remainingTl: Double,
        val totalKcal: Int,
        val totalProteinGrams: Int,
        val cheapestSingleMarket: MarketOption?,
        val estimatedSingleMarketCheckoutTl: Double,
        val mode: UserUsageMode,
        val portions: Int
    ) : BudgetMenuResult()

    data class InsufficientBudget(
        val requestedBudgetTl: Double,
        val minimumAchievableTl: Double,
        val cheapestPossibleMeals: List<PlannedMeal>,
        val explanation: String
    ) : BudgetMenuResult()

    data class NoEligibleRecipes(
        val explanation: String
    ) : BudgetMenuResult()
}

/**
 * "Cebimde X TL Var" — %100 gerçek market fiyatlarına ve mevcut yerleşik/topluluk tariflerine dayalı
 * deterministik günlük menü planlayıcısı.
 *
 * Güven İlkesi:
 * - Asla hayali fiyat veya yapay indirim üretmez; tüm rakamlar [RecipeWithCost] içindeki gerçek
 *   [CostCalculator] hesaplarından ölçeklenir.
 * - Girilen bütçe en ucuz gerçek kombinasyona bile yetmiyorsa bunu dürüstçe [BudgetMenuResult.InsufficientBudget]
 *   ile bildirir ve ulaşılabilir minimum gerçek tutarı gösterir.
 */
object DailyBudgetMenuPlanner {

    fun plan(
        allRecipes: List<RecipeWithCost>,
        budgetTl: Double,
        scope: MealPlanScope,
        mode: UserUsageMode,
        portions: Int = mode.defaultPortions,
        respectModeEquipment: Boolean = true,
        dietaryFilters: Set<DietaryFilter> = emptySet(),
        activeCityMarkets: List<MarketOption> = MarketOption.CHAINS,
        variantIndex: Int = 0
    ): BudgetMenuResult {
        val safePortions = portions.coerceIn(1, 8)
        val safeBudget = budgetTl.coerceAtLeast(0.0)

        val eligiblePool = allRecipes.filter { item ->
            val equipmentOk = !respectModeEquipment || item.recipe.equipment in mode.allowedEquipments
            val costOk = !item.cost.hasUnpricedItems && item.cost.totalCostTl > 0.0
            val dietOk = dietaryFilters.isEmpty() || RecipeFilter.apply(
                listOf(item),
                RecipeFilterCriteria(dietaryFilters = dietaryFilters)
            ).isNotEmpty()
            equipmentOk && costOk && dietOk
        }

        if (eligiblePool.isEmpty()) {
            return BudgetMenuResult.NoEligibleRecipes(
                explanation = "Seçili mod (${mode.label}) ve filtrelerle eşleşen fiyatlı tarif bulunamadı. Filtreleri genişleterek tekrar dene."
            )
        }

        val cheapestCandidatesBySlot = scope.slots.map { slot ->
            slot to candidatesForSlot(eligiblePool, slot, safePortions, targetSlotBudgetTl = null)
        }

        if (cheapestCandidatesBySlot.any { it.second.isEmpty() }) {
            return BudgetMenuResult.NoEligibleRecipes(
                explanation = "Bu öğün planı için uygun kategoride yeterli tarif bulunamadı."
            )
        }

        // 1. Önce her öğün için benzersiz en ucuz gerçek kombinasyonu hesapla (minimum gerçek sınır)
        val cheapestCombo = findCheapestDistinctCombination(cheapestCandidatesBySlot)
            ?: return BudgetMenuResult.NoEligibleRecipes(
                explanation = "Bu öğün planı için birbirinden farklı yeterli tarif bulunamadı."
            )
        val minTotalTl = round2(cheapestCombo.sumOf { it.scaledCostTl })

        if (safeBudget + 0.01 < minTotalTl) {
            val deficit = round2(minTotalTl - safeBudget)
            return BudgetMenuResult.InsufficientBudget(
                requestedBudgetTl = safeBudget,
                minimumAchievableTl = minTotalTl,
                cheapestPossibleMeals = cheapestCombo,
                explanation = "${TurkishText.formatTl(safeBudget)} bütçeyle $safePortions kişilik ${scope.label.lowercase()} için gerçek market fiyatlarına göre menü kurulamıyor. Mevcut en ekonomik gerçek menü ${TurkishText.formatTl(minTotalTl)} tutuyor (${TurkishText.formatTl(deficit)} ek bütçe gerekir)."
            )
        }

        // 2. Bütçe içindeki (500 / 750 / 1000 ₺ yüksek bütçeler dahil) en dengeli, doyurucu ve çeşitli kombinasyonları bul
        val slotTarget = safeBudget / scope.slots.size.coerceAtLeast(1)
        val smartCandidatesBySlot = scope.slots.map { slot ->
            slot to candidatesForSlot(eligiblePool, slot, safePortions, targetSlotBudgetTl = slotTarget)
        }
        val validCombos = collectValidDistinctCombinations(
            candidatesBySlot = smartCandidatesBySlot,
            budgetTl = safeBudget,
            maxResults = 24
        )
        val chosen = if (validCombos.isNotEmpty()) {
            val ranked = validCombos.sortedWith(
                compareByDescending<List<PlannedMeal>> { comboScore(it, safeBudget) }
                    .thenBy { it.sumOf { meal -> meal.scaledCostTl } }
            )
            ranked[variantIndex.mod(ranked.size.coerceAtMost(8))]
        } else {
            cheapestCombo
        }

        val totalCost = round2(chosen.sumOf { it.scaledCostTl })
        val remaining = round2((safeBudget - totalCost).coerceAtLeast(0.0))
        val totalKcal = chosen.sumOf { it.scaledKcal }
        val totalProtein = chosen.sumOf { it.scaledProteinGrams }

        val validMarkets = activeCityMarkets.ifEmpty { MarketOption.CHAINS }
        val bestMarketPair = validMarkets
            .map { market ->
                market to round2(chosen.sumOf { it.item.cost.marketTotals.checkoutTotalFor(market) })
            }
            .filter { it.second > 0.0 }
            .minByOrNull { it.second }

        return BudgetMenuResult.Success(
            budgetTl = safeBudget,
            meals = chosen,
            totalCostTl = totalCost,
            remainingTl = remaining,
            totalKcal = totalKcal,
            totalProteinGrams = totalProtein,
            cheapestSingleMarket = bestMarketPair?.first,
            estimatedSingleMarketCheckoutTl = bestMarketPair?.second ?: totalCost,
            mode = mode,
            portions = safePortions
        )
    }

    private fun candidatesForSlot(
        pool: List<RecipeWithCost>,
        slot: MealSlot,
        portions: Int,
        targetSlotBudgetTl: Double?
    ): List<PlannedMeal> {
        val preferredCategories = when (slot) {
            MealSlot.BREAKFAST -> setOf(RecipeCategory.KAHVALTI)
            MealSlot.LUNCH -> setOf(RecipeCategory.YEMEK, RecipeCategory.ATISTIRMALIK)
            MealSlot.DINNER -> setOf(RecipeCategory.YEMEK)
            MealSlot.SNACK -> setOf(RecipeCategory.ATISTIRMALIK, RecipeCategory.KEK_TATLI)
            MealSlot.MAIN -> setOf(RecipeCategory.YEMEK, RecipeCategory.KAHVALTI)
        }
        val matched = pool.filter { it.recipe.category in preferredCategories }
            .ifEmpty { pool }
        val allScaled = matched.map { toPlannedMeal(slot, it, portions) }
        if (targetSlotBudgetTl == null || targetSlotBudgetTl <= 0.0) {
            return allScaled.sortedBy { it.scaledCostTl }.take(10)
        }
        // Hem ekonomik tabanı koru hem de 500 / 750 / 1000 ₺ gibi yüksek bütçelerde zengin & yüksek proteinli öğünleri öncelikli tut
        val targetFit = allScaled
            .sortedWith(
                compareBy<PlannedMeal> { kotlin.math.abs(it.scaledCostTl - targetSlotBudgetTl * 0.88) }
                    .thenByDescending { it.scaledProteinGrams }
            )
            .take(5)
        val cheapestBase = allScaled.sortedBy { it.scaledCostTl }.take(3)
        return (targetFit + cheapestBase)
            .distinctBy { it.item.recipe.id }
            .sortedBy { it.scaledCostTl }
    }

    private fun toPlannedMeal(
        slot: MealSlot,
        item: RecipeWithCost,
        targetPortions: Int
    ): PlannedMeal {
        val basePortions = item.recipe.portions.coerceAtLeast(1)
        val factor = targetPortions.toDouble() / basePortions.toDouble()
        val scaledCost = round2(item.cost.totalCostTl * factor)
        val scaledKcal = (item.cost.perPortionKcal * targetPortions)
        val scaledProtein = (item.recipe.proteinGrams * factor).roundToInt().coerceAtLeast(1)
        return PlannedMeal(
            slot = slot,
            item = item,
            scaledPortions = targetPortions,
            scaledCostTl = scaledCost,
            scaledKcal = scaledKcal,
            scaledProteinGrams = scaledProtein
        )
    }

    private fun findCheapestDistinctCombination(
        candidatesBySlot: List<Pair<MealSlot, List<PlannedMeal>>>
    ): List<PlannedMeal>? {
        var best: List<PlannedMeal>? = null
        var bestCost = Double.MAX_VALUE

        fun dfs(idx: Int, usedIds: MutableSet<String>, acc: MutableList<PlannedMeal>, sum: Double) {
            if (sum >= bestCost) return
            if (idx == candidatesBySlot.size) {
                bestCost = sum
                best = acc.toList()
                return
            }
            for (cand in candidatesBySlot[idx].second) {
                if (cand.item.recipe.id in usedIds) continue
                usedIds.add(cand.item.recipe.id)
                acc.add(cand)
                dfs(idx + 1, usedIds, acc, sum + cand.scaledCostTl)
                acc.removeAt(acc.lastIndex)
                usedIds.remove(cand.item.recipe.id)
            }
        }
        dfs(0, mutableSetOf(), mutableListOf(), 0.0)
        return best
    }

    private fun collectValidDistinctCombinations(
        candidatesBySlot: List<Pair<MealSlot, List<PlannedMeal>>>,
        budgetTl: Double,
        maxResults: Int
    ): List<List<PlannedMeal>> {
        val results = mutableListOf<List<PlannedMeal>>()
        val perSlotLimit = if (candidatesBySlot.size >= 4) 6 else 8
        val trimmed = candidatesBySlot.map { (slot, list) -> slot to list.take(perSlotLimit) }

        fun dfs(idx: Int, usedIds: MutableSet<String>, acc: MutableList<PlannedMeal>, sum: Double) {
            if (results.size >= 1_600) return
            if (sum > budgetTl + 0.01) return
            if (idx == trimmed.size) {
                results.add(acc.toList())
                return
            }
            for (cand in trimmed[idx].second) {
                if (cand.item.recipe.id in usedIds) continue
                if (sum + cand.scaledCostTl > budgetTl + 0.01) break
                usedIds.add(cand.item.recipe.id)
                acc.add(cand)
                dfs(idx + 1, usedIds, acc, sum + cand.scaledCostTl)
                acc.removeAt(acc.lastIndex)
                usedIds.remove(cand.item.recipe.id)
            }
        }
        dfs(0, mutableSetOf(), mutableListOf(), 0.0)
        return results
    }

    private fun comboScore(meals: List<PlannedMeal>, budgetTl: Double): Double {
        val totalCost = meals.sumOf { it.scaledCostTl }
        val utilization = if (budgetTl > 0.0) (totalCost / budgetTl).coerceIn(0.0, 1.0) else 0.0
        val totalProtein = meals.sumOf { it.scaledProteinGrams }
        val favoritesBonus = meals.count { it.item.isFavorite } * 8.0
        // Hem bütçeyi iyi değerlendiren (%70-%96 arası) hem yüksek proteinli dengeli menüleri öne çıkar
        val sweetSpotScore = (1.0 - kotlin.math.abs(utilization - 0.85)) * 30.0
        return sweetSpotScore + (totalProtein * 0.45) + favoritesBonus
    }

    private fun round2(value: Double): Double = (value * 100.0).roundToInt() / 100.0
}
