package com.erencakir.bugundedoyduk.domain

/**
 * Firebase Auth ve Cloud Firestore hata kodlarını kullanıcı dostu Türkçe mesajlara çevirir.
 * Saf Kotlin'dir; JVM birim testlerinde doğrudan doğrulanabilir.
 */
object FirebaseErrorMapper {

    fun mapAuthErrorCode(errorCode: String?, isRegistration: Boolean, isTimeout: Boolean = false): String {
        if (isTimeout) {
            return "Bağlantı zaman aşımına uğradı. İnternetini kontrol edip tekrar dene."
        }
        return when (errorCode?.uppercase()) {
            "ERROR_EMAIL_ALREADY_IN_USE" ->
                "Bu e-posta adresiyle zaten bir hesap var. Giriş yapabilirsin."
            "ERROR_INVALID_EMAIL" ->
                "Geçerli bir e-posta adresi gir."
            "ERROR_WEAK_PASSWORD" ->
                "Şifre en az 6 karakter olmalı."
            "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL", "INVALID_LOGIN_CREDENTIALS" ->
                "E-posta veya şifre hatalı. Kontrol edip tekrar dene."
            "ERROR_USER_NOT_FOUND" ->
                "Bu e-posta ile kayıtlı hesap bulunamadı. Önce Kayıt Ol sekmesini kullan."
            "ERROR_USER_DISABLED" ->
                "Bu hesap devre dışı bırakılmış."
            "ERROR_TOO_MANY_REQUESTS" ->
                "Çok fazla deneme yapıldı. Birkaç dakika sonra tekrar dene."
            "ERROR_NETWORK_REQUEST_FAILED" ->
                "İnternet bağlantısı kurulamadı. Bağlantını kontrol et."
            "ERROR_OPERATION_NOT_ALLOWED" ->
                "E-posta ile giriş henüz sunucuda etkinleştirilmemiş."
            else -> if (isRegistration) {
                "Kayıt tamamlanamadı. Bilgilerini kontrol edip tekrar dene."
            } else {
                "Giriş yapılamadı. E-posta veya şifreni kontrol et."
            }
        }
    }

    fun mapFirestoreErrorCode(
        codeName: String?,
        actionLabel: String,
        isTimeout: Boolean = false
    ): String {
        if (isTimeout) {
            return "$actionLabel zaman aşımına uğradı. Bağlantını kontrol edip tekrar dene."
        }
        return when (codeName?.uppercase()) {
            "PERMISSION_DENIED" ->
                "$actionLabel için yetki doğrulanamadı. Giriş yapıp tekrar dene."
            "UNAVAILABLE" ->
                "Sunucuya şu an ulaşılamıyor. İnternet gelince otomatik güncellenecek."
            "DEADLINE_EXCEEDED" ->
                "$actionLabel zaman aşımına uğradı. Tekrar dene."
            "FAILED_PRECONDITION" ->
                "Veritabanı dizini hazırlanıyor; lütfen biraz sonra tekrar dene."
            "RESOURCE_EXHAUSTED" ->
                "Günlük sunucu kotası geçici olarak doldu. Biraz sonra tekrar dene."
            "UNAUTHENTICATED" ->
                "Oturum doğrulanamadı. Profil ekranından tekrar giriş yap."
            "NOT_FOUND" ->
                "İstenen kayıt bulunamadı."
            else ->
                "$actionLabel tamamlanamadı. Bağlantını kontrol et."
        }
    }
}
