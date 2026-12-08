package com.erencakir.bugundedoyduk.domain

data class TtsVoiceCandidate(
    val name: String,
    val localeTag: String,
    val quality: Int,
    val isNetworkRequired: Boolean,
    val isNotInstalled: Boolean = false
)

data class TurkishMaleVoiceSelection(
    val voiceName: String?,
    val isConfirmedMale: Boolean,
    val recommendedPitch: Float
)

/**
 * Android cihazdaki Google / sistem TTS sesleri arasından kredi gerektirmeyen,
 * sınırsız ve en yüksek kaliteli doğal Türkçe erkek sesini (ör. tr-tr-x-tmc / tr-tr-x-ama
 * veya Wavenet/Neural erkek profilleri) seçer.
 */
object TurkishVoiceRanker {

    private val PRIMARY_MALE_MARKERS = listOf(
        "tr-tr-x-tmc",
        "wavenet-b",
        "wavenet-e",
        "neural2-b",
        "neural2-e",
        "studio-b",
        "chirp3-hd-charon",
        "chirp3-hd-fenrir",
        "chirp3-hd-orus",
        "ahmet"
    )

    private val SECONDARY_MALE_MARKERS = listOf(
        "tr-tr-x-ama",
        "standard-b",
        "standard-e",
        "male",
        "erkek",
        "tolga",
        "kerem",
        "murat",
        "cem"
    )

    private val FEMALE_MARKERS = listOf(
        "tr-tr-x-cfs",
        "tr-tr-x-efu",
        "tr-tr-x-mfm",
        "wavenet-a",
        "wavenet-c",
        "wavenet-d",
        "neural2-a",
        "neural2-c",
        "neural2-d",
        "standard-a",
        "standard-c",
        "standard-d",
        "female",
        "kadin",
        "emel",
        "yelda",
        "seda"
    )

    fun selectBestMaleVoice(
        candidates: List<TtsVoiceCandidate>,
        isOnline: Boolean
    ): TurkishMaleVoiceSelection {
        val turkishVoices = candidates.filter { candidate ->
            if (candidate.isNotInstalled) return@filter false
            val tag = candidate.localeTag.lowercase()
            val lowerName = candidate.name.lowercase()
            tag == "tr" || tag.startsWith("tr-") || tag.startsWith("tr_") ||
                lowerName.startsWith("tr-tr") || lowerName.startsWith("tr_tr")
        }

        if (turkishVoices.isEmpty()) {
            return TurkishMaleVoiceSelection(
                voiceName = null,
                isConfirmedMale = false,
                recommendedPitch = 0.90f
            )
        }

        val scored = turkishVoices.map { voice ->
            val n = voice.name.lowercase()
            val isPrimaryMale = PRIMARY_MALE_MARKERS.any { n.contains(it) }
            val isSecondaryMale = !isPrimaryMale && SECONDARY_MALE_MARKERS.any { n.contains(it) }
            val isKnownFemale = FEMALE_MARKERS.any { n.contains(it) }
            val confirmedMale = (isPrimaryMale || isSecondaryMale) && !isKnownFemale

            var score = 0
            if (isPrimaryMale) score += 450
            else if (isSecondaryMale) score += 410
            else if (isKnownFemale) score -= 350

            // Kalite puanı (Android Voice.QUALITY_VERY_HIGH=500, HIGH=400, NORMAL=300)
            score += when {
                voice.quality >= 500 -> 95
                voice.quality >= 400 -> 75
                voice.quality >= 300 -> 35
                else -> 0
            }

            // Çevrimiçiyken Google'ın daha doğal nöral (-network) sesini, çevrimdışıyken yerel (-local) sesi seç
            if (isOnline) {
                if (voice.isNetworkRequired || n.contains("-network")) score += 40
            } else {
                if (!voice.isNetworkRequired && !n.contains("-network")) score += 120
                else score -= 180
            }

            Triple(voice, confirmedMale, score)
        }.sortedByDescending { it.third }

        val best = scored.first()
        // Doğal netlik için formant bozulması yapmayan 1.00x doğal perde (boğukluk olmadan net diksiyon)
        return TurkishMaleVoiceSelection(
            voiceName = best.first.name,
            isConfirmedMale = best.second,
            recommendedPitch = if (best.second) 1.00f else 0.96f
        )
    }
}
