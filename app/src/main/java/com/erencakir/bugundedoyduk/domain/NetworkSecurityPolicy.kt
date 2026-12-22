package com.erencakir.bugundedoyduk.domain

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.URI
import java.nio.charset.StandardCharsets

/**
 * Ağ güvenliği politika motoru (OWASP MASVS-NETWORK, saf Kotlin — JVM test edilebilir).
 *
 * - Yalnızca HTTPS şemasına ve izinli resmi ana makinelere (host allowlist) izin verir.
 * - Açık yönlendirme (SSRF / open-redirect), düz HTTP downgrade ve gömülü kimlik bilgisi içeren URL'leri reddeder.
 * - Yanıt boyutunu üst sınıra (512 KB) bağlayarak bellek tüketimi (DoS) saldırılarını önler.
 * - Yerel MITM proxy (Burp Suite / Charles / Fiddler / HTTP Toolkit) uçlarını tespit eder.
 */
object NetworkSecurityPolicy {
    const val MAX_FEED_BYTES = 512 * 1024 // 512 KB JSON DoS koruma sınırı
    const val MAX_AUDIO_BYTES = 15 * 1024 * 1024 // 15 MB ses akışı DoS koruma sınırı

    // BDDV3 kriptografik kasa anahtar türetimi için bölünmüş parça C (Split-Key Shard C)
    internal val VAULT_SHARD_C = intArrayOf(
        0xB7, 0x29, 0x5E, 0x81, 0x0D, 0xC4, 0x6F, 0x93,
        0x3A, 0xE2, 0x74, 0x18, 0xA5, 0x4E, 0xD9, 0x61
    )

    val ALLOWED_PRICE_HOSTS = setOf(
        "bugun-de-doyduk.web.app"
    )

    val ALLOWED_VOICE_EXACT_HOSTS = setOf(
        "api.ai33.pro",
        "cdn.ai33.pro",
        "api.elevenlabs.io"
    )

    private val SUSPICIOUS_MITM_HOSTS = setOf(
        "127.0.0.1",
        "localhost",
        "::1",
        "10.0.2.2"
    )

    private val SUSPICIOUS_MITM_PORTS = setOf(8080, 8081, 8082, 8443, 8888, 8889, 9090, 9999)

    private fun isPrivateOrLinkLocalHost(host: String): Boolean {
        if (host.startsWith("127.") || host.startsWith("10.") || host.startsWith("192.168.") || host.startsWith("169.254.")) {
            return true
        }
        if (host.startsWith("172.")) {
            val secondOctet = host.removePrefix("172.").substringBefore('.').toIntOrNull()
            if (secondOctet != null && secondOctet in 16..31) return true
        }
        return false
    }

    fun isAllowedFeedUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty() || trimmed.length > 512) return false
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        if (!uri.userInfo.isNullOrEmpty()) return false
        val host = uri.host?.lowercase() ?: return false
        if (host !in ALLOWED_PRICE_HOSTS) return false
        if (uri.port != -1 && uri.port != 443) return false
        return true
    }

    fun isAllowedVoiceUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty() || trimmed.length > 1024) return false
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        if (!uri.userInfo.isNullOrEmpty()) return false
        val host = uri.host?.lowercase() ?: return false
        if (uri.port != -1 && uri.port != 443) return false
        return host in ALLOWED_VOICE_EXACT_HOSTS || host.endsWith(".ai33.pro")
    }

    fun isSuspiciousMitmProxy(proxyHost: String?, proxyPort: Int?): Boolean {
        val host = proxyHost?.trim()?.lowercase()?.removePrefix("[")?.removeSuffix("]").orEmpty()
        if (host.isEmpty()) return false
        if (host in SUSPICIOUS_MITM_HOSTS || isPrivateOrLinkLocalHost(host)) return true
        if (proxyPort != null && proxyPort in SUSPICIOUS_MITM_PORTS) return true
        return false
    }

    fun readBoundedUtf8(input: InputStream, maxBytes: Int = MAX_FEED_BYTES): String {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) {
                throw SecurityException("Ağ yanıtı güvenlik sınırını ($maxBytes bayt) aştı.")
            }
            out.write(buffer, 0, read)
        }
        return out.toString(StandardCharsets.UTF_8.name())
    }

    fun copyBoundedBytes(
        input: InputStream,
        output: OutputStream,
        maxBytes: Int = MAX_AUDIO_BYTES
    ): Long {
        val buffer = ByteArray(8192)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) {
                throw SecurityException("İndirilen medya güvenlik boyut sınırını ($maxBytes bayt) aştı.")
            }
            output.write(buffer, 0, read)
        }
        return total
    }
}
