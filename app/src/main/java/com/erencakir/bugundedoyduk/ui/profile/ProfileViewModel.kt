package com.erencakir.bugundedoyduk.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.erencakir.bugundedoyduk.data.auth.AuthRepository
import com.erencakir.bugundedoyduk.data.auth.AuthResult
import com.erencakir.bugundedoyduk.data.auth.OtpRequestResult
import com.erencakir.bugundedoyduk.data.local.MonthlySavingsScorecard
import com.erencakir.bugundedoyduk.data.local.SavingsScorecardStore
import com.erencakir.bugundedoyduk.data.model.UserProfile
import com.erencakir.bugundedoyduk.data.price.PriceAutoSyncState
import com.erencakir.bugundedoyduk.data.price.PriceSyncResult
import com.erencakir.bugundedoyduk.data.repository.BannedEmailEntry
import com.erencakir.bugundedoyduk.data.repository.CommentRepository
import com.erencakir.bugundedoyduk.data.repository.ContentReport
import com.erencakir.bugundedoyduk.data.repository.ModerationRepository
import com.erencakir.bugundedoyduk.data.repository.ModerationResult
import com.erencakir.bugundedoyduk.data.repository.RecipeRepository
import com.erencakir.bugundedoyduk.data.repository.SecurityAlertEntry
import com.erencakir.bugundedoyduk.data.repository.ShoppingListRepository
import com.erencakir.bugundedoyduk.data.repository.UserWarning
import com.erencakir.bugundedoyduk.domain.ModerationPolicy
import com.erencakir.bugundedoyduk.domain.UserUsageMode
import com.erencakir.bugundedoyduk.ui.theme.ThemeMode
import com.erencakir.bugundedoyduk.ui.theme.ThemePreferenceManager
import com.erencakir.bugundedoyduk.data.voice.Ai33VoiceClient
import com.erencakir.bugundedoyduk.data.voice.VoiceGuideManager
import com.erencakir.bugundedoyduk.data.voice.VoiceSettings
import com.erencakir.bugundedoyduk.domain.RecipeWithCost
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val recipeRepository: RecipeRepository,
    private val commentRepository: CommentRepository,
    private val ai33VoiceClient: Ai33VoiceClient,
    private val voiceGuideManager: VoiceGuideManager,
    private val themePreferenceManager: ThemePreferenceManager,
    private val shoppingListRepository: ShoppingListRepository,
    private val moderationRepository: ModerationRepository,
    private val savingsScorecardStore: SavingsScorecardStore
) : ViewModel() {

    val currentUser: StateFlow<UserProfile?> = authRepository.currentUser
    val voiceSettings: StateFlow<VoiceSettings> = ai33VoiceClient.settings
    val priceSyncState: StateFlow<PriceAutoSyncState> = recipeRepository.priceSyncState
    val themeMode: StateFlow<ThemeMode> = themePreferenceManager.themeMode
    val selectedCity: StateFlow<String> = themePreferenceManager.selectedCity
    val usageMode: StateFlow<UserUsageMode> = themePreferenceManager.usageMode
    val savingsScorecard: StateFlow<MonthlySavingsScorecard> = savingsScorecardStore.scorecard
    val adminReportScreenshotsAllowed: StateFlow<Boolean> = themePreferenceManager.adminReportScreenshotsAllowed
    val shoppingCount: StateFlow<Int> = shoppingListRepository.observeUncheckedCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    val isCloudAuthAvailable: Boolean get() = authRepository.isCloudAuthAvailable
    val isVoiceSpeaking: StateFlow<Boolean> = voiceGuideManager.isSpeaking
    val isVoiceLoading: StateFlow<Boolean> = voiceGuideManager.isLoadingAudio

    val favoriteCount: StateFlow<Int> = recipeRepository.observeFavoriteCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val myRecipes: StateFlow<List<RecipeWithCost>> = currentUser
        .flatMapLatest { user ->
            if (user == null) flowOf(emptyList()) else recipeRepository.observeRecipesByAuthor(user.uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val myCommentCount: StateFlow<Int> = currentUser
        .flatMapLatest { user ->
            if (user == null) flowOf(0) else commentRepository.observeCommentCountByUser(user.uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _authBusy = MutableStateFlow(false)
    val authBusy: StateFlow<Boolean> = _authBusy.asStateFlow()

    private val _authMessage = MutableStateFlow<String?>(null)
    val authMessage: StateFlow<String?> = _authMessage.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _otpPreviewCode = MutableStateFlow<String?>(null)
    val otpPreviewCode: StateFlow<String?> = _otpPreviewCode.asStateFlow()

    private val _otpSentEmail = MutableStateFlow<String?>(null)
    val otpSentEmail: StateFlow<String?> = _otpSentEmail.asStateFlow()

    private val _isSyncingPrices = MutableStateFlow(false)
    val isSyncingPrices: StateFlow<Boolean> = _isSyncingPrices.asStateFlow()

    private val _priceSyncMessage = MutableStateFlow<String?>(null)
    val priceSyncMessage: StateFlow<String?> = _priceSyncMessage.asStateFlow()

    private val _voiceFeedback = MutableStateFlow<String?>(null)
    val voiceFeedback: StateFlow<String?> = _voiceFeedback.asStateFlow()

    private val _userWarning = MutableStateFlow<UserWarning?>(null)
    val userWarning: StateFlow<UserWarning?> = _userWarning.asStateFlow()

    private val _openReports = MutableStateFlow<List<ContentReport>>(emptyList())
    val openReports: StateFlow<List<ContentReport>> = _openReports.asStateFlow()

    private val _bannedEmails = MutableStateFlow<List<BannedEmailEntry>>(emptyList())
    val bannedEmails: StateFlow<List<BannedEmailEntry>> = _bannedEmails.asStateFlow()

    private val _securityAlerts = MutableStateFlow<List<SecurityAlertEntry>>(emptyList())
    val securityAlerts: StateFlow<List<SecurityAlertEntry>> = _securityAlerts.asStateFlow()

    private val _pendingBanAppeals = MutableStateFlow<List<com.erencakir.bugundedoyduk.data.repository.BanAppealEntry>>(emptyList())
    val pendingBanAppeals: StateFlow<List<com.erencakir.bugundedoyduk.data.repository.BanAppealEntry>> = _pendingBanAppeals.asStateFlow()

    private val _moderationBusy = MutableStateFlow(false)
    val moderationBusy: StateFlow<Boolean> = _moderationBusy.asStateFlow()

    private val _moderationFeedback = MutableStateFlow<String?>(null)
    val moderationFeedback: StateFlow<String?> = _moderationFeedback.asStateFlow()

    val blockedAuthorCount: StateFlow<Set<String>> = moderationRepository.blockedAuthorUids

    init {
        viewModelScope.launch {
            currentUser.collect { user ->
                if (user == null) {
                    _userWarning.value = null
                    _openReports.value = emptyList()
                    _bannedEmails.value = emptyList()
                    _securityAlerts.value = emptyList()
                    _pendingBanAppeals.value = emptyList()
                } else {
                    _userWarning.value = moderationRepository.fetchUserWarning(user.uid)
                    if (ModerationPolicy.isVerifiedAdmin(user)) {
                        refreshModerationPanel()
                    }
                }
            }
        }
    }

    fun sendPasswordReset(email: String) {
        if (!_authBusy.compareAndSet(false, true)) return
        clearAuthFeedback()
        viewModelScope.launch {
            try {
                when (val res = authRepository.sendPasswordReset(email)) {
                    is AuthResult.Success -> _authMessage.value = res.infoMessage
                    is AuthResult.Error -> _authError.value = res.message
                }
            } finally {
                _authBusy.value = false
            }
        }
    }

    fun changePasswordWithTwoFactor(currentPassword: String, newPassword: String) {
        if (!_authBusy.compareAndSet(false, true)) return
        clearAuthFeedback()
        viewModelScope.launch {
            try {
                when (val res = authRepository.changePasswordWithTwoFactor(currentPassword, newPassword)) {
                    is AuthResult.Success -> _authMessage.value = res.infoMessage
                    is AuthResult.Error -> _authError.value = res.message
                }
            } finally {
                _authBusy.value = false
            }
        }
    }

    fun deleteMyAccount() {
        if (!_authBusy.compareAndSet(false, true)) return
        clearAuthFeedback()
        viewModelScope.launch {
            try {
                when (val res = authRepository.deleteCurrentAccount()) {
                    is AuthResult.Success -> _authMessage.value = res.infoMessage
                    is AuthResult.Error -> _authError.value = res.message
                }
            } finally {
                _authBusy.value = false
            }
        }
    }

    fun clearLocalBlocks() {
        moderationRepository.clearLocalBlocks()
        _moderationFeedback.value = "Gizlenen içerikler ve yerel engeller temizlendi."
    }

    fun refreshModerationPanel() {
        if (!ModerationPolicy.isVerifiedAdmin(currentUser.value)) return
        if (!_moderationBusy.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                _openReports.value = moderationRepository.fetchOpenReports()
                _bannedEmails.value = moderationRepository.fetchBannedEmails()
                _securityAlerts.value = moderationRepository.fetchSecurityAlerts()
                _pendingBanAppeals.value = moderationRepository.fetchPendingBanAppeals()
            } finally {
                _moderationBusy.value = false
            }
        }
    }

    fun submitBanAppeal(email: String, apologyMessage: String) {
        if (!_authBusy.compareAndSet(false, true)) return
        clearAuthFeedback()
        viewModelScope.launch {
            try {
                when (val res = moderationRepository.submitBanAppeal(email, apologyMessage)) {
                    is ModerationResult.Success -> _authMessage.value = res.message
                    is ModerationResult.Error -> _authError.value = res.message
                }
            } finally {
                _authBusy.value = false
            }
        }
    }

    fun adminApproveBanAppeal(email: String) {
        if (!ModerationPolicy.isVerifiedAdmin(currentUser.value)) return
        if (!_moderationBusy.compareAndSet(false, true)) return
        _moderationFeedback.value = null
        viewModelScope.launch {
            try {
                when (val res = moderationRepository.adminApproveBanAppeal(email)) {
                    is ModerationResult.Success -> _moderationFeedback.value = res.message
                    is ModerationResult.Error -> _moderationFeedback.value = res.message
                }
                _pendingBanAppeals.value = moderationRepository.fetchPendingBanAppeals()
                _bannedEmails.value = moderationRepository.fetchBannedEmails()
            } finally {
                _moderationBusy.value = false
            }
        }
    }

    fun adminRejectBanAppeal(email: String) {
        if (!ModerationPolicy.isVerifiedAdmin(currentUser.value)) return
        if (!_moderationBusy.compareAndSet(false, true)) return
        _moderationFeedback.value = null
        viewModelScope.launch {
            try {
                when (val res = moderationRepository.adminRejectBanAppeal(email)) {
                    is ModerationResult.Success -> _moderationFeedback.value = res.message
                    is ModerationResult.Error -> _moderationFeedback.value = res.message
                }
                _pendingBanAppeals.value = moderationRepository.fetchPendingBanAppeals()
            } finally {
                _moderationBusy.value = false
            }
        }
    }

    fun adminDeleteSecurityAlert(alertId: String) {
        if (!ModerationPolicy.isVerifiedAdmin(currentUser.value)) return
        if (!_moderationBusy.compareAndSet(false, true)) return
        _moderationFeedback.value = null
        viewModelScope.launch {
            try {
                when (val res = moderationRepository.deleteSecurityAlert(alertId)) {
                    is ModerationResult.Success -> _moderationFeedback.value = res.message
                    is ModerationResult.Error -> _moderationFeedback.value = res.message
                }
                _securityAlerts.value = moderationRepository.fetchSecurityAlerts()
            } finally {
                _moderationBusy.value = false
            }
        }
    }

    fun adminWarnUser(report: ContentReport) {
        if (!ModerationPolicy.isVerifiedAdmin(currentUser.value)) return
        if (!_moderationBusy.compareAndSet(false, true)) return
        _moderationFeedback.value = null
        viewModelScope.launch {
            try {
                when (val res = moderationRepository.warnUser(report.targetAuthorUid, report.reason, report.id)) {
                    is ModerationResult.Success -> _moderationFeedback.value = res.message
                    is ModerationResult.Error -> _moderationFeedback.value = res.message
                }
                _openReports.value = moderationRepository.fetchOpenReports()
                _bannedEmails.value = moderationRepository.fetchBannedEmails()
            } finally {
                _moderationBusy.value = false
            }
        }
    }

    fun adminDeleteReportedContent(report: ContentReport) {
        if (!ModerationPolicy.isVerifiedAdmin(currentUser.value)) return
        if (!_moderationBusy.compareAndSet(false, true)) return
        _moderationFeedback.value = null
        viewModelScope.launch {
            try {
                when (val res = moderationRepository.deleteReportedContent(report.targetType, report.targetId, report.id)) {
                    is ModerationResult.Success -> _moderationFeedback.value = res.message
                    is ModerationResult.Error -> _moderationFeedback.value = res.message
                }
                _openReports.value = moderationRepository.fetchOpenReports()
            } finally {
                _moderationBusy.value = false
            }
        }
    }

    fun adminBanReportedAuthor(report: ContentReport) {
        if (!ModerationPolicy.isVerifiedAdmin(currentUser.value)) return
        if (!_moderationBusy.compareAndSet(false, true)) return
        _moderationFeedback.value = null
        viewModelScope.launch {
            try {
                when (val res = moderationRepository.banUserByUidAndDelete(report.targetAuthorUid, report.reason, report.id)) {
                    is ModerationResult.Success -> _moderationFeedback.value = res.message
                    is ModerationResult.Error -> _moderationFeedback.value = res.message
                }
                _openReports.value = moderationRepository.fetchOpenReports()
                _bannedEmails.value = moderationRepository.fetchBannedEmails()
            } finally {
                _moderationBusy.value = false
            }
        }
    }

    fun adminDismissReport(reportId: String) {
        if (!ModerationPolicy.isVerifiedAdmin(currentUser.value)) return
        if (!_moderationBusy.compareAndSet(false, true)) return
        _moderationFeedback.value = null
        viewModelScope.launch {
            try {
                when (val res = moderationRepository.dismissReport(reportId)) {
                    is ModerationResult.Success -> _moderationFeedback.value = res.message
                    is ModerationResult.Error -> _moderationFeedback.value = res.message
                }
                _openReports.value = moderationRepository.fetchOpenReports()
            } finally {
                _moderationBusy.value = false
            }
        }
    }

    fun adminBanEmailDirectly(email: String, reason: String) {
        if (!ModerationPolicy.isVerifiedAdmin(currentUser.value)) return
        if (!_moderationBusy.compareAndSet(false, true)) return
        _moderationFeedback.value = null
        viewModelScope.launch {
            try {
                when (val res = moderationRepository.banEmailDirectly(email, reason)) {
                    is ModerationResult.Success -> _moderationFeedback.value = res.message
                    is ModerationResult.Error -> _moderationFeedback.value = res.message
                }
                _bannedEmails.value = moderationRepository.fetchBannedEmails()
            } finally {
                _moderationBusy.value = false
            }
        }
    }

    fun adminUnbanEmail(email: String) {
        if (!ModerationPolicy.isVerifiedAdmin(currentUser.value)) return
        if (!_moderationBusy.compareAndSet(false, true)) return
        _moderationFeedback.value = null
        viewModelScope.launch {
            try {
                when (val res = moderationRepository.unbanEmail(email)) {
                    is ModerationResult.Success -> _moderationFeedback.value = res.message
                    is ModerationResult.Error -> _moderationFeedback.value = res.message
                }
                _bannedEmails.value = moderationRepository.fetchBannedEmails()
            } finally {
                _moderationBusy.value = false
            }
        }
    }

    fun clearAuthFeedback() {
        _authError.value = null
        _authMessage.value = null
    }

    fun register(email: String, password: String, displayName: String, university: String) {
        if (!_authBusy.compareAndSet(false, true)) return
        clearAuthFeedback()
        viewModelScope.launch {
            try {
                when (val res = authRepository.registerWithEmailPassword(email, password, displayName, university)) {
                    is AuthResult.Success -> _authMessage.value = res.infoMessage
                    is AuthResult.Error -> _authError.value = res.message
                }
            } finally {
                _authBusy.value = false
            }
        }
    }

    fun signIn(email: String, password: String) {
        if (!_authBusy.compareAndSet(false, true)) return
        clearAuthFeedback()
        viewModelScope.launch {
            try {
                when (val res = authRepository.signInWithEmailPassword(email, password)) {
                    is AuthResult.Success -> _authMessage.value = res.infoMessage
                    is AuthResult.Error -> _authError.value = res.message
                }
            } finally {
                _authBusy.value = false
            }
        }
    }

    fun requestOtp(email: String) {
        if (!_authBusy.compareAndSet(false, true)) return
        clearAuthFeedback()
        viewModelScope.launch {
            try {
                when (val res = authRepository.requestEmailOtp(email)) {
                    is OtpRequestResult.Sent -> {
                        _otpSentEmail.value = res.email
                        _otpPreviewCode.value = res.localPreviewCode
                        _authMessage.value = res.message
                    }
                    is OtpRequestResult.Error -> {
                        _authError.value = res.message
                    }
                }
            } finally {
                _authBusy.value = false
            }
        }
    }

    fun verifyOtp(email: String, code: String, displayNameIfNew: String) {
        if (!_authBusy.compareAndSet(false, true)) return
        clearAuthFeedback()
        viewModelScope.launch {
            try {
                when (val res = authRepository.verifyEmailOtp(email, code, displayNameIfNew)) {
                    is AuthResult.Success -> {
                        _otpPreviewCode.value = null
                        _otpSentEmail.value = null
                        _authMessage.value = res.infoMessage
                    }
                    is AuthResult.Error -> _authError.value = res.message
                }
            } finally {
                _authBusy.value = false
            }
        }
    }

    fun updateProfile(
        displayName: String,
        username: String,
        university: String,
        bio: String,
        avatarColorIndex: Int
    ) {
        if (!_authBusy.compareAndSet(false, true)) return
        clearAuthFeedback()
        viewModelScope.launch {
            try {
                when (val res = authRepository.updateProfile(displayName, username, university, bio, avatarColorIndex)) {
                    is AuthResult.Success -> _authMessage.value = res.infoMessage
                    is AuthResult.Error -> _authError.value = res.message
                }
            } finally {
                _authBusy.value = false
            }
        }
    }

    fun signOut() {
        authRepository.signOut()
        _otpPreviewCode.value = null
        _otpSentEmail.value = null
        _authMessage.value = "Oturum kapatıldı."
    }

    fun setThemeMode(mode: ThemeMode) {
        themePreferenceManager.setThemeMode(mode)
    }

    fun setSelectedCity(city: String) {
        themePreferenceManager.setSelectedCity(city)
    }

    fun setAdminReportScreenshotsAllowed(allowed: Boolean) {
        if (!ModerationPolicy.isVerifiedAdmin(currentUser.value)) return
        viewModelScope.launch {
            val res = themePreferenceManager.updateGlobalPublicScreenshots(allowed)
            _moderationFeedback.value = if (res.isSuccess) {
                if (allowed) {
                    "Tüm kullanıcılar için ekran görüntüsü ve video kaydı AÇILDI (canlı)."
                } else {
                    "Diğer tüm kullanıcılar için ekran görüntüsü ve video KİLİTLENDİ — sadece sana özel açık!"
                }
            } else {
                "Bulut ayarı güncellenemedi: ${res.exceptionOrNull()?.localizedMessage ?: "Bağlantı hatası"}"
            }
        }
    }

    fun setAutoPriceSync(enabled: Boolean) {
        recipeRepository.setAutoPriceSyncEnabled(enabled)
    }

    fun refreshPrices() {
        if (!_isSyncingPrices.compareAndSet(false, true)) return
        _priceSyncMessage.value = null
        viewModelScope.launch {
            try {
                when (val res = recipeRepository.refreshMarketPrices()) {
                    is PriceSyncResult.Success ->
                        _priceSyncMessage.value = "${res.updatedCount} ürünün 12 süpermarket (marka + fiyat) listesi güncellendi."
                    is PriceSyncResult.Error ->
                        _priceSyncMessage.value = res.message
                }
            } finally {
                _isSyncingPrices.value = false
            }
        }
    }

    fun saveVoiceSpeed(speed: Float) {
        val current = ai33VoiceClient.settings.value
        ai33VoiceClient.saveSettings(
            current.copy(ai33Speed = speed, ttsRate = speed)
        )
        _voiceFeedback.value = "Ses ayarı kaydedildi."
    }

    fun testGuideVoice(speed: Float) {
        val current = ai33VoiceClient.settings.value
        val updated = current.copy(ai33Speed = speed, ttsRate = speed)
        ai33VoiceClient.saveSettings(updated)
        val demoText = "Merhaba. Bugün de Doyduk mutfağına hoş geldin. İki yüz gram yoğurt, bir adet muz ve bir tutam tarçın ile tarifimizi adım adım birlikte hazırlayacağız."
        voiceGuideManager.speak(demoText, speedOverride = speed)
        _voiceFeedback.value = "Ses test ediliyor…"
    }

    fun clearVoiceCache() {
        ai33VoiceClient.clearAudioCache()
        _voiceFeedback.value = "Ses önbelleği temizlendi."
    }

    fun stopVoicePlayback() {
        voiceGuideManager.stop()
    }

    fun setUsageMode(mode: UserUsageMode) {
        themePreferenceManager.setUsageMode(mode)
    }

    fun setMonthlyBudget(budgetTl: Double) {
        savingsScorecardStore.setMonthlyBudget(budgetTl)
    }

    companion object {
        fun factory(
            authRepository: AuthRepository,
            recipeRepository: RecipeRepository,
            commentRepository: CommentRepository,
            ai33VoiceClient: Ai33VoiceClient,
            voiceGuideManager: VoiceGuideManager,
            themePreferenceManager: ThemePreferenceManager,
            shoppingListRepository: ShoppingListRepository,
            moderationRepository: ModerationRepository,
            savingsScorecardStore: SavingsScorecardStore
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ProfileViewModel(
                    authRepository = authRepository,
                    recipeRepository = recipeRepository,
                    commentRepository = commentRepository,
                    ai33VoiceClient = ai33VoiceClient,
                    voiceGuideManager = voiceGuideManager,
                    themePreferenceManager = themePreferenceManager,
                    shoppingListRepository = shoppingListRepository,
                    moderationRepository = moderationRepository,
                    savingsScorecardStore = savingsScorecardStore
                ) as T
        }
    }
}
