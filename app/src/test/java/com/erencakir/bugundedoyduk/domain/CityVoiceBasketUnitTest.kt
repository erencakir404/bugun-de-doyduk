package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.IngredientPrice
import com.erencakir.bugundedoyduk.data.model.MarketOffer
import com.erencakir.bugundedoyduk.data.model.MarketOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CityVoiceBasketUnitTest {

    @Test
    fun `catalog covers all 81 Turkish provinces and maps Bursa vs Mus chains accurately`() {
        assertEquals(81, CityMarketCatalog.ALL_PROVINCES.size)

        val bursa = CityMarketCatalog.marketsForCity("Bursa")
        assertTrue(MarketOption.FURPA in bursa)
        assertTrue(MarketOption.OZDILEK in bursa)
        assertTrue(MarketOption.ONUR in bursa)
        assertTrue(MarketOption.CARREFOURSA in bursa)
        assertTrue(MarketOption.TARIM_KREDI in bursa)
        assertFalse("Bursa'da Mugi olmamalı", MarketOption.MUGI in bursa)
        assertFalse("Bursa'da Yunus olmamalı", MarketOption.YUNUS in bursa)

        val mus = CityMarketCatalog.marketsForCity("Muş")
        assertTrue(MarketOption.MUGI in mus)
        assertTrue(MarketOption.TARIM_KREDI in mus)
        assertFalse("Muş'ta Furpa olmamalı", MarketOption.FURPA in mus)
        assertFalse("Muş'ta Özdilek olmamalı", MarketOption.OZDILEK in mus)

        assertEquals("Bursa", CityMarketCatalog.detectCityInSpeech("bursada yasiyorum"))
        assertEquals("Ankara", CityMarketCatalog.detectCityInSpeech("sehrimi ankaraya cevir"))
        assertEquals("Muş", CityMarketCatalog.detectCityInSpeech("musta hangi marketler var"))
    }

    @Test
    fun `voice assistant answers Bursa multi-item menemen basket with brands and single-market ranking`() {
        val samplePrices = listOf(
            IngredientPrice(
                name = "Süt", unit = "ml", unitPriceTl = 0.044, packageLabel = "1 L", packageUnits = 1000.0,
                offers = mapOf(
                    MarketOption.BIM to MarketOffer("Dost", 46.5, 0.0465),
                    MarketOption.TARIM_KREDI to MarketOffer("Tarım Kredi KOOP", 44.0, 0.044),
                    MarketOption.FURPA to MarketOffer("Sütaş", 48.0, 0.048),
                    MarketOption.MUGI to MarketOffer("Sütaş", 30.0, 0.030) // Bursa'da OLMADIĞI için seçilmemeli!
                ),
                updatedLabel = "Test"
            ),
            IngredientPrice(
                name = "Yumurta", unit = "adet", unitPriceTl = 5.3, packageLabel = "15'li (M boy)", packageUnits = 15.0,
                offers = mapOf(
                    MarketOption.BIM to MarketOffer("Bili Bili", 79.5, 5.3),
                    MarketOption.TARIM_KREDI to MarketOffer("Tarım Kredi KOOP", 82.0, 5.46),
                    MarketOption.FURPA to MarketOffer("Keskinoğlu", 80.5, 5.36),
                    MarketOption.MUGI to MarketOffer("Keskinoğlu", 40.0, 2.66)
                ),
                updatedLabel = "Test"
            ),
            IngredientPrice(
                name = "Domates", unit = "adet", unitPriceTl = 8.5, packageLabel = "1 adet", packageUnits = 1.0,
                offers = mapOf(
                    MarketOption.BIM to MarketOffer("Manav", 9.5, 9.5),
                    MarketOption.TARIM_KREDI to MarketOffer("TK Manav", 9.0, 9.0),
                    MarketOption.FURPA to MarketOffer("Furpa Manav", 8.5, 8.5),
                    MarketOption.MUGI to MarketOffer("Mugi Manav", 3.0, 3.0)
                ),
                updatedLabel = "Test"
            ),
            IngredientPrice(
                name = "Yeşil biber", unit = "adet", unitPriceTl = 4.0, packageLabel = "1 adet", packageUnits = 1.0,
                offers = mapOf(
                    MarketOption.BIM to MarketOffer("Manav", 4.5, 4.5),
                    MarketOption.TARIM_KREDI to MarketOffer("TK Manav", 4.0, 4.0),
                    MarketOption.FURPA to MarketOffer("Furpa Manav", 5.0, 5.0),
                    MarketOption.MUGI to MarketOffer("Mugi Manav", 1.0, 1.0)
                ),
                updatedLabel = "Test"
            )
        )

        val ctx = VoiceAssistantContext(
            recipes = emptyList(),
            prices = samplePrices,
            selectedCity = "Türkiye Geneli"
        )
        val action = AppVoiceAssistantEngine.resolveSingle(
            "Ben Bursa'da yaşıyorum menemen için süt domates yumurta biber almak istiyorum en ucuz nerede",
            ctx
        )
        assertNotNull(action)
        assertTrue(action is AppVoiceAction.SpeakAnswer)
        val reply = action!!.spokenReply
        assertTrue("Bursa belirtilmeli: $reply", reply.contains("Bursa"))
        assertTrue("Süt markası belirtilmeli: $reply", reply.contains("Tarım Kredi KOOP"))
        assertTrue("Yumurta markası belirtilmeli: $reply", reply.contains("Bili Bili"))
        assertTrue("Tek market sıralaması verilmeli: $reply", reply.contains("1. Tarım Kredi") || reply.contains("1. BİM"))
        assertFalse("Bursa sorgusunda Mugi önerilmemeli: $reply", reply.contains("Mugi"))
    }

    @Test
    fun `voice assistant provides product brand and storage guide when asked for info`() {
        val milk = IngredientPrice(
            name = "Süt", unit = "ml", unitPriceTl = 0.045, packageLabel = "1 L", packageUnits = 1000.0,
            offers = mapOf(
                MarketOption.BIM to MarketOffer("Dost", 46.5, 0.0465),
                MarketOption.MIGROS to MarketOffer("Migros", 45.5, 0.0455),
                MarketOption.A101 to MarketOffer("Birşah", 47.5, 0.0475)
            ),
            updatedLabel = "Test"
        )
        val ctx = VoiceAssistantContext(recipes = emptyList(), prices = listOf(milk), selectedCity = "Bursa")
        val action = AppVoiceAssistantEngine.resolveSingle("Süt hangi markette en ucuz markası hakkında bilgi ver", ctx)
        assertNotNull(action)
        val reply = action!!.spokenReply
        assertTrue(reply.contains("1. en ucuz Migros"))
        assertTrue(reply.contains("2. BİM"))
        assertTrue(reply.contains("3. A101"))
        assertTrue(reply.contains("Kalsiyum") || reply.contains("buzdolabında"))
    }

    @Test
    fun `voice assistant switches city when user says where they live`() {
        val ctx = VoiceAssistantContext(recipes = emptyList(), prices = emptyList())
        val action = AppVoiceAssistantEngine.resolveSingle("Ben Bursa'da yaşıyorum", ctx)
        assertTrue(action is AppVoiceAction.ChangeCity)
        assertEquals("Bursa", (action as AppVoiceAction.ChangeCity).city)
    }
}
