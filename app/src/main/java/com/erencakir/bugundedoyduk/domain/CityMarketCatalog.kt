package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.MarketOption

/**
 * Türkiye'nin 81 ili için bölge/şehir bazlı aktif süpermarket katalog motoru (saf Kotlin).
 *
 * - Her ilde fiziksel şubesi bulunan ulusal zincirleri (BİM, ŞOK, A101, Migros, CarrefourSA,
 *   Tarım Kredi KOOP, büyükşehirlerde Metro) ve o şehre özgü yerel süpermarketleri
 *   (Bursa: Furpa, Özdilek, Onur • Muş: Mugi • Ankara: Yunus • İstanbul: Özdilek, Onur vb.)
 *   otomatik eşleştirir.
 * - Sesli asistanda söylenen şehir adlarını Türkçe hal ekleriyle ("Bursa'da", "Ankara'dan")
 *   tanır ve yalnızca o şehrin marketleri arasında kıyaslama yapar.
 */
object CityMarketCatalog {
    const val ALL_TURKEY = "Türkiye Geneli"

    val POPULAR_CITIES: List<String> = listOf(
        ALL_TURKEY,
        "Bursa",
        "İstanbul",
        "Ankara",
        "İzmir",
        "Muş",
        "Antalya",
        "Eskişehir",
        "Kocaeli",
        "Konya",
        "Adana",
        "Trabzon",
        "Gaziantep"
    )

    val ALL_PROVINCES: List<String> = listOf(
        "Adana", "Adıyaman", "Afyonkarahisar", "Ağrı", "Aksaray", "Amasya", "Ankara", "Antalya",
        "Ardahan", "Artvin", "Aydın", "Balıkesir", "Bartın", "Batman", "Bayburt", "Bilecik",
        "Bingöl", "Bitlis", "Bolu", "Burdur", "Bursa", "Çanakkale", "Çankırı", "Çorum",
        "Denizli", "Diyarbakır", "Düzce", "Edirne", "Elazığ", "Erzincan", "Erzurum", "Eskişehir",
        "Gaziantep", "Giresun", "Gümüşhane", "Hakkari", "Hatay", "Iğdır", "Isparta", "İstanbul",
        "İzmir", "Kahramanmaraş", "Karabük", "Karaman", "Kars", "Kastamonu", "Kayseri", "Kırıkkale",
        "Kırklareli", "Kırşehir", "Kilis", "Kocaeli", "Konya", "Kütahya", "Malatya", "Manisa",
        "Mardin", "Mersin", "Muğla", "Muş", "Nevşehir", "Niğde", "Ordu", "Osmaniye",
        "Rize", "Sakarya", "Samsun", "Siirt", "Sinop", "Sivas", "Şanlıurfa", "Şırnak",
        "Tekirdağ", "Tokat", "Trabzon", "Tunceli", "Uşak", "Van", "Yalova", "Yozgat", "Zonguldak"
    )

    val SELECTABLE_CITIES: List<String> = listOf(ALL_TURKEY) + ALL_PROVINCES

    private val METRO_CITIES = setOf(
        "adana", "ankara", "antalya", "aydin", "balikesir", "bursa", "denizli", "diyarbakir",
        "eskisehir", "gaziantep", "istanbul", "izmir", "kayseri", "kocaeli", "konya",
        "mersin", "mugla", "sakarya", "samsun", "tekirdag", "trabzon"
    )

    private val FILE_CITIES = setOf(
        "adana", "afyonkarahisar", "ankara", "antalya", "aydin", "balikesir", "bolu", "bursa",
        "canakkale", "denizli", "duzce", "edirne", "eskisehir", "gaziantep", "hatay", "isparta",
        "istanbul", "izmir", "kahramanmaras", "kayseri", "kirklareli", "kocaeli", "konya",
        "kutahya", "manisa", "mersin", "mugla", "ordu", "sakarya", "samsun", "tekirdag",
        "trabzon", "usak", "yalova", "zonguldak"
    )

    private val HAKMAR_CITIES = setOf(
        "ankara", "balikesir", "bilecik", "bolu", "bursa", "canakkale", "duzce", "edirne",
        "eskisehir", "istanbul", "kirklareli", "kocaeli", "sakarya", "tekirdag", "yalova", "zonguldak"
    )

    private val FURPA_CITIES = setOf("bursa", "balikesir", "yalova")

    private val OZDILEK_CITIES = setOf(
        "bursa", "istanbul", "izmir", "antalya", "eskisehir", "kocaeli",
        "yalova", "afyonkarahisar", "bolu", "duzce", "usak", "manisa"
    )

    private val MUGI_CITIES = setOf(
        "mus", "bingol", "bitlis", "elazig", "van", "agri", "erzurum", "erzincan",
        "hakkari", "igdir", "kars", "ardahan", "tunceli", "siirt", "batman", "diyarbakir",
        "mardin", "sirnak", "malatya", "adiyaman", "sanliurfa"
    )

    private val YUNUS_CITIES = setOf(
        "ankara", "cankiri", "kirikkale", "bolu", "duzce", "sakarya", "corum",
        "eskisehir", "karabuk", "kastamonu", "kirsehir", "yozgat", "sivas", "tokat", "amasya"
    )

    private val ONUR_CITIES = setOf("istanbul", "bursa", "tekirdag", "edirne", "kirklareli", "kocaeli")

    private val KIM_CITIES = setOf(
        "istanbul", "tekirdag", "edirne", "kirklareli", "kocaeli", "izmir", "aydin", "mugla", "manisa"
    )

    private val HAPPY_CENTER_CITIES = setOf(
        "istanbul", "kocaeli", "sakarya", "bursa", "canakkale", "balikesir", "tekirdag", "yalova"
    )

    private val PEHLIVANOGLU_CITIES = setOf(
        "izmir", "aydin", "manisa", "mugla", "denizli", "balikesir", "usak", "canakkale", "burdur", "isparta"
    )

    private val GROSERI_CITIES = setOf(
        "adana", "mersin", "hatay", "osmaniye", "gaziantep", "kahramanmaras", "kilis", "kayseri", "antalya"
    )

    private val CAGDAS_CITIES = setOf(
        "ankara", "eskisehir", "konya", "kirikkale", "aksaray", "nevsehir", "nigde", "karaman", "kayseri"
    )

    private val MOPAS_CITIES = setOf(
        "istanbul", "kocaeli", "sakarya", "yalova", "duzce", "zonguldak", "bartin",
        "sinop", "samsun", "ordu", "giresun", "trabzon", "rize", "artvin", "gumushane", "bayburt"
    )

    fun normalizeCity(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isBlank()) return ALL_TURKEY
        val folded = TurkishText.foldForSearch(trimmed)
        if (folded == "turkiye geneli" || folded == "tumu" || folded == "hepsi" || folded == "turkiye") {
            return ALL_TURKEY
        }
        return ALL_PROVINCES.firstOrNull { TurkishText.foldForSearch(it) == folded } ?: ALL_TURKEY
    }

    fun marketsForCity(city: String?): List<MarketOption> {
        val normalized = normalizeCity(city)
        if (normalized == ALL_TURKEY) return MarketOption.CHAINS

        val key = TurkishText.foldForSearch(normalized)
        val result = mutableListOf<MarketOption>()
        result.addAll(MarketOption.NATIONAL_CORE)
        if (key in METRO_CITIES) result.add(MarketOption.METRO)
        if (key in FILE_CITIES) result.add(MarketOption.FILE)
        if (key in HAKMAR_CITIES) result.add(MarketOption.HAKMAR)
        if (key in FURPA_CITIES) result.add(MarketOption.FURPA)
        if (key in OZDILEK_CITIES) result.add(MarketOption.OZDILEK)
        if (key in MUGI_CITIES) result.add(MarketOption.MUGI)
        if (key in YUNUS_CITIES) result.add(MarketOption.YUNUS)
        if (key in ONUR_CITIES) result.add(MarketOption.ONUR)
        if (key in KIM_CITIES) result.add(MarketOption.KIM)
        if (key in HAPPY_CENTER_CITIES) result.add(MarketOption.HAPPY_CENTER)
        if (key in PEHLIVANOGLU_CITIES) result.add(MarketOption.PEHLIVANOGLU)
        if (key in GROSERI_CITIES) result.add(MarketOption.GROSERI)
        if (key in CAGDAS_CITIES) result.add(MarketOption.CAGDAS)
        if (key in MOPAS_CITIES) result.add(MarketOption.MOPAS)
        return result
    }

    fun detectCityInSpeech(foldedTranscript: String): String? {
        if (foldedTranscript.isBlank()) return null
        val tokens = foldedTranscript.split(" ").filter { it.isNotBlank() }
        if (foldedTranscript.contains("turkiye geneli") || foldedTranscript.contains("tum sehirler") || foldedTranscript.contains("tum iller")) {
            return ALL_TURKEY
        }
        // Uzun il adları önce kontrol edilir (ör. Kahramanmaraş, Afyonkarahisar)
        val sortedProvinces = ALL_PROVINCES.sortedByDescending { it.length }
        for (province in sortedProvinces) {
            val pf = TurkishText.foldForSearch(province)
            val matched = tokens.any { tok ->
                tok == pf ||
                    (pf.length >= 3 && (
                        tok == "${pf}da" || tok == "${pf}de" ||
                            tok == "${pf}ta" || tok == "${pf}te" ||
                            tok == "${pf}dan" || tok == "${pf}den" ||
                            tok == "${pf}tan" || tok == "${pf}ten" ||
                            tok == "${pf}ya" || tok == "${pf}ye" ||
                            tok == "${pf}a" || tok == "${pf}e" ||
                            tok == "${pf}nin" || tok == "${pf}nun" ||
                            tok == "${pf}in" || tok == "${pf}un" ||
                            tok == "${pf}li" || tok == "${pf}lu"
                        ))
            }
            if (matched) return province
        }
        return null
    }

    fun marketSummaryForCity(city: String?): String {
        val norm = normalizeCity(city)
        val list = marketsForCity(norm)
        return list.joinToString(", ") { it.label }
    }
}
