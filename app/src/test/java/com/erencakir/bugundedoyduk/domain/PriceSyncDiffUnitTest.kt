package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.IngredientPrice
import com.erencakir.bugundedoyduk.data.model.MarketOffer
import com.erencakir.bugundedoyduk.data.model.MarketOption
import org.junit.Assert.assertEquals
import org.junit.Test

class PriceSyncDiffUnitTest {

    private fun samplePrice(name: String, bimPkg: Double, migrosPkg: Double = 62.0): IngredientPrice =
        IngredientPrice(
            name = name,
            unit = "g",
            packageLabel = "500 g",
            packageUnits = 500.0,
            bimPackagePriceTl = bimPkg,
            sokPackagePriceTl = 64.5,
            a101PackagePriceTl = 56.5,
            unitPriceTl = bimPkg / 500.0,
            bimPriceTl = bimPkg / 500.0,
            sokPriceTl = 64.5 / 500.0,
            a101PriceTl = 56.5 / 500.0,
            updatedLabel = "Aralık 2026",
            offers = mapOf(
                MarketOption.BIM to MarketOffer("Kelly's", bimPkg, bimPkg / 500.0),
                MarketOption.MIGROS to MarketOffer("Eti", migrosPkg, migrosPkg / 500.0)
            )
        )

    @Test
    fun `identical price lists report zero changes`() {
        val current = listOf(samplePrice("Yulaf ezmesi", 59.5), samplePrice("Ayran", 12.5))
        val incoming = listOf(samplePrice("Yulaf ezmesi", 59.5), samplePrice("Ayran", 12.5))
        assertEquals(0, PriceSyncDiff.countChangedProducts(current, incoming))
    }

    @Test
    fun `detects single supermarket offer change`() {
        val current = listOf(samplePrice("Yulaf ezmesi", 59.5, migrosPkg = 62.0))
        val incoming = listOf(samplePrice("Yulaf ezmesi", 59.5, migrosPkg = 67.5))
        assertEquals(1, PriceSyncDiff.countChangedProducts(current, incoming))
    }

    @Test
    fun `detects newly added product`() {
        val current = listOf(samplePrice("Yulaf ezmesi", 59.5))
        val incoming = listOf(samplePrice("Yulaf ezmesi", 59.5), samplePrice("Tahin", 89.0))
        assertEquals(1, PriceSyncDiff.countChangedProducts(current, incoming))
    }
}
