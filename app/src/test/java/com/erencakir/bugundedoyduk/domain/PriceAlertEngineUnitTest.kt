package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.IngredientPrice
import com.erencakir.bugundedoyduk.data.model.MarketOffer
import com.erencakir.bugundedoyduk.data.model.MarketOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PriceAlertEngineUnitTest {

    private fun samplePrice(name: String, bimPkg: Double, a101Pkg: Double): IngredientPrice =
        IngredientPrice(
            name = name,
            unit = "adet",
            unitPriceTl = minOf(bimPkg, a101Pkg) / 10.0,
            bimPriceTl = bimPkg / 10.0,
            sokPriceTl = bimPkg / 10.0,
            a101PriceTl = a101Pkg / 10.0,
            packageLabel = "10'lu paket",
            packageUnits = 10.0,
            bimPackagePriceTl = bimPkg,
            sokPackagePriceTl = bimPkg,
            a101PackagePriceTl = a101Pkg,
            offers = mapOf(
                MarketOption.BIM to MarketOffer("Dost", bimPkg, bimPkg / 10.0),
                MarketOption.A101 to MarketOffer("Birşah", a101Pkg, a101Pkg / 10.0)
            ),
            kcalPerUnit = 70.0,
            updatedLabel = "14 Ara 2026"
        )

    @Test
    fun `detects real price drop across 7 markets and ignores unchanged or increased prices`() {
        val watched = listOf(
            WatchedProductAlert(
                normalizedKey = TurkishText.foldForSearch("Yumurta"),
                productName = "Yumurta",
                baselinePriceTl = 90.0,
                baselineMarketName = "BİM"
            ),
            WatchedProductAlert(
                normalizedKey = TurkishText.foldForSearch("Ayran"),
                productName = "Ayran",
                baselinePriceTl = 35.0,
                baselineMarketName = "A101"
            )
        )
        val latest = listOf(
            samplePrice("Yumurta", bimPkg = 88.0, a101Pkg = 76.5), // -13.5 TL düştü (A101 en ucuz!)
            samplePrice("Ayran", bimPkg = 38.0, a101Pkg = 36.0)    // arttı → bildirim yok
        )

        val drops = PriceAlertEngine.detectPriceDrops(watched, latest)
        assertEquals(1, drops.size)
        val drop = drops.first()
        assertEquals("Yumurta", drop.productName)
        assertEquals(MarketOption.A101, drop.cheapestMarket)
        assertEquals("Birşah", drop.brand)
        assertEquals(76.5, drop.newPriceTl, 0.01)
        assertEquals(13.5, drop.dropTl, 0.01)
        assertEquals(15, drop.dropPercent)
    }

    @Test
    fun `returns empty when no watched product dropped`() {
        val watched = listOf(
            WatchedProductAlert(
                normalizedKey = TurkishText.foldForSearch("Süt"),
                productName = "Süt",
                baselinePriceTl = 30.0,
                baselineMarketName = "BİM"
            )
        )
        val latest = listOf(samplePrice("Süt", bimPkg = 30.0, a101Pkg = 32.0))
        assertTrue(PriceAlertEngine.detectPriceDrops(watched, latest).isEmpty())
    }
}
