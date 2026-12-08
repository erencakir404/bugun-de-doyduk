package com.erencakir.bugundedoyduk.domain

import org.junit.Assert.assertTrue
import org.junit.Test

class FirebaseErrorMapperUnitTest {

    @Test
    fun `auth duplicate email returns Turkish message`() {
        val msg = FirebaseErrorMapper.mapAuthErrorCode("ERROR_EMAIL_ALREADY_IN_USE", isRegistration = true)
        assertTrue(msg.contains("zaten bir hesap var", ignoreCase = true))
    }

    @Test
    fun `auth invalid credential returns Turkish login error`() {
        val msg = FirebaseErrorMapper.mapAuthErrorCode("ERROR_INVALID_CREDENTIAL", isRegistration = false)
        assertTrue(msg.contains("E-posta veya şifre hatalı", ignoreCase = true))
    }

    @Test
    fun `auth timeout takes precedence`() {
        val msg = FirebaseErrorMapper.mapAuthErrorCode(null, isRegistration = false, isTimeout = true)
        assertTrue(msg.contains("zaman aşımına", ignoreCase = true))
    }

    @Test
    fun `firestore permission denied returns Turkish authorization guidance`() {
        val msg = FirebaseErrorMapper.mapFirestoreErrorCode("PERMISSION_DENIED", "Tarif paylaşımı")
        assertTrue(msg.contains("Tarif paylaşımı"))
        assertTrue(msg.contains("yetki", ignoreCase = true))
    }

    @Test
    fun `firestore unavailable returns offline-friendly Turkish message`() {
        val msg = FirebaseErrorMapper.mapFirestoreErrorCode("UNAVAILABLE", "Topluluk tarifleri")
        assertTrue(msg.contains("ulaşılamıyor", ignoreCase = true))
    }

    @Test
    fun `firestore timeout returns Turkish timeout message`() {
        val msg = FirebaseErrorMapper.mapFirestoreErrorCode(null, "Yorum gönderimi", isTimeout = true)
        assertTrue(msg.contains("Yorum gönderimi"))
        assertTrue(msg.contains("zaman aşımına", ignoreCase = true))
    }
}
