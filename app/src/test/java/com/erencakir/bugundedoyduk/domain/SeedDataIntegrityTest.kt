package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.local.MarketPriceDto
import com.erencakir.bugundedoyduk.data.local.toDomain
import com.erencakir.bugundedoyduk.data.local.toEntity
import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.MarketOption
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
        listOf("prices.enc", "recipes.enc").forEach { assetName ->
            val header = String(resolveAssetFile(assetName).readBytes().copyOfRange(0, 5), Charsets.UTF_8)
            assertEquals("$assetName BDDV3 formatında mühürlenmiş olmalı", "BDDV3", header)
        }
        val priceDtos = json.decodeFromString<List<MarketPriceDto>>(
            AssetVault.decrypt(resolveAssetFile("prices.enc").readBytes())
        )
        val prices = priceDtos.map { it.toEntity().toDomain() }
        val recipeDtos = json.decodeFromString<List<TestRecipeDto>>(
            AssetVault.decrypt(resolveAssetFile("recipes.enc").readBytes())
        )

        assertTrue("En az 92 tarif olmalı", recipeDtos.size >= 92)
        assertTrue("En az 75 ürün olmalı", prices.size >= 75)
        assertTrue(
            "En az 40 yüksek proteinli (20g+) sporcu tarifi bulunmalı",
            recipeDtos.count { it.isSporcu } >= 40
        )
        assertTrue(
            "Öğrenci Evi / Aile için en az 9 OCAK_TAVA tarifi bulunmalı",
            recipeDtos.count { it.equipment == EquipmentType.OCAK_TAVA.name } >= 9
        )

        // Tüm ürünlerde 12 süpermarketin (7 ulusal + 5 bölgesel) tamamında geçerli marka + raf paket fiyatı ve kalori değeri olmalı
        prices.forEach { p ->
            assertTrue("${p.name} paket etiketi boş olmamalı", p.packageLabel.isNotBlank())
            assertTrue("${p.name} paket birimi > 0 olmalı", p.packageUnits > 0.0)
            assertTrue("${p.name} kalori > 0 olmalı", p.kcalPerUnit > 0.0)
            MarketOption.CHAINS.forEach { market ->
                assertTrue("${p.name} / ${market.label} paket fiyatı > 0 olmalı", p.packagePriceFor(market) > 0.0)
                assertTrue("${p.name} / ${market.label} birim fiyatı > 0 olmalı", p.priceFor(market) > 0.0)
                assertTrue("${p.name} / ${market.label} marka adı boş olmamalı", p.brandFor(market).isNotBlank())
            }
            assertEquals(
                "${p.name} BİM birim fiyatı paket/birim oranıyla tutarlı olmalı",
                p.bimPackagePriceTl / p.packageUnits,
                p.bimPriceTl,
                0.001
            )
            // 20 süpermarket arası fiyat sapması makul sınırda olmalı (hatalı sıfır/onluk yazım hatası yok)
            val allMarketPkgPrices = MarketOption.CHAINS.map { p.packagePriceFor(it) }
            val minPkg = allMarketPkgPrices.min()
            val maxPkg = allMarketPkgPrices.max()
            assertTrue(
                "${p.name} 20 market fiyat makası aşırı geniş ($minPkg ₺ - $maxPkg ₺)",
                maxPkg <= minPkg * 2.3
            )
        }

        // Ayran markaları doğrulaması (ör. BİM -> Dost, ŞOK -> Mis, A101 -> Birşah)
        val ayran = prices.first { TurkishText.normalize(it.name) == "ayran" }
        assertEquals("Dost", ayran.brandFor(MarketOption.BIM))
        assertEquals("Mis", ayran.brandFor(MarketOption.SOK))
        assertEquals("Birşah", ayran.brandFor(MarketOption.A101))
        assertEquals("Eker", ayran.brandFor(MarketOption.FURPA))
        assertEquals("Sütaş", ayran.brandFor(MarketOption.MUGI))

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
            val exactMacros = NutritionCatalog.calculateRecipeMacros(recipe, breakdown.perPortionKcal)
            assertEquals("${recipe.title} JSON proteinGrams değeri USDA/TürKomp gramaj hesabıyla birebir örtüşmeli", dto.proteinGrams, exactMacros.proteinGrams)
            // Sıkı Atwater enerji korunumu denetimi (4P + 4C + 9F ≈ kcal)
            val atwaterKcal = (exactMacros.proteinGrams * 4) + (exactMacros.carbGrams * 4) + (exactMacros.fatGrams * 9)
            val diffRatio = kotlin.math.abs(atwaterKcal - breakdown.perPortionKcal).toDouble() / breakdown.perPortionKcal.coerceAtLeast(1)
            assertTrue(
                "${recipe.title} Atwater makro dengesi bozuk (Atwater=$atwaterKcal, kcal=${breakdown.perPortionKcal}, P=${exactMacros.proteinGrams}, C=${exactMacros.carbGrams}, F=${exactMacros.fatGrams})",
                diffRatio <= 0.16
            )
            if (dto.isSporcu) {
                assertTrue("${recipe.title} sporcu tarifi en az 20g protein içermeli (${dto.proteinGrams}g)", dto.proteinGrams >= 20)
            }

            val minSingleMarket = MarketOption.CHAINS.minOf { breakdown.marketTotals.totalFor(it) }
            assertTrue(
                "${recipe.title} karma en ucuz toplam (${breakdown.marketTotals.cheapestMixTotalTl}) tek market en ucuzundan ($minSingleMarket) büyük olamaz",
                breakdown.marketTotals.cheapestMixTotalTl <= minSingleMarket + 0.02
            )
            MarketOption.CHAINS.forEach { market ->
                assertTrue(
                    "${recipe.title} ${market.label} kasa tutarı tarif payından küçük olamaz",
                    breakdown.marketTotals.checkoutTotalFor(market) + 0.02 >= breakdown.marketTotals.totalFor(market)
                )
            }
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

        // Tüm yerleşik tariflerin görselleri %100 birbirinden benzersiz olmalı (0 tekrar!)
        val seedPhotoKeys = allItems.map { RecipePhotoMatcher.match(it.recipe).key }
        assertEquals(
            "Her yerleşik tarifin benzersiz görseli olmalı (${seedPhotoKeys.size} tarif)",
            allItems.size,
            seedPhotoKeys.toSet().size
        )
    }
}
