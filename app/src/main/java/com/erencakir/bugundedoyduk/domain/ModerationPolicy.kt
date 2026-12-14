package com.erencakir.bugundedoyduk.domain

/**
 * Topluluk güvenliği, şikayet/uyarı politikası ve kalıcı e-posta engelleme kuralları (saf Kotlin).
 * Yönetici kimliği APK içinde düz metin yerine yalnızca SHA-256 özetiyle doğrulanır.
 */
object ModerationPolicy {
    private const val ADMIN_EMAIL_SHA256 =
        "8aa98bd3177e4be603fe0e3f273a157d8016260b886dabbba39c36852fd4cf4c"
    const val MAX_WARNINGS_BEFORE_BAN = 3

    val REPORT_REASONS: List<String> = listOf(
        "Uygunsuz veya hakaret içeren dil",
        "Spam, reklam veya alakasız içerik",
        "Yanıltıcı veya yurt kurallarına aykırı içerik",
        "Kötü niyetli veya rahatsız edici davranış"
    )

    fun normalizeEmailKey(email: String): String = email.trim().lowercase()

    fun isAdminEmail(email: String?): Boolean {
        if (email.isNullOrBlank()) return false
        return AppIntegrityPolicy.sha256Hex(normalizeEmailKey(email)) == ADMIN_EMAIL_SHA256
    }

    /**
     * Yönetici yetkisi yalnızca Firebase'de oturum açmış ve e-postası doğrulanmış bulut hesabına verilir.
     * Yerel (cihaz içi) hesaplar, e-posta yönetici adresiyle aynı olsa bile yönetici sayılmaz.
     */
    fun isAdminSession(email: String?, isCloudBacked: Boolean, isEmailVerified: Boolean): Boolean =
        isCloudBacked && isEmailVerified && isAdminEmail(email)

    fun shouldAutoBan(warningCount: Int): Boolean = warningCount >= MAX_WARNINGS_BEFORE_BAN

    fun formatBanMessage(reason: String?): String {
        val detail = reason?.trim()?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
        return "Bu e-posta adresi topluluk kuralları ihlali nedeniyle kalıcı olarak engellendi$detail. İtiraz için resmi Google Play geliştirici iletişim kanalını kullanın."
    }

    fun formatWarningBanner(warningCount: Int, lastReason: String): String {
        val safeCount = warningCount.coerceAtLeast(1)
        val suffix = if (safeCount >= MAX_WARNINGS_BEFORE_BAN - 1) {
            " Bir sonraki ihlalde hesabın silinip e-postan kalıcı olarak engellenecektir."
        } else {
            " Tekrarında hesabın silinip e-postan kalıcı olarak engellenebilir."
        }
        return "Topluluk Uyarısı ($safeCount/$MAX_WARNINGS_BEFORE_BAN): $lastReason.$suffix"
    }
}
