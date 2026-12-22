package com.erencakir.bugundedoyduk.data.local

import android.content.Context
import com.erencakir.bugundedoyduk.data.model.MarketOption
import com.erencakir.bugundedoyduk.domain.MarketTotals
import com.erencakir.bugundedoyduk.domain.TurkishText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class MonthlySavingsScorecard(
    val monthKey: String,
    val monthDisplayLabel: String,
    val verifiedSavingsTl: Double = 0.0,
    val totalRecordedSpendTl: Double = 0.0,
    val comparedBasketsCount: Int = 0,
    val cookedRecipesCount: Int = 0,
    val uniqueCookedRecipeIds: Set<String> = emptySet(),
    val monthlyBudgetTl: Double = 0.0,
    val bestSavedMarketLabel: String? = null
) {
    val hasAnyVerifiedActivity: Boolean
        get() = comparedBasketsCount > 0 || cookedRecipesCount > 0 || totalRecordedSpendTl > 0.0

    val remainingBudgetTl: Double?
        get() = if (monthlyBudgetTl > 0.0) (monthlyBudgetTl - totalRecordedSpendTl) else null

    val budgetUsageFraction: Float
        get() = if (monthlyBudgetTl > 0.0) {
            (totalRecordedSpendTl / monthlyBudgetTl).toFloat().coerceIn(0f, 1f)
        } else 0f
}

/**
 * Tasarruf Karnesi hesaplama & paylaşım metni saf mantığı (birim testle doğrulanır).
 *
 * Güven İlkesi:
 * - Karşılaştırma yapılmamış bir sepet için asla sahte tasarruf rakamı üretmez.
 * - Yalnızca kullanıcının şehrindeki en az 2 gerçek marketin sepet toplamlarının ortalaması ile
 *   seçilen en ekonomik sepet arasındaki pozitif farkı doğrulanmış tasarruf olarak kabul eder.
 */
object SavingsScorecardCalculator {

    fun computeVerifiedBasketSaving(
        marketTotals: MarketTotals?,
        activeCityMarkets: List<MarketOption>,
        activeTotalTl: Double
    ): Double {
        if (marketTotals == null || activeTotalTl <= 0.0) return 0.0
        val validTotals = activeCityMarkets
            .map { marketTotals.checkoutTotalFor(it) }
            .filter { it > 0.0 }
        if (validTotals.size < 2) return 0.0
        val averageMarketTotal = validTotals.average()
        val diff = averageMarketTotal - activeTotalTl
        if (diff <= 0.05) return 0.0
        return (diff * 100.0).roundToInt() / 100.0
    }

    fun buildShareableReport(scorecard: MonthlySavingsScorecard): String = buildString {
        appendLine("🌿 Bugün de Doyduk — ${scorecard.monthDisplayLabel} Tasarruf Karnem")
        appendLine()
        appendLine("💰 Doğrulanmış Market Tasarrufu: ${TurkishText.formatTl(scorecard.verifiedSavingsTl)}")
        appendLine("🍳 Hazırlanan Tarif Sayısı: ${scorecard.cookedRecipesCount} (${scorecard.uniqueCookedRecipeIds.size} farklı tarif)")
        appendLine("🛒 Karşılaştırılan Alışveriş Sepeti: ${scorecard.comparedBasketsCount}")
        if (scorecard.totalRecordedSpendTl > 0.0) {
            appendLine("🧾 Toplam Kayıtlı Alışveriş: ${TurkishText.formatTl(scorecard.totalRecordedSpendTl)}")
        }
        if (scorecard.monthlyBudgetTl > 0.0) {
            val remaining = scorecard.remainingBudgetTl ?: 0.0
            val status = if (remaining >= 0.0) {
                "Kalan bütçe: ${TurkishText.formatTl(remaining)}"
            } else {
                "Bütçe aşımı: ${TurkishText.formatTl(-remaining)}"
            }
            appendLine("📊 Aylık Mutfak Bütçesi: ${TurkishText.formatTl(scorecard.monthlyBudgetTl)} ($status)")
        }
        scorecard.bestSavedMarketLabel?.let { market ->
            appendLine("🏪 En Çok Kazandıran Market: $market")
        }
        appendLine()
        append("Gerçek 12 süpermarket fiyat kıyası ile hesaplandı — Bugün de Doyduk")
    }
}

/**
 * Aylık Tasarruf Karnesi yerel kalıcı deposu (`YYYY-MM` anahtarıyla otomatik ay geçişi yapar).
 */
class SavingsScorecardStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val _scorecard = MutableStateFlow(loadCurrentMonth())
    val scorecard: StateFlow<MonthlySavingsScorecard> = _scorecard.asStateFlow()

    fun refreshMonthIfNeeded() {
        val current = currentMonthKey()
        if (_scorecard.value.monthKey != current) {
            _scorecard.value = loadCurrentMonth()
        }
    }

    fun setMonthlyBudget(budgetTl: Double) {
        val safe = if (budgetTl.isFinite()) budgetTl.coerceIn(0.0, 1_000_000.0) else 0.0
        prefs.edit().putFloat(KEY_MONTHLY_BUDGET, safe.toFloat()).apply()
        _scorecard.value = _scorecard.value.copy(monthlyBudgetTl = safe)
    }

    /**
     * Yalnızca kullanıcı alışveriş sepetini tamamlayıp onayladığında çağrılır;
     * gerçek market karşılaştırmasından doğan tasarruf ve harcamayı aya işler.
     */
    fun recordCompletedBasket(
        spentTl: Double,
        verifiedSavingsTl: Double,
        chosenMarketLabel: String?
    ): MonthlySavingsScorecard {
        refreshMonthIfNeeded()
        val key = currentMonthKey()
        val prev = _scorecard.value
        val safeSpent = if (spentTl.isFinite()) spentTl.coerceIn(0.0, 100_000.0) else 0.0
        val safeSavings = if (verifiedSavingsTl.isFinite()) verifiedSavingsTl.coerceIn(0.0, 50_000.0) else 0.0
        val nextSavings = round2(prev.verifiedSavingsTl + safeSavings)
        val nextSpend = round2(prev.totalRecordedSpendTl + safeSpent)
        val nextBaskets = prev.comparedBasketsCount + 1
        val nextBestMarket = chosenMarketLabel?.takeIf { it.isNotBlank() && verifiedSavingsTl > 0.0 }
            ?: prev.bestSavedMarketLabel

        prefs.edit()
            .putFloat("${key}_savings", nextSavings.toFloat())
            .putFloat("${key}_spend", nextSpend.toFloat())
            .putInt("${key}_baskets", nextBaskets)
            .apply {
                if (nextBestMarket != null) putString("${key}_best_market", nextBestMarket)
            }
            .apply()

        val updated = prev.copy(
            verifiedSavingsTl = nextSavings,
            totalRecordedSpendTl = nextSpend,
            comparedBasketsCount = nextBaskets,
            bestSavedMarketLabel = nextBestMarket
        )
        _scorecard.value = updated
        return updated
    }

    /**
     * Kullanıcı sesli rehberi bitirdiğinde veya tarif detayında "Yaptım ✓" dediğinde işlenir.
     */
    fun recordRecipeCooked(recipeId: String): MonthlySavingsScorecard {
        refreshMonthIfNeeded()
        val key = currentMonthKey()
        val prev = _scorecard.value
        val nextCount = prev.cookedRecipesCount + 1
        val nextIds = if (recipeId.isNotBlank()) prev.uniqueCookedRecipeIds + recipeId else prev.uniqueCookedRecipeIds

        prefs.edit()
            .putInt("${key}_cooked", nextCount)
            .putStringSet("${key}_cooked_ids", nextIds)
            .apply()

        val updated = prev.copy(
            cookedRecipesCount = nextCount,
            uniqueCookedRecipeIds = nextIds
        )
        _scorecard.value = updated
        return updated
    }

    private fun loadCurrentMonth(): MonthlySavingsScorecard {
        val key = currentMonthKey()
        val label = currentMonthDisplayLabel()
        val budget = prefs.getFloat(KEY_MONTHLY_BUDGET, 0f).toDouble()
        return MonthlySavingsScorecard(
            monthKey = key,
            monthDisplayLabel = label,
            verifiedSavingsTl = round2(prefs.getFloat("${key}_savings", 0f).toDouble()),
            totalRecordedSpendTl = round2(prefs.getFloat("${key}_spend", 0f).toDouble()),
            comparedBasketsCount = prefs.getInt("${key}_baskets", 0),
            cookedRecipesCount = prefs.getInt("${key}_cooked", 0),
            uniqueCookedRecipeIds = prefs.getStringSet("${key}_cooked_ids", emptySet()).orEmpty().toSet(),
            monthlyBudgetTl = budget,
            bestSavedMarketLabel = prefs.getString("${key}_best_market", null)
        )
    }

    private fun currentMonthKey(): String =
        SimpleDateFormat("yyyy-MM", Locale.US).format(Date())

    private fun currentMonthDisplayLabel(): String {
        val tr = Locale.forLanguageTag("tr-TR")
        val raw = SimpleDateFormat("MMMM yyyy", tr).format(Date())
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(tr) else it.toString() }
    }

    private fun round2(value: Double): Double = (value * 100.0).roundToInt() / 100.0

    companion object {
        private const val PREFS_NAME = "bugunde_doyduk_savings_scorecard"
        private const val KEY_MONTHLY_BUDGET = "monthly_budget_tl"
    }
}
