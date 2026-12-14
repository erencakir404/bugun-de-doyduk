package com.erencakir.bugundedoyduk.domain

/**
 * Uzun Türkçe konuşmalarda kullanıcının cümlesi yarıda kesilmesin diye
 * ardışık SpeechRecognizer parçalarını birleştiren tampon motoru (saf Kotlin).
 *
 * - Kullanıcı konuşmasını bitirdikten sonra `POST_SPEECH_WAIT_MS` (5.000 ms) boyunca
 *   sessizlik bekler; bu sürede yeni söz eklenirse önceki cümleyle birleştirir ve sayacı sıfırlar.
 * - "Durdur / Sus / Kapat" gibi acil kesme komutlarını beklemeden (0 ms) hemen geçirir.
 */
class SpeechUtteranceBuffer {
    private val primarySegments = mutableListOf<String>()
    private val alternateTail = mutableListOf<String>()

    fun isEmpty(): Boolean = primarySegments.isEmpty()

    fun append(candidates: List<String>) {
        val cleaned = candidates.map { it.trim() }.filter { it.isNotBlank() }
        if (cleaned.isEmpty()) return
        primarySegments.add(cleaned.first())
        alternateTail.clear()
        if (cleaned.size > 1) {
            alternateTail.addAll(cleaned.drop(1).take(4))
        }
    }

    fun previewText(): String = primarySegments.joinToString(" ").trim()

    fun flushCandidates(): List<String> {
        if (primarySegments.isEmpty()) return emptyList()
        val mergedPrimary = primarySegments.joinToString(" ").trim()
        val prefix = if (primarySegments.size > 1) {
            primarySegments.dropLast(1).joinToString(" ").trim() + " "
        } else {
            ""
        }
        val mergedAlternates = alternateTail.map { (prefix + it).trim() }
        clear()
        return (listOf(mergedPrimary) + mergedAlternates).distinct()
    }

    fun clear() {
        primarySegments.clear()
        alternateTail.clear()
    }

    companion object {
        const val POST_SPEECH_WAIT_MS = 5_000L

        private val INSTANT_STOP_PHRASES = setOf(
            "durdur", "sus", "bekle", "dur", "duraklat",
            "dinlemeyi kapat", "asistani kapat", "mikrofonu kapat", "sessiz mod", "dinleme kapat"
        )

        fun isInstantStopCommand(rawTranscript: String): Boolean {
            val folded = TurkishText.foldForSearch(rawTranscript)
                .replace(Regex("[^a-z0-9\\s]"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            if (folded.isBlank()) return false
            if (folded in INSTANT_STOP_PHRASES) return true
            return INSTANT_STOP_PHRASES.any { it.contains(" ") && folded.contains(it) }
        }
    }
}
