package com.erencakir.bugundedoyduk.domain

import java.security.MessageDigest
import java.security.SecureRandom

object AuthValidator {
    private val EMAIL_REGEX = Regex(
        "^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$"
    )
    private val random = SecureRandom()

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

    fun hashPassword(email: String, password: String): String {
        val normalized = normalizeEmail(email)
        val input = "bdd_v1_salt::$normalized::$password"
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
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
