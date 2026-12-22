package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import java.util.UUID
import kotlin.math.roundToInt

data class RecipeSectionDraft(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val minutes: Int = 3,
    val ingredients: List<IngredientItem> = emptyList(),
    val sentencesText: String = ""
)

data class GeneratedRecipeDraft(
    val title: String,
    val description: String,
    val portions: Int,
    val equipment: EquipmentType,
    val category: RecipeCategory,
    val prepMinutes: Int,
    val proteinGrams: Int,
    val kcal: Int,
    val sections: List<RecipeSectionDraft>
)

object RecipeDraftGenerator {

    private data class KnownIngredientSpec(
        val keywords: List<String>,
        val displayName: String,
        val baseAmountPerPortion: Double,
        val unit: String,
        val kcalPerPortion: Int,
        val proteinPerPortion: Int
    )

    private val knownIngredients = listOf(
        KnownIngredientSpec(listOf("ton bal", "tonbal"), "Ton balığı", 80.0, "g", 130, 20),
        KnownIngredientSpec(listOf("beyaz peynir", "peynir"), "Beyaz peynir", 30.0, "g", 85, 5),
        KnownIngredientSpec(listOf("krem peynir", "labne"), "Krem peynir", 30.0, "g", 80, 3),
        KnownIngredientSpec(listOf("kasar", "kaşar"), "Kaşar peyniri", 30.0, "g", 105, 7),
        KnownIngredientSpec(listOf("ayran"), "Ayran", 150.0, "ml", 55, 3),
        KnownIngredientSpec(listOf("lavas", "lavaş", "durum", "dürüm"), "Tam buğday lavaş", 1.0, "adet", 180, 6),
        KnownIngredientSpec(listOf("hindi", "fume", "füme"), "Hindi füme", 40.0, "g", 55, 9),
        KnownIngredientSpec(listOf("nane"), "Kuru nane", 1.0, "tutam", 2, 0),
        KnownIngredientSpec(listOf("kekik"), "Kekik", 1.0, "tutam", 2, 0),
        KnownIngredientSpec(listOf("yulaf"), "Yulaf ezmesi", 50.0, "g", 185, 7),
        KnownIngredientSpec(listOf("sut", "süt"), "Süt", 200.0, "ml", 100, 6),
        KnownIngredientSpec(listOf("yogurt", "yoğurt"), "Yoğurt", 150.0, "g", 95, 6),
        KnownIngredientSpec(listOf("muz"), "Muz", 1.0, "adet", 95, 1),
        KnownIngredientSpec(listOf("kakao"), "Kakao", 1.0, "yk", 25, 1),
        KnownIngredientSpec(listOf("bal"), "Bal", 1.0, "tk", 32, 0),
        KnownIngredientSpec(listOf("fistik", "fıstık"), "Fıstık ezmesi", 20.0, "g", 120, 5),
        KnownIngredientSpec(listOf("nohut"), "Haşlanmış nohut", 100.0, "g", 140, 8),
        KnownIngredientSpec(listOf("misir", "mısır"), "Konserve mısır", 50.0, "g", 45, 2),
        KnownIngredientSpec(listOf("domates"), "Domates", 1.0, "adet", 22, 1),
        KnownIngredientSpec(listOf("salatalik", "salatalık"), "Salatalık", 1.0, "adet", 16, 1),
        KnownIngredientSpec(listOf("yesillik", "yeşillik", "marul", "roka"), "Yeşillik", 30.0, "g", 10, 1),
        KnownIngredientSpec(listOf("zeytinyag", "zeytinyağ"), "Zeytinyağı", 1.0, "yk", 90, 0),
        KnownIngredientSpec(listOf("makarna", "noodle", "eriste", "erişte"), "Makarna", 80.0, "g", 280, 10),
        KnownIngredientSpec(listOf("kuskus"), "Kuskus", 75.0, "g", 265, 9),
        KnownIngredientSpec(listOf("chia"), "Chia tohumu", 15.0, "g", 72, 3),
        KnownIngredientSpec(listOf("biskuvi", "bisküvi"), "Petibör bisküvi", 50.0, "g", 215, 3),
        KnownIngredientSpec(listOf("kahve"), "Granül kahve", 1.0, "tk", 5, 0)
    )

    fun defaultShowcaseDraft(): GeneratedRecipeDraft = GeneratedRecipeDraft(
        title = "6 Kişilik Yurt Katı Sofrası",
        description = "Pişirmesiz, pratik ve yüksek proteinli yurt katı buluşma dürümü.",
        portions = 6,
        equipment = EquipmentType.PISIRMESIZ,
        category = RecipeCategory.YEMEK,
        prepMinutes = 15,
        proteinGrams = 38,
        kcal = 620,
        sections = listOf(
            RecipeSectionDraft(
                title = "Lavaş ve Yeşillik Hazırlığı",
                minutes = 2,
                ingredients = listOf(
                    IngredientItem("Tam buğday lavaş", 6.0, "adet"),
                    IngredientItem("Yeşillik", 120.0, "g")
                ),
                sentencesText = "Lavaşları temiz tezgaha serin. Yeşillikleri yıkayıp fazla suyunu süzün."
            ),
            RecipeSectionDraft(
                title = "Peynirli Ayran Sosu",
                minutes = 3,
                ingredients = listOf(
                    IngredientItem("Beyaz peynir", 60.0, "g"),
                    IngredientItem("Ayran", 300.0, "ml"),
                    IngredientItem("Kuru nane", 1.0, "tutam")
                ),
                sentencesText = "60 g beyaz peyniri derin bir kasede çatalla ezin. Üzerine 1 tutam kuru nane ekleyip iyice karıştırın. Ardından 300 ml soğuk ayranı yavaşça ilave ederek pürüzsüz bir sos hazırlayın."
            ),
            RecipeSectionDraft(
                title = "Ton Balığı ve Hindi Füme Dizimi",
                minutes = 5,
                ingredients = listOf(
                    IngredientItem("Ton balığı", 320.0, "g"),
                    IngredientItem("Hindi füme", 180.0, "g")
                ),
                sentencesText = "Süzülmüş ton balığını lavaşlara eşit şekilde paylaştırın. Üzerine hindi füme dilimlerini ve yeşillikleri yerleştirin."
            ),
            RecipeSectionDraft(
                title = "Sarma ve Servis",
                minutes = 5,
                ingredients = listOf(
                    IngredientItem("Domates", 2.0, "adet")
                ),
                sentencesText = "Peynirli ayran sosunu malzemelerin üzerine gezdirin. Lavaşları sıkıca sarıp ikiye bölerek servis edin."
            )
        )
    )

    fun generateFromPrompt(rawPrompt: String): GeneratedRecipeDraft {
        val prompt = rawPrompt.trim()
        if (prompt.isBlank()) return defaultShowcaseDraft()

        val folded = TurkishText.foldForSearch(prompt)

        // Showcase dorm feast shortcut
        if (folded.contains("ton bal") && folded.contains("ayran") && (folded.contains("durum") || folded.contains("yurt"))) {
            val portions = extractPortions(folded) ?: 6
            val base = defaultShowcaseDraft()
            return if (portions == base.portions) base else scaleDraftPortions(base, portions)
        }

        // Microwave mug brownie shortcut
        if (folded.contains("brownie") || (folded.contains("kupa") && folded.contains("kakao"))) {
            val portions = extractPortions(folded) ?: 1
            return scaleDraftPortions(
                GeneratedRecipeDraft(
                    title = "Mikrodalgada Kupa Brownie",
                    description = "Yulaf, muz ve kakao ile 4 dakikada hazırlanan tek kişilik tatlı kriz çözümü.",
                    portions = 1,
                    equipment = EquipmentType.MIKRODALGA_ORTAK_MUTFAK,
                    category = RecipeCategory.KEK_TATLI,
                    prepMinutes = 4,
                    proteinGrams = 9,
                    kcal = 310,
                    sections = listOf(
                        RecipeSectionDraft(
                            title = "Muz ve Kuru Karışım",
                            minutes = 1,
                            ingredients = listOf(
                                IngredientItem("Muz", 1.0, "adet"),
                                IngredientItem("Yulaf ezmesi", 40.0, "g"),
                                IngredientItem("Kakao", 1.0, "yk")
                            ),
                            sentencesText = "Muzu geniş bir kupada çatalla püre haline getirin. Üzerine 40 g yulaf ezmesi ve 1 yemek kaşığı kakao ekleyin."
                        ),
                        RecipeSectionDraft(
                            title = "Süt ile Kıvam Verme",
                            minutes = 1,
                            ingredients = listOf(
                                IngredientItem("Süt", 60.0, "ml"),
                                IngredientItem("Bal", 1.0, "tk")
                            ),
                            sentencesText = "60 ml sütü ve 1 tatlı kaşığı balı kupaya ilave edin. Topak kalmayana kadar kaşıkla iyice karıştırın."
                        ),
                        RecipeSectionDraft(
                            title = "Mikrodalgada Pişirme",
                            minutes = 2,
                            ingredients = emptyList(),
                            sentencesText = "Kupayı mikrodalgada 90 saniye yüksek ayarda pişirin. 1 dakika dinlendirdikten sonra sıcak servis edin."
                        )
                    )
                ),
                portions
            )
        }

        // Kettle creamy pasta shortcut
        if (folded.contains("makarna") || folded.contains("noodle")) {
            val portions = extractPortions(folded) ?: 1
            return scaleDraftPortions(
                GeneratedRecipeDraft(
                    title = "Kettle'da 5 Dakikada Kremalı Makarna",
                    description = "Süzgeç gerektirmeden az suyla çektirilen pratik yurt makarnası.",
                    portions = 1,
                    equipment = EquipmentType.KETTLE,
                    category = RecipeCategory.YEMEK,
                    prepMinutes = 6,
                    proteinGrams = 15,
                    kcal = 420,
                    sections = listOf(
                        RecipeSectionDraft(
                            title = "Kettle'da Sıcak Su Hazırlığı",
                            minutes = 2,
                            ingredients = listOf(
                                IngredientItem("Makarna", 80.0, "g")
                            ),
                            sentencesText = "Kettle'da 300 ml suyu kaynatın. 80 g ince makarnayı ısıya dayanıklı kaseye alıp üzerini geçecek kadar kaynar su ekleyin."
                        ),
                        RecipeSectionDraft(
                            title = "Demleme ve Kremalı Sos",
                            minutes = 3,
                            ingredients = listOf(
                                IngredientItem("Krem peynir", 30.0, "g"),
                                IngredientItem("Kekik", 1.0, "tutam")
                            ),
                            sentencesText = "Kapağı kapatıp 3 dakika yumuşamasını bekleyin. İçine 30 g krem peynir ve 1 tutam kekik ekleyip kremamsı olana kadar karıştırın."
                        ),
                        RecipeSectionDraft(
                            title = "Son Dokunuş ve Servis",
                            minutes = 1,
                            ingredients = listOf(
                                IngredientItem("Kaşar peyniri", 20.0, "g")
                            ),
                            sentencesText = "Sıcak makarnanın üzerine 20 g rendelenmiş kaşar peyniri serpin. Karıştırıp bekletmeden servis edin."
                        )
                    )
                ),
                portions
            )
        }

        // Dynamic Turkish prompt generator for any custom input
        val portions = extractPortions(folded) ?: 2
        val equipment = when {
            folded.contains("tava") || folded.contains("tencere") || folded.contains("ocak") ||
                folded.contains("kavur") || folded.contains("pankek") || folded.contains("helva") || folded.contains("saksuka") ->
                EquipmentType.OCAK_TAVA
            folded.contains("kettle") || folded.contains("kaynar") || folded.contains("demle") ->
                EquipmentType.KETTLE
            folded.contains("mikrodalga") || folded.contains("kupa") || folded.contains("fincan") ->
                EquipmentType.MIKRODALGA_ORTAK_MUTFAK
            else -> EquipmentType.PISIRMESIZ
        }
        val category = when {
            folded.contains("tatli") || folded.contains("kek") || folded.contains("puding") || folded.contains("cikolata") ->
                RecipeCategory.KEK_TATLI
            folded.contains("kahvalti") || folded.contains("yulaf") || folded.contains("simit") ->
                RecipeCategory.KAHVALTI
            folded.contains("atistirmalik") || folded.contains("shake") || folded.contains("bar") ->
                RecipeCategory.ATISTIRMALIK
            else -> RecipeCategory.YEMEK
        }

        val matchedSpecs = knownIngredients.filter { spec ->
            spec.keywords.any { kw -> folded.contains(kw) }
        }
        val finalSpecs = if (matchedSpecs.isNotEmpty()) {
            matchedSpecs.take(6)
        } else {
            listOf(
                knownIngredients[0], // Ton balığı
                knownIngredients[1], // Beyaz peynir
                knownIngredients[5]  // Lavaş
            )
        }

        val scaledItems = finalSpecs.map { spec ->
            val amt = if (spec.unit == "tutam") 1.0 else roundClean(spec.baseAmountPerPortion * portions)
            IngredientItem(spec.displayName, amt, spec.unit)
        }
        val totalProtein = finalSpecs.sumOf { it.proteinPerPortion }.coerceIn(8, 60)
        val totalKcal = finalSpecs.sumOf { it.kcalPerPortion }.coerceIn(180, 950)

        val firstGroup = scaledItems.take((scaledItems.size + 1) / 2)
        val secondGroup = scaledItems.drop(firstGroup.size)

        val firstNames = firstGroup.joinToString(", ") { RecipeNarrator.formatCompactChip(it) }
        val secondNames = secondGroup.joinToString(", ") { RecipeNarrator.formatCompactChip(it) }

        val equipmentAction = when (equipment) {
            EquipmentType.KETTLE -> "Kettle'da ısıttığınız suyu dikkatlice ekleyip 3 dakika demleyin."
            EquipmentType.MIKRODALGA_ORTAK_MUTFAK -> "Karışımı mikrodalgaya uygun kaba alıp 2 dakika ısıtın."
            EquipmentType.OCAK_TAVA -> "Tavayı orta ateşte ısıtıp malzemeleri 6–8 dakika ağır ağır soteleyerek pişirin."
            EquipmentType.PISIRMESIZ -> "Tüm malzemeleri geniş bir kasede homojen kıvam alana kadar karıştırın."
        }

        val sections = buildList {
            add(
                RecipeSectionDraft(
                    title = "Temel Malzeme Hazırlığı",
                    minutes = 3,
                    ingredients = firstGroup,
                    sentencesText = "$firstNames malzemelerini temiz bir kasede hazırlayın. Ölçüleri $portions porsiyon olacak şekilde düzenleyin."
                )
            )
            add(
                RecipeSectionDraft(
                    title = "Birleştirme ve Kıvam",
                    minutes = 4,
                    ingredients = secondGroup,
                    sentencesText = buildString {
                        if (secondNames.isNotBlank()) {
                            append("Üzerine $secondNames ilave edin. ")
                        }
                        append(equipmentAction)
                    }
                )
            )
            add(
                RecipeSectionDraft(
                    title = "Son Dokunuş ve Servis",
                    minutes = 2,
                    ingredients = emptyList(),
                    sentencesText = "Damak tadınıza göre baharat veya sos ekleyin. Porsiyonlara paylaştırıp taze servis edin."
                )
            )
        }

        val cleanTitle = prompt
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(TurkishText.LOCALE) else it.toString() }
            .take(64)

        return GeneratedRecipeDraft(
            title = cleanTitle,
            description = "$portions kişilik, ${equipment.label.lowercase(TurkishText.LOCALE)} ile hazırlanan pratik yurt tarifi.",
            portions = portions,
            equipment = equipment,
            category = category,
            prepMinutes = sections.sumOf { it.minutes }.coerceAtLeast(3),
            proteinGrams = totalProtein,
            kcal = totalKcal,
            sections = sections
        )
    }

    private fun scaleDraftPortions(draft: GeneratedRecipeDraft, targetPortions: Int): GeneratedRecipeDraft {
        val safeTarget = targetPortions.coerceIn(1, 12)
        val ratio = safeTarget.toDouble() / draft.portions.coerceAtLeast(1).toDouble()
        return draft.copy(
            portions = safeTarget,
            sections = draft.sections.map { sec ->
                sec.copy(
                    ingredients = sec.ingredients.map { ing ->
                        val nextAmt = if (ing.unit == "tutam") ing.amount else roundClean(ing.amount * ratio)
                        ing.copy(amount = nextAmt.coerceAtLeast(0.5))
                    }
                )
            }
        )
    }

    private fun extractPortions(foldedPrompt: String): Int? {
        val match = Regex("(\\d{1,2})\\s*(kisilik|kisi|porsiyon)").find(foldedPrompt)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 12)
    }

    private fun roundClean(value: Double): Double =
        if (value >= 10.0) value.roundToInt().toDouble()
        else ((value * 10.0).roundToInt() / 10.0)
}
