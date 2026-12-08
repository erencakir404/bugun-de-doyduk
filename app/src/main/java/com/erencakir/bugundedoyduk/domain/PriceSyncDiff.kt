package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.IngredientPrice
import kotlin.math.abs

/**
 * İki market fiyat listesi arasındaki gerçek fiyat değişikliklerini hesaplar.
 * Saf Kotlin'dir; JVM birim testleriyle doğrulanır.
 */
object PriceSyncDiff {

    private const val EPSILON_TL = 0.009

    fun countChangedProducts(
        existing: List<IngredientPrice>,
        incoming: List<IngredientPrice>
    ): Int {
        if (incoming.isEmpty()) return 0
        if (existing.isEmpty()) return incoming.size

        val existingMap = existing.associateBy { it.name.trim().lowercase() }
        var changed = 0
        for (item in incoming) {
            val prev = existingMap[item.name.trim().lowercase()]
            if (prev == null || hasPriceDifference(prev, item)) {
                changed++
            }
        }
        return changed
    }

    private fun hasPriceDifference(a: IngredientPrice, b: IngredientPrice): Boolean {
        if (abs(a.bimPackagePriceTl - b.bimPackagePriceTl) > EPSILON_TL) return true
        if (abs(a.sokPackagePriceTl - b.sokPackagePriceTl) > EPSILON_TL) return true
        if (abs(a.a101PackagePriceTl - b.a101PackagePriceTl) > EPSILON_TL) return true
        if (abs(a.unitPriceTl - b.unitPriceTl) > 0.0005) return true
        if (a.offers.size != b.offers.size) return true
        for ((market, offerB) in b.offers) {
            val offerA = a.offers[market] ?: return true
            if (abs(offerA.packagePriceTl - offerB.packagePriceTl) > EPSILON_TL) return true
            if (offerA.brand != offerB.brand) return true
        }
        return false
    }
}
