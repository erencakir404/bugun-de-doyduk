package com.erencakir.bugundedoyduk.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * İnanç Hoca Güvenlik Direktifleri (#1 Sunucu Taraflı Güvenlik, #2 Sunucu Anahtar Ömrü, #3 Davranışsal Bot Savunması)
 * birim doğrulama testleri.
 */
class ServerAbusePolicyUnitTest {

    @Test
    fun legitimateAndroidClientWithAppCheckIsAllowed() {
        val now = 1_800_000_000_000L
        val decision = ServerAbusePolicy.evaluateRequestRisk(
            recentTimestampsMs = listOf(now - 25_000L, now - 10_000L),
            nowMs = now,
            recentPayloadHashes = listOf("hash_a", "hash_b"),
            currentPayloadHash = "hash_c",
            hasValidAppCheck = true,
            userAgent = "Dalvik/2.1.0 (Linux; U; Android 16; 2407FPN8EG)"
        )
        assertEquals(AbuseAction.ALLOW, decision.action)
        assertEquals(0, decision.riskScore)
        assertTrue(decision.reasons.isEmpty())
    }

    @Test
    fun missingAppCheckPlusBotUserAgentTriggersImmediateBlock() {
        val now = 1_800_000_000_000L
        val decision = ServerAbusePolicy.evaluateRequestRisk(
            recentTimestampsMs = emptyList(),
            nowMs = now,
            recentPayloadHashes = emptyList(),
            currentPayloadHash = "probe_1",
            hasValidAppCheck = false,
            userAgent = "python-requests/2.32.3"
        )
        assertEquals(AbuseAction.TEMP_BLOCK, decision.action)
        assertTrue(decision.riskScore >= ServerAbusePolicy.BLOCK_SCORE_THRESHOLD)
        assertTrue("MISSING_APP_CHECK" in decision.reasons)
        assertTrue("SUSPICIOUS_BOT_UA" in decision.reasons)
    }

    @Test
    fun roboticCadenceAndRepetitiveScrapingProbeTriggersBlockEvenWithAppCheck() {
        val now = 1_800_000_000_000L
        val rapidTimestamps = listOf(now - 900L, now - 700L, now - 500L, now - 300L, now - 100L)
        val repeatedHashes = List(6) { "same_scrape_hash" }
        val decision = ServerAbusePolicy.evaluateRequestRisk(
            recentTimestampsMs = rapidTimestamps,
            nowMs = now,
            recentPayloadHashes = repeatedHashes,
            currentPayloadHash = "same_scrape_hash",
            hasValidAppCheck = true,
            userAgent = "curl/8.7.1"
        )
        assertEquals(AbuseAction.TEMP_BLOCK, decision.action)
        assertTrue("ROBOTIC_CADENCE" in decision.reasons)
        assertTrue("REPETITIVE_PROBE" in decision.reasons)
        assertTrue("SUSPICIOUS_BOT_UA" in decision.reasons)
    }

    @Test
    fun minuteRateExceededTriggersThrottleOrBlock() {
        val now = 1_800_000_000_000L
        val burst = (1..16).map { now - it * 2_000L }
        val decision = ServerAbusePolicy.evaluateRequestRisk(
            recentTimestampsMs = burst,
            nowMs = now,
            recentPayloadHashes = emptyList(),
            currentPayloadHash = "unique_hash",
            hasValidAppCheck = true,
            userAgent = "Dalvik/2.1.0 (Linux; Android 16)"
        )
        assertEquals(AbuseAction.THROTTLE, decision.action)
        assertTrue("MINUTE_RATE_EXCEEDED" in decision.reasons)
    }

    @Test
    fun serverVaultKeyTtlEnforces24HourExpiryAndRejectsClockSpoofing() {
        val issued = 1_800_000_000_000L
        assertTrue(ServerAbusePolicy.isServerVaultKeyFresh(issued, issued + 3_600_000L))
        assertFalse(ServerAbusePolicy.isServerVaultKeyFresh(issued, issued + ServerAbusePolicy.VAULT_KEY_TTL_MS + 1L))
        assertFalse(ServerAbusePolicy.isServerVaultKeyFresh(0L, issued))
        assertFalse(ServerAbusePolicy.isServerVaultKeyFresh(issued + 120_000L, issued))
    }
}
