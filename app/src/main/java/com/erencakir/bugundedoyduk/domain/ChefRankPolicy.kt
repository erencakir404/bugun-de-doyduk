package com.erencakir.bugundedoyduk.domain

/**
 * Yalnızca daha önce paylaşılmamış özgün tarif sayısı ve topluluk değerlendirmesine göre
 * Şef ünvanı, sembolü ve Kristal / Altın renk paletini hesaplayan saf kural motoru.
 *
 * Kademeler:
 * - 0–4 özgün tarif   : Yurt Çırağı (🍳)
 * - 5–9 özgün tarif   : Yurt Aşçısı ★ (Bronz ton)
 * - 10–19 özgün tarif : Usta Şef ✦ (Gümüş/Buz parıltısı)
 * - 20–49 özgün tarif : Kristal Şef ❖ (Kristalimsi turkuaz/elmas tonu)
 * - 50+ özgün tarif   : Altın Baş Şef 👑 (Altınsı parlak ton)
 */
enum class ChefTier(
    val title: String,
    val symbol: String,
    val minUniqueRecipes: Int,
    val accentColorHex: Long,
    val darkAccentColorHex: Long,
    val badgeBgHex: Long,
    val darkBadgeBgHex: Long,
    val shortBenefit: String
) {
    CIRAK(
        title = "Yurt Çırağı",
        symbol = "🍳",
        minUniqueRecipes = 0,
        accentColorHex = 0xFF475569,
        darkAccentColorHex = 0xFFCBD5E1,
        badgeBgHex = 0xFFF1F5F9,
        darkBadgeBgHex = 0xFF1E293B,
        shortBenefit = "5 özgün tarif paylaşarak Yurt Aşçısı ★ ol"
    ),
    YURT_ASCISI(
        title = "Yurt Aşçısı",
        symbol = "★",
        minUniqueRecipes = 5,
        accentColorHex = 0xFFB45309,
        darkAccentColorHex = 0xFFF59E0B,
        badgeBgHex = 0xFFFEF3C7,
        darkBadgeBgHex = 0xFF451A03,
        shortBenefit = "Bronz yıldızlı kullanıcı adı (5+ özgün tarif)"
    ),
    USTA_SEF(
        title = "Usta Şef",
        symbol = "✦",
        minUniqueRecipes = 10,
        accentColorHex = 0xFF334155,
        darkAccentColorHex = 0xFFE2E8F0,
        badgeBgHex = 0xFFE2E8F0,
        darkBadgeBgHex = 0xFF334155,
        shortBenefit = "Gümüş parıltılı ✦ Usta Şef rozeti (10+ özgün tarif)"
    ),
    KRISTAL_SEF(
        title = "Kristal Şef",
        symbol = "💎",
        minUniqueRecipes = 20,
        accentColorHex = 0xFF0284C7,
        darkAccentColorHex = 0xFF38BDF8,
        badgeBgHex = 0xFFE0F2FE,
        darkBadgeBgHex = 0xFF0C4A6E,
        shortBenefit = "Kristalimsi mavi yazı rengi ve 💎 elmas rozet (20+ özgün tarif)"
    ),
    ALTIN_BAS_SEF(
        title = "Altın Baş Şef",
        symbol = "👑",
        minUniqueRecipes = 50,
        accentColorHex = 0xFFD97706,
        darkAccentColorHex = 0xFFFBBF24,
        badgeBgHex = 0xFFFEF9C3,
        darkBadgeBgHex = 0xFF422006,
        shortBenefit = "Altınsı parlak yazı rengi ve 👑 Baş Şef tacı (50+ özgün tarif)"
    )
}

data class ChefRankBadge(
    val tier: ChefTier,
    val uniqueRecipeCount: Int,
    val averageRating: Double?,
    val isHighRated: Boolean,
    val nextTier: ChefTier?,
    val remainingToNext: Int
) {
    val displayLabel: String
        get() = buildString {
            append(tier.symbol)
            append(' ')
            append(tier.title)
            if (isHighRated) append(" • ⭐")
        }
}

object ChefRankPolicy {
    const val HIGH_RATING_THRESHOLD = 8.5
    const val HIGH_RATING_MIN_RECIPES = 3

    fun evaluate(
        uniqueRecipeCount: Int,
        averageRating: Double? = null
    ): ChefRankBadge {
        val safeCount = uniqueRecipeCount.coerceAtLeast(0)
        val tier = when {
            safeCount >= ChefTier.ALTIN_BAS_SEF.minUniqueRecipes -> ChefTier.ALTIN_BAS_SEF
            safeCount >= ChefTier.KRISTAL_SEF.minUniqueRecipes -> ChefTier.KRISTAL_SEF
            safeCount >= ChefTier.USTA_SEF.minUniqueRecipes -> ChefTier.USTA_SEF
            safeCount >= ChefTier.YURT_ASCISI.minUniqueRecipes -> ChefTier.YURT_ASCISI
            else -> ChefTier.CIRAK
        }
        val ordered = ChefTier.entries
        val next = ordered.firstOrNull { it.minUniqueRecipes > safeCount }
        val remaining = if (next != null) (next.minUniqueRecipes - safeCount).coerceAtLeast(0) else 0
        val highRated = safeCount >= HIGH_RATING_MIN_RECIPES &&
            averageRating != null &&
            averageRating >= HIGH_RATING_THRESHOLD
        return ChefRankBadge(
            tier = tier,
            uniqueRecipeCount = safeCount,
            averageRating = averageRating,
            isHighRated = highRated,
            nextTier = next,
            remainingToNext = remaining
        )
    }
}
