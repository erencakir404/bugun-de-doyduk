package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.MarketOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BasketOptimizerUnitTest {

    @Test
    fun `empty basket returns null plan`() {
        assertNull(BasketOptimizer.optimize(emptyList()))
    }

    @Test
    fun `finds global exact 2-market optimum where naive greedy picks suboptimal pair`() {
        // 4 ürün: BİM/ŞOK/A101/Metro her biri yalnızca 1 üründe 10 TL, diğerlerinde 90 TL!
        // Açgözlü (greedy) yaklaşım en ucuz tekilleri (BİM+ŞOK vb.) seçseydi 200 TL bulacaktı!
        // Tek market en ucuz: Migros (22 × 4 = 88 TL)
        // Gerçek global 2-market optimumu: Furpa (12+12) + Mugi (12+12) = 48 TL (40 TL tasarruf!)
        // 12 süpermarket (7 ulusal + 5 bölgesel) karma: BİM(10) + ŞOK(10) + A101(10) + Metro(10) = 40 TL
        val items = listOf(
            BasketOptimizableItem(
                key = "a", name = "Yumurta",
                pricesByMarket = mapOf(
                    MarketOption.BIM to 10.0, MarketOption.SOK to 90.0, MarketOption.A101 to 90.0,
                    MarketOption.MIGROS to 22.0, MarketOption.METRO to 90.0, MarketOption.FURPA to 12.0, MarketOption.MUGI to 90.0
                )
            ),
            BasketOptimizableItem(
                key = "b", name = "Peynir",
                pricesByMarket = mapOf(
                    MarketOption.BIM to 90.0, MarketOption.SOK to 10.0, MarketOption.A101 to 90.0,
                    MarketOption.MIGROS to 22.0, MarketOption.METRO to 90.0, MarketOption.FURPA to 12.0, MarketOption.MUGI to 90.0
                )
            ),
            BasketOptimizableItem(
                key = "c", name = "Domates",
                pricesByMarket = mapOf(
                    MarketOption.BIM to 90.0, MarketOption.SOK to 90.0, MarketOption.A101 to 10.0,
                    MarketOption.MIGROS to 22.0, MarketOption.METRO to 90.0, MarketOption.FURPA to 90.0, MarketOption.MUGI to 12.0
                )
            ),
            BasketOptimizableItem(
                key = "d", name = "Makarna",
                pricesByMarket = mapOf(
                    MarketOption.BIM to 90.0, MarketOption.SOK to 90.0, MarketOption.A101 to 90.0,
                    MarketOption.MIGROS to 22.0, MarketOption.METRO to 10.0, MarketOption.FURPA to 90.0, MarketOption.MUGI to 12.0
                )
            )
        )

        val plan = BasketOptimizer.optimize(items, secondMarketThresholdTl = 15.0)
        assertNotNull(plan)
        plan!!

        assertEquals(MarketOption.MIGROS, plan.bestSingleMarket)
        assertEquals(88.0, plan.bestSingleTotalTl, 0.01)

        // Exact global 2-market optimum: Furpa + Mugi = 48 TL (40 TL tasarruf >= 15 TL eşiği)
        assertEquals(setOf(MarketOption.FURPA, MarketOption.MUGI), plan.bestTwoMarkets.toSet())
        assertEquals(48.0, plan.bestTwoTotalTl, 0.01)
        assertEquals(40.0, plan.twoMarketSavingsTl, 0.01)
        assertTrue(plan.isTwoMarketWorthIt)
        assertEquals(BasketOptimizationMode.BEST_TWO_MARKETS, plan.recommendedMode)

        // 12 Süpermarket Karma: BİM(10) + ŞOK(10) + A101(10) + Metro(10) = 40 TL
        assertEquals(40.0, plan.allMixTotalTl, 0.01)

        // Market market gruplama toplamı kesin net toplama eşit olmalı
        val groups = plan.groupedFor(BasketOptimizationMode.BEST_TWO_MARKETS)
        assertEquals(2, groups.size)
        assertEquals(48.0, groups.sumOf { it.subtotalTl }, 0.01)
    }

    @Test
    fun `recommends single market when 2-market savings is below threshold`() {
        val items = listOf(
            BasketOptimizableItem(
                key = "a", name = "Yumurta",
                pricesByMarket = mapOf(MarketOption.BIM to 50.0, MarketOption.SOK to 54.0, MarketOption.A101 to 55.0)
            ),
            BasketOptimizableItem(
                key = "b", name = "Süt",
                pricesByMarket = mapOf(MarketOption.BIM to 34.0, MarketOption.SOK to 30.0, MarketOption.A101 to 36.0)
            )
        )
        // Tek market: BİM = 84, ŞOK = 84 | 2 market (BİM 50 + ŞOK 30) = 80 → sadece 4 TL fark (< 15 TL eşiği)
        val plan = BasketOptimizer.optimize(
            items = items,
            markets = listOf(MarketOption.BIM, MarketOption.SOK, MarketOption.A101),
            secondMarketThresholdTl = 15.0
        )!!

        assertEquals(84.0, plan.bestSingleTotalTl, 0.01)
        assertEquals(80.0, plan.bestTwoTotalTl, 0.01)
        assertEquals(4.0, plan.twoMarketSavingsTl, 0.01)
        assertFalse("4 TL fark için 2. markete gitmeye değmemeli", plan.isTwoMarketWorthIt)
        assertEquals(BasketOptimizationMode.SINGLE_MARKET, plan.recommendedMode)
        assertTrue(plan.recommendationTitle.contains("Tek Market"))
    }
}
