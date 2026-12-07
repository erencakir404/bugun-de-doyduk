package com.erencakir.bugundedoyduk.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.erencakir.bugundedoyduk.data.auth.AuthRepository
import com.erencakir.bugundedoyduk.data.auth.AuthResult
import com.erencakir.bugundedoyduk.data.auth.OtpRequestResult
import com.erencakir.bugundedoyduk.data.model.UserProfile
import com.erencakir.bugundedoyduk.data.price.PriceAutoSyncState
import com.erencakir.bugundedoyduk.data.price.PriceSyncResult
import com.erencakir.bugundedoyduk.data.repository.CommentRepository
import com.erencakir.bugundedoyduk.data.repository.RecipeRepository
import com.erencakir.bugundedoyduk.data.repository.ShoppingListRepository
import com.erencakir.bugundedoyduk.ui.theme.ThemeMode
import com.erencakir.bugundedoyduk.ui.theme.ThemePreferenceManager
import com.erencakir.bugundedoyduk.data.voice.Ai33VoiceClient
import com.erencakir.bugundedoyduk.data.voice.Ai33VoicesResult
import com.erencakir.bugundedoyduk.data.voice.RemoteVoiceItem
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
    private val shoppingListRepository: ShoppingListRepository
) : ViewModel() {

    val currentUser: StateFlow<UserProfile?> = authRepository.currentUser
    val voiceSettings: StateFlow<VoiceSettings> = ai33VoiceClient.settings
    val priceSyncState: StateFlow<PriceAutoSyncState> = recipeRepository.priceSyncState
    val themeMode: StateFlow<ThemeMode> = themePreferenceManager.themeMode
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

    private val _voiceBusy = MutableStateFlow(false)
    val voiceBusy: StateFlow<Boolean> = _voiceBusy.asStateFlow()

    private val _remoteVoices = MutableStateFlow<List<RemoteVoiceItem>>(emptyList())
    val remoteVoices: StateFlow<List<RemoteVoiceItem>> = _remoteVoices.asStateFlow()

    private val _ai33Credits = MutableStateFlow<Int?>(null)
    val ai33Credits: StateFlow<Int?> = _ai33Credits.asStateFlow()

    val curatedFishVoices: List<RemoteVoiceItem> = Ai33VoiceClient.CURATED_FISH_VOICES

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
                        _priceSyncMessage.value = "${res.updatedCount} ürünün 7 süpermarket (marka + fiyat) listesi güncellendi."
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
        _voiceFeedback.value = "Sesli rehber hızı kaydedildi."
    }

    fun saveVoiceSettings(updated: VoiceSettings) {
        ai33VoiceClient.saveSettings(updated)
        _voiceFeedback.value = if (updated.useAi33 && updated.isAi33Configured) {
            "AI33 Fish sesi kaydedildi: ${updated.voiceName}"
        } else {
            "Ses ayarları kaydedildi (Cihaz Türkçe TTS)."
        }
    }

    fun selectFishVoice(voice: RemoteVoiceItem) {
        val current = ai33VoiceClient.settings.value
        ai33VoiceClient.saveSettings(
            current.copy(
                voiceId = voice.voiceId,
                voiceName = voice.name,
                useAi33 = true
            )
        )
        _voiceFeedback.value = "Seçildi: ${voice.name} (AI33 Fish Audio)"
    }

    fun refreshAi33Credits(
        baseUrl: String = ai33VoiceClient.settings.value.baseUrl,
        apiKey: String = ai33VoiceClient.settings.value.apiKey
    ) {
        viewModelScope.launch {
            _ai33Credits.value = ai33VoiceClient.fetchCredits(baseUrl, apiKey)
        }
    }

    fun fetchFishVoices(
        searchQuery: String,
        baseUrl: String = ai33VoiceClient.settings.value.baseUrl,
        apiKey: String = ai33VoiceClient.settings.value.apiKey
    ) {
        if (!_voiceBusy.compareAndSet(false, true)) return
        _voiceFeedback.value = "AI33 Fish Audio sesleri yükleniyor…"
        viewModelScope.launch {
            try {
                when (val res = ai33VoiceClient.fetchVoices(
                    baseUrlOverride = baseUrl,
                    apiKeyOverride = apiKey,
                    provider = "fishaudio",
                    searchQuery = searchQuery
                )) {
                    is Ai33VoicesResult.Success -> {
                        _remoteVoices.value = res.voices
                        _voiceFeedback.value = "${res.voices.size} AI33 Fish sesi bulundu. Dokunarak seçebilirsin."
                    }
                    is Ai33VoicesResult.Error -> {
                        _voiceFeedback.value = res.message
                    }
                }
            } finally {
                _voiceBusy.value = false
            }
        }
    }

    fun testGuideVoice(settingsToTest: VoiceSettings) {
        ai33VoiceClient.saveSettings(settingsToTest)
        val demoText = "Merhaba. Bugün de Doyduk mutfağına hoş geldin. İki yüz gram yoğurt, bir adet muz ve bir tutam tarçın ile tarifimizi adım adım birlikte hazırlayacağız."
        voiceGuideManager.speak(
            text = demoText,
            forceAi33 = settingsToTest.useAi33 && settingsToTest.isAi33Configured,
            speedOverride = settingsToTest.ai33Speed
        )
        _voiceFeedback.value = if (settingsToTest.useAi33 && settingsToTest.isAi33Configured) {
            "AI33 (${settingsToTest.voiceName}) test ediliyor…"
        } else {
            "Cihaz Türkçe rehber sesi test ediliyor…"
        }
    }

    fun clearVoiceCache() {
        ai33VoiceClient.clearAudioCache()
        _voiceFeedback.value = "Ses önbelleği temizlendi."
    }

    fun stopVoicePlayback() {
        voiceGuideManager.stop()
    }

    companion object {
        fun factory(
            authRepository: AuthRepository,
            recipeRepository: RecipeRepository,
            commentRepository: CommentRepository,
            ai33VoiceClient: Ai33VoiceClient,
            voiceGuideManager: VoiceGuideManager,
            themePreferenceManager: ThemePreferenceManager,
            shoppingListRepository: ShoppingListRepository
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
                    shoppingListRepository = shoppingListRepository
                ) as T
        }
    }
}
