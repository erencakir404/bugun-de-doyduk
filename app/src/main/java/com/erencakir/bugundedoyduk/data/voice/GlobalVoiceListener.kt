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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class VoiceSessionPhase {
    IDLE,
    LISTENING,
    PROCESSING,
    ERROR
}

/**
 * Uygulama geneli yüksek kararlılıklı Türkçe sesli asistan dinleyicisi.
 *
 * Önceki sürümdeki kritik hatalar giderildi:
 * 1) 5 sn bekleme + 200 ms yeniden başlatma döngüsü KALDIRILDI → kullanıcı cümlesini bitirir
 *    bitirmez (~1.2 sn sessizlik) sonuç ANINDA (0 ms ek gecikmeyle) yanıtlanır.
 * 2) Varsayılan mod Bas-Konuş (tek tur) → sürekli açık kalıp TV/oda/müzik sesini dinlemez;
 *    isteyen kullanıcı "Sürekli" anahtarıyla eller serbest moda geçebilir.
 * 3) Dinleme sırasında AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE alınır; uygulama müziği ve dış sesler kesilir.
 * 4) Yalnızca anlamlı Türkçe konuşmalar işlenir; tek harf/uğultu gürültüleri elenir.
 */
class GlobalVoiceListener(
    context: Context,
    private val onUtterance: (List<String>) -> Unit,
    private val onSessionFinishedWithoutMatch: ((String) -> Unit)? = null
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager by lazy {
        appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }
    private val micFocusAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANT)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    private var activeFocusRequest: AudioFocusRequest? = null

    private var recognizer: SpeechRecognizer? = null
    private var enabled = false
    private var continuousMode = false
    private var suspended = false
    private var released = false
    private var preferOfflineFallback = false
    private var consecutiveErrors = 0
    private var emptySilenceCycles = 0
    private var lastDispatchElapsedMs = 0L

    private val restartRunnable = Runnable {
        if (enabled && !suspended && !released) {
            startSessionOnMain()
        }
    }

    val isAvailable: Boolean
        get() = SpeechRecognizer.isRecognitionAvailable(appContext)

    private val _isEnabled = MutableStateFlow(false)
    val isEnabled: StateFlow<Boolean> = _isEnabled.asStateFlow()

    private val _continuousMode = MutableStateFlow(false)
    val isContinuousMode: StateFlow<Boolean> = _continuousMode.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _phase = MutableStateFlow(VoiceSessionPhase.IDLE)
    val phase: StateFlow<VoiceSessionPhase> = _phase.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _statusText = MutableStateFlow("Sesli Asistan hazır")
    val statusText: StateFlow<String> = _statusText.asStateFlow()

    fun hasAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    fun setContinuousMode(continuous: Boolean) {
        mainHandler.post {
            continuousMode = continuous
            _continuousMode.value = continuous
            if (!continuous && !enabled) {
                _statusText.value = "Bas-Konuş modu (ortam sesi kapalı)"
            }
        }
    }

    fun setEnabled(enable: Boolean) {
        mainHandler.post {
            if (released) return@post
            if (enable) {
                if (!hasAudioPermission() || !isAvailable) {
                    _isEnabled.value = false
                    _phase.value = VoiceSessionPhase.ERROR
                    _statusText.value = if (!hasAudioPermission()) {
                        "Mikrofon izni gerekli."
                    } else {
                        "Bu cihazda ses tanıma servisi bulunamadı."
                    }
                    return@post
                }
                enabled = true
                consecutiveErrors = 0
                emptySilenceCycles = 0
                _isEnabled.value = true
                if (suspended) {
                    _phase.value = VoiceSessionPhase.PROCESSING
                    _statusText.value = "Konuşuyor… Sözünü kesmek için konuşabilirsin"
                } else {
                    _phase.value = VoiceSessionPhase.LISTENING
                    _statusText.value = "Dinliyorum… Tarif, ürün veya market sorabilirsin"
                    scheduleRestart(120L)
                }
            } else {
                enabled = false
                _isEnabled.value = false
                _isListening.value = false
                _phase.value = VoiceSessionPhase.IDLE
                _rmsLevel.value = 0f
                _partialTranscript.value = ""
                _statusText.value = "Sesli Asistan hazır"
                mainHandler.removeCallbacks(restartRunnable)
                cancelSessionOnMain()
                abandonExclusiveFocus()
            }
        }
    }

    /**
     * Tek bir soru sormak için mikrofonu hemen temiz biçimde başlatır (barge-in ve Bas-Konuş için).
     */
    fun listenOnceNow(delayMs: Long = 90L) {
        mainHandler.post {
            if (released || !hasAudioPermission() || !isAvailable) return@post
            suspended = false
            enabled = true
            consecutiveErrors = 0
            emptySilenceCycles = 0
            _isEnabled.value = true
            _phase.value = VoiceSessionPhase.LISTENING
            _partialTranscript.value = ""
            _statusText.value = "Dinliyorum… Tarif, ürün veya market sorabilirsin"
            mainHandler.removeCallbacks(restartRunnable)
            cancelSessionOnMain()
            scheduleRestart(delayMs)
        }
    }

    fun setSuspended(shouldSuspend: Boolean) {
        mainHandler.post {
            if (released || suspended == shouldSuspend) return@post
            suspended = shouldSuspend
            if (!enabled) return@post
            if (shouldSuspend) {
                mainHandler.removeCallbacks(restartRunnable)
                cancelSessionOnMain()
                abandonExclusiveFocus()
                _isListening.value = false
                _rmsLevel.value = 0f
                _partialTranscript.value = ""
                _phase.value = VoiceSessionPhase.PROCESSING
                _statusText.value = "Yanıtlanıyor…"
            } else {
                if (continuousMode) {
                    _phase.value = VoiceSessionPhase.LISTENING
                    _statusText.value = "Dinliyorum… Yeni soruyu sorabilirsin"
                    scheduleRestart(350L)
                } else {
                    // Tek tur (Bas-Konuş) modunda yanıt bitince mikrofonu kendiliğinden açma → ortam gürültüsünü dinlemez!
                    enabled = false
                    _isEnabled.value = false
                    _isListening.value = false
                    _phase.value = VoiceSessionPhase.IDLE
                    _statusText.value = "Tekrar sormak için mikrofona dokun"
                }
            }
        }
    }

    fun release() {
        mainHandler.post {
            released = true
            enabled = false
            _isEnabled.value = false
            _isListening.value = false
            _phase.value = VoiceSessionPhase.IDLE
            _rmsLevel.value = 0f
            mainHandler.removeCallbacks(restartRunnable)
            destroyRecognizerOnMain()
            abandonExclusiveFocus()
        }
    }

    private fun requestExclusiveFocus() {
        val am = audioManager ?: return
        runCatching {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                .setAudioAttributes(micFocusAttributes)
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
            }.getOrNull()
        }
        return recognizer
    }

    private fun startSessionOnMain() {
        if (!enabled || suspended || released || !hasAudioPermission()) return
        val sr = ensureRecognizerOnMain() ?: return
        requestExclusiveFocus()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "tr-TR")
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, appContext.packageName)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            // Hızlı ve doğal Türkçe algılama: cümle biter bitmez ~1.2 sn içinde hemen yanıtlar!
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1_500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1_250L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1_000L)
            if (preferOfflineFallback) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
        }
        runCatching {
            _partialTranscript.value = ""
            sr.startListening(intent)
        }.onFailure {
            destroyRecognizerOnMain()
            scheduleRestart(450L)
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

    private fun isMeaningfulTranscript(text: String): Boolean {
        val cleaned = text.trim().lowercase()
        if (cleaned.length < 2) return false
        if (cleaned in NOISE_FILLERS) return false
        return cleaned.any { it.isLetterOrDigit() }
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            if (!enabled || suspended) {
                cancelSessionOnMain()
                abandonExclusiveFocus()
                return
            }
            consecutiveErrors = 0
            _isListening.value = true
            _phase.value = VoiceSessionPhase.LISTENING
            _statusText.value = "Dinliyorum… Şimdi konuşabilirsin"
        }

        override fun onBeginningOfSpeech() {
            emptySilenceCycles = 0
            _phase.value = VoiceSessionPhase.LISTENING
            _statusText.value = "Seni dinliyorum…"
        }

        override fun onRmsChanged(rmsdB: Float) {
            if (_isListening.value) {
                _rmsLevel.value = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            }
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            _isListening.value = false
            _rmsLevel.value = 0f
            if (enabled && !suspended) {
                _phase.value = VoiceSessionPhase.PROCESSING
                _statusText.value = "Algılanıyor…"
            }
        }

        override fun onError(error: Int) {
            _isListening.value = false
            _rmsLevel.value = 0f
            abandonExclusiveFocus()
            if (!enabled || suspended || released) return

            when (error) {
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    _phase.value = VoiceSessionPhase.ERROR
                    _statusText.value = "Mikrofon izni verilmedi."
                    setEnabled(false)
                }
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                    if (!continuousMode) {
                        enabled = false
                        _isEnabled.value = false
                        _phase.value = VoiceSessionPhase.IDLE
                        val msg = "Seni duyamadım. Tekrar konuşmak için mikrofona dokun."
                        _statusText.value = msg
                        onSessionFinishedWithoutMatch?.invoke(msg)
                        return
                    }
                    emptySilenceCycles += 1
                    if (emptySilenceCycles >= 2) {
                        enabled = false
                        _isEnabled.value = false
                        _phase.value = VoiceSessionPhase.IDLE
                        val msg = "Sessizlik nedeniyle dinleme durdu — konuşmak için mikrofona dokun."
                        _statusText.value = msg
                        onSessionFinishedWithoutMatch?.invoke(msg)
                        return
                    }
                    _phase.value = VoiceSessionPhase.LISTENING
                    _statusText.value = "Tekrar dinliyorum…"
                    scheduleRestart(280L)
                }
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                    destroyRecognizerOnMain()
                    scheduleRestart(420L)
                }
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                    preferOfflineFallback = true
                    consecutiveErrors += 1
                    if (consecutiveErrors >= 2 && !continuousMode) {
                        enabled = false
                        _isEnabled.value = false
                        _phase.value = VoiceSessionPhase.ERROR
                        val msg = "İnternet veya ses tanıma servisine ulaşılamadı. Cihaz ses paketini kontrol et."
                        _statusText.value = msg
                        onSessionFinishedWithoutMatch?.invoke(msg)
                        return
                    }
                    scheduleRestart(500L * consecutiveErrors.coerceAtMost(2))
                }
                else -> {
                    consecutiveErrors += 1
                    destroyRecognizerOnMain()
                    if (consecutiveErrors >= 2 || !continuousMode) {
                        enabled = false
                        _isEnabled.value = false
                        _phase.value = VoiceSessionPhase.ERROR
                        val msg = "Ses algılama başlatılamadı. Tekrar dokunabilirsin."
                        _statusText.value = msg
                        onSessionFinishedWithoutMatch?.invoke(msg)
                    } else {
                        scheduleRestart(500L)
                    }
                }
            }
        }

        override fun onResults(results: Bundle?) {
            _isListening.value = false
            _rmsLevel.value = 0f
            abandonExclusiveFocus()
            if (!enabled || suspended || released) return

            val matches = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                .orEmpty()
                .map { it.trim() }
                .filter { isMeaningfulTranscript(it) }

            if (matches.isEmpty()) {
                if (!continuousMode) {
                    enabled = false
                    _isEnabled.value = false
                    _phase.value = VoiceSessionPhase.IDLE
                    val msg = "Net algılanamadı. Mikrofona dokunup tekrar söyleyebilirsin."
                    _statusText.value = msg
                    onSessionFinishedWithoutMatch?.invoke(msg)
                } else {
                    emptySilenceCycles += 1
                    if (emptySilenceCycles >= 2) {
                        enabled = false
                        _isEnabled.value = false
                        _phase.value = VoiceSessionPhase.IDLE
                        _statusText.value = "Sessizlik nedeniyle dinleme durdu."
                    } else {
                        scheduleRestart(350L)
                    }
                }
                return
            }

            emptySilenceCycles = 0
            val now = SystemClock.elapsedRealtime()
            if (now - lastDispatchElapsedMs < 400L) return
            lastDispatchElapsedMs = now

            _partialTranscript.value = matches.first()
            _phase.value = VoiceSessionPhase.PROCESSING
            _statusText.value = "Yanıtlanıyor…"

            // Tek tur (Bas-Konuş) modunda hemen dinlemeyi kapat; sürekli modda TTS bitince devam eder
            if (!continuousMode) {
                enabled = false
                _isEnabled.value = false
            }

            // 0 MS GECİKME: 5 saniye beklemeden ANINDA işle ve sesli yanıt ver!
            onUtterance(matches)
        }

        override fun onPartialResults(partialResults: Bundle?) {
            if (!enabled || suspended || released) return
            val preview = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (preview.isNotBlank()) {
                _partialTranscript.value = preview
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    companion object {
        private val NOISE_FILLERS = setOf(
            "e", "ee", "eee", "a", "aa", "ı", "ıı", "m", "mm", "mmm", "hı", "hm", "hmm", "uh", "um"
        )
    }
}
