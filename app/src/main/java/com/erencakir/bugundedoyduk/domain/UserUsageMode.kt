package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.EquipmentType

/**
 * Uygulamanın tek çatı altında hem KYK öğrencilerine hem Türkiye genelindeki
 * öğrenci evi, aile ve bireysel kullanıcılara kişiselleşmesini sağlayan profil modu.
 */
enum class UserUsageMode(
    val label: String,
    val shortLabel: String,
    val emoji: String,
    val subtitle: String,
    val defaultDailyBudgetTl: Double,
    val defaultMonthlyBudgetTl: Double,
    val defaultPortions: Int,
    val allowedEquipments: Set<EquipmentType>
) {
    KYK_YURT(
        label = "KYK Öğrencisi",
        shortLabel = "KYK Modu",
        emoji = "🎓",
        subtitle = "Yalnızca pişirmesiz & kettle • 1–2 kişilik yurt bütçesi",
        defaultDailyBudgetTl = 120.0,
        defaultMonthlyBudgetTl = 3_500.0,
        defaultPortions = 1,
        allowedEquipments = setOf(EquipmentType.PISIRMESIZ, EquipmentType.KETTLE)
    ),
    OGRENCI_EVI(
        label = "Öğrenci Evi",
        shortLabel = "Öğrenci Evi",
        emoji = "🏠",
        subtitle = "Ocak, tava, kettle & pratik ev tarifleri • 1–2 kişilik",
        defaultDailyBudgetTl = 150.0,
        defaultMonthlyBudgetTl = 4_500.0,
        defaultPortions = 2,
        allowedEquipments = setOf(
            EquipmentType.PISIRMESIZ,
            EquipmentType.KETTLE,
            EquipmentType.MIKRODALGA_ORTAK_MUTFAK,
            EquipmentType.OCAK_TAVA
        )
    ),
    AILE(
        label = "Aile",
        shortLabel = "Aile Modu",
        emoji = "👨‍👩‍👧‍👦",
        subtitle = "Ocak & tencere dahil bereketli 3–6 kişilik sofralar",
        defaultDailyBudgetTl = 350.0,
        defaultMonthlyBudgetTl = 10_000.0,
        defaultPortions = 4,
        allowedEquipments = setOf(
            EquipmentType.PISIRMESIZ,
            EquipmentType.KETTLE,
            EquipmentType.MIKRODALGA_ORTAK_MUTFAK,
            EquipmentType.OCAK_TAVA
        )
    ),
    BIREYSEL(
        label = "Bireysel / Çalışan",
        shortLabel = "Bireysel",
        emoji = "💼",
        subtitle = "Pratik tek tava, hızlı ve yüksek proteinli öğünler",
        defaultDailyBudgetTl = 180.0,
        defaultMonthlyBudgetTl = 5_500.0,
        defaultPortions = 1,
        allowedEquipments = setOf(
            EquipmentType.PISIRMESIZ,
            EquipmentType.KETTLE,
            EquipmentType.MIKRODALGA_ORTAK_MUTFAK,
            EquipmentType.OCAK_TAVA
        )
    );

    companion object {
        fun fromKey(raw: String?): UserUsageMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: KYK_YURT
    }
}

object UserModePersonalizer {

    /**
     * Seçili kullanıcı moduna göre "Sana Özel Tarifler" sıralamasını deterministik biçimde kişiselleştirir.
     * Hiçbir tarifi gizlemez; yalnızca modla en uyumlu tarifleri üst sıraya taşır.
     */
    fun rankForYou(
        recipes: List<RecipeWithCost>,
        mode: UserUsageMode,
        limit: Int = 8
    ): List<RecipeWithCost> {
        if (recipes.isEmpty()) return emptyList()
        val comparator: Comparator<RecipeWithCost> = when (mode) {
            UserUsageMode.KYK_YURT -> compareByDescending<RecipeWithCost> { it.isFavorite }
                .thenByDescending { it.recipe.equipment in mode.allowedEquipments }
                .thenByDescending { it.recipe.portions <= 2 && it.cost.totalCostTl <= 95.0 }
                .thenByDescending { it.recipe.id == "seed_02" || it.recipe.id == "seed_42" }
                .thenByDescending { it.recipe.proteinGrams }
                .thenBy { it.cost.totalCostTl }

            UserUsageMode.OGRENCI_EVI -> compareByDescending<RecipeWithCost> { it.isFavorite }
                .thenByDescending { it.recipe.equipment == EquipmentType.OCAK_TAVA }
                .thenByDescending { it.recipe.portions in 1..3 && it.cost.totalCostTl <= 140.0 }
                .thenByDescending { it.recipe.equipment == EquipmentType.KETTLE || it.recipe.equipment == EquipmentType.MIKRODALGA_ORTAK_MUTFAK }
                .thenByDescending { it.recipe.proteinGrams }
                .thenBy { it.cost.totalCostTl }

            UserUsageMode.AILE -> compareByDescending<RecipeWithCost> { it.isFavorite }
                .thenByDescending { it.recipe.equipment == EquipmentType.OCAK_TAVA && it.recipe.portions >= 2 }
                .thenByDescending { it.recipe.portions >= 3 }
                .thenBy { it.cost.totalCostTl / it.recipe.portions.coerceAtLeast(1) }
                .thenByDescending { it.recipe.proteinGrams }

            UserUsageMode.BIREYSEL -> compareByDescending<RecipeWithCost> { it.isFavorite }
                .thenByDescending { it.recipe.prepMinutes <= 10 && it.recipe.portions <= 2 }
                .thenByDescending { it.recipe.proteinGrams }
                .thenBy { it.cost.totalCostTl }
        }
        return recipes.sortedWith(comparator).take(limit)
    }
}
