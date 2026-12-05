package com.erencakir.bugundedoyduk.data.model

import androidx.annotation.Keep
import kotlinx.serialization.Serializable

@Keep
enum class EquipmentType(val label: String) {
    PISIRMESIZ("Pişirmesiz"),
    KETTLE("Kettle"),
    MIKRODALGA_ORTAK_MUTFAK("Mikrodalga (Ortak Mutfak)")
}

@Keep
enum class RecipeCategory(val label: String) {
    YEMEK("Yemek"),
    KAHVALTI("Kahvaltı"),
    KEK_TATLI("Kek & Tatlı"),
    ATISTIRMALIK("Atıştırmalık")
}

@Keep
enum class MarketOption(val label: String) {
    EN_UCUZ("En Ucuz"),
    BIM("BİM"),
    SOK("ŞOK"),
    A101("A101")
}

@Keep
enum class RecipeSource {
    SEED,
    COMMUNITY
}

@Keep
@Serializable
data class IngredientItem(
    val name: String = "",
    val amount: Double = 0.0,
    val unit: String = ""
)

@Keep
data class Recipe(
    val id: String,
    val title: String,
    val description: String,
    val ingredients: List<IngredientItem>,
    val steps: List<String>,
    val equipment: EquipmentType,
    val category: RecipeCategory = RecipeCategory.YEMEK,
    val portions: Int,
    val prepMinutes: Int,
    val proteinGrams: Int,
    val kcal: Int,
    val isSporcu: Boolean,
    val source: RecipeSource,
    val authorName: String,
    val createdAt: Long
)

@Keep
data class IngredientPrice(
    val name: String,
    val unit: String,
    val unitPriceTl: Double,
    val bimPriceTl: Double = unitPriceTl,
    val sokPriceTl: Double = unitPriceTl,
    val a101PriceTl: Double = unitPriceTl,
    val packageLabel: String = "",
    val packageUnits: Double = 1.0,
    val bimPackagePriceTl: Double = 0.0,
    val sokPackagePriceTl: Double = 0.0,
    val a101PackagePriceTl: Double = 0.0,
    val kcalPerUnit: Double = 0.0,
    val updatedLabel: String
) {
    fun priceFor(market: MarketOption): Double = when (market) {
        MarketOption.BIM -> bimPriceTl
        MarketOption.SOK -> sokPriceTl
        MarketOption.A101 -> a101PriceTl
        MarketOption.EN_UCUZ -> minOf(bimPriceTl, sokPriceTl, a101PriceTl)
    }

    fun safePackageUnits(): Double = if (packageUnits > 0.0) packageUnits else 1.0

    fun resolvedPackageLabel(): String = packageLabel.ifBlank { "1 $unit" }

    fun packagePriceFor(market: MarketOption): Double {
        val units = safePackageUnits()
        val bimPkg = if (bimPackagePriceTl > 0.0) bimPackagePriceTl else bimPriceTl * units
        val sokPkg = if (sokPackagePriceTl > 0.0) sokPackagePriceTl else sokPriceTl * units
        val a101Pkg = if (a101PackagePriceTl > 0.0) a101PackagePriceTl else a101PriceTl * units
        return when (market) {
            MarketOption.BIM -> bimPkg
            MarketOption.SOK -> sokPkg
            MarketOption.A101 -> a101Pkg
            MarketOption.EN_UCUZ -> minOf(bimPkg, sokPkg, a101Pkg)
        }
    }

    fun cheapestMarket(): MarketOption = when {
        bimPriceTl <= sokPriceTl && bimPriceTl <= a101PriceTl -> MarketOption.BIM
        a101PriceTl <= sokPriceTl -> MarketOption.A101
        else -> MarketOption.SOK
    }
}
