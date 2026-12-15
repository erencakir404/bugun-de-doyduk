package com.erencakir.bugundedoyduk.data.repository

import android.content.Context
import android.util.Log
import com.erencakir.bugundedoyduk.data.remote.FirebaseBootstrap
import com.erencakir.bugundedoyduk.domain.AppIntegrityPolicy
import com.erencakir.bugundedoyduk.domain.AuthValidator
import com.erencakir.bugundedoyduk.domain.FirebaseErrorMapper
import com.erencakir.bugundedoyduk.domain.ModerationPolicy
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

data class BanAppealEntry(
    val email: String,
    val apologyMessage: String,
    val status: String,
    val createdAt: Long
)

data class ContentReport(
    val id: String,
    val targetType: String,
    val targetId: String,
    val targetTitle: String,
    val targetAuthorUid: String,
    val targetAuthorName: String,
    val reason: String,
    val reporterUid: String,
    val status: String,
    val createdAt: Long
)

data class UserWarning(
    val uid: String,
    val warningCount: Int,
    val lastReason: String,
    val updatedAt: Long
)

data class BannedEmailEntry(
    val email: String,
    val reason: String,
    val bannedAt: Long
)

data class SecurityAlertEntry(
    val id: String,
    val reason: String,
    val reportedPackage: String,
    val certPrefix: String,
    val installer: String,
    val appVersion: String,
    val createdAt: Long
)

sealed interface ModerationResult {
    data class Success(val message: String) : ModerationResult
    data class Error(val message: String) : ModerationResult
}

class ModerationRepository(context: Context) {
    private val appContext = context.applicationContext
    private val prefs by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val _blockedAuthorUids = MutableStateFlow(loadStringSet(KEY_BLOCKED_AUTHORS))
    val blockedAuthorUids: StateFlow<Set<String>> = _blockedAuthorUids.asStateFlow()

    private val _hiddenContentIds = MutableStateFlow(loadStringSet(KEY_HIDDEN_CONTENT))
    val hiddenContentIds: StateFlow<Set<String>> = _hiddenContentIds.asStateFlow()

    private val isCloudReady: Boolean
        get() = FirebaseBootstrap.configureIfAvailable(appContext)

    fun blockAuthorLocally(authorUid: String) {
        if (authorUid.isBlank()) return
        val updated = _blockedAuthorUids.value + authorUid
        _blockedAuthorUids.value = updated
        prefs.edit().putStringSet(KEY_BLOCKED_AUTHORS, updated).apply()
    }

    fun hideContentLocally(contentId: String) {
        if (contentId.isBlank()) return
        val updated = _hiddenContentIds.value + contentId
        _hiddenContentIds.value = updated
        prefs.edit().putStringSet(KEY_HIDDEN_CONTENT, updated).apply()
    }

    fun clearLocalBlocks() {
        _blockedAuthorUids.value = emptySet()
        _hiddenContentIds.value = emptySet()
        prefs.edit().remove(KEY_BLOCKED_AUTHORS).remove(KEY_HIDDEN_CONTENT).apply()
    }

    suspend fun reportContent(
        targetType: String,
        targetId: String,
        targetTitle: String,
        targetAuthorUid: String,
        targetAuthorName: String,
        reason: String,
        evidenceDetail: String = "",
        alsoBlockAuthor: Boolean = false
    ): ModerationResult = withContext(Dispatchers.IO) {
        val combinedReason = if (evidenceDetail.isNotBlank()) {
            "${reason.trim()} — Kanıt/Sebep: ${evidenceDetail.trim()}"
        } else {
            reason.trim()
        }
        if (evidenceDetail.isNotBlank()) {
            ModerationPolicy.validateReportEvidence(reason, evidenceDetail)?.let { err ->
                return@withContext ModerationResult.Error(err)
            }
        }
        hideContentLocally(targetId)
        if (alsoBlockAuthor && targetAuthorUid.isNotBlank()) {
            blockAuthorLocally(targetAuthorUid)
        }
        if (!isCloudReady) {
            return@withContext ModerationResult.Success(
                "Bildirimin alındı ve içerik senin ekranından gizlendi."
            )
        }
        try {
            val auth = FirebaseAuth.getInstance()
            val fbUser = auth.currentUser
                ?: withTimeout(TIMEOUT_MS) { auth.signInAnonymously().await() }.user
                ?: return@withContext ModerationResult.Success(
                    "İçerik senin ekranından gizlendi."
                )
            val uid = fbUser.uid
            val reporterEmail = fbUser.email?.trim()?.lowercase().orEmpty()
            val reporterHash = if (reporterEmail.contains("@")) {
                AppIntegrityPolicy.sha256Hex(reporterEmail).take(20)
            } else {
                "anon_${uid.take(12)}"
            }
            // Aynı e-posta hesabı aynı hedef kullanıcıyı yalnızca 1 kez şikayet edebilir
            val docId = "${targetAuthorUid.ifBlank { targetId }.take(40)}_$reporterHash"

            val payload = mapOf(
                "targetType" to targetType.uppercase().take(20),
                "targetId" to targetId.take(140),
                "targetTitle" to targetTitle.take(160),
                "targetAuthorUid" to targetAuthorUid.take(120),
                "targetAuthorName" to targetAuthorName.ifBlank { "Kullanıcı" }.take(80),
                "reason" to combinedReason.ifBlank { "Uygunsuz içerik" }.take(300),
                "reporterUid" to uid,
                "reporterEmailHash" to reporterHash,
                "status" to "OPEN",
                "createdAt" to System.currentTimeMillis()
            )
            withTimeout(TIMEOUT_MS) {
                FirebaseFirestore.getInstance()
                    .collection(COLLECTION_REPORTS)
                    .document(docId)
                    .set(payload)
                    .await()
            }
            val msg = if (alsoBlockAuthor) {
                "Kanıtlı şikayetin moderasyona iletildi ve kullanıcı engellendi. (En az ${ModerationPolicy.MIN_DISTINCT_REPORTERS_FOR_AUTO_BAN} farklı e-posta hesabından şikayet gelince hesap otomatik banlanır.)"
            } else {
                "Kanıtlı şikayetin moderasyona iletildi ve içerik gizlendi. (${ModerationPolicy.MIN_DISTINCT_REPORTERS_FOR_AUTO_BAN} farklı e-posta şikayetinde otomatik ban uygulanır.)"
            }
            ModerationResult.Success(msg)
        } catch (e: TimeoutCancellationException) {
            ModerationResult.Success("İçerik gizlendi; bağlantı gelince moderasyona iletilecek.")
        } catch (e: Exception) {
            Log.w(TAG, "reportContent failed: ${e.message}")
            ModerationResult.Success("İçerik senin ekranından gizlendi.")
        }
    }

    suspend fun getBanReasonForEmail(emailRaw: String): String? = withContext(Dispatchers.IO) {
        if (!isCloudReady) return@withContext null
        val key = ModerationPolicy.normalizeEmailKey(emailRaw)
        if (key.isBlank()) return@withContext null
        runCatching {
            val doc = withTimeout(BAN_CHECK_TIMEOUT_MS) {
                FirebaseFirestore.getInstance()
                    .collection(COLLECTION_BANNED_EMAILS)
                    .document(key)
                    .get()
                    .await()
            }
            if (doc.exists()) {
                doc.getString("reason")?.takeIf { it.isNotBlank() } ?: "Topluluk kuralları ihlali"
            } else {
                null
            }
        }.getOrNull()
    }

    suspend fun fetchUserWarning(uid: String): UserWarning? = withContext(Dispatchers.IO) {
        if (!isCloudReady || uid.isBlank()) return@withContext null
        runCatching {
            val doc = withTimeout(BAN_CHECK_TIMEOUT_MS) {
                FirebaseFirestore.getInstance()
                    .collection(COLLECTION_WARNINGS)
                    .document(uid)
                    .get()
                    .await()
            }
            if (!doc.exists()) return@withContext null
            val count = (doc.getLong("warningCount") ?: 0L).toInt()
            if (count <= 0) return@withContext null
            UserWarning(
                uid = uid,
                warningCount = count,
                lastReason = doc.getString("lastReason").orEmpty().ifBlank { "Topluluk kuralları uyarısı" },
                updatedAt = doc.getLong("updatedAt") ?: 0L
            )
        }.getOrNull()
    }

    // ==================== YETKİLİ YÖNETİCİ PANELİ ====================

    suspend fun fetchOpenReports(): List<ContentReport> = withContext(Dispatchers.IO) {
        if (!isCloudReady) return@withContext emptyList()
        runCatching {
            val snap = withTimeout(TIMEOUT_MS) {
                FirebaseFirestore.getInstance()
                    .collection(COLLECTION_REPORTS)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(40)
                    .get()
                    .await()
            }
            snap.documents.mapNotNull { doc ->
                val status = doc.getString("status") ?: "OPEN"
                if (status != "OPEN") return@mapNotNull null
                ContentReport(
                    id = doc.id,
                    targetType = doc.getString("targetType") ?: "RECIPE",
                    targetId = doc.getString("targetId").orEmpty(),
                    targetTitle = doc.getString("targetTitle").orEmpty(),
                    targetAuthorUid = doc.getString("targetAuthorUid").orEmpty(),
                    targetAuthorName = doc.getString("targetAuthorName").orEmpty(),
                    reason = doc.getString("reason").orEmpty(),
                    reporterUid = doc.getString("reporterUid").orEmpty(),
                    status = status,
                    createdAt = doc.getLong("createdAt") ?: 0L
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchBannedEmails(): List<BannedEmailEntry> = withContext(Dispatchers.IO) {
        if (!isCloudReady) return@withContext emptyList()
        runCatching {
            val snap = withTimeout(TIMEOUT_MS) {
                FirebaseFirestore.getInstance()
                    .collection(COLLECTION_BANNED_EMAILS)
                    .orderBy("bannedAt", Query.Direction.DESCENDING)
                    .limit(50)
                    .get()
                    .await()
            }
            snap.documents.map { doc ->
                BannedEmailEntry(
                    email = doc.getString("email") ?: doc.id,
                    reason = doc.getString("reason") ?: "Topluluk kuralları ihlali",
                    bannedAt = doc.getLong("bannedAt") ?: 0L
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun warnUser(
        targetUid: String,
        reason: String,
        reportId: String? = null
    ): ModerationResult = withContext(Dispatchers.IO) {
        if (!isCloudReady) return@withContext ModerationResult.Error("Bulut bağlantısı yok.")
        if (targetUid.isBlank()) return@withContext ModerationResult.Error("Kullanıcı kimliği bulunamadı.")
        try {
            val db = FirebaseFirestore.getInstance()
            val ref = db.collection(COLLECTION_WARNINGS).document(targetUid)
            val existing = withTimeout(TIMEOUT_MS) { ref.get().await() }
            val nextCount = ((existing.getLong("warningCount") ?: 0L).toInt()) + 1
            val now = System.currentTimeMillis()
            val payload = mapOf(
                "warningCount" to nextCount,
                "lastReason" to reason.trim().ifBlank { "Topluluk kuralları ihlali" }.take(240),
                "updatedAt" to now
            )
            withTimeout(TIMEOUT_MS) { ref.set(payload).await() }

            // 3. uyarıya ulaştıysa kullanıcının profil e-postasını bulup otomatik kalıcı engelle
            var autoBannedEmail: String? = null
            if (ModerationPolicy.shouldAutoBan(nextCount)) {
                val userDoc = runCatching {
                    withTimeout(TIMEOUT_MS) { db.collection("users").document(targetUid).get().await() }
                }.getOrNull()
                val email = userDoc?.getString("email").orEmpty()
                if (email.isNotBlank() && !ModerationPolicy.isAdminEmail(email)) {
                    banEmailInternal(email, "3 uyarı sınırı aşıldı: $reason", targetUid)
                    autoBannedEmail = email
                }
            }

            if (!reportId.isNullOrBlank()) {
                runCatching {
                    withTimeout(TIMEOUT_MS) {
                        db.collection(COLLECTION_REPORTS).document(reportId)
                            .update("status", "WARNED")
                            .await()
                    }
                }
            }
            val msg = if (autoBannedEmail != null) {
                "3. uyarı nedeniyle $autoBannedEmail hesabı silindi ve kalıcı engellendi!"
            } else {
                "Kullanıcıya uyarı gönderildi ($nextCount/${ModerationPolicy.MAX_WARNINGS_BEFORE_BAN})."
            }
            ModerationResult.Success(msg)
        } catch (e: Exception) {
            val code = (e as? FirebaseFirestoreException)?.code?.name
            ModerationResult.Error(FirebaseErrorMapper.mapFirestoreErrorCode(code, "Uyarı gönderme"))
        }
    }

    suspend fun banUserByUidAndDelete(
        targetUid: String,
        reason: String,
        reportId: String? = null
    ): ModerationResult = withContext(Dispatchers.IO) {
        if (!isCloudReady) return@withContext ModerationResult.Error("Bulut bağlantısı yok.")
        if (targetUid.isBlank()) return@withContext ModerationResult.Error("Kullanıcı kimliği bulunamadı.")
        try {
            val db = FirebaseFirestore.getInstance()
            val userDoc = withTimeout(TIMEOUT_MS) {
                db.collection("users").document(targetUid).get().await()
            }
            val email = userDoc.getString("email").orEmpty()
            if (email.isBlank()) {
                return@withContext ModerationResult.Error("Bu kullanıcının kayıtlı e-postası bulunamadı (anonim olabilir).")
            }
            if (ModerationPolicy.isAdminEmail(email)) {
                return@withContext ModerationResult.Error("Geliştirici hesabı engellenemez.")
            }
            banEmailInternal(email, reason, targetUid)
            if (!reportId.isNullOrBlank()) {
                runCatching {
                    withTimeout(TIMEOUT_MS) {
                        db.collection(COLLECTION_REPORTS).document(reportId)
                            .update("status", "BANNED")
                            .await()
                    }
                }
            }
            ModerationResult.Success("$email kalıcı olarak engellendi ve profili silindi.")
        } catch (e: Exception) {
            val code = (e as? FirebaseFirestoreException)?.code?.name
            ModerationResult.Error(FirebaseErrorMapper.mapFirestoreErrorCode(code, "E-posta engelleme"))
        }
    }

    suspend fun banEmailDirectly(emailRaw: String, reason: String): ModerationResult = withContext(Dispatchers.IO) {
        if (!isCloudReady) return@withContext ModerationResult.Error("Bulut bağlantısı yok.")
        AuthValidator.validateEmail(emailRaw)?.let { return@withContext ModerationResult.Error(it) }
        val normalized = ModerationPolicy.normalizeEmailKey(emailRaw)
        if (ModerationPolicy.isAdminEmail(normalized)) {
            return@withContext ModerationResult.Error("Geliştirici e-postası engellenemez.")
        }
        try {
            banEmailInternal(normalized, reason, targetUid = null)
            ModerationResult.Success("$normalized kalıcı olarak engellendi.")
        } catch (e: Exception) {
            val code = (e as? FirebaseFirestoreException)?.code?.name
            ModerationResult.Error(FirebaseErrorMapper.mapFirestoreErrorCode(code, "E-posta engelleme"))
        }
    }

    suspend fun unbanEmail(emailRaw: String): ModerationResult = withContext(Dispatchers.IO) {
        if (!isCloudReady) return@withContext ModerationResult.Error("Bulut bağlantısı yok.")
        val normalized = ModerationPolicy.normalizeEmailKey(emailRaw)
        try {
            withTimeout(TIMEOUT_MS) {
                FirebaseFirestore.getInstance()
                    .collection(COLLECTION_BANNED_EMAILS)
                    .document(normalized)
                    .delete()
                    .await()
            }
            ModerationResult.Success("$normalized engeli kaldırıldı.")
        } catch (e: Exception) {
            val code = (e as? FirebaseFirestoreException)?.code?.name
            ModerationResult.Error(FirebaseErrorMapper.mapFirestoreErrorCode(code, "Engel kaldırma"))
        }
    }

    suspend fun deleteReportedContent(
        targetType: String,
        targetId: String,
        reportId: String? = null
    ): ModerationResult = withContext(Dispatchers.IO) {
        if (!isCloudReady) return@withContext ModerationResult.Error("Bulut bağlantısı yok.")
        try {
            val db = FirebaseFirestore.getInstance()
            when (targetType.uppercase()) {
                "RECIPE" -> {
                    val docId = targetId.removePrefix("community_")
                    withTimeout(TIMEOUT_MS) {
                        db.collection("recipes").document(docId).delete().await()
                    }
                }
                "COMMENT" -> {
                    withTimeout(TIMEOUT_MS) {
                        db.collection("recipe_comments").document(targetId).delete().await()
                    }
                }
            }
            if (!reportId.isNullOrBlank()) {
                runCatching {
                    withTimeout(TIMEOUT_MS) {
                        db.collection(COLLECTION_REPORTS).document(reportId)
                            .update("status", "DELETED")
                            .await()
                    }
                }
            }
            ModerationResult.Success("Şikayet edilen içerik kalıcı olarak silindi.")
        } catch (e: Exception) {
            val code = (e as? FirebaseFirestoreException)?.code?.name
            ModerationResult.Error(FirebaseErrorMapper.mapFirestoreErrorCode(code, "İçerik silme"))
        }
    }

    suspend fun dismissReport(reportId: String): ModerationResult = withContext(Dispatchers.IO) {
        if (!isCloudReady) return@withContext ModerationResult.Error("Bulut bağlantısı yok.")
        try {
            withTimeout(TIMEOUT_MS) {
                FirebaseFirestore.getInstance()
                    .collection(COLLECTION_REPORTS)
                    .document(reportId)
                    .update("status", "DISMISSED")
                    .await()
            }
            ModerationResult.Success("Şikayet kapatıldı.")
        } catch (e: Exception) {
            val code = (e as? FirebaseFirestoreException)?.code?.name
            ModerationResult.Error(FirebaseErrorMapper.mapFirestoreErrorCode(code, "Şikayet kapatma"))
        }
    }

    suspend fun fetchSecurityAlerts(): List<SecurityAlertEntry> = withContext(Dispatchers.IO) {
        if (!isCloudReady) return@withContext emptyList()
        runCatching {
            val snap = withTimeout(TIMEOUT_MS) {
                FirebaseFirestore.getInstance()
                    .collection(COLLECTION_SECURITY_ALERTS)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(30)
                    .get()
                    .await()
            }
            snap.documents.map { doc ->
                SecurityAlertEntry(
                    id = doc.id,
                    reason = doc.getString("reason") ?: "UNKNOWN",
                    reportedPackage = doc.getString("reportedPackage").orEmpty(),
                    certPrefix = doc.getString("certPrefix").orEmpty(),
                    installer = doc.getString("installer").orEmpty(),
                    appVersion = doc.getString("appVersion").orEmpty(),
                    createdAt = doc.getLong("createdAt") ?: 0L
                )
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Banlanmış hesap için yalnızca 1 defaya mahsus özür & itiraz başvurusu.
     * `ban_appeals/{emailKey}` dokümanı yalnızca 1 kez oluşturulabilir (Firestore rules: !exists).
     */
    suspend fun submitBanAppeal(
        emailRaw: String,
        apologyMessage: String
    ): ModerationResult = withContext(Dispatchers.IO) {
        ModerationPolicy.validateBanAppeal(emailRaw, apologyMessage)?.let {
            return@withContext ModerationResult.Error(it)
        }
        if (!isCloudReady) {
            return@withContext ModerationResult.Error("İtiraz başvurusu için internet bağlantısı gereklidir.")
        }
        val key = ModerationPolicy.normalizeEmailKey(emailRaw)
        val payload = mapOf(
            "email" to key,
            "apologyMessage" to apologyMessage.trim().take(600),
            "status" to "PENDING",
            "createdAt" to System.currentTimeMillis()
        )
        try {
            withTimeout(TIMEOUT_MS) {
                FirebaseFirestore.getInstance()
                    .collection(COLLECTION_BAN_APPEALS)
                    .document(key)
                    .set(payload)
                    .await()
            }
            ModerationResult.Success(
                "1 defaya mahsus özür ve itiraz başvurun geliştirici değerlendirmesine iletildi. Onaylanırsa hesabın tekrar açılacaktır."
            )
        } catch (e: TimeoutCancellationException) {
            ModerationResult.Error("Sunucu yanıt vermedi. Lütfen tekrar deneyin.")
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                ModerationResult.Error(
                    "Bu e-posta için 1 defaya mahsus özür/itiraz hakkı daha önce kullanılmış."
                )
            } else {
                ModerationResult.Error(FirebaseErrorMapper.mapFirestoreErrorCode(e.code.name, "Ban itirazı"))
            }
        } catch (e: Exception) {
            ModerationResult.Error("İtiraz gönderilemedi. Lütfen tekrar deneyin.")
        }
    }

    suspend fun fetchPendingBanAppeals(): List<BanAppealEntry> = withContext(Dispatchers.IO) {
        if (!isCloudReady) return@withContext emptyList()
        runCatching {
            val snap = withTimeout(TIMEOUT_MS) {
                FirebaseFirestore.getInstance()
                    .collection(COLLECTION_BAN_APPEALS)
                    .whereEqualTo("status", "PENDING")
                    .limit(40)
                    .get()
                    .await()
            }
            snap.documents.mapNotNull { doc ->
                val email = doc.getString("email").orEmpty()
                if (email.isBlank()) return@mapNotNull null
                BanAppealEntry(
                    email = email,
                    apologyMessage = doc.getString("apologyMessage").orEmpty(),
                    status = doc.getString("status") ?: "PENDING",
                    createdAt = doc.getLong("createdAt") ?: 0L
                )
            }.sortedByDescending { it.createdAt }
        }.getOrDefault(emptyList())
    }

    suspend fun adminApproveBanAppeal(emailRaw: String): ModerationResult = withContext(Dispatchers.IO) {
        if (!isCloudReady) return@withContext ModerationResult.Error("Bulut bağlantısı yok.")
        val key = ModerationPolicy.normalizeEmailKey(emailRaw)
        try {
            val db = FirebaseFirestore.getInstance()
            withTimeout(TIMEOUT_MS) {
                db.collection(COLLECTION_BANNED_EMAILS).document(key).delete().await()
                db.collection(COLLECTION_BAN_APPEALS).document(key)
                    .update(mapOf("status" to "APPROVED_ONCE"))
                    .await()
            }
            ModerationResult.Success("$key için 1 defaya mahsus özür onaylandı ve ban kaldırıldı (son şans).")
        } catch (e: Exception) {
            val code = (e as? FirebaseFirestoreException)?.code?.name
            ModerationResult.Error(FirebaseErrorMapper.mapFirestoreErrorCode(code, "Ban itiraz onayı"))
        }
    }

    suspend fun adminRejectBanAppeal(emailRaw: String): ModerationResult = withContext(Dispatchers.IO) {
        if (!isCloudReady) return@withContext ModerationResult.Error("Bulut bağlantısı yok.")
        val key = ModerationPolicy.normalizeEmailKey(emailRaw)
        try {
            withTimeout(TIMEOUT_MS) {
                FirebaseFirestore.getInstance()
                    .collection(COLLECTION_BAN_APPEALS)
                    .document(key)
                    .update(mapOf("status" to "REJECTED_FINAL"))
                    .await()
            }
            ModerationResult.Success("$key özür başvurusu reddedildi (ban kalıcı olarak devam eder).")
        } catch (e: Exception) {
            val code = (e as? FirebaseFirestoreException)?.code?.name
            ModerationResult.Error(FirebaseErrorMapper.mapFirestoreErrorCode(code, "Ban itiraz reddi"))
        }
    }

    suspend fun deleteSecurityAlert(alertId: String): ModerationResult = withContext(Dispatchers.IO) {
        if (!isCloudReady) return@withContext ModerationResult.Error("Bulut bağlantısı yok.")
        try {
            withTimeout(TIMEOUT_MS) {
                FirebaseFirestore.getInstance()
                    .collection(COLLECTION_SECURITY_ALERTS)
                    .document(alertId)
                    .delete()
                    .await()
            }
            ModerationResult.Success("Güvenlik alarmı temizlendi.")
        } catch (e: Exception) {
            val code = (e as? FirebaseFirestoreException)?.code?.name
            ModerationResult.Error(FirebaseErrorMapper.mapFirestoreErrorCode(code, "Alarm temizleme"))
        }
    }

    private suspend fun banEmailInternal(emailRaw: String, reason: String, targetUid: String?) {
        val db = FirebaseFirestore.getInstance()
        val key = ModerationPolicy.normalizeEmailKey(emailRaw)
        val payload = mapOf(
            "email" to key,
            "reason" to reason.trim().ifBlank { "Topluluk kuralları ihlali" }.take(240),
            "bannedAt" to System.currentTimeMillis()
        )
        withTimeout(TIMEOUT_MS) {
            db.collection(COLLECTION_BANNED_EMAILS).document(key).set(payload).await()
        }
        if (!targetUid.isNullOrBlank()) {
            runCatching {
                withTimeout(TIMEOUT_MS) {
                    db.collection("users").document(targetUid).delete().await()
                }
            }
        }
    }

    private fun loadStringSet(key: String): Set<String> =
        prefs.getStringSet(key, emptySet())?.toSet().orEmpty()

    companion object {
        private const val TAG = "ModerationRepo"
        private const val PREFS_NAME = "bdd_moderation_prefs"
        private const val KEY_BLOCKED_AUTHORS = "blocked_authors"
        private const val KEY_HIDDEN_CONTENT = "hidden_content"
        private const val COLLECTION_REPORTS = "content_reports"
        private const val COLLECTION_BANNED_EMAILS = "banned_emails"
        private const val COLLECTION_BAN_APPEALS = "ban_appeals"
        private const val COLLECTION_WARNINGS = "user_warnings"
        private const val COLLECTION_SECURITY_ALERTS = "security_alerts"
        private const val TIMEOUT_MS = 10_000L
        private const val BAN_CHECK_TIMEOUT_MS = 5_000L
    }
}
