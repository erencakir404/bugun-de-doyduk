package com.erencakir.bugundedoyduk.domain

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object AuthValidator {
    private val EMAIL_REGEX = Regex(
        "^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$"
    )
    private val random = SecureRandom()
    private const val PBKDF2_PREFIX = "pbkdf2_v2"
    private const val PBKDF2_ITERATIONS = 65_536
    private const val SALT_BYTES = 16
    private val PASSWORD_CLAIM_SALT = "bdd_pw_unique_v1::com.erencakir.bugundedoyduk::2026".toByteArray(Charsets.UTF_8)

    fun normalizeEmail(raw: String): String = raw.trim().lowercase()

    /**
     * Kanonik e-posta anahtarı: aynı posta kutusunun nokta/artı takma adlarıyla (ör. `e.ren+2@gmail.com`
     * ile `eren@gmail.com`) ikinci bir hesap açılmasını engeller.
     */
    fun canonicalEmailKey(raw: String): String {
        val normalized = normalizeEmail(raw)
        val at = normalized.indexOf('@')
        if (at <= 0 || at >= normalized.lastIndex) return normalized
        var local = normalized.substring(0, at)
        var domain = normalized.substring(at + 1)
        if (domain == "googlemail.com") domain = "gmail.com"
        val plusIdx = local.indexOf('+')
        if (plusIdx > 0) local = local.substring(0, plusIdx)
        if (domain == "gmail.com") {
            local = local.replace(".", "")
        }
        return "$local@$domain"
    }

    /**
     * E-posta benzersizlik mührü (SHA-256 hex, 64 karakter — düz metin e-posta içermez).
     */
    fun canonicalEmailClaimHash(raw: String): String {
        val canonical = canonicalEmailKey(raw)
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("bdd_email_claim_v1::$canonical".toByteArray(Charsets.UTF_8))
        return digest.toHex()
    }

    /**
     * Şifre benzersizlik taahhüdü (65.536 turlu PBKDF2-HMAC-SHA256 hex, 64 karakter):
     * - Düz metin şifre asla ağa veya veritabanına yazılmaz; geri çevrilemez.
     * - İki farklı kullanıcının aynı şifreyi kullanmasını kriptografik olarak engeller.
     */
    fun passwordUniquenessCommitment(password: String): String {
        val spec = PBEKeySpec("pw_claim_v1::$password".toCharArray(), PASSWORD_CLAIM_SALT, PBKDF2_ITERATIONS, 256)
        val derived = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(spec)
            .encoded
        return derived.toHex()
    }

    fun isValidEmail(raw: String): Boolean {
        val cleaned = normalizeEmail(raw)
        return cleaned.length in 5..120 && EMAIL_REGEX.matches(cleaned)
    }

    fun validateEmail(raw: String): String? = when {
        raw.isBlank() -> "E-posta adresi boş bırakılamaz."
        !isValidEmail(raw) -> "Geçerli bir e-posta adresi girin (ör. ad@ornek.com)."
        else -> null
    }

    fun validatePassword(password: String): String? = when {
        password.length < 6 -> "Şifre en az 6 karakter olmalıdır."
        password.length > 72 -> "Şifre en fazla 72 karakter olabilir."
        else -> null
    }

    fun validateDisplayName(name: String): String? {
        val trimmed = name.trim()
        return when {
            trimmed.length < 2 -> "Ad soyad en az 2 karakter olmalıdır."
            trimmed.length > 50 -> "Ad soyad en fazla 50 karakter olabilir."
            else -> null
        }
    }

    fun validateComment(text: String): String? {
        val cleaned = text.replace(Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\u200B-\\u200F\\uFEFF]"), "").trim()
        return when {
            cleaned.length < 2 -> "Yorum en az 2 karakter olmalıdır."
            cleaned.length > 1000 -> "Yorum en fazla 1000 karakter olabilir."
            else -> null
        }
    }

    fun generateSixDigitCode(): String {
        val value = 100_000 + random.nextInt(900_000)
        return value.toString()
    }

    /**
     * Yerel parola karması: rastgele 16-byte tuz + 65.536 iterasyonlu PBKDF2-HMAC-SHA256.
     */
    fun hashPassword(email: String, password: String): String {
        val normalized = normalizeEmail(email)
        val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
        val derived = pbkdf2(normalized, password, salt, PBKDF2_ITERATIONS)
        return "$PBKDF2_PREFIX\$$PBKDF2_ITERATIONS\$${salt.toHex()}\$${derived.toHex()}"
    }

    /**
     * Sabit zamanlı (`MessageDigest.isEqual`) parola doğrulama; hem yeni PBKDF2 v2 hem
     * önceki v1 SHA-256 karmalarıyla geriye dönük uyumludur.
     */
    fun verifyPassword(email: String, password: String, storedHash: String): Boolean {
        if (storedHash.isBlank()) return false
        val normalized = normalizeEmail(email)
        if (storedHash.startsWith("$PBKDF2_PREFIX\$")) {
            val parts = storedHash.split("$")
            if (parts.size != 4) return false
            val iterations = parts[1].toIntOrNull()?.takeIf { it in 10_000..500_000 } ?: return false
            val salt = hexToBytes(parts[2]) ?: return false
            val expected = hexToBytes(parts[3]) ?: return false
            val actual = pbkdf2(normalized, password, salt, iterations)
            return MessageDigest.isEqual(actual, expected)
        }
        // Geriye dönük v1 uyumluluğu
        val legacyInput = "bdd_v1_salt::$normalized::$password"
        val legacyDigest = MessageDigest.getInstance("SHA-256")
            .digest(legacyInput.toByteArray(Charsets.UTF_8))
        val storedBytes = hexToBytes(storedHash) ?: return false
        return MessageDigest.isEqual(legacyDigest, storedBytes)
    }

    private fun pbkdf2(normalizedEmail: String, password: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec("$normalizedEmail::$password".toCharArray(), salt, iterations, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(spec)
            .encoded
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun hexToBytes(hex: String): ByteArray? {
        if (hex.length % 2 != 0 || hex.isEmpty()) return null
        return runCatching {
            ByteArray(hex.length / 2) { i ->
                hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
        }.getOrNull()
    }

    fun deriveUsername(displayName: String, email: String): String {
        val source = displayName.trim().ifBlank { email.substringBefore("@") }
        val normalized = TurkishText.normalize(source)
            .replace('ç', 'c')
            .replace('ğ', 'g')
            .replace('ı', 'i')
            .replace('ö', 'o')
            .replace('ş', 's')
            .replace('ü', 'u')
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(20)
        return normalized.ifBlank { "kyk_uyesi" }
    }
}
