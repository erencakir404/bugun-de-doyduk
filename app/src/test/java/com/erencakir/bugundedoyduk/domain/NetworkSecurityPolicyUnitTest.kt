package com.erencakir.bugundedoyduk.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets

class NetworkSecurityPolicyUnitTest {

    @Test
    fun `allows only official HTTPS price host and blocks downgrade or foreign hosts`() {
        assertTrue(NetworkSecurityPolicy.isAllowedFeedUrl("https://bugun-de-doyduk.web.app/data/market_prices.json"))
        assertFalse(NetworkSecurityPolicy.isAllowedFeedUrl("http://bugun-de-doyduk.web.app/data/market_prices.json"))
        assertFalse(NetworkSecurityPolicy.isAllowedFeedUrl("https://evil-attacker.com/data/market_prices.json"))
        assertFalse(NetworkSecurityPolicy.isAllowedFeedUrl("https://user:pass@bugun-de-doyduk.web.app/data/market_prices.json"))
        assertFalse(NetworkSecurityPolicy.isAllowedFeedUrl("https://bugun-de-doyduk.web.app:8443/data/market_prices.json"))
    }

    @Test
    fun `detects loopback and LAN MITM proxies without flagging direct connections`() {
        assertFalse(NetworkSecurityPolicy.isSuspiciousMitmProxy(null, null))
        assertTrue(NetworkSecurityPolicy.isSuspiciousMitmProxy("127.0.0.1", 8080))
        assertTrue(NetworkSecurityPolicy.isSuspiciousMitmProxy("localhost", 8888))
        assertTrue(NetworkSecurityPolicy.isSuspiciousMitmProxy("192.168.1.42", 8080))
        assertTrue(NetworkSecurityPolicy.isSuspiciousMitmProxy("192.168.1.42", 8443))
        assertTrue(NetworkSecurityPolicy.isSuspiciousMitmProxy("172.16.0.5", 1080))
        assertFalse(NetworkSecurityPolicy.isSuspiciousMitmProxy("proxy.isp.net.tr", 3128))
        assertTrue(AuthValidator.validateComment("\u200B\u200C  \uFEFF") != null)
        assertEquals(null, AuthValidator.validateComment("Çok lezzetli oldu!"))
    }

    @Test
    fun `readBoundedUtf8 accepts normal JSON and rejects oversized DoS payload`() {
        val small = """[{"name":"Yumurta"}]"""
        val ok = NetworkSecurityPolicy.readBoundedUtf8(
            ByteArrayInputStream(small.toByteArray(StandardCharsets.UTF_8)),
            maxBytes = 1024
        )
        assertEquals(small, ok)

        val oversized = ByteArray(2048) { 'A'.code.toByte() }
        try {
            NetworkSecurityPolicy.readBoundedUtf8(ByteArrayInputStream(oversized), maxBytes = 1024)
            fail("Oversized payload must throw SecurityException")
        } catch (_: SecurityException) {
            // Expected DoS cap
        }
    }

    @Test
    fun `allows only HTTPS official voice hosts and blocks SSRF or oversized audio streams`() {
        assertTrue(NetworkSecurityPolicy.isAllowedVoiceUrl("https://api.ai33.pro/v3/text-to-speech"))
        assertTrue(NetworkSecurityPolicy.isAllowedVoiceUrl("https://cdn.ai33.pro/audio/abc.mp3"))
        assertTrue(NetworkSecurityPolicy.isAllowedVoiceUrl("https://media-eu.ai33.pro/task/1.mp3"))
        assertFalse(NetworkSecurityPolicy.isAllowedVoiceUrl("http://api.ai33.pro/v3/text-to-speech"))
        assertFalse(NetworkSecurityPolicy.isAllowedVoiceUrl("https://attacker.evil.com/audio.mp3"))
        assertFalse(NetworkSecurityPolicy.isAllowedVoiceUrl("https://127.0.0.1/v3/text-to-speech"))
        assertFalse(NetworkSecurityPolicy.isAllowedVoiceUrl("https://leaked:key@api.ai33.pro/v3/voices"))

        val out = java.io.ByteArrayOutputStream()
        val copied = NetworkSecurityPolicy.copyBoundedBytes(ByteArrayInputStream(ByteArray(512) { 7 }), out, maxBytes = 1024)
        assertEquals(512L, copied)

        try {
            NetworkSecurityPolicy.copyBoundedBytes(ByteArrayInputStream(ByteArray(2048)), java.io.ByteArrayOutputStream(), maxBytes = 1024)
            fail("Oversized audio stream must throw SecurityException")
        } catch (_: SecurityException) {
            // Expected
        }
    }

    @Test
    fun `canonical email normalization and password commitment prevent duplicate accounts and shared passwords`() {
        assertEquals("erencakir@gmail.com", AuthValidator.canonicalEmailKey("Eren.Cakir+test@googlemail.com"))
        assertEquals(
            AuthValidator.canonicalEmailClaimHash("eren.cakir@gmail.com"),
            AuthValidator.canonicalEmailClaimHash("ERENCAKIR+2@gmail.com")
        )
        assertTrue(
            AuthValidator.canonicalEmailClaimHash("eren@gmail.com") !=
                AuthValidator.canonicalEmailClaimHash("ahmet@gmail.com")
        )
        val c1 = AuthValidator.passwordUniquenessCommitment("Sifre!2026")
        val c2 = AuthValidator.passwordUniquenessCommitment("Sifre!2026")
        val c3 = AuthValidator.passwordUniquenessCommitment("BaskaSifre!2026")
        assertEquals(64, c1.length)
        assertEquals(c1, c2)
        assertTrue(c1 != c3)
    }
}
