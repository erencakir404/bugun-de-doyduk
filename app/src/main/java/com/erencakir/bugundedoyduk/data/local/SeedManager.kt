package com.erencakir.bugundedoyduk.data.local

import android.content.Context
import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.MarketOffer
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import com.erencakir.bugundedoyduk.data.model.RecipeSource
import com.erencakir.bugundedoyduk.data.security.AppIntegrityGuard
import com.erencakir.bugundedoyduk.domain.AssetVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val dtoJson = Json { ignoreUnknownKeys = true }

@Serializable
private data class SeedRecipeDto(
    val id: String,
    val title: String,
    val description: String,
    val ingredients: List<IngredientItem>,
    val steps: List<String>,
    val equipment: String,
    val category: String = RecipeCategory.YEMEK.name,
    val portions: Int,
    val prepMinutes: Int,
    val proteinGrams: Int,
    val kcal: Int,
    val isSporcu: Boolean,
    val authorName: String,
    val createdAt: Long
)

@Serializable
data class MarketPriceDto(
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
    val offers: Map<String, MarketOffer> = emptyMap(),
    val kcalPerUnit: Double = 0.0,
    val updatedLabel: String
)

fun MarketPriceDto.toEntity(): IngredientPriceEntity {
    val safeUnits = if (packageUnits > 0.0) packageUnits else 1.0
    val resolvedBimPkg = if (bimPackagePriceTl > 0.0) bimPackagePriceTl else bimPriceTl * safeUnits
    val resolvedSokPkg = if (sokPackagePriceTl > 0.0) sokPackagePriceTl else sokPriceTl * safeUnits
    val resolvedA101Pkg = if (a101PackagePriceTl > 0.0) a101PackagePriceTl else a101PriceTl * safeUnits
    val resolvedBimUnit = if (bimPriceTl > 0.0) bimPriceTl else resolvedBimPkg / safeUnits
    val resolvedSokUnit = if (sokPriceTl > 0.0) sokPriceTl else resolvedSokPkg / safeUnits
    val resolvedA101Unit = if (a101PriceTl > 0.0) a101PriceTl else resolvedA101Pkg / safeUnits
    val offersJson = if (offers.isNotEmpty()) dtoJson.encodeToString(offers) else ""
    val minUnit = if (offers.isNotEmpty()) {
        offers.values.mapNotNull { o ->
            when {
                o.unitPriceTl > 0.0 -> o.unitPriceTl
                o.packagePriceTl > 0.0 -> o.packagePriceTl / safeUnits
                else -> null
            }
        }.minOrNull() ?: minOf(resolvedBimUnit, resolvedSokUnit, resolvedA101Unit)
    } else {
        minOf(resolvedBimUnit, resolvedSokUnit, resolvedA101Unit)
    }
    return IngredientPriceEntity(
        name = name,
        unit = unit,
        unitPriceTl = minUnit,
        bimPriceTl = resolvedBimUnit,
        sokPriceTl = resolvedSokUnit,
        a101PriceTl = resolvedA101Unit,
        packageLabel = packageLabel,
        packageUnits = safeUnits,
        bimPackagePriceTl = resolvedBimPkg,
        sokPackagePriceTl = resolvedSokPkg,
        a101PackagePriceTl = resolvedA101Pkg,
        marketOffersJson = offersJson,
        kcalPerUnit = kcalPerUnit,
        updatedLabel = updatedLabel
    )
}

class SeedManager(
    private val context: Context,
    private val recipeDao: RecipeDao,
    private val priceDao: PriceDao
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val mutex = Mutex()
    private val prefs by lazy {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    suspend fun seedIfNeeded() = withContext(Dispatchers.IO) {
        mutex.withLock {
            // Çok noktalı bütünlük kilidi (Split Enforcement): MainActivity baypas edilse bile kasa açılmaz
            if (!AppIntegrityGuard.isAuthenticInstall(context)) {
                return@withLock
            }
            val savedVersion = prefs.getInt(KEY_SEED_VERSION, 0)
            val needsSeed = savedVersion < CURRENT_SEED_VERSION ||
                priceDao.count() == 0 ||
                recipeDao.countSeedRecipes() == 0

            if (!needsSeed) return@withLock

            val runtimeCerts = AppIntegrityGuard.getRuntimeVaultCerts(context)
            val rawPrices = AssetVault.decryptForInstall(
                vaultBytes = context.assets.open("prices.enc").use { it.readBytes() },
                runtimePackageName = context.packageName,
                runtimeCertSha256List = runtimeCerts
            )
            val priceDtos = json.decodeFromString<List<MarketPriceDto>>(rawPrices)
            priceDao.insertAll(priceDtos.map { it.toEntity() })

            val rawRecipes = AssetVault.decryptForInstall(
                vaultBytes = context.assets.open("recipes.enc").use { it.readBytes() },
                runtimePackageName = context.packageName,
                runtimeCertSha256List = runtimeCerts
            )
            val recipeDtos = json.decodeFromString<List<SeedRecipeDto>>(rawRecipes)
            recipeDao.insertAll(
                recipeDtos.map {
                    RecipeEntity(
                        id = it.id,
                        title = it.title,
                        description = it.description,
                        ingredientsJson = json.encodeToString(it.ingredients),
                        stepsJson = json.encodeToString(it.steps),
                        equipment = it.equipment,
                        category = it.category,
                        portions = it.portions,
                        prepMinutes = it.prepMinutes,
                        proteinGrams = it.proteinGrams,
                        kcal = it.kcal,
                        isSporcu = it.isSporcu,
                        source = RecipeSource.SEED.name,
                        authorName = it.authorName,
                        createdAt = it.createdAt
                    )
                }
            )

            prefs.edit().putInt(KEY_SEED_VERSION, CURRENT_SEED_VERSION).apply()
        }
    }

    companion object {
        private const val PREFS_NAME = "bugunde_doyduk_seed"
        private const val KEY_SEED_VERSION = "seed_version"
        private const val CURRENT_SEED_VERSION = 13
    }
}
