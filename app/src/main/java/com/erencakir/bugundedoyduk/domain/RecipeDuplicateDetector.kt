package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.Recipe

/**
 * Aynı veya daha önce paylaşılmış bir tarifin tekrar eklenmesini engelleyen özgünlük denetleyicisi.
 *
 * Kurallar:
 * 1. Normalize edilmiş tarif başlığı mevcut yerleşik (42 tarif) veya topluluk tariflerinden biriyle
 *    birebir eşleşiyorsa reddedilir.
 * 2. Başlık küçük farkla değiştirilmiş olsa bile malzeme setlerinin Jaccard benzerliği >= %80
 *    (ve en az 2 ortak malzeme) ise kopya tarif olarak reddedilir.
 */
data class DuplicateCheckResult(
    val isDuplicate: Boolean,
    val matchedTitle: String? = null,
    val reason: String? = null
)

object RecipeDuplicateDetector {
    const val INGREDIENT_JACCARD_THRESHOLD = 0.80

    fun normalizeTitle(raw: String): String {
        return TurkishText.foldForSearch(raw)
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun normalizeIngredientKeys(ingredients: List<IngredientItem>): Set<String> {
        return ingredients
            .map { TurkishText.foldForSearch(it.name).replace(Regex("[^a-z0-9\\s]"), " ").trim() }
            .filter { it.isNotBlank() }
            .toSet()
    }

    fun checkDuplicate(
        candidateTitle: String,
        candidateIngredients: List<IngredientItem>,
        existingRecipes: List<Recipe>
    ): DuplicateCheckResult {
        val normTitle = normalizeTitle(candidateTitle)
        if (normTitle.isBlank()) return DuplicateCheckResult(isDuplicate = false)
        val candSet = normalizeIngredientKeys(candidateIngredients)

        for (existing in existingRecipes) {
            val exTitle = normalizeTitle(existing.title)
            if (exTitle.isNotBlank() && exTitle == normTitle) {
                return DuplicateCheckResult(
                    isDuplicate = true,
                    matchedTitle = existing.title,
                    reason = "Bu tarif (\"${existing.title}\") zaten uygulamada paylaşılmış. Yalnızca daha önce paylaşılmamış özgün tarifler kabul edilir."
                )
            }
            val exSet = normalizeIngredientKeys(existing.ingredients)
            if (candSet.size >= 2 && exSet.size >= 2) {
                val intersection = candSet.intersect(exSet).size
                val union = candSet.union(exSet).size
                val jaccard = if (union > 0) intersection.toDouble() / union.toDouble() else 0.0
                if (intersection >= 2 && jaccard >= INGREDIENT_JACCARD_THRESHOLD) {
                    return DuplicateCheckResult(
                        isDuplicate = true,
                        matchedTitle = existing.title,
                        reason = "Malzeme içeriği mevcut \"${existing.title}\" tarifiyle %${(jaccard * 100).toInt()} aynı. Şef rütbesi ve topluluk kalitesi için yalnızca özgün yeni tarifler paylaşılabilir."
                    )
                }
            }
        }
        return DuplicateCheckResult(isDuplicate = false)
    }
}
