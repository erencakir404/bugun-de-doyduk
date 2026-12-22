package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import com.erencakir.bugundedoyduk.data.model.RecipeSource
import java.util.Locale

data class ShareFormDraft(
    val title: String = "",
    val description: String = "",
    val authorName: String = "",
    val equipment: EquipmentType = EquipmentType.PISIRMESIZ,
    val category: RecipeCategory = RecipeCategory.YEMEK,
    val ingredientsText: String = "",
    val stepsText: String = "",
    val portionsText: String = "1",
    val prepMinutesText: String = "5",
    val proteinGramsText: String = "10",
    val kcalText: String = "300"
)

sealed interface ValidationResult {
    data class Valid(val recipe: Recipe) : ValidationResult
    data class Invalid(val errors: List<String>) : ValidationResult
}

object RecipeValidator {
    const val MIN_TITLE_LENGTH = 3
    const val MAX_TITLE_LENGTH = 80
    const val MAX_DESCRIPTION_LENGTH = 300
    const val MAX_INGREDIENTS = 30
    const val MAX_STEPS = 20

    private val trLocale = Locale.forLanguageTag("tr-TR")
    private val forbiddenKeywords = listOf(
        "ocak",
        "tost makinesi",
        "elektrikli ızgara",
        "rezistans",
        "tüp",
        "fırın"
    )

    fun parseIngredients(rawText: String): List<IngredientItem> {
        return rawText.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { line ->
                val parts = line.split(",").map { it.trim() }
                when {
                    parts.size >= 3 -> {
                        val name = parts.first()
                        val unit = parts.last()
                        val amountText = parts.subList(1, parts.size - 1).joinToString(".")
                        val amount = amountText.toDoubleOrNull()
                        if (name.isNotBlank() && amount != null && amount > 0.0 && unit.isNotBlank()) {
                            IngredientItem(name, amount, unit)
                        } else {
                            null
                        }
                    }
                    parts.size == 1 && parts[0].isNotBlank() -> {
                        IngredientItem(parts[0], 1.0, "adet")
                    }
                    else -> null
                }
            }
    }

    fun validate(draft: ShareFormDraft): ValidationResult {
        val errors = mutableListOf<String>()

        val title = draft.title.trim()
        if (title.length !in MIN_TITLE_LENGTH..MAX_TITLE_LENGTH) {
            errors += "Tarif başlığı $MIN_TITLE_LENGTH ile $MAX_TITLE_LENGTH karakter arasında olmalıdır."
        }

        val description = draft.description.trim()
        if (description.length > MAX_DESCRIPTION_LENGTH) {
            errors += "Açıklama en fazla $MAX_DESCRIPTION_LENGTH karakter olabilir."
        }

        val ingredients = parseIngredients(draft.ingredientsText)
        if (ingredients.isEmpty()) {
            errors += "En az 1 geçerli malzeme girin (ör. Yulaf ezmesi, 60, g)."
        } else if (ingredients.size > MAX_INGREDIENTS) {
            errors += "En fazla $MAX_INGREDIENTS malzeme ekleyebilirsiniz."
        }

        val steps = draft.stepsText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (steps.isEmpty()) {
            errors += "En az 1 hazırlanış adımı girin."
        } else if (steps.size > MAX_STEPS) {
            errors += "En fazla $MAX_STEPS adım ekleyebilirsiniz."
        }

        val portions = draft.portionsText.trim().toIntOrNull()
        if (portions == null || portions !in 1..20) {
            errors += "Porsiyon 1 ile 20 arasında bir tam sayı olmalıdır."
        }

        val prepMinutes = draft.prepMinutesText.trim().toIntOrNull()
        if (prepMinutes == null || prepMinutes !in 1..180) {
            errors += "Hazırlama süresi 1 ile 180 dakika arasında olmalıdır."
        }

        val protein = draft.proteinGramsText.trim().toIntOrNull()
        if (protein == null || protein !in 0..250) {
            errors += "Protein değeri 0 ile 250 g arasında olmalıdır."
        }

        val kcal = draft.kcalText.trim().toIntOrNull()
        if (kcal == null || kcal !in 0..3000) {
            errors += "Kalori değeri 0 ile 3000 kcal arasında olmalıdır."
        }

        val combinedText = buildString {
            append(title).append(' ')
            append(description).append(' ')
            append(steps.joinToString(" "))
        }.lowercase(trLocale)

        val activeForbidden = if (draft.equipment == EquipmentType.OCAK_TAVA) {
            // Öğrenci evi / aile mutfağı tariflerinde ocak serbest; tehlikeli/uygunsuz cihazlar hâlâ engelli
            forbiddenKeywords.filter { it != "ocak" }
        } else {
            forbiddenKeywords
        }
        val matchedForbidden = activeForbidden.firstOrNull { combinedText.contains(it) }
        if (matchedForbidden != null) {
            errors += "Yurt kuralları gereği yasaklı cihaz içeren tarif paylaşılamaz ('$matchedForbidden')."
        }

        if (errors.isNotEmpty()) {
            return ValidationResult.Invalid(errors)
        }

        val safeProtein = protein ?: 0
        return ValidationResult.Valid(
            Recipe(
                id = "",
                title = title,
                description = description,
                ingredients = ingredients,
                steps = steps,
                equipment = draft.equipment,
                category = draft.category,
                portions = portions ?: 1,
                prepMinutes = prepMinutes ?: 5,
                proteinGrams = safeProtein,
                kcal = kcal ?: 0,
                isSporcu = safeProtein >= RecipeFilter.SPORCU_MIN_PROTEIN_G,
                source = RecipeSource.COMMUNITY,
                authorName = draft.authorName.trim().take(40).ifBlank { "KYK Öğrencisi" },
                createdAt = System.currentTimeMillis()
            )
        )
    }
}
