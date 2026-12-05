package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.local.MarketPriceDto
import com.erencakir.bugundedoyduk.data.local.toDomain
import com.erencakir.bugundedoyduk.data.local.toEntity
import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import com.erencakir.bugundedoyduk.data.model.RecipeSource
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.roundToInt

/**
 * Tüm 36 yerleşik tarif ve 65 süpermarket ürününün fiyat & kalori tutarlılığını
 * gerçek assets JSON dosyaları üzerinden %100 doğrular.
 */
class SeedDataIntegrityTest {

    @Serializable
    private data class TestRecipeDto(
        val id: String,
        val title: String,
        val description: String,
        val ingredients: List<IngredientItem>,
        val steps: List<String>,
        val equipment: String,
        val category: String,
        val portions: Int,
        val prepMinutes: Int,
        val proteinGrams: Int,
        val kcal: Int,
        val isSporcu: Boolean,
        val authorName: String,
        val createdAt: Long
    )

    private val json = Json { ignoreUnknownKeys = true }

    private fun resolveAssetFile(name: String): File {
        val candidates = listOf(
            File("src/main/assets/$name"),
            File("app/src/main/assets/$name")
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Asset bulunamadı: $name (cwd=${File(".").absolutePath})")
    }

    @Test
    fun allSeedRecipesHaveExactPricesAcrossThreeMarketsAndExactCalories() {
        val priceDtos = json.decodeFromString<List<MarketPriceDto>>(resolveAssetFile("prices.json").readText())
        val prices = priceDtos.map { it.toEntity().toDomain() }
        val recipeDtos = json.decodeFromString<List<TestRecipeDto>>(resolveAssetFile("recipes.json").readText())

        assertTrue("En az 40 tarif olmalı", recipeDtos.size >= 40)
        assertTrue("En az 65 ürün olmalı", prices.size >= 65)

        // Tüm ürünlerde geçerli BİM, ŞOK, A101 raf paket fiyatları ve kalori değeri olmalı
        prices.forEach { p ->
            assertTrue("${p.name} paket etiketi boş olmamalı", p.packageLabel.isNotBlank())
            assertTrue("${p.name} paket birimi > 0 olmalı", p.packageUnits > 0.0)
            assertTrue("${p.name} BİM paket fiyatı > 0 olmalı", p.bimPackagePriceTl > 0.0)
            assertTrue("${p.name} ŞOK paket fiyatı > 0 olmalı", p.sokPackagePriceTl > 0.0)
            assertTrue("${p.name} A101 paket fiyatı > 0 olmalı", p.a101PackagePriceTl > 0.0)
            assertTrue("${p.name} BİM birim fiyatı > 0 olmalı", p.bimPriceTl > 0.0)
            assertTrue("${p.name} ŞOK birim fiyatı > 0 olmalı", p.sokPriceTl > 0.0)
            assertTrue("${p.name} A101 birim fiyatı > 0 olmalı", p.a101PriceTl > 0.0)
            assertTrue("${p.name} kalori > 0 olmalı", p.kcalPerUnit > 0.0)
            assertEquals(
                "${p.name} BİM birim fiyatı paket/birim oranıyla tutarlı olmalı",
                p.bimPackagePriceTl / p.packageUnits,
                p.bimPriceTl,
                0.001
            )
        }

        // Dondurma ürünleri mevcut olmalı
        val normalizedNames = prices.map { TurkishText.normalize(it.name) }.toSet()
        assertTrue(TurkishText.normalize("Vanilyalı dondurma") in normalizedNames)
        assertTrue(TurkishText.normalize("Kakaolu dondurma") in normalizedNames)
        assertTrue(TurkishText.normalize("Çilekli dondurma") in normalizedNames)

        // Her tarifin her malzemesi eksiksiz eşleşmeli, kalorisi tam tutmalı, market matematiği tutarlı olmalı
        recipeDtos.forEach { dto ->
            val recipe = Recipe(
                id = dto.id,
                title = dto.title,
                description = dto.description,
                ingredients = dto.ingredients,
                steps = dto.steps,
                equipment = EquipmentType.valueOf(dto.equipment),
                category = RecipeCategory.valueOf(dto.category),
                portions = dto.portions,
                prepMinutes = dto.prepMinutes,
                proteinGrams = dto.proteinGrams,
                kcal = dto.kcal,
                isSporcu = dto.isSporcu,
                source = RecipeSource.SEED,
                authorName = dto.authorName,
                createdAt = dto.createdAt
            )
            val breakdown = CostCalculator.calculate(recipe, prices)

            assertFalse("${recipe.title} fiyat eşleşmeyen malzeme içeriyor!", breakdown.hasUnpricedItems)
            assertFalse("${recipe.title} kalorisi eksik malzeme içeriyor!", breakdown.hasUnestimatedKcal)

            val sumLineKcal = breakdown.lines.sumOf { it.estimatedKcal ?: 0 }
            assertEquals("${recipe.title} toplam kalori satır toplamına eşit olmalı", sumLineKcal, breakdown.totalKcal)
            assertEquals(
                "${recipe.title} porsiyon kalorisi tam hesaplanmalı",
                (sumLineKcal.toDouble() / recipe.portions).roundToInt(),
                breakdown.perPortionKcal
            )
            assertEquals("${recipe.title} JSON kcal değeri dinamik hesapla birebir örtüşmeli", dto.kcal, breakdown.perPortionKcal)

            val minSingleMarket = minOf(
                breakdown.marketTotals.bimTotalTl,
                breakdown.marketTotals.sokTotalTl,
                breakdown.marketTotals.a101TotalTl
            )
            assertTrue(
                "${recipe.title} karma en ucuz toplam (${breakdown.marketTotals.cheapestMixTotalTl}) tek market en ucuzundan ($minSingleMarket) büyük olamaz",
                breakdown.marketTotals.cheapestMixTotalTl <= minSingleMarket + 0.02
            )
            assertTrue(
                "${recipe.title} kasa tutarı (${breakdown.marketTotals.bimCheckoutTotalTl}) tarif payından (${breakdown.marketTotals.bimTotalTl}) küçük olamaz",
                breakdown.marketTotals.bimCheckoutTotalTl + 0.02 >= breakdown.marketTotals.bimTotalTl
            )
            assertTrue(
                "${recipe.title} ŞOK kasa tutarı tarif payından küçük olamaz",
                breakdown.marketTotals.sokCheckoutTotalTl + 0.02 >= breakdown.marketTotals.sokTotalTl
            )
            assertTrue(
                "${recipe.title} A101 kasa tutarı tarif payından küçük olamaz",
                breakdown.marketTotals.a101CheckoutTotalTl + 0.02 >= breakdown.marketTotals.a101TotalTl
            )
        }

        // Her bütçe kademesinde (50/100/300/500/1000 TL kasa tutarı) en az 1 gerçek tarif olmalı
        val allItems = recipeDtos.map { dto ->
            val recipe = Recipe(
                id = dto.id,
                title = dto.title,
                description = dto.description,
                ingredients = dto.ingredients,
                steps = dto.steps,
                equipment = EquipmentType.valueOf(dto.equipment),
                category = RecipeCategory.valueOf(dto.category),
                portions = dto.portions,
                prepMinutes = dto.prepMinutes,
                proteinGrams = dto.proteinGrams,
                kcal = dto.kcal,
                isSporcu = dto.isSporcu,
                source = RecipeSource.SEED,
                authorName = dto.authorName,
                createdAt = dto.createdAt
            )
            RecipeWithCost(recipe, CostCalculator.calculate(recipe, prices))
        }
        BudgetTier.entries.forEach { tier ->
            val matches = RecipeFilter.apply(allItems, RecipeFilterCriteria(maxTotalPriceTl = tier.maxTotalTl))
            assertTrue("${tier.menuLabel} kademesinde en az 1 tarif olmalı", matches.isNotEmpty())
        }
    }
}
