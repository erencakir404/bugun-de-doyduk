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

    fun normalizeEmail(raw: String): String = raw.trim().lowercase()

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
        val trimmed = text.trim()
        return when {
            trimmed.length < 2 -> "Yorum en az 2 karakter olmalıdır."
            trimmed.length > 1000 -> "Yorum en fazla 1000 karakter olabilir."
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
    /** Eski v1 SHA-256 karması mı? Başarılı girişte PBKDF2'ye yükseltilmeli. */
    fun needsRehash(storedHash: String): Boolean =
        storedHash.isNotBlank() && !storedHash.startsWith("$PBKDF2_PREFIX\$")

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
