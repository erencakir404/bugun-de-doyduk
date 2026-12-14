package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.IngredientPrice
import com.erencakir.bugundedoyduk.data.model.MarketOption

/**
 * Ürün, marka, saklama, besin değeri ve tüketim bilgi rehberi (saf Kotlin, %100 çevrimdışı).
 * Sesli asistanda kullanıcı ürün/marka sorduğunda kısa ve faydalı bilgi sunar.
 */
object ProductKnowledgeCatalog {

    private val PRODUCT_GUIDES: Map<String, String> = mapOf(
        "sut" to "Kalsiyum ve protein kaynağıdır; UHT ambalaj açılmadan oda sıcaklığında, açıldıktan sonra buzdolabında 2 ile 3 gün içinde tüketilmelidir.",
        "yumurta" to "Adet başına yaklaşık 6 gram yüksek kaliteli protein içerir; buzdolabında yıkanmadan saklanmalı, tüketmeden hemen önce yıkanmalıdır.",
        "domates" to "Likopen ve C vitamini açısından zengindir; menemen ve salatalarda olgun ve diri olanlar tercih edilir, oda sıcaklığında lezzeti daha iyi korunur.",
        "yesil biber" to "Yüksek C vitamini içerir; menemen ve kahvaltılık soslarda ince doğranarak pişirildiğinde aromasını hızlıca verir.",
        "ayran" to "Probiyotik ve elektrolit desteği sunar; soğuk tüketilmesi ve açıldıktan sonra aynı gün bitirilmesi önerilir.",
        "yogurt" to "Bağırsak dostu probiyotik ve kalsiyum kaynağıdır; kaşık temiz kullanıldığında buzdolabında 5 ile 7 gün tazeliğini korur.",
        "suzme yogurt" to "Kıvamlı yapısı ve yüksek proteiniyle yurt kahvaltıları ve soslar için idealdir; soğuk zincirde saklanmalıdır.",
        "beyaz peynir" to "Yüksek kalsiyum ve protein sağlar; kendi salamura suyunda ve kapalı kapta buzdolabında saklandığında kurumaz.",
        "kasar peyniri" to "Tost, menemen ve sıcak makarnalarda kolay erir; hava almayan streç veya kapta soğuk ortamda muhafaza edilmelidir.",
        "lor peyniri" to "Düşük yağlı ve yüksek proteinli sporcu dostu peynirdir; taze olduğu için açıldıktan sonra 3 ile 4 gün içinde tüketilmelidir.",
        "yulaf ezmesi" to "Yüksek lif ve kompleks karbonhidrat içerir, uzun süre tok tutar; sıcak süt veya yoğurtla 5 dakikada hazırlanabilir.",
        "konserve ton baligi" to "Omega-3 ve paket başına yüksek protein sunar; açıldıktan sonra bekletilmeden tek seferde tüketilmelidir.",
        "tereyagi" to "Doğal süt yağıdır, menemen ve kahvaltılara yoğun lezzet verir; ışık ve kokudan uzak, kapalı kapta soğukta saklanmalıdır.",
        "zeytinyagi" to "Tekli doymamış sağlıklı yağ asitleri içerir; güneş ışığından uzak, koyu şişede serin yerde muhafaza edilmelidir.",
        "bal" to "Doğal enerji kaynağıdır; metal yerine tahta kaşıkla ve oda sıcaklığında saklanması önerilir.",
        "tahin" to "Susamdan elde edilir, sağlıklı yağ ve kalsiyum zengindir; üstte yağ ayrışması doğaldır, karıştırarak tüketilir.",
        "pekmez" to "Demir ve doğal şeker kaynağıdır; tahinle karıştırılarak kahvaltıda hızlı enerji verir.",
        "fistik ezmesi" to "Bitkisel protein ve sağlıklı yağ içerir; şekersiz ve yüksek fıstık oranlı olanlar sporcular için daha avantajlıdır.",
        "ince bulgur" to "Sadece sıcak suyla demlenerek kısır ve salatalarda ocaksız hazırlanabilir; kuru ve serin yerde saklanır.",
        "salca" to "Yemeklere renk ve kıvam katar; açıldıktan sonra üstüne ince bir katman zeytinyağı gezdirilirse küflenmesi önlenir.",
        "haslanmis nohut konserve" to "Bitkisel protein ve lif deposudur; sudan geçirip doğrudan salata veya mezelere eklenebilir.",
        "haslanmis fasulye konserve" to "Pişirme gerektirmeden piyaz ve protein kaselerinde hızlıca kullanılabilir; açıldıktan sonra aynı gün tüketilmelidir.",
        "muz" to "Potasyum ve hızlı karbonhidrat kaynağıdır; spor öncesi veya yulaf kaselerinde pratik tüketilir.",
        "chia tohumu" to "Süt veya yoğurtta bekletildiğinde jel kıvamı alır, yüksek lif ve omega-3 sağlar."
    )

    private val BRAND_NOTES: Map<String, String> = mapOf(
        "dost" to "Dost, BİM marketlerine özel üretilen uygun fiyatlı süt ürünleri markasıdır.",
        "birsah" to "Birşah, A101 marketlerine özel üretilen ekonomik süt ürünleri markasıdır.",
        "mis" to "Mis, ŞOK marketlerine özel üretilen süt ve süt ürünleri markasıdır.",
        "aknaz" to "Aknaz, BİM raflarında satılan peynir ve kahvaltılık markasıdır.",
        "bili bili" to "Bili Bili, BİM marketlerinin kendi yumurta markasıdır.",
        "tarim kredi koop" to "Tarım Kredi KOOP, doğrudan çiftçi kooperatiflerinden tedarik edilen yerli üretim markasıdır.",
        "carrefour" to "Carrefour, CarrefourSA'nın fiyat-performans odaklı kendi özel markasıdır.",
        "migros" to "Migros markası, Migros zincirinin kalite kontrollü ekonomik özel markasıdır.",
        "metro chef" to "Metro Chef, Metro Türkiye'nin profesyonel mutfak standartlarındaki özel markasıdır.",
        "aro" to "Aro, Metro Türkiye'nin en ekonomik temel gıda markasıdır.",
        "sutas" to "Sütaş, Türkiye genelinde ve özellikle Bursa Karacabey merkezli çiftlikten sofraya üretim yapan köklü süt markasıdır.",
        "pinar" to "Pınar, uzun raf ömürlü süt ve kahvaltılık ürünleriyle bilinen köklü yerli gıda markasıdır.",
        "keskinoglu" to "Keskinoğlu, kontrollü kümes üretimiyle bilinen yerli yumurta ve tavukçuluk markasıdır.",
        "dardanel" to "Dardanel, Çanakkale merkezli konservelenmiş ton balığı üreticisidir.",
        "eti lifalif" to "Eti Lifalif, yüksek lifli yerli yulaf ve tahıl ürünleri serisidir."
    )

    fun productGuide(productName: String): String {
        val norm = TurkishText.foldForSearch(productName)
        PRODUCT_GUIDES[norm]?.let { return it }
        PRODUCT_GUIDES.entries.firstOrNull { norm.contains(it.key) || it.key.contains(norm) }?.let { return it.value }
        return "Ambalaj üzerindeki son tüketim tarihine ve saklama koşullarına uyularak serin ortamda muhafaza edilmelidir."
    }

    fun brandNote(brandName: String): String? {
        val norm = TurkishText.foldForSearch(brandName)
        if (norm.isBlank()) return null
        BRAND_NOTES[norm]?.let { return it }
        return BRAND_NOTES.entries.firstOrNull { norm.contains(it.key) }?.value
    }

    fun buildFullProductBrief(
        product: IngredientPrice,
        bestMarket: MarketOption,
        bestBrand: String
    ): String {
        val parts = mutableListOf<String>()
        brandNote(bestBrand)?.let { parts.add(it) }
        parts.add(productGuide(product.name))
        if (product.kcalPerUnit > 0.0 && product.unit == "adet") {
            parts.add("Adet başına yaklaşık ${product.kcalPerUnit.toInt()} kalori içerir.")
        }
        return parts.joinToString(" ")
    }
}
