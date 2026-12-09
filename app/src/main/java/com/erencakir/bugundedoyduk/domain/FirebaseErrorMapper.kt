package com.erencakir.bugundedoyduk.domain

/**
 * Firebase Auth ve Cloud Firestore hata kodlarını kullanıcı dostu Türkçe mesajlara çevirir.
 * Saf Kotlin'dir; JVM birim testlerinde doğrudan doğrulanabilir.
 */
object FirebaseErrorMapper {

    fun mapAuthErrorCode(
        errorCode: String?,
        isRegistration: Boolean,
        isTimeout: Boolean = false,
        rawMessage: String? = null
    ): String {
        if (isTimeout) {
            return "Bağlantı zaman aşımına uğradı. İnternetini kontrol edip tekrar dene."
        }
        val normalizedCode = errorCode?.uppercase()
        val msg = rawMessage?.uppercase().orEmpty()
        return when {
            normalizedCode == "ERROR_EMAIL_ALREADY_IN_USE" || msg.contains("EMAIL_EXISTS") ->
                "Bu e-posta adresiyle zaten bir hesap var. Giriş yapabilirsin."
            normalizedCode == "ERROR_INVALID_EMAIL" || msg.contains("INVALID_EMAIL") ->
                "Geçerli bir e-posta adresi gir."
            normalizedCode == "ERROR_WEAK_PASSWORD" || msg.contains("WEAK_PASSWORD") ->
                "Şifre en az 6 karakter olmalı."
            normalizedCode in setOf("ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL", "INVALID_LOGIN_CREDENTIALS") ->
                "E-posta veya şifre hatalı. Kontrol edip tekrar dene."
            normalizedCode == "ERROR_USER_NOT_FOUND" ->
                "Bu e-posta ile kayıtlı hesap bulunamadı. Önce Kayıt Ol sekmesini kullan."
            normalizedCode == "ERROR_USER_DISABLED" ->
                "Bu hesap devre dışı bırakılmış."
            normalizedCode == "ERROR_TOO_MANY_REQUESTS" || msg.contains("TOO_MANY_ATTEMPTS") ->
                "Çok fazla deneme yapıldı. Birkaç dakika sonra tekrar dene."
            normalizedCode == "ERROR_NETWORK_REQUEST_FAILED" ||
                msg.contains("NETWORK") || msg.contains("UNABLE TO RESOLVE HOST") || msg.contains("TIMEOUT") ->
                "İnternet bağlantısı kurulamadı. Bağlantını kontrol edip tekrar dene."
            normalizedCode == "ERROR_OPERATION_NOT_ALLOWED" || msg.contains("OPERATION_NOT_ALLOWED") ->
                "E-posta ile giriş henüz sunucuda etkinleştirilmemiş."
            msg.contains("API_KEY_ANDROID_APP_BLOCKED") || msg.contains("API_KEY_SERVICE_BLOCKED") ||
                msg.contains("REQUESTS FROM THIS ANDROID CLIENT") || msg.contains("API KEY NOT VALID") ->
                "Sunucu yetkilendirme ayarı güncelleniyor. Biraz sonra tekrar dene (Kod: API_BLOCKED)."
            msg.contains("RECAPTCHA") || msg.contains("PLAY_INTEGRITY") ->
                "Güvenlik doğrulaması tamamlanamadı. İnternetini kontrol edip tekrar dene."
            else -> if (isRegistration) {
                "Kayıt tamamlanamadı. İnternet bağlantını kontrol edip tekrar dene."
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
