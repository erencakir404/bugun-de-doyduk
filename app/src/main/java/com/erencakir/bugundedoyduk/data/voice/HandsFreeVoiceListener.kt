package com.erencakir.bugundedoyduk.data.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import com.erencakir.bugundedoyduk.domain.ParsedVoiceCommand
import com.erencakir.bugundedoyduk.domain.VoiceCommandParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Yemek yaparken telefona dokunmadan tarif rehberini sesle yönetmeyi sağlayan
 * sürekli (hands-free) Türkçe sesli komut dinleyicisi.
 *
 * - Uygulama konuşurken (AI33 / TTS) mikrofonu otomatik duraklatır (kendi sesini duymaz).
 * - Konuşma bitince kısa bir yankı beklemesinden sonra otomatik dinlemeye geçer.
 * - Sessizlik/zaman aşımında dokunmaya gerek kalmadan döngüyü kendiliğinden yeniden başlatır.
 */
class HandsFreeVoiceListener(
    context: Context,
    private val onCommand: (ParsedVoiceCommand) -> Unit
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager by lazy {
        appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    private val focusAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANT)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    private var activeFocusRequest: AudioFocusRequest? = null

    private var recognizer: SpeechRecognizer? = null
    private var enabled = false
    private var pausedForPlayback = false
    private var released = false
    private var preferOfflineFallback = false
    private var consecutiveErrors = 0
    private var emptySilenceCycles = 0
    private var lastCommandElapsedMs = 0L

    private val restartRunnable = Runnable {
        if (enabled && !pausedForPlayback && !released) {
            startSessionOnMain()
        }
    }

    val isAvailable: Boolean
        get() = SpeechRecognizer.isRecognitionAvailable(appContext)

    private val _isEnabled = MutableStateFlow(false)
    val isEnabled: StateFlow<Boolean> = _isEnabled.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _statusText = MutableStateFlow("Eller serbest kapalı")
    val statusText: StateFlow<String> = _statusText.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun hasAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    fun setEnabled(enable: Boolean) {
        mainHandler.post {
            if (released) return@post
            if (enable == enabled) return@post
            if (enable) {
                if (!hasAudioPermission()) {
                    _errorMessage.value = "Eller serbest komut için mikrofon izni gerekli."
                    _isEnabled.value = false
                    return@post
                }
                if (!isAvailable) {
                    _errorMessage.value = "Bu cihazda sistem ses tanıma servisi bulunamadı."
                    _isEnabled.value = false
                    return@post
                }
                enabled = true
                consecutiveErrors = 0
                emptySilenceCycles = 0
                _errorMessage.value = null
                _isEnabled.value = true
                if (pausedForPlayback) {
                    _statusText.value = "Adım okunuyor • Bitince seni dinleyeceğim"
                } else {
                    _statusText.value = "Dinliyor... \"Sonraki adım\", \"Tekrarla\", \"Malzemeleri oku\""
                    scheduleRestart(250L)
                }
            } else {
                enabled = false
                _isEnabled.value = false
                _isListening.value = false
                _rmsLevel.value = 0f
                _partialTranscript.value = ""
                _statusText.value = "Eller serbest kapalı"
                mainHandler.removeCallbacks(restartRunnable)
                cancelSessionOnMain()
                abandonExclusiveFocus()
            }
        }
    }

    private fun requestExclusiveFocus() {
        val am = audioManager ?: return
        runCatching {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                .setAudioAttributes(focusAttributes)
                .setOnAudioFocusChangeListener { }
                .build()
            activeFocusRequest = req
            am.requestAudioFocus(req)
        }
    }

    private fun abandonExclusiveFocus() {
        val req = activeFocusRequest ?: return
        activeFocusRequest = null
        runCatching { audioManager?.abandonAudioFocusRequest(req) }
    }

    /**
     * Uygulama sesli adım okurken true, okuma bitince false çağrılır.
     * Yankı önleme amacıyla okuma bitiminde 500 ms bekleyip dinlemeyi otomatik açar.
     */
    fun setPlaybackActive(active: Boolean) {
        mainHandler.post {
            if (released) return@post
            if (pausedForPlayback == active) return@post
            pausedForPlayback = active
            if (!enabled) return@post

            if (active) {
                mainHandler.removeCallbacks(restartRunnable)
                cancelSessionOnMain()
                abandonExclusiveFocus()
                _isListening.value = false
                _rmsLevel.value = 0f
                _partialTranscript.value = ""
                _statusText.value = "Adım okunuyor • Bitince seni dinleyeceğim"
            } else {
                _statusText.value = "Dinliyor... \"Sonraki adım\", \"Tekrarla\", \"Malzemeleri oku\""
                scheduleRestart(500L)
            }
        }
    }

    /**
     * Kullanıcı mikrofona manuel dokunursa hemen yeni dinleme oturumu başlatır.
     */
    fun listenNow() {
        mainHandler.post {
            if (released) return@post
            if (!enabled) {
                setEnabled(true)
            }
            pausedForPlayback = false
            mainHandler.removeCallbacks(restartRunnable)
            cancelSessionOnMain()
            scheduleRestart(150L)
        }
    }

    fun release() {
        mainHandler.post {
            released = true
            enabled = false
            _isEnabled.value = false
            _isListening.value = false
            _rmsLevel.value = 0f
            mainHandler.removeCallbacks(restartRunnable)
            destroyRecognizerOnMain()
            abandonExclusiveFocus()
        }
    }

    private fun scheduleRestart(delayMs: Long) {
        mainHandler.removeCallbacks(restartRunnable)
        mainHandler.postDelayed(restartRunnable, delayMs)
    }

    private fun ensureRecognizerOnMain(): SpeechRecognizer? {
        if (recognizer == null) {
            recognizer = runCatching {
                SpeechRecognizer.createSpeechRecognizer(appContext).apply {
                    setRecognitionListener(listener)
                }
            }.onFailure {
                _errorMessage.value = "Ses tanıma başlatılamadı: ${it.localizedMessage ?: "Bilinmeyen hata"}"
            }.getOrNull()
        }
        return recognizer
    }

    private fun startSessionOnMain() {
        if (!enabled || pausedForPlayback || released || !hasAudioPermission()) return
        val sr = ensureRecognizerOnMain() ?: return
        requestExclusiveFocus()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "tr-TR")
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1200L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 950L)
            if (preferOfflineFallback) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
        }
        runCatching {
            _partialTranscript.value = ""
            sr.startListening(intent)
        }.onFailure {
            destroyRecognizerOnMain()
            scheduleRestart(900L)
        }
    }

    private fun cancelSessionOnMain() {
        runCatching { recognizer?.cancel() }
    }

    private fun destroyRecognizerOnMain() {
        runCatching { recognizer?.cancel() }
        runCatching { recognizer?.destroy() }
        recognizer = null
    }

    private fun dispatchIfAllowed(parsed: ParsedVoiceCommand): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (now - lastCommandElapsedMs < COMMAND_DEBOUNCE_MS) return false
        lastCommandElapsedMs = now
        consecutiveErrors = 0
        _isListening.value = false
        _rmsLevel.value = 0f
        _partialTranscript.value = parsed.matchedPhrase
        onCommand(parsed)
        return true
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            if (!enabled || pausedForPlayback) {
                cancelSessionOnMain()
                return
            }
            consecutiveErrors = 0
            _isListening.value = true
            _errorMessage.value = null
            _statusText.value = "Dinliyor... \"Sonraki adım\", \"Tekrarla\", \"Malzemeleri oku\""
        }

        override fun onBeginningOfSpeech() {
            emptySilenceCycles = 0
            _statusText.value = "Komutun algılanıyor…"
        }

        override fun onRmsChanged(rmsdB: Float) {
            if (_isListening.value) {
                // Tipik konuşma aralığı -2..12 dB -> 0f..1f
                _rmsLevel.value = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            }
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            _isListening.value = false
            _rmsLevel.value = 0f
        }

        override fun onError(error: Int) {
            _isListening.value = false
            _rmsLevel.value = 0f
            abandonExclusiveFocus()
            if (!enabled || pausedForPlayback || released) return

            when (error) {
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    _errorMessage.value = "Mikrofon izni verilmedi."
                    setEnabled(false)
                }
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                    emptySilenceCycles += 1
                    if (emptySilenceCycles >= 3) {
                        _statusText.value = "Sessizlik nedeniyle durdu — tekrar açmak için mikrofona dokun"
                        setEnabled(false)
                        return
                    }
                    _statusText.value = "Dinliyor... \"Sonraki adım\", \"Tekrarla\", \"Malzemeleri oku\""
                    scheduleRestart(380L)
                }
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                    cancelSessionOnMain()
                    scheduleRestart(750L)
                }
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                    preferOfflineFallback = true
                    consecutiveErrors += 1
                    _statusText.value = "Çevrimdışı ses tanıma deneniyor…"
                    scheduleRestart((900L * consecutiveErrors.coerceAtMost(3)))
                }
                SpeechRecognizer.ERROR_CLIENT,
                SpeechRecognizer.ERROR_AUDIO -> {
                    consecutiveErrors += 1
                    destroyRecognizerOnMain()
                    scheduleRestart((650L * consecutiveErrors.coerceAtMost(3)))
                }
                else -> {
                    consecutiveErrors += 1
                    scheduleRestart((800L * consecutiveErrors.coerceAtMost(3)))
                }
            }
        }

        override fun onResults(results: Bundle?) {
            _isListening.value = false
            _rmsLevel.value = 0f
            abandonExclusiveFocus()
            if (!enabled || pausedForPlayback || released) return

            val matches = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                .orEmpty()
            val parsed = VoiceCommandParser.parse(matches, isPartial = false)
            if (parsed != null) {
                dispatchIfAllowed(parsed)
                // Eğer komut sesli okuma başlatmadıysa (örn. son adım uyarısı), dinlemeye devam et
                if (enabled && !pausedForPlayback) {
                    scheduleRestart(900L)
                }
            } else {
                val heard = matches.firstOrNull().orEmpty()
                if (heard.isNotBlank()) {
                    _partialTranscript.value = "\"$heard\""
                    _statusText.value = "Duyuldu: \"$heard\" • \"Sonraki adım\", \"Tekrarla\" veya \"Malzemeleri oku\" de"
                }
                scheduleRestart(550L)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            if (!enabled || pausedForPlayback || released) return
            val partials = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                .orEmpty()
            val preview = partials.firstOrNull().orEmpty()
            if (preview.isNotBlank()) {
                _partialTranscript.value = preview
            }
            val parsed = VoiceCommandParser.parse(partials, isPartial = true)
            if (parsed != null) {
                cancelSessionOnMain()
                dispatchIfAllowed(parsed)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    companion object {
        private const val COMMAND_DEBOUNCE_MS = 1_200L
    }
}
