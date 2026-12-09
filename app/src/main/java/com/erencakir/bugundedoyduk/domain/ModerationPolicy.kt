package com.erencakir.bugundedoyduk.domain

/**
 * Topluluk güvenliği, şikayet/uyarı politikası ve kalıcı e-posta engelleme kuralları (saf Kotlin).
 */
object ModerationPolicy {
    const val ADMIN_EMAIL = "ecakir04@gmail.com"
    const val MAX_WARNINGS_BEFORE_BAN = 3

    val REPORT_REASONS: List<String> = listOf(
        "Uygunsuz veya hakaret içeren dil",
        "Spam, reklam veya alakasız içerik",
        "Yanıltıcı veya yurt kurallarına aykırı içerik",
        "Kötü niyetli veya rahatsız edici davranış"
    )

    fun normalizeEmailKey(email: String): String = email.trim().lowercase()

    fun isAdminEmail(email: String?): Boolean =
        !email.isNullOrBlank() && normalizeEmailKey(email) == ADMIN_EMAIL

    fun shouldAutoBan(warningCount: Int): Boolean = warningCount >= MAX_WARNINGS_BEFORE_BAN

    fun formatBanMessage(reason: String?): String {
        val detail = reason?.trim()?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
        return "Bu e-posta adresi topluluk kuralları ihlali nedeniyle kalıcı olarak engellendi$detail. İtiraz: $ADMIN_EMAIL"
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
