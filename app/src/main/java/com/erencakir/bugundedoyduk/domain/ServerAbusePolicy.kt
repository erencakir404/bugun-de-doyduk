package com.erencakir.bugundedoyduk.domain

enum class AbuseAction {
    ALLOW,
    THROTTLE,
    TEMP_BLOCK
}

data class AbuseRiskDecision(
    val riskScore: Int,
    val action: AbuseAction,
    val reasons: List<String>
)

/**
 * Sunucu Taraflı Bot Savunması, Davranış Analizi ve İstemci-Bypass Dayanıklılık Politikası
 * (`functions/index.js` içindeki `evaluateServerBotDefense` mantığının saf Kotlin / JVM test edilebilir karşılığı).
 *
 * İnanç Hoca Güvenlik Direktifleri #1 ve #3:
 * - İstemci tarafındaki Root/Frida kontrolleri aşılsa bile sunucu tarafı App Check + davranışsal risk puanı
 *   kritik uç noktaları (yönetim, anahtar dağıtımı, ses proxy'si) korumaya devam eder.
 * - `tdmrep.json` tek başına botları engelleyemeyeceğinden; hız sınırı, robotik istek ritmi (<450 ms),
 *   tekrarlı kazıma parmak izi ve şüpheli scraper User-Agent sinyalleri birlikte puanlanır.
 */
object ServerAbusePolicy {
    const val MAX_REQ_PER_MINUTE = 15
    const val MAX_REQ_PER_HOUR = 120
    const val ROBOTIC_CADENCE_MS = 450L
    const val BLOCK_SCORE_THRESHOLD = 70
    const val THROTTLE_SCORE_THRESHOLD = 40
    const val VAULT_KEY_TTL_MS = 24L * 60L * 60L * 1000L // 24 saat

    private val BOT_UA_TOKENS = listOf(
        "curl/", "python-requests", "python-urllib", "scrapy", "puppeteer",
        "playwright", "selenium", "headlesschrome", "httpclient", "go-http-client",
        "gptbot", "claudebot", "bytespider", "ccbot"
    )

    fun evaluateRequestRisk(
        recentTimestampsMs: List<Long>,
        nowMs: Long,
        recentPayloadHashes: List<String>,
        currentPayloadHash: String,
        hasValidAppCheck: Boolean,
        userAgent: String
    ): AbuseRiskDecision {
        var score = 0
        val reasons = mutableListOf<String>()

        if (!hasValidAppCheck) {
            score += 65
            reasons += "MISSING_APP_CHECK"
        }

        val lastHour = recentTimestampsMs.filter { nowMs - it in 0..3_600_000L }
        val lastMinute = lastHour.filter { nowMs - it <= 60_000L }
        if (lastMinute.size >= MAX_REQ_PER_MINUTE) {
            score += 50
            reasons += "MINUTE_RATE_EXCEEDED"
        }
        if (lastHour.size >= MAX_REQ_PER_HOUR) {
            score += 55
            reasons += "HOUR_RATE_EXCEEDED"
        }

        // Robotik seri ritim tespiti: son 3 ardışık istek aralığının tamamı < 450 ms
        val sortedRecent = lastMinute.sorted()
        if (sortedRecent.size >= 3) {
            var rapidGaps = 0
            for (i in 1 until sortedRecent.size) {
                if (sortedRecent[i] - sortedRecent[i - 1] < ROBOTIC_CADENCE_MS) {
                    rapidGaps += 1
                }
            }
            if (rapidGaps >= 3) {
                score += 35
                reasons += "ROBOTIC_CADENCE"
            }
        }

        // Aynı yük parmak iziyle tekrarlı kazıma / fuzzing tespiti
        if (currentPayloadHash.isNotBlank()) {
            val dupCount = recentPayloadHashes.count { it == currentPayloadHash }
            if (dupCount >= 5) {
                score += 30
                reasons += "REPETITIVE_PROBE"
            }
        }

        // Otomatik tarayıcı / CLI scraper User-Agent tespiti
        val uaLower = userAgent.trim().lowercase()
        if (uaLower.isEmpty() || BOT_UA_TOKENS.any { it in uaLower }) {
            score += 30
            reasons += "SUSPICIOUS_BOT_UA"
        }

        val clamped = score.coerceIn(0, 100)
        val action = when {
            clamped >= BLOCK_SCORE_THRESHOLD -> AbuseAction.TEMP_BLOCK
            clamped >= THROTTLE_SCORE_THRESHOLD -> AbuseAction.THROTTLE
            else -> AbuseAction.ALLOW
        }
        return AbuseRiskDecision(riskScore = clamped, action = action, reasons = reasons)
    }

    fun isServerVaultKeyFresh(issuedAtMs: Long, nowMs: Long): Boolean {
        if (issuedAtMs <= 0L || nowMs < issuedAtMs - 60_000L) return false
        return (nowMs - issuedAtMs) <= VAULT_KEY_TTL_MS
    }
}
