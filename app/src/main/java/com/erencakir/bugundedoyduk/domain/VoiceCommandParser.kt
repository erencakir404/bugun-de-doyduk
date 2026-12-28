package com.erencakir.bugundedoyduk.domain

/**
 * Yemek yaparken telefona dokunmadan sesli komutlarla tarif rehberini yönetmek için
 * desteklenen Türkçe komut türleri.
 */
enum class CookingVoiceCommand(val displayLabel: String) {
    NEXT_STEP("Sonraki adım"),
    PREVIOUS_STEP("Önceki adım"),
    REPEAT_STEP("Tekrarla"),
    READ_INGREDIENTS("Malzemeleri oku"),
    PAUSE_OR_STOP("Durdur"),
    RESUME_PLAY("Devam et / Oku"),
    START_TIMER("Zamanlayıcıyı başlat"),
    STOP_HANDS_FREE("Dinlemeyi kapat"),
    EXIT_GUIDE("Rehberden çık")
}

data class ParsedVoiceCommand(
    val command: CookingVoiceCommand,
    val matchedPhrase: String
)

/**
 * Android SpeechRecognizer'dan gelen Türkçe metin adaylarını (N-best / kısmi sonuç)
 * aksan ve noktalama bağımsız olarak (TurkishText.foldForSearch) kararlı komutlara dönüştürür.
 */
object VoiceCommandParser {

    fun parse(candidates: List<String>, isPartial: Boolean = false): ParsedVoiceCommand? {
        for (raw in candidates) {
            val cleaned = cleanTranscript(raw)
            if (cleaned.isBlank()) continue
            val command = matchSingle(cleaned, isPartial = isPartial)
            if (command != null) {
                return ParsedVoiceCommand(command = command, matchedPhrase = raw.trim())
            }
        }
        return null
    }

    fun parse(transcript: String, isPartial: Boolean = false): ParsedVoiceCommand? =
        parse(listOf(transcript), isPartial = isPartial)

    private fun cleanTranscript(raw: String): String =
        TurkishText.foldForSearch(raw)
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s{2,}"), " ")
            .trim()

    private fun matchSingle(norm: String, isPartial: Boolean): CookingVoiceCommand? {
        // 1. Dinlemeyi kapatma komutu (en spesifik — "kapat" tek başına PAUSE ile karışmasın)
        if (containsAny(norm, STOP_HANDS_FREE_PHRASES)) {
            return CookingVoiceCommand.STOP_HANDS_FREE
        }

        // 1b. Rehberden çık / tarifi kapat
        if (containsAny(norm, EXIT_GUIDE_PHRASES)) {
            return CookingVoiceCommand.EXIT_GUIDE
        }

        // 2. Malzemeleri oku — "oku" kelimesinden önce kontrol edilir!
        if (containsAny(norm, READ_INGREDIENTS_PHRASES)) {
            return CookingVoiceCommand.READ_INGREDIENTS
        }

        // 3. Tekrarla — "tekrar oku" / "adımı tekrar" ifadeleri "oku"dan önce yakalanır
        if (containsAny(norm, REPEAT_PHRASES)) {
            return CookingVoiceCommand.REPEAT_STEP
        }

        // 4. Önceki adım / geri
        if (containsAny(norm, PREVIOUS_PHRASES)) {
            return CookingVoiceCommand.PREVIOUS_STEP
        }

        // 5. Sonraki adım / ileri / geç
        if (containsAny(norm, NEXT_PHRASES)) {
            return CookingVoiceCommand.NEXT_STEP
        }

        // 6. Zamanlayıcı başlat
        if (containsAny(norm, TIMER_PHRASES)) {
            return CookingVoiceCommand.START_TIMER
        }

        // 7. Dur / durdur / bekle / sus
        if (containsAny(norm, PAUSE_PHRASES)) {
            return CookingVoiceCommand.PAUSE_OR_STOP
        }

        // 8. Kısmi sonuçta "oku" tek başına tetiklenmesin (kullanıcı "malzemeleri oku" ya da "tekrar oku" diyebilir)
        if (!isPartial && containsAny(norm, RESUME_PHRASES)) {
            return CookingVoiceCommand.RESUME_PLAY
        }

        return null
    }

    private fun containsAny(norm: String, phrases: List<String>): Boolean {
        val tokens = norm.split(' ')
        return phrases.any { phrase ->
            if (' ' in phrase) {
                norm.contains(phrase)
            } else if (phrase.length >= 6) {
                // Uzun Türkçe köklerde (zamanlayici -> zamanlayiciyi, tekrarla -> tekrarlar, malzeme -> malzemeleri)
                // sondan eklemeli ekleri güvenle kabul et
                tokens.any { it.startsWith(phrase) }
            } else {
                // Kısa kelimelerde ("dur", "gec", "oku", "geri") yanlış eşleşmeyi önlemek için tam kelime
                tokens.any { it == phrase }
            }
        }
    }

    private val STOP_HANDS_FREE_PHRASES = listOf(
        "dinlemeyi kapat",
        "mikrofonu kapat",
        "sesli komutu kapat",
        "dinlemeyi durdur",
        "sessiz mod"
    )

    private val EXIT_GUIDE_PHRASES = listOf(
        "rehberden cik",
        "tariften cik",
        "rehberi kapat",
        "tarifi kapat",
        "cikis yap"
    )

    private val READ_INGREDIENTS_PHRASES = listOf(
        "malzemeleri oku",
        "malzemeler",
        "malzeme listesi",
        "malzeme oku",
        "malzeme",
        "icindekiler",
        "neler lazim",
        "ne lazim",
        "hangi malzemeler",
        "listeyi oku"
    )

    private val REPEAT_PHRASES = listOf(
        "tekrarla",
        "tekrar oku",
        "tekrar soyle",
        "tekrar et",
        "tekrar",
        "bir daha",
        "bastan oku",
        "bastan",
        "anlamadim",
        "yeniden",
        "yinele",
        "adimi oku"
    )

    private val PREVIOUS_PHRASES = listOf(
        "onceki adim",
        "bir onceki",
        "onceki",
        "geri don",
        "geri git",
        "geri"
    )

    private val NEXT_PHRASES = listOf(
        "sonraki adim",
        "bir sonraki",
        "sonraki",
        "diger adim",
        "siradaki adim",
        "siradaki",
        "ileri",
        "devam et",
        "devam",
        "adimi gec",
        "gec",
        "tamam gectim"
    )

    private val TIMER_PHRASES = listOf(
        "zamanlayici",
        "sayaci baslat",
        "sayac baslat",
        "sayac",
        "sureyi baslat",
        "sure baslat",
        "sure tut",
        "kronometre"
    )

    private val PAUSE_PHRASES = listOf(
        "durdur",
        "duraklat",
        "dur",
        "bekle",
        "sus",
        "sesi kapat"
    )

    private val RESUME_PHRASES = listOf(
        "basla",
        "baslat",
        "oynat",
        "oku"
    )
}
