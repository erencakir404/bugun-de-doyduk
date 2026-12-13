package com.erencakir.bugundedoyduk.domain

import java.io.ByteArrayOutputStream
import java.io.InputStream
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
    const val MAX_FEED_BYTES = 512 * 1024 // 512 KB DoS koruma sınırı

    val ALLOWED_PRICE_HOSTS = setOf(
        "bugun-de-doyduk.web.app"
    )

    private val SUSPICIOUS_MITM_HOSTS = setOf(
        "127.0.0.1",
        "localhost",
        "::1",
        "10.0.2.2"
    )

    private val SUSPICIOUS_MITM_PORTS = setOf(8080, 8081, 8082, 8888, 8889, 9090)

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

    fun isSuspiciousMitmProxy(proxyHost: String?, proxyPort: Int?): Boolean {
        val host = proxyHost?.trim()?.lowercase().orEmpty()
        if (host.isEmpty()) return false
        if (host in SUSPICIOUS_MITM_HOSTS) return true
        if (proxyPort != null && proxyPort in SUSPICIOUS_MITM_PORTS) {
            if (host.startsWith("192.168.") || host.startsWith("10.") || host.startsWith("172.")) {
                return true
            }
        }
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
}
