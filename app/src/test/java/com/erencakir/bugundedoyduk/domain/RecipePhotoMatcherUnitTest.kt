package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import com.erencakir.bugundedoyduk.data.model.RecipeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipePhotoMatcherUnitTest {

    @Test
    fun exactSeedRecipesMapToDedicatedUniquePhotos() {
        val bananaOats = sampleRecipe("seed_01", "Kettle'da Muzlu Yulaf Lapası", RecipeCategory.KAHVALTI, listOf("Yulaf ezmesi", "Muz"))
        val tiramisu = sampleRecipe("seed_25", "Kedi Dili Tiramisu", RecipeCategory.KEK_TATLI, listOf("Kedi dili bisküvi", "Labne"))
        val cheesecake = sampleRecipe("seed_26", "Çilekli Cheesecake Kup", RecipeCategory.KEK_TATLI, listOf("Çilek", "Labne"))
        val feast = sampleRecipe("seed_31", "6 Kişilik Ziyafet Sofrası", RecipeCategory.YEMEK, listOf("Konserve ton balığı", "Hindi füme"))

        assertEquals(RecipePhotoKey.SEED_01_BANANA_OATS, RecipePhotoMatcher.match(bananaOats).key)
        assertEquals(RecipePhotoKey.SEED_25_TIRAMISU, RecipePhotoMatcher.match(tiramisu).key)
        assertEquals(RecipePhotoKey.SEED_26_STRAWBERRY_CHEESECAKE, RecipePhotoMatcher.match(cheesecake).key)
        assertEquals(RecipePhotoKey.SEED_31_MEZE_FEAST, RecipePhotoMatcher.match(feast).key)
    }

    @Test
    fun allFortyEightSeedRecipesResolveToFortyEightDistinctDedicatedPhotos() {
        val resolvedKeys = (1..48).map { index ->
            val id = "seed_%02d".format(index)
            val key = RecipePhotoMatcher.match(
                sampleRecipe(id, "Tarif $index", RecipeCategory.YEMEK, listOf("Süt"))
            ).key
            assertTrue("$id özel SEED_ fotoğrafına bağlanmalı (gelen: $key)", key.name.startsWith("SEED_"))
            key
        }
        assertEquals("48 yerleşik tarifin her biri benzersiz fotoğraf kullanmalı", 48, resolvedKeys.toSet().size)
    }

    @Test
    fun customUserRecipesMatchByIngredientsAndDoNotCollideUnrelatedDishes() {
        val strawberryBiscuit = RecipePhotoMatcher.matchByContent(
            title = "Bisküvili Çilekli Dondurma Sandviç",
            ingredientNames = listOf("Petibör bisküvi", "Çilekli dondurma", "Çilek", "Fındık kreması"),
            category = RecipeCategory.KEK_TATLI
        )
        val cocoaMilkshake = RecipePhotoMatcher.matchByContent(
            title = "Muzlu Kakaolu Dondurmalı Milkshake",
            ingredientNames = listOf("Kakaolu dondurma", "Süt", "Muz", "Kakao"),
            category = RecipeCategory.ATISTIRMALIK
        )
        val spicyNoodle = RecipePhotoMatcher.matchByContent(
            title = "Domatesli Biberli Acılı Noodle",
            ingredientNames = listOf("Hazır noodle", "Domates", "Yeşil biber"),
            category = RecipeCategory.YEMEK
        )

        assertEquals(RecipePhotoKey.SEED_26_STRAWBERRY_CHEESECAKE, strawberryBiscuit.key)
        assertEquals(RecipePhotoKey.FOOD_ICECREAM_SHAKE, cocoaMilkshake.key)
        assertNotEquals(strawberryBiscuit.key, cocoaMilkshake.key)
        assertEquals(RecipePhotoKey.SEED_37_SPICY_TOMATO_NOODLE, spicyNoodle.key)
        assertTrue(strawberryBiscuit.matchedTags.isNotEmpty())
    }

    @Test
    fun playAppSigningSha256IsAcceptedByIntegrityPolicy() {
        val report = AppIntegrityPolicy.evaluate(
            packageName = AppIntegrityPolicy.EXPECTED_PACKAGE_NAME,
            isDebugBuild = false,
            signingCertSha256List = listOf(AppIntegrityPolicy.PLAY_SIGNING_CERT_SHA256),
            installerPackageName = null,
            isDebuggableFlagSet = false
        )
        assertTrue(report.isAuthentic)
    }

    @Test
    fun firebaseApiKeyBlockedMessageIsClearlyMapped() {
        val msg = FirebaseErrorMapper.mapAuthErrorCode(
            errorCode = "ERROR_INTERNAL_ERROR",
            isRegistration = true,
            rawMessage = "An internal error has occurred. [ Requests from this Android client application com.erencakir.bugundedoyduk are blocked. API_KEY_ANDROID_APP_BLOCKED ]"
        )
        assertTrue(msg.contains("API_BLOCKED"))
    }

    private fun sampleRecipe(
        id: String,
        title: String,
        category: RecipeCategory,
        ingredients: List<String>
    ) = Recipe(
        id = id,
        title = title,
        description = "",
        ingredients = ingredients.map { IngredientItem(it, 100.0, "g") },
        steps = listOf("Hazırla"),
        equipment = EquipmentType.PISIRMESIZ,
        category = category,
        portions = 1,
        prepMinutes = 5,
        proteinGrams = 15,
        kcal = 350,
        isSporcu = false,
        source = RecipeSource.SEED,
        authorName = "Test",
        createdAt = 1700000000000L
    )
}
