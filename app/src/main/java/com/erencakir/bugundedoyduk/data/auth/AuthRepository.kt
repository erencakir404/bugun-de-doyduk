package com.erencakir.bugundedoyduk.data.auth

import android.content.Context
import android.util.Log
import com.erencakir.bugundedoyduk.data.local.UserAccountDao
import com.erencakir.bugundedoyduk.data.local.UserAccountEntity
import com.erencakir.bugundedoyduk.data.local.toDomain
import com.erencakir.bugundedoyduk.data.model.UserProfile
import com.erencakir.bugundedoyduk.data.remote.FirebaseBootstrap
import com.erencakir.bugundedoyduk.data.repository.ModerationRepository
import com.erencakir.bugundedoyduk.data.security.AppIntegrityGuard
import com.erencakir.bugundedoyduk.domain.AuthValidator
import com.erencakir.bugundedoyduk.domain.FirebaseErrorMapper
import com.erencakir.bugundedoyduk.domain.ModerationPolicy
import com.erencakir.bugundedoyduk.domain.RuntimeSecretVault
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.util.UUID

sealed interface AuthResult {
    data class Success(val profile: UserProfile, val infoMessage: String) : AuthResult
    data class Error(val message: String) : AuthResult
}

sealed interface OtpRequestResult {
    data class Sent(
        val email: String,
        val expiresInSeconds: Int,
        val localPreviewCode: String?,
        val message: String
    ) : OtpRequestResult
    data class Error(val message: String) : OtpRequestResult
}

private data class PendingOtp(
    val email: String,
    val code: String,
    val expiresAtMs: Long
)

class AuthRepository(
    context: Context,
    private val userAccountDao: UserAccountDao,
    private val moderationRepository: ModerationRepository? = null
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefs by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    val isCloudAuthAvailable: Boolean
        get() = FirebaseBootstrap.configureIfAvailable(appContext)

    private val _currentUser = MutableStateFlow<UserProfile?>(null)
    val currentUser: StateFlow<UserProfile?> = _currentUser.asStateFlow()

    @Volatile
    private var pendingOtp: PendingOtp? = null

    init {
        scope.launch { restoreSession() }
    }

    private suspend fun restoreSession() {
        val activeUid = readVerifiedActiveUid()
        if (isCloudAuthAvailable) {
            val fbUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
            if (fbUser != null && !fbUser.isAnonymous && !fbUser.email.isNullOrBlank()) {
                val banReason = moderationRepository?.getBanReasonForEmail(fbUser.email.orEmpty())
                if (banReason != null) {
                    signOut()
                    return
                }
                val cached = userAccountDao.findByUid(fbUser.uid)
                if (cached != null) {
                    _currentUser.value = cached.toDomain(isCloudBacked = true)
                    // Arka planda bulut profilini sessizce tazele (açılışı bekletmeden)
                    scope.launch {
                        runCatching {
                            val refreshed = loadOrCreateCloudProfile(
                                uid = fbUser.uid,
                                email = fbUser.email.orEmpty(),
                                fallbackName = fbUser.displayName.orEmpty(),
                                isVerified = fbUser.isEmailVerified
                            )
                            _currentUser.value = refreshed
                        }
                    }
                    return
                }
                val profile = loadOrCreateCloudProfile(
                    uid = fbUser.uid,
                    email = fbUser.email.orEmpty(),
                    fallbackName = fbUser.displayName.orEmpty(),
                    isVerified = fbUser.isEmailVerified
                )
                _currentUser.value = profile
                return
            }
        }
        if (!activeUid.isNullOrBlank()) {
            val entity = userAccountDao.findByUid(activeUid)
            _currentUser.value = entity?.toDomain(isCloudBacked = false)
        }
    }

    suspend fun registerWithEmailPassword(
        emailRaw: String,
        password: String,
        displayNameRaw: String,
        universityRaw: String
    ): AuthResult = withContext(Dispatchers.IO) {
        if (!AppIntegrityGuard.isAuthenticInstall(appContext)) {
            return@withContext AuthResult.Error("Güvenlik doğrulaması başarısız; yetkisiz sürümde kayıt engellendi.")
        }
        AuthValidator.validateEmail(emailRaw)?.let { return@withContext AuthResult.Error(it) }
        AuthValidator.validatePassword(password)?.let { return@withContext AuthResult.Error(it) }
        AuthValidator.validateDisplayName(displayNameRaw)?.let { return@withContext AuthResult.Error(it) }

        val email = AuthValidator.normalizeEmail(emailRaw)
        val displayName = displayNameRaw.trim()
        val university = universityRaw.trim()
        val username = AuthValidator.deriveUsername(displayName, email)

        val banReason = moderationRepository?.getBanReasonForEmail(email)
        if (banReason != null) {
            return@withContext AuthResult.Error(ModerationPolicy.formatBanMessage(banReason))
        }

        if (isCloudAuthAvailable) {
            return@withContext try {
                // 1. Benzersiz kullanıcı adı denetimi (anonim `usernames/{handle}` — e-posta içermez)
                val normalizedHandle = username.trim().lowercase().removePrefix("@")
                if (normalizedHandle.isNotBlank()) {
                    val handleDoc = withTimeout(AUTH_TIMEOUT_MS) {
                        FirebaseFirestore.getInstance()
                            .collection(COLLECTION_USERNAMES)
                            .document(normalizedHandle)
                            .get()
                            .await()
                    }
                    if (handleDoc.exists()) {
                        return@withContext AuthResult.Error(
                            "@$normalizedHandle kullanıcı adı zaten başka bir hesapta kullanılıyor. Lütfen farklı bir görünen ad seçin."
                        )
                    }
                }
                val auth = FirebaseAuth.getInstance()
                val res = withTimeout(AUTH_TIMEOUT_MS) {
                    auth.createUserWithEmailAndPassword(email, password).await()
                }
                val fbUser = res.user ?: return@withContext AuthResult.Error("Hesap oluşturulamadı.")
                if (normalizedHandle.isNotBlank()) {
                    runCatching {
                        withTimeout(AUTH_TIMEOUT_MS) {
                            FirebaseFirestore.getInstance()
                                .collection(COLLECTION_USERNAMES)
                                .document(normalizedHandle)
                                .set(
                                    mapOf(
                                        "uid" to fbUser.uid,
                                        "createdAt" to System.currentTimeMillis()
                                    )
                                )
                                .await()
                        }
                    }
                }
                runCatching {
                    withTimeout(AUTH_TIMEOUT_MS) {
                        fbUser.updateProfile(
                            UserProfileChangeRequest.Builder().setDisplayName(displayName).build()
                        ).await()
                        fbUser.sendEmailVerification().await()
                    }
                }
                val now = System.currentTimeMillis()
                val entity = UserAccountEntity(
                    uid = fbUser.uid,
                    email = email,
                    passwordHash = "",
                    displayName = displayName,
                    username = username,
                    university = university,
                    bio = "",
                    avatarColorIndex = (displayName.hashCode().and(0x7fffffff)) % AVATAR_COLOR_COUNT,
                    isEmailVerified = fbUser.isEmailVerified,
                    createdAt = now
                )
                userAccountDao.upsert(entity)
                syncProfileToFirestore(entity)
                saveActiveUid(fbUser.uid)
                val profile = entity.toDomain(isCloudBacked = true)
                _currentUser.value = profile
                AuthResult.Success(
                    profile = profile,
                    infoMessage = "Hesabın oluşturuldu! Doğrulama bağlantısı $email adresine gönderildi."
                )
            } catch (e: TimeoutCancellationException) {
                Log.w(TAG, "Cloud register timeout")
                AuthResult.Error(FirebaseErrorMapper.mapAuthErrorCode(null, isRegistration = true, isTimeout = true))
            } catch (e: FirebaseNetworkException) {
                Log.w(TAG, "Cloud register network error: ${e.message}")
                AuthResult.Error(FirebaseErrorMapper.mapAuthErrorCode("ERROR_NETWORK_REQUEST_FAILED", isRegistration = true))
            } catch (e: FirebaseTooManyRequestsException) {
                Log.w(TAG, "Cloud register rate limit: ${e.message}")
                AuthResult.Error(FirebaseErrorMapper.mapAuthErrorCode("ERROR_TOO_MANY_REQUESTS", isRegistration = true))
            } catch (e: Exception) {
                val code = (e as? FirebaseAuthException)?.errorCode
                Log.w(TAG, "Cloud register failed: type=${e.javaClass.simpleName} code=$code msg=${e.message}")
                AuthResult.Error(
                    FirebaseErrorMapper.mapAuthErrorCode(
                        errorCode = code,
                        isRegistration = true,
                        rawMessage = e.message
                    )
                )
            }
        }

        // Yerel cihaz hesabı (Firebase google-services.json eklenene kadar tam işlevli mod)
        val existing = userAccountDao.findByEmail(email)
        if (existing != null) {
            return@withContext AuthResult.Error("Bu e-posta adresiyle zaten bir hesap var. Giriş yapın veya doğrulama kodu isteyin.")
        }
        val uid = "local_${UUID.randomUUID().toString().take(12)}"
        val entity = UserAccountEntity(
            uid = uid,
            email = email,
            passwordHash = AuthValidator.hashPassword(email, password),
            displayName = displayName,
            username = username,
            university = university,
            bio = "",
            avatarColorIndex = (displayName.hashCode().and(0x7fffffff)) % AVATAR_COLOR_COUNT,
            isEmailVerified = true,
            createdAt = System.currentTimeMillis()
        )
        userAccountDao.upsert(entity)
        saveActiveUid(uid)
        val profile = entity.toDomain(isCloudBacked = false)
        _currentUser.value = profile
        AuthResult.Success(
            profile = profile,
            infoMessage = "Hoş geldin $displayName! Profilin oluşturuldu."
        )
    }

    suspend fun signInWithEmailPassword(
        emailRaw: String,
        password: String
    ): AuthResult = withContext(Dispatchers.IO) {
        if (!AppIntegrityGuard.isAuthenticInstall(appContext)) {
            return@withContext AuthResult.Error("Güvenlik doğrulaması başarısız; yetkisiz sürümde oturum açma engellendi.")
        }
        AuthValidator.validateEmail(emailRaw)?.let { return@withContext AuthResult.Error(it) }
        AuthValidator.validatePassword(password)?.let { return@withContext AuthResult.Error(it) }

        val email = AuthValidator.normalizeEmail(emailRaw)

        val banReason = moderationRepository?.getBanReasonForEmail(email)
        if (banReason != null) {
            return@withContext AuthResult.Error(ModerationPolicy.formatBanMessage(banReason))
        }

        if (isCloudAuthAvailable) {
            return@withContext try {
                val auth = FirebaseAuth.getInstance()
                val res = withTimeout(AUTH_TIMEOUT_MS) {
                    auth.signInWithEmailAndPassword(email, password).await()
                }
                val fbUser = res.user ?: return@withContext AuthResult.Error("Giriş yapılamadı.")
                val profile = loadOrCreateCloudProfile(
                    uid = fbUser.uid,
                    email = email,
                    fallbackName = fbUser.displayName.orEmpty(),
                    isVerified = fbUser.isEmailVerified
                )
                saveActiveUid(fbUser.uid)
                _currentUser.value = profile
                AuthResult.Success(profile, "Tekrar hoş geldin ${profile.displayName}!")
            } catch (e: TimeoutCancellationException) {
                Log.w(TAG, "Cloud signIn timeout")
                AuthResult.Error(FirebaseErrorMapper.mapAuthErrorCode(null, isRegistration = false, isTimeout = true))
            } catch (e: FirebaseNetworkException) {
                Log.w(TAG, "Cloud signIn network error: ${e.message}")
                AuthResult.Error(FirebaseErrorMapper.mapAuthErrorCode("ERROR_NETWORK_REQUEST_FAILED", isRegistration = false))
            } catch (e: FirebaseTooManyRequestsException) {
                Log.w(TAG, "Cloud signIn rate limit: ${e.message}")
                AuthResult.Error(FirebaseErrorMapper.mapAuthErrorCode("ERROR_TOO_MANY_REQUESTS", isRegistration = false))
            } catch (e: Exception) {
                val code = (e as? FirebaseAuthException)?.errorCode
                Log.w(TAG, "Cloud signIn failed: type=${e.javaClass.simpleName} code=$code msg=${e.message}")
                AuthResult.Error(
                    FirebaseErrorMapper.mapAuthErrorCode(
                        errorCode = code,
                        isRegistration = false,
                        rawMessage = e.message
                    )
                )
            }
        }

        val existing = userAccountDao.findByEmail(email)
            ?: return@withContext AuthResult.Error("Bu e-posta ile kayıtlı hesap bulunamadı. Kayıt olabilir veya doğrulama koduyla katılabilirsiniz.")

        if (existing.passwordHash.isBlank()) {
            return@withContext AuthResult.Error("Bu hesap doğrulama koduyla açılmış. Doğrulama kodu sekmesinden giriş yapabilirsiniz.")
        }
        if (!AuthValidator.verifyPassword(email, password, existing.passwordHash)) {
            return@withContext AuthResult.Error("Şifre hatalı. Tekrar deneyin.")
        }
        saveActiveUid(existing.uid)
        val profile = existing.toDomain(isCloudBacked = false)
        _currentUser.value = profile
        AuthResult.Success(profile, "Tekrar hoş geldin ${profile.displayName}!")
    }

    /**
     * Şifremi Unuttum: Kullanıcının kayıtlı e-posta kutusuna resmi Firebase şifre sıfırlama bağlantısı yollar.
     */
    suspend fun sendPasswordReset(emailRaw: String): AuthResult = withContext(Dispatchers.IO) {
        if (!AppIntegrityGuard.isAuthenticInstall(appContext)) {
            return@withContext AuthResult.Error("Güvenlik doğrulaması başarısız.")
        }
        AuthValidator.validateEmail(emailRaw)?.let { return@withContext AuthResult.Error(it) }
        val email = AuthValidator.normalizeEmail(emailRaw)
        if (!isCloudAuthAvailable) {
            return@withContext AuthResult.Error("Şifre sıfırlama bağlantısı için internet ve bulut bağlantısı gereklidir.")
        }
        try {
            withTimeout(AUTH_TIMEOUT_MS) {
                FirebaseAuth.getInstance().sendPasswordResetEmail(email).await()
            }
            val current = _currentUser.value ?: UserProfile(
                uid = "",
                email = email,
                displayName = "",
                username = "",
                university = "",
                bio = "",
                avatarColorIndex = 0,
                isEmailVerified = false,
                createdAt = System.currentTimeMillis()
            )
            AuthResult.Success(
                profile = current,
                infoMessage = "Şifre yenileme bağlantısı $email adresine gönderildi. Gelen kutunuzu (ve spam klasörünü) kontrol edin."
            )
        } catch (e: TimeoutCancellationException) {
            AuthResult.Error("Sunucu yanıt vermedi. İnternet bağlantınızı kontrol edip tekrar deneyin.")
        } catch (e: Exception) {
            val code = (e as? FirebaseAuthException)?.errorCode
            AuthResult.Error(FirebaseErrorMapper.mapAuthErrorCode(code, isRegistration = false, rawMessage = e.message))
        }
    }

    /**
     * Çift Doğrulamalı (2FA) Şifre Değiştirme:
     * 1. Faktör: E-posta adresinin doğrulanmış olması (doğrulanmadıysa doğrulama bağlantısı yollar).
     * 2. Faktör: Mevcut şifre ile Firebase `reauthenticate` kanıtı.
     */
    suspend fun changePasswordWithTwoFactor(
        currentPassword: String,
        newPassword: String
    ): AuthResult = withContext(Dispatchers.IO) {
        if (!AppIntegrityGuard.isAuthenticInstall(appContext)) {
            return@withContext AuthResult.Error("Güvenlik doğrulaması başarısız.")
        }
        if (currentPassword.isBlank()) {
            return@withContext AuthResult.Error("Çift doğrulama için mevcut şifrenizi girin.")
        }
        AuthValidator.validatePassword(newPassword)?.let { return@withContext AuthResult.Error(it) }
        if (currentPassword == newPassword) {
            return@withContext AuthResult.Error("Yeni şifre mevcut şifreden farklı olmalıdır.")
        }
        if (!isCloudAuthAvailable) {
            return@withContext AuthResult.Error("Çift doğrulamalı şifre değişikliği için internet bağlantısı gereklidir.")
        }
        val fbUser = FirebaseAuth.getInstance().currentUser
            ?: return@withContext AuthResult.Error("Şifre değiştirmek için önce hesabınıza giriş yapın.")
        val email = fbUser.email?.trim().orEmpty()
        if (email.isBlank()) {
            return@withContext AuthResult.Error("Hesap e-postası bulunamadı.")
        }
        try {
            withTimeout(AUTH_TIMEOUT_MS) { fbUser.reload().await() }
            if (!fbUser.isEmailVerified) {
                runCatching { withTimeout(AUTH_TIMEOUT_MS) { fbUser.sendEmailVerification().await() } }
                return@withContext AuthResult.Error(
                    "Çift doğrulama (1/2): Önce $email adresine gönderilen doğrulama bağlantısına tıklayın, ardından tekrar deneyin."
                )
            }
            val credential = EmailAuthProvider.getCredential(email, currentPassword)
            withTimeout(AUTH_TIMEOUT_MS) {
                fbUser.reauthenticate(credential).await()
                fbUser.updatePassword(newPassword).await()
            }
            val current = _currentUser.value?.copy(isEmailVerified = true)
            if (current != null) _currentUser.value = current
            AuthResult.Success(
                profile = current ?: UserProfile(
                    uid = fbUser.uid,
                    email = email,
                    displayName = fbUser.displayName.orEmpty(),
                    username = AuthValidator.deriveUsername(fbUser.displayName.orEmpty(), email),
                    university = "",
                    bio = "",
                    avatarColorIndex = 0,
                    isEmailVerified = true,
                    createdAt = System.currentTimeMillis()
                ),
                infoMessage = "Çift doğrulama (E-posta + Mevcut Şifre) onaylandı ve şifreniz güvenle güncellendi."
            )
        } catch (e: TimeoutCancellationException) {
            AuthResult.Error("İşlem zaman aşımına uğradı. Lütfen tekrar deneyin.")
        } catch (e: Exception) {
            val code = (e as? FirebaseAuthException)?.errorCode
            AuthResult.Error(
                if (code == "ERROR_WRONG_PASSWORD" || code == "ERROR_INVALID_CREDENTIAL") {
                    "Mevcut şifreniz hatalı. Çift doğrulama başarısız oldu."
                } else {
                    FirebaseErrorMapper.mapAuthErrorCode(code, isRegistration = false, rawMessage = e.message)
                }
            )
        }
    }

    suspend fun requestEmailOtp(emailRaw: String): OtpRequestResult = withContext(Dispatchers.IO) {
        AuthValidator.validateEmail(emailRaw)?.let { return@withContext OtpRequestResult.Error(it) }
        val email = AuthValidator.normalizeEmail(emailRaw)
        val code = AuthValidator.generateSixDigitCode()
        pendingOtp = PendingOtp(
            email = email,
            code = code,
            expiresAtMs = System.currentTimeMillis() + OTP_TTL_MS
        )

        if (isCloudAuthAvailable) {
            val currentFb = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
            if (currentFb != null && currentFb.email.equals(email, ignoreCase = true)) {
                runCatching { currentFb.sendEmailVerification().await() }
            }
        }

        OtpRequestResult.Sent(
            email = email,
            expiresInSeconds = (OTP_TTL_MS / 1000).toInt(),
            localPreviewCode = code,
            message = "6 haneli doğrulama kodu oluşturuldu (yerel test modunda kod aşağıda gösterilir; SMTP/Cloud Function bağlanınca doğrudan e-postaya iletilir)."
        )
    }

    suspend fun verifyEmailOtp(
        emailRaw: String,
        codeInput: String,
        displayNameIfNew: String = ""
    ): AuthResult = withContext(Dispatchers.IO) {
        AuthValidator.validateEmail(emailRaw)?.let { return@withContext AuthResult.Error(it) }
        val email = AuthValidator.normalizeEmail(emailRaw)
        val trimmedCode = codeInput.trim()
        val current = pendingOtp
            ?: return@withContext AuthResult.Error("Önce e-posta adresiniz için doğrulama kodu isteyin.")

        if (current.email != email) {
            return@withContext AuthResult.Error("Kod farklı bir e-posta adresi için üretilmiş. Yeni kod isteyin.")
        }
        if (System.currentTimeMillis() > current.expiresAtMs) {
            pendingOtp = null
            return@withContext AuthResult.Error("Doğrulama kodunun süresi doldu. Lütfen yeni kod isteyin.")
        }
        if (current.code != trimmedCode) {
            return@withContext AuthResult.Error("Doğrulama kodu eşleşmiyor. 6 haneli kodu kontrol edin.")
        }

        pendingOtp = null
        val existing = userAccountDao.findByEmail(email)
        val entity = if (existing != null) {
            existing.copy(isEmailVerified = true).also { userAccountDao.upsert(it) }
        } else {
            val resolvedName = displayNameIfNew.trim()
                .ifBlank { email.substringBefore("@").replaceFirstChar { it.uppercase() } }
            val uid = "local_${UUID.randomUUID().toString().take(12)}"
            UserAccountEntity(
                uid = uid,
                email = email,
                passwordHash = "",
                displayName = resolvedName,
                username = AuthValidator.deriveUsername(resolvedName, email),
                university = "",
                bio = "",
                avatarColorIndex = (resolvedName.hashCode().and(0x7fffffff)) % AVATAR_COLOR_COUNT,
                isEmailVerified = true,
                createdAt = System.currentTimeMillis()
            ).also { userAccountDao.upsert(it) }
        }

        saveActiveUid(entity.uid)
        val profile = entity.toDomain(isCloudBacked = false)
        _currentUser.value = profile
        AuthResult.Success(profile, "E-posta doğrulandı! Hoş geldin ${profile.displayName}.")
    }

    suspend fun updateProfile(
        displayNameRaw: String,
        usernameRaw: String,
        universityRaw: String,
        bioRaw: String,
        avatarColorIndex: Int
    ): AuthResult = withContext(Dispatchers.IO) {
        val current = _currentUser.value
            ?: return@withContext AuthResult.Error("Profili düzenlemek için giriş yapmalısınız.")
        AuthValidator.validateDisplayName(displayNameRaw)?.let { return@withContext AuthResult.Error(it) }

        val existing = userAccountDao.findByUid(current.uid)
        val updated = UserAccountEntity(
            uid = current.uid,
            email = current.email,
            passwordHash = existing?.passwordHash.orEmpty(),
            displayName = displayNameRaw.trim(),
            username = usernameRaw.trim().removePrefix("@").ifBlank {
                AuthValidator.deriveUsername(displayNameRaw, current.email)
            },
            university = universityRaw.trim().take(60),
            bio = bioRaw.trim().take(160),
            avatarColorIndex = avatarColorIndex.coerceIn(0, AVATAR_COLOR_COUNT - 1),
            isEmailVerified = current.isEmailVerified,
            createdAt = current.createdAt
        )
        userAccountDao.upsert(updated)
        if (current.isCloudBacked && isCloudAuthAvailable) {
            runCatching {
                FirebaseAuth.getInstance().currentUser?.updateProfile(
                    UserProfileChangeRequest.Builder().setDisplayName(updated.displayName).build()
                )?.await()
                syncProfileToFirestore(updated)
            }
        }
        val profile = updated.toDomain(isCloudBacked = current.isCloudBacked)
        _currentUser.value = profile
        AuthResult.Success(profile, "Profil bilgilerin güncellendi.")
    }

    fun signOut() {
        if (isCloudAuthAvailable) {
            runCatching { FirebaseAuth.getInstance().signOut() }
        }
        prefs.edit().remove(KEY_ACTIVE_UID).remove(KEY_ACTIVE_UID_HMAC).apply()
        pendingOtp = null
        _currentUser.value = null
    }

    suspend fun deleteCurrentAccount(): AuthResult = withContext(Dispatchers.IO) {
        val current = _currentUser.value
            ?: return@withContext AuthResult.Error("Silinecek aktif bir hesap bulunamadı.")

        if (current.isCloudBacked && isCloudAuthAvailable) {
            try {
                val fbUser = FirebaseAuth.getInstance().currentUser
                runCatching {
                    withTimeout(CLOUD_PROFILE_TIMEOUT_MS) {
                        FirebaseFirestore.getInstance()
                            .collection("users")
                            .document(current.uid)
                            .delete()
                            .await()
                    }
                }
                if (fbUser != null && !fbUser.isAnonymous) {
                    withTimeout(AUTH_TIMEOUT_MS) { fbUser.delete().await() }
                }
            } catch (_: FirebaseAuthRecentLoginRequiredException) {
                return@withContext AuthResult.Error(
                    "Güvenlik gereği önce çıkış yapıp tekrar giriş yaptıktan sonra hesabını silebilirsin."
                )
            } catch (e: TimeoutCancellationException) {
                return@withContext AuthResult.Error(
                    FirebaseErrorMapper.mapAuthErrorCode(null, isRegistration = false, isTimeout = true)
                )
            } catch (e: Exception) {
                val code = (e as? FirebaseAuthException)?.errorCode
                Log.w(TAG, "deleteCurrentAccount failed: code=$code msg=${e.message}")
                return@withContext AuthResult.Error(
                    FirebaseErrorMapper.mapAuthErrorCode(code, isRegistration = false, rawMessage = e.message)
                )
            }
        }

        userAccountDao.deleteByUid(current.uid)
        prefs.edit().remove(KEY_ACTIVE_UID).remove(KEY_ACTIVE_UID_HMAC).apply()
        pendingOtp = null
        _currentUser.value = null
        AuthResult.Success(
            profile = current,
            infoMessage = "Hesabın ve profil verilerin kalıcı olarak silindi."
        )
    }

    private suspend fun loadOrCreateCloudProfile(
        uid: String,
        email: String,
        fallbackName: String,
        isVerified: Boolean
    ): UserProfile {
        val firestore = FirebaseFirestore.getInstance()
        val doc = runCatching {
            withTimeout(CLOUD_PROFILE_TIMEOUT_MS) {
                firestore.collection("users").document(uid).get().await()
            }
        }.getOrNull()
        val displayName = doc?.getString("displayName")?.takeIf { it.isNotBlank() }
            ?: fallbackName.ifBlank { email.substringBefore("@").replaceFirstChar { it.uppercase() } }
        val username = doc?.getString("username")?.takeIf { it.isNotBlank() }
            ?: AuthValidator.deriveUsername(displayName, email)
        val university = doc?.getString("university").orEmpty()
        val bio = doc?.getString("bio").orEmpty()
        val colorIdx = (doc?.getLong("avatarColorIndex") ?: 0L).toInt().coerceIn(0, AVATAR_COLOR_COUNT - 1)
        val createdAt = doc?.getLong("createdAt") ?: System.currentTimeMillis()

        val entity = UserAccountEntity(
            uid = uid,
            email = email,
            passwordHash = "",
            displayName = displayName,
            username = username,
            university = university,
            bio = bio,
            avatarColorIndex = colorIdx,
            isEmailVerified = isVerified,
            createdAt = createdAt
        )
        userAccountDao.upsert(entity)
        return entity.toDomain(isCloudBacked = true)
    }

    private suspend fun syncProfileToFirestore(entity: UserAccountEntity) {
        if (!isCloudAuthAvailable) return
        runCatching {
            val data = mapOf(
                "email" to entity.email,
                "displayName" to entity.displayName,
                "username" to entity.username,
                "university" to entity.university,
                "bio" to entity.bio,
                "avatarColorIndex" to entity.avatarColorIndex,
                "createdAt" to entity.createdAt
            )
            withTimeout(CLOUD_PROFILE_TIMEOUT_MS) {
                FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(entity.uid)
                    .set(data)
                    .await()
            }
        }
    }

    private fun saveActiveUid(uid: String) {
        val certs = AppIntegrityGuard.getRuntimeVaultCerts(appContext)
        val hmac = RuntimeSecretVault.computePreferenceHmac(uid, appContext.packageName, certs)
        prefs.edit()
            .putString(KEY_ACTIVE_UID, uid)
            .putString(KEY_ACTIVE_UID_HMAC, hmac)
            .apply()
    }

    private fun readVerifiedActiveUid(): String? {
        val uid = prefs.getString(KEY_ACTIVE_UID, null)?.takeIf { it.isNotBlank() } ?: return null
        val storedHmac = prefs.getString(KEY_ACTIVE_UID_HMAC, null)
        val certs = AppIntegrityGuard.getRuntimeVaultCerts(appContext)
        if (storedHmac.isNullOrBlank()) {
            // Eski sürümden geçiş: tek seferlik mühürle
            saveActiveUid(uid)
            return uid
        }
        val ok = RuntimeSecretVault.verifyPreferenceHmac(uid, storedHmac, appContext.packageName, certs)
        if (!ok) {
            prefs.edit().remove(KEY_ACTIVE_UID).remove(KEY_ACTIVE_UID_HMAC).apply()
            return null
        }
        return uid
    }

    companion object {
        private const val TAG = "AuthRepo"
        private const val COLLECTION_USERNAMES = "usernames"
        private const val PREFS_NAME = "bugunde_doyduk_auth"
        private const val KEY_ACTIVE_UID_HMAC = "active_uid_hmac"
        private const val KEY_ACTIVE_UID = "active_uid"
        private const val OTP_TTL_MS = 5 * 60 * 1000L
        private const val AUTH_TIMEOUT_MS = 15_000L
        private const val CLOUD_PROFILE_TIMEOUT_MS = 8_000L
        const val AVATAR_COLOR_COUNT = 6
    }
}
