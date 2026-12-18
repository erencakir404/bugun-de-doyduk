package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.IngredientPrice
import com.erencakir.bugundedoyduk.data.model.MarketOption
import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

@Serializable
data class WatchedProductAlert(
    val normalizedKey: String,
    val productName: String,
    val baselinePriceTl: Double,
    val baselineMarketName: String,
    val targetPriceTl: Double? = null,
    val createdAt: Long = 0L
)

data class PriceDropEvent(
    val normalizedKey: String,
    val productName: String,
    val oldPriceTl: Double,
    val newPriceTl: Double,
    val cheapestMarket: MarketOption,
    val brand: String,
    val dropTl: Double,
    val dropPercent: Int
)

data class CampaignDeal(
    val normalizedKey: String,
    val productName: String,
    val bestMarket: MarketOption,
    val bestBrand: String,
    val dealPriceTl: Double,
    val regularHighPriceTl: Double,
    val savingsTl: Double,
    val savingsPercent: Int
)

@Serializable
data class ShelfPriceReport(
    val id: String,
    val productName: String,
    val marketLabel: String,
    val city: String,
    val reportedPriceTl: Double,
    val status: String = "PENDING", // PENDING, APPROVED, REJECTED
    val createdAt: Long = 0L
)

/**
 * Favori ürün fiyat düşüşü algılama motoru (saf Kotlin, JVM test edilebilir).
 * WorkManager ETag senkronu ve manuel yenileme sonrasında gerçek fiyat düşüşlerini yakalar.
 */
object PriceAlertEngine {
    private const val MIN_DROP_TL = 0.05

    fun cheapestPackageOffer(price: IngredientPrice): Triple<MarketOption, Double, String> {
        var bestMarket = MarketOption.BIM
        var bestPrice = Double.MAX_VALUE
        var bestBrand = ""
        for (m in MarketOption.CHAINS) {
            val pkg = price.packagePriceFor(m)
            if (pkg > 0.0 && pkg < bestPrice) {
                bestPrice = pkg
                bestMarket = m
                bestBrand = price.brandFor(m)
            }
        }
        val safePrice = if (bestPrice == Double.MAX_VALUE) 0.0 else ((bestPrice * 100.0).roundToInt() / 100.0)
        return Triple(bestMarket, safePrice, bestBrand)
    }

    fun detectPriceDrops(
        watched: List<WatchedProductAlert>,
        latestPrices: List<IngredientPrice>
    ): List<PriceDropEvent> {
        if (watched.isEmpty() || latestPrices.isEmpty()) return emptyList()
        val priceByKey = latestPrices.associateBy { TurkishText.foldForSearch(it.name) }
        val events = mutableListOf<PriceDropEvent>()

        for (alert in watched) {
            val latest = priceByKey[alert.normalizedKey] ?: continue
            val (bestMarket, newPrice, brand) = cheapestPackageOffer(latest)
            if (newPrice <= 0.0) continue

            val droppedBelowBaseline = alert.baselinePriceTl - newPrice >= MIN_DROP_TL
            val hitTarget = alert.targetPriceTl != null && newPrice <= alert.targetPriceTl + 0.001 &&
                newPrice < alert.baselinePriceTl - 0.001

            if (droppedBelowBaseline || hitTarget) {
                val dropTl = ((alert.baselinePriceTl - newPrice) * 100.0).roundToInt() / 100.0
                val dropPct = if (alert.baselinePriceTl > 0.0) {
                    ((dropTl / alert.baselinePriceTl) * 100.0).roundToInt().coerceIn(1, 99)
                } else {
                    0
                }
                events.add(
                    PriceDropEvent(
                        normalizedKey = alert.normalizedKey,
                        productName = latest.name,
                        oldPriceTl = alert.baselinePriceTl,
                        newPriceTl = newPrice,
                        cheapestMarket = bestMarket,
                        brand = brand,
                        dropTl = dropTl,
                        dropPercent = dropPct
                    )
                )
            }
        }
        return events.sortedByDescending { it.dropTl }
    }

    /**
     * Seçili şehir/Türkiye marketleri arasında en yüksek fiyat avantajı (indirim/kampanya farkı)
     * sunan ürünleri bulup yıldızlı kampanya vitrini için sıralar.
     */
    fun findTopCampaignDeals(
        prices: List<IngredientPrice>,
        markets: List<MarketOption> = MarketOption.CHAINS,
        limit: Int = 6
    ): List<CampaignDeal> {
        if (prices.isEmpty() || markets.isEmpty()) return emptyList()
        val deals = mutableListOf<CampaignDeal>()
        for (p in prices) {
            var minMarket: MarketOption? = null
            var minPrice = Double.MAX_VALUE
            var maxPrice = 0.0
            for (m in markets) {
                val pkg = p.packagePriceFor(m)
                if (pkg > 0.0) {
                    if (pkg < minPrice) {
                        minPrice = pkg
                        minMarket = m
                    }
                    if (pkg > maxPrice) maxPrice = pkg
                }
            }
            if (minMarket != null && maxPrice > minPrice + 1.0) {
                val saveTl = ((maxPrice - minPrice) * 100.0).roundToInt() / 100.0
                val savePct = ((saveTl / maxPrice) * 100.0).roundToInt().coerceIn(1, 95)
                if (savePct >= 5) {
                    deals += CampaignDeal(
                        normalizedKey = TurkishText.foldForSearch(p.name),
                        productName = p.name,
                        bestMarket = minMarket,
                        bestBrand = p.brandFor(minMarket),
                        dealPriceTl = ((minPrice * 100.0).roundToInt() / 100.0),
                        regularHighPriceTl = ((maxPrice * 100.0).roundToInt() / 100.0),
                        savingsTl = saveTl,
                        savingsPercent = savePct
                    )
                }
            }
        }
        return deals.sortedWith(
            compareByDescending<CampaignDeal> { it.savingsPercent }
                .thenByDescending { it.savingsTl }
        ).take(limit)
    }
}
