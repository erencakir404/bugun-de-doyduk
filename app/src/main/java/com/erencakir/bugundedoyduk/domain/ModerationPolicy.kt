package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.UserProfile

/**
 * Topluluk güvenliği, şikayet/uyarı politikası ve kalıcı e-posta engelleme kuralları (saf Kotlin).
 * Yönetici kimliği APK içinde düz metin yerine yalnızca SHA-256 özetleriyle (e-posta + UID) doğrulanır.
 */
object ModerationPolicy {
    private const val ADMIN_EMAIL_SHA256 =
        "8aa98bd3177e4be603fe0e3f273a157d8016260b886dabbba39c36852fd4cf4c"
    private const val ADMIN_UID_SHA256 =
        "e14c670d00208abacdbba07973b02b6eeed0845da27dec1288bf7436416496d0"
    const val MAX_WARNINGS_BEFORE_BAN = 3
    const val MIN_DISTINCT_REPORTERS_FOR_AUTO_BAN = 3
    const val MIN_REPORT_DETAIL_LENGTH = 12
    const val MIN_APPEAL_MESSAGE_LENGTH = 20
    const val MAX_BAN_APPEALS_PER_EMAIL = 1

    fun validateBanAppeal(emailRaw: String, apologyMessage: String): String? {
        val email = normalizeEmailKey(emailRaw)
        if (!email.contains("@") || email.length < 5) {
            return "Geçerli bir e-posta adresi girin."
        }
        val clean = apologyMessage.trim()
        if (clean.length < MIN_APPEAL_MESSAGE_LENGTH) {
            return "Özür ve bir daha tekrarlamama taahhüdünüz en az $MIN_APPEAL_MESSAGE_LENGTH karakter olmalıdır."
        }
        return null
    }

    val REPORT_REASONS: List<String> = listOf(
        "Yemek tarifi dışı alakasız, spam veya reklam paylaşımı",
        "Hakaret, küfür, nefret söylemi veya tehdit",
        "KYK yurt kurallarına aykırı veya yanıltıcı/tehlikeli içerik",
        "Taciz, kötü niyetli veya rahatsız edici davranış"
    )

    fun validateReportEvidence(reason: String, details: String): String? {
        if (reason.isBlank()) return "Lütfen yemek dışı olumsuz davranış nedenini seçin."
        val clean = details.trim()
        if (clean.length < MIN_REPORT_DETAIL_LENGTH) {
            return "Şikayetin kanıt niteliği taşıması için en az $MIN_REPORT_DETAIL_LENGTH karakter açıklama/sebep yazmalısınız."
        }
        return null
    }

    fun shouldAutoBanByDistinctReporters(distinctReporterEmails: Set<String>): Boolean {
        val uniqueNormalized = distinctReporterEmails
            .map { normalizeEmailKey(it) }
            .filter { it.contains("@") }
            .toSet()
        return uniqueNormalized.size >= MIN_DISTINCT_REPORTERS_FOR_AUTO_BAN
    }

    fun normalizeEmailKey(email: String): String = email.trim().lowercase()

    fun isAdminEmail(email: String?): Boolean {
        if (email.isNullOrBlank()) return false
        return AppIntegrityPolicy.sha256Hex(normalizeEmailKey(email)) == ADMIN_EMAIL_SHA256
    }

    fun isAdminUid(uid: String?): Boolean {
        if (uid.isNullOrBlank()) return false
        return AppIntegrityPolicy.sha256Hex(uid.trim()) == ADMIN_UID_SHA256
    }

    /**
     * Red-Team Sertleştirmesi: Yalnızca bulut Firebase oturumuyla doğrulanmış,
     * hem resmi yönetici UID'sine hem yönetici e-posta özetine sahip hesap yetkili sayılır.
     * Yerel / test / sahte profiller asla FLAG_SECURE veya Yönetici Paneli yetkisi alamaz.
     */
    fun isVerifiedAdmin(user: UserProfile?): Boolean {
        if (user == null) return false
        return user.isCloudBacked && isAdminUid(user.uid) && isAdminEmail(user.email)
    }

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
