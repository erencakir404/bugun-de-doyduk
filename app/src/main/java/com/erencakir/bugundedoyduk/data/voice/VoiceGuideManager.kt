package com.erencakir.bugundedoyduk.data.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.PowerManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.erencakir.bugundedoyduk.domain.RecipeNarrator
import com.erencakir.bugundedoyduk.domain.TtsVoiceCandidate
import com.erencakir.bugundedoyduk.domain.TurkishText
import com.erencakir.bugundedoyduk.domain.TurkishVoiceRanker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

class VoiceGuideManager(
    context: Context,
    private val ai33Client: Ai33VoiceClient
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val audioManager by lazy {
        appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    // USAGE_MEDIA + ALLOW_CAPTURE_BY_ALL: Android Studio Running Devices (USB sunum/projeksiyon) üzerinden
    // sesli asistan ve adım adım sesli rehber konuşmalarının bilgisayar hoparlörüne eksiksiz aktarılmasını sağlar.
    private val speechAudioAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                setAllowedCapturePolicy(AudioAttributes.ALLOW_CAPTURE_BY_ALL)
            }
        }
        .build()
    private var activeAudioFocusRequest: AudioFocusRequest? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingSpeakText: String? = null
    private var pendingSpeakRate: Float? = null
    private var pendingOnComplete: (() -> Unit)? = null
    private var lastSpokenText: String? = null
    private var mediaPlayer: MediaPlayer? = null
    private var activeJob: Job? = null
    private var progressJob: Job? = null
    private var ai33CreditsExhaustedInSession = false
    private var selectedMalePitch = 1.00f

    init {
        // İlk sesli komutta gecikme yaşanmaması için Google TTS motorunu arka planda önceden ısıt
        ensureTtsInitialized()
    }

    private fun requestSpeechFocus() {
        val am = audioManager ?: return
        runCatching {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(speechAudioAttributes)
                .setOnAudioFocusChangeListener { }
                .build()
            activeAudioFocusRequest = req
            am.requestAudioFocus(req)
        }
    }

    private fun abandonSpeechFocus() {
        val req = activeAudioFocusRequest ?: return
        activeAudioFocusRequest = null
        runCatching { audioManager?.abandonAudioFocusRequest(req) }
    }

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private val _isLoadingAudio = MutableStateFlow(false)
    val isLoadingAudio: StateFlow<Boolean> = _isLoadingAudio.asStateFlow()

    private val _positionMs = MutableStateFlow(0)
    val positionMs: StateFlow<Int> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0)
    val durationMs: StateFlow<Int> = _durationMs.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private fun ensureTtsInitialized() {
        if (tts != null) return
        val initListener = TextToSpeech.OnInitListener { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                tts?.setAudioAttributes(speechAudioAttributes)
                tts?.language = TurkishText.LOCALE
                applyBestTurkishMaleVoice()
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                        _isPaused.value = false
                    }

                    override fun onDone(utteranceId: String?) {
                        _isSpeaking.value = false
                        _isPaused.value = false
                        abandonSpeechFocus()
                        val cb = pendingOnComplete
                        pendingOnComplete = null
                        if (cb != null) {
                            scope.launch { cb() }
                        }
                    }

                    @Deprecated("Deprecated in Android API")
                    override fun onError(utteranceId: String?) {
                        _isSpeaking.value = false
                        _isPaused.value = false
                        abandonSpeechFocus()
                    }
                })
                val queued = pendingSpeakText
                val queuedRate = pendingSpeakRate
                if (queued != null) {
                    pendingSpeakText = null
                    pendingSpeakRate = null
                    speakWithDeviceTts(queued, pendingOnComplete, queuedRate)
                }
            } else {
                _statusMessage.value = "Cihaz Türkçe ses motoru başlatılamadı."
            }
        }
        val hasGoogleTts = runCatching {
            appContext.packageManager.getPackageInfo("com.google.android.tts", 0)
            true
        }.getOrDefault(false)
        tts = if (hasGoogleTts) {
            TextToSpeech(appContext, initListener, "com.google.android.tts")
        } else {
            TextToSpeech(appContext, initListener)
        }
    }

    fun speak(
        text: String,
        forceAi33: Boolean = false,
        speedOverride: Float? = null,
        onComplete: (() -> Unit)? = null
    ) {
        stop()
        val fluentText = RecipeNarrator.prepareForNaturalTurkishSpeech(text)
        lastSpokenText = fluentText
        val baseSettings = ai33Client.settings.value
        val settings = if (speedOverride != null) {
            baseSettings.copy(ai33Speed = speedOverride.coerceIn(0.5f, 1.5f), ttsRate = speedOverride.coerceIn(0.6f, 1.5f))
        } else {
            baseSettings
        }
        val shouldUseAi33 = (forceAi33 || settings.useAi33) &&
            settings.isAi33Configured &&
            !ai33CreditsExhaustedInSession

        if (shouldUseAi33) {
            activeJob = scope.launch {
                _isLoadingAudio.value = true
                _statusMessage.value = "Ses hazırlanıyor…"
                when (val result = ai33Client.synthesizeSpeech(fluentText, settings)) {
                    is Ai33AudioResult.Success -> {
                        _isLoadingAudio.value = false
                        _statusMessage.value = if (result.fromCache) {
                            "Ses hazır"
                        } else {
                            "Ses oynatılıyor"
                        }
                        playAudioFile(result.file, onComplete)
                    }
                    is Ai33AudioResult.Error -> {
                        _isLoadingAudio.value = false
                        val msgLower = result.message.lowercase()
                        if (msgLower.contains("402") ||
                            msgLower.contains("credit") ||
                            msgLower.contains("kredi") ||
                            msgLower.contains("insufficient") ||
                            msgLower.contains("balance") ||
                            msgLower.contains("quota")
                        ) {
                            ai33CreditsExhaustedInSession = true
                        }
                        _statusMessage.value = "Ses oynatılıyor"
                        speakWithDeviceTts(fluentText, onComplete, settings.ttsRate)
                    }
                }
            }
        } else {
            _statusMessage.value = "Ses oynatılıyor"
            speakWithDeviceTts(fluentText, onComplete, settings.ttsRate)
        }
    }

    fun togglePauseResume(onReplayNeeded: () -> Unit) {
        val player = mediaPlayer
        if (player != null) {
            if (player.isPlaying) {
                runCatching { player.pause() }
                _isSpeaking.value = false
                _isPaused.value = true
            } else {
                runCatching { player.start() }
                _isSpeaking.value = true
                _isPaused.value = false
                startProgressTicker()
            }
        } else if (_isSpeaking.value) {
            stop()
        } else {
            onReplayNeeded()
        }
    }

    fun seekBy(deltaMs: Int) {
        val player = mediaPlayer
        if (player != null) {
            val dur = runCatching { player.duration }.getOrDefault(0)
            val cur = runCatching { player.currentPosition }.getOrDefault(0)
            val next = (cur + deltaMs).coerceIn(0, dur.coerceAtLeast(0))
            runCatching { player.seekTo(next) }
            _positionMs.value = next
        } else if (deltaMs < 0 && lastSpokenText != null) {
            speak(lastSpokenText!!)
        }
    }

    fun playLocalFile(path: String, onComplete: (() -> Unit)? = null) {
        stop()
        val file = File(path)
        if (!file.exists()) {
            _statusMessage.value = "Ses kaydı dosyası bulunamadı."
            return
        }
        _statusMessage.value = "Ses kaydı oynatılıyor"
        playAudioFile(file, onComplete)
    }

    private fun playAudioFile(file: File, onComplete: (() -> Unit)?) {
        try {
            releasePlayer()
            val player = MediaPlayer().apply {
                setWakeMode(appContext, PowerManager.PARTIAL_WAKE_LOCK)
                setAudioAttributes(speechAudioAttributes)
                setDataSource(file.absolutePath)
                setOnPreparedListener { mp ->
                    _durationMs.value = mp.duration.coerceAtLeast(0)
                    _positionMs.value = 0
                    _isSpeaking.value = true
                    _isPaused.value = false
                    mp.start()
                    startProgressTicker()
                }
                setOnCompletionListener {
                    _isSpeaking.value = false
                    _isPaused.value = false
                    _positionMs.value = _durationMs.value
                    stopProgressTicker()
                    releasePlayer()
                    onComplete?.invoke()
                }
                setOnErrorListener { _, _, _ ->
                    _isSpeaking.value = false
                    _isPaused.value = false
                    _statusMessage.value = "Ses dosyası oynatılamadı."
                    releasePlayer()
                    true
                }
                _isSpeaking.value = true
                _isPaused.value = false
                prepareAsync()
            }
            mediaPlayer = player
        } catch (e: Exception) {
            _isSpeaking.value = false
            _statusMessage.value = "Ses oynatma hatası: ${e.localizedMessage ?: "Bilinmeyen hata"}"
        }
    }

    private fun startProgressTicker() {
        stopProgressTicker()
        progressJob = scope.launch {
            while (mediaPlayer != null && _isSpeaking.value) {
                val mp = mediaPlayer ?: break
                _positionMs.value = runCatching { mp.currentPosition }.getOrDefault(0)
                delay(250L)
            }
        }
    }

    private fun stopProgressTicker() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun isDeviceOnline(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun applyBestTurkishMaleVoice() {
        val engine = tts ?: return
        val availableVoices = runCatching { engine.voices?.toList().orEmpty() }.getOrDefault(emptyList())
        if (availableVoices.isEmpty()) {
            engine.language = TurkishText.LOCALE
            selectedMalePitch = 0.92f
            return
        }
        val candidates = availableVoices.map { v ->
            val notInstalled = v.features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) == true
            TtsVoiceCandidate(
                name = v.name,
                localeTag = v.locale?.toLanguageTag().orEmpty(),
                quality = v.quality,
                isNetworkRequired = v.isNetworkConnectionRequired,
                isNotInstalled = notInstalled
            )
        }
        val selection = TurkishVoiceRanker.selectBestMaleVoice(
            candidates = candidates,
            isOnline = isDeviceOnline()
        )
        selectedMalePitch = selection.recommendedPitch
        val trList = candidates.filter { it.localeTag.startsWith("tr", ignoreCase = true) }
            .joinToString { "${it.name}(q=${it.quality},net=${it.isNetworkRequired})" }
        Log.i("VoiceGuide", "Selected voice=${selection.voiceName} male=${selection.isConfirmedMale} pitch=$selectedMalePitch | trVoices=[$trList]")
        val matched = selection.voiceName?.let { target ->
            availableVoices.firstOrNull { it.name == target }
        }
        if (matched != null) {
            runCatching { engine.voice = matched }
        } else {
            engine.language = TurkishText.LOCALE
        }
    }

    private fun speakWithDeviceTts(text: String, onComplete: (() -> Unit)?, rateOverride: Float? = null) {
        ensureTtsInitialized()
        pendingOnComplete = onComplete
        if (!ttsReady) {
            pendingSpeakText = text
            pendingSpeakRate = rateOverride
            return
        }
        val settings = ai33Client.settings.value
        applyBestTurkishMaleVoice()
        requestSpeechFocus()
        tts?.setSpeechRate((rateOverride ?: settings.ttsRate).coerceIn(0.65f, 1.45f))
        tts?.setPitch(selectedMalePitch)
        val utteranceId = UUID.randomUUID().toString()
        _durationMs.value = 0
        _positionMs.value = 0
        _isSpeaking.value = true
        _isPaused.value = false
        val speakResult = tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        if (speakResult != TextToSpeech.SUCCESS) {
            _isSpeaking.value = false
            abandonSpeechFocus()
        }
    }

    fun stop() {
        activeJob?.cancel()
        activeJob = null
        stopProgressTicker()
        pendingSpeakText = null
        pendingSpeakRate = null
        pendingOnComplete = null
        _isLoadingAudio.value = false
        _isSpeaking.value = false
        _isPaused.value = false
        _positionMs.value = 0
        _durationMs.value = 0
        runCatching { tts?.stop() }
        releasePlayer()
        abandonSpeechFocus()
    }

    private fun releasePlayer() {
        stopProgressTicker()
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
    }
}
