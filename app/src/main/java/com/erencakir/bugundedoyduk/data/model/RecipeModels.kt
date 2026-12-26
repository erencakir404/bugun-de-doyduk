package com.erencakir.bugundedoyduk.data.model

import kotlinx.serialization.Serializable

enum class EquipmentType(val label: String) {
    PISIRMESIZ("Pişirmesiz"),
    KETTLE("Kettle"),
    MIKRODALGA_ORTAK_MUTFAK("Mikrodalga (Ortak Mutfak)"),
    OCAK_TAVA("Ocak & Tava (Ev / Aile)")
}

enum class RecipeCategory(val label: String) {
    YEMEK("Yemek"),
    KAHVALTI("Kahvaltı"),
    KEK_TATLI("Kek & Tatlı"),
    ATISTIRMALIK("Atıştırmalık")
}

enum class MarketOption(val label: String) {
    EN_UCUZ("En Ucuz"),
    BIM("BİM"),
    SOK("ŞOK"),
    A101("A101"),
    MIGROS("Migros"),
    CARREFOURSA("CarrefourSA"),
    TARIM_KREDI("Tarım Kredi"),
    METRO("Metro"),
    FILE("FİLE"),
    HAKMAR("Hakmar"),
    FURPA("Furpa"),
    OZDILEK("Özdilek"),
    MUGI("Mugi"),
    YUNUS("Yunus"),
    ONUR("Onur"),
    KIM("Kim Market"),
    HAPPY_CENTER("Happy Center"),
    PEHLIVANOGLU("Pehlivanoğlu"),
    GROSERI("Groseri"),
    CAGDAS("Çağdaş"),
    MOPAS("Mopaş");

    companion object {
        val CHAINS: List<MarketOption> = listOf(
            BIM, SOK, A101, MIGROS, CARREFOURSA, TARIM_KREDI, METRO, FILE, HAKMAR,
            FURPA, OZDILEK, MUGI, YUNUS, ONUR, KIM, HAPPY_CENTER, PEHLIVANOGLU, GROSERI, CAGDAS, MOPAS
        )

        val NATIONAL_CORE: List<MarketOption> = listOf(
            BIM, SOK, A101, MIGROS, CARREFOURSA, TARIM_KREDI
        )

        fun fromKey(key: String): MarketOption? =
            CHAINS.firstOrNull { it.name.equals(key, ignoreCase = true) }
    }
}

@Serializable
data class MarketOffer(
    val brand: String = "",
    val packagePriceTl: Double = 0.0,
    val unitPriceTl: Double = 0.0
)

enum class RecipeSource {
    SEED,
    COMMUNITY
}

@Serializable
data class IngredientItem(
    val name: String = "",
    val amount: Double = 0.0,
    val unit: String = ""
)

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
    val authorUid: String = "",
    val voiceNotePath: String = "",
    val photoBase64: String = "",
    val createdAt: Long
)

data class UserProfile(
    val uid: String,
    val email: String,
    val displayName: String,
    val username: String,
    val university: String = "",
    val bio: String = "",
    val avatarColorIndex: Int = 0,
    val isEmailVerified: Boolean = false,
    val isCloudBacked: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    val initials: String
        get() = displayName
            .trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { email.take(2).uppercase() }
}

data class RecipeComment(
    val id: String,
    val recipeId: String,
    val authorUid: String,
    val authorName: String,
    val rating: Int,
    val text: String,
    val createdAt: Long
)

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
    val offers: Map<MarketOption, MarketOffer> = emptyMap(),
    val kcalPerUnit: Double = 0.0,
    val updatedLabel: String
) {
    fun safePackageUnits(): Double = if (packageUnits > 0.0) packageUnits else 1.0

    fun resolvedPackageLabel(): String = packageLabel.ifBlank { "1 $unit" }

    fun activeChains(): List<MarketOption> =
        if (offers.isNotEmpty()) {
            MarketOption.CHAINS.filter { it in offers }
        } else {
            listOf(MarketOption.BIM, MarketOption.SOK, MarketOption.A101)
        }

    fun priceFor(market: MarketOption): Double {
        if (market == MarketOption.EN_UCUZ) {
            return activeChains().minOf { priceFor(it) }
        }
        val offer = offers[market]
        if (offer != null && offer.unitPriceTl > 0.0) return offer.unitPriceTl
        if (offer != null && offer.packagePriceTl > 0.0) return offer.packagePriceTl / safePackageUnits()
        return when (market) {
            MarketOption.BIM -> bimPriceTl
            MarketOption.SOK -> sokPriceTl
            MarketOption.A101 -> a101PriceTl
            else -> unitPriceTl
        }
    }

    fun packagePriceFor(market: MarketOption): Double {
        if (market == MarketOption.EN_UCUZ) {
            return activeChains().minOf { packagePriceFor(it) }
        }
        val offer = offers[market]
        if (offer != null && offer.packagePriceTl > 0.0) return offer.packagePriceTl
        val units = safePackageUnits()
        val legacyPkg = when (market) {
            MarketOption.BIM -> if (bimPackagePriceTl > 0.0) bimPackagePriceTl else bimPriceTl * units
            MarketOption.SOK -> if (sokPackagePriceTl > 0.0) sokPackagePriceTl else sokPriceTl * units
            MarketOption.A101 -> if (a101PackagePriceTl > 0.0) a101PackagePriceTl else a101PriceTl * units
            else -> priceFor(market) * units
        }
        return legacyPkg
    }

    fun brandFor(market: MarketOption): String {
        val target = if (market == MarketOption.EN_UCUZ) cheapestMarket() else market
        return offers[target]?.brand?.trim().orEmpty()
    }

    fun cheapestMarket(): MarketOption {
        val chains = activeChains()
        return chains.minByOrNull { packagePriceFor(it) } ?: MarketOption.BIM
    }
}
