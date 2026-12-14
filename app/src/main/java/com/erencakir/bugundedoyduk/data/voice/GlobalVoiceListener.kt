package com.erencakir.bugundedoyduk.data.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import com.erencakir.bugundedoyduk.domain.SpeechUtteranceBuffer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Uygulama geneli eller serbest Türkçe sesli asistan dinleyicisi.
 * - Uygulama konuşurken veya adım adım GuidedCookingSheet açıkken mikrofonu otomatik askıya alır (yankı ve çakışma önleme).
 * - Kullanıcının konuşması yarıda kesilmesin diye parça biriktirme tamponu kullanır: kullanıcı konuşmayı bitirdikten
 *   tam 5 saniye (5.000 ms) sessizlik geçtikten sonra tüm cümleyi tek seferde yanıtlar.
 * - "Durdur / Sus / Dinlemeyi kapat" komutlarını beklemeden anında işler.
 */
class GlobalVoiceListener(
    context: Context,
    private val onUtterance: (List<String>) -> Unit
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val utteranceBuffer = SpeechUtteranceBuffer()

    private var recognizer: SpeechRecognizer? = null
    private var enabled = false
    private var suspended = false
    private var released = false
    private var preferOfflineFallback = false
    private var consecutiveErrors = 0
    private var lastDispatchElapsedMs = 0L
    private var userActivelySpeaking = false

    private val restartRunnable = Runnable {
        if (enabled && !suspended && !released) {
            startSessionOnMain()
        }
    }

    private val flushBufferRunnable = Runnable {
        if (!enabled || suspended || released) {
            utteranceBuffer.clear()
            return@Runnable
        }
        // Kullanıcı hâlâ konuşuyorsa kesme; konuşma bitince tekrar 5 sn say
        if (userActivelySpeaking) {
            scheduleFlush(SpeechUtteranceBuffer.POST_SPEECH_WAIT_MS)
            return@Runnable
        }
        val candidates = utteranceBuffer.flushCandidates()
        if (candidates.isNotEmpty()) {
            mainHandler.removeCallbacks(restartRunnable)
            cancelSessionOnMain()
            _isListening.value = false
            _rmsLevel.value = 0f
            _partialTranscript.value = candidates.first()
            _statusText.value = "Yanıtlanıyor…"
            lastDispatchElapsedMs = SystemClock.elapsedRealtime()
            onUtterance(candidates)
            if (enabled && !suspended) {
                scheduleRestart(800L)
            }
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

    private val _statusText = MutableStateFlow("Sesli Asistan kapalı")
    val statusText: StateFlow<String> = _statusText.asStateFlow()

    fun hasAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    fun setEnabled(enable: Boolean) {
        mainHandler.post {
            if (released || enable == enabled) return@post
            if (enable) {
                if (!hasAudioPermission() || !isAvailable) {
                    _isEnabled.value = false
                    return@post
                }
                enabled = true
                consecutiveErrors = 0
                userActivelySpeaking = false
                utteranceBuffer.clear()
                _isEnabled.value = true
                if (suspended) {
                    _statusText.value = "Yanıtlanıyor…"
                } else {
                    _statusText.value = "Dinliyor... Konuşman bitince 5 sn sonra yanıtlanacak"
                    scheduleRestart(250L)
                }
            } else {
                enabled = false
                userActivelySpeaking = false
                utteranceBuffer.clear()
                _isEnabled.value = false
                _isListening.value = false
                _rmsLevel.value = 0f
                _partialTranscript.value = ""
                _statusText.value = "Sesli Asistan kapalı"
                mainHandler.removeCallbacks(restartRunnable)
                mainHandler.removeCallbacks(flushBufferRunnable)
                cancelSessionOnMain()
            }
        }
    }

    fun setSuspended(shouldSuspend: Boolean) {
        mainHandler.post {
            if (released || suspended == shouldSuspend) return@post
            suspended = shouldSuspend
            if (!enabled) return@post
            if (shouldSuspend) {
                userActivelySpeaking = false
                utteranceBuffer.clear()
                mainHandler.removeCallbacks(restartRunnable)
                mainHandler.removeCallbacks(flushBufferRunnable)
                cancelSessionOnMain()
                _isListening.value = false
                _rmsLevel.value = 0f
                _partialTranscript.value = ""
                _statusText.value = "Yanıtlanıyor…"
            } else {
                _statusText.value = "Dinliyor... Konuşman bitince 5 sn sonra yanıtlanacak"
                scheduleRestart(500L)
            }
        }
    }

    fun release() {
        mainHandler.post {
            released = true
            enabled = false
            userActivelySpeaking = false
            utteranceBuffer.clear()
            _isEnabled.value = false
            _isListening.value = false
            _rmsLevel.value = 0f
            mainHandler.removeCallbacks(restartRunnable)
            mainHandler.removeCallbacks(flushBufferRunnable)
            destroyRecognizerOnMain()
        }
    }

    private fun scheduleRestart(delayMs: Long) {
        mainHandler.removeCallbacks(restartRunnable)
        mainHandler.postDelayed(restartRunnable, delayMs)
    }

    private fun scheduleFlush(delayMs: Long) {
        mainHandler.removeCallbacks(flushBufferRunnable)
        mainHandler.postDelayed(flushBufferRunnable, delayMs)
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
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "tr-TR")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            // Uzun cümlelerin erken kesilmemesi için 5 saniyelik sessizlik toleransı
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 6_000L)
            putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS,
                SpeechUtteranceBuffer.POST_SPEECH_WAIT_MS
            )
            putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS,
                SpeechUtteranceBuffer.POST_SPEECH_WAIT_MS
            )
            if (preferOfflineFallback) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
        }
        runCatching {
            if (utteranceBuffer.isEmpty()) {
                _partialTranscript.value = ""
            }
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

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            if (!enabled || suspended) {
                cancelSessionOnMain()
                return
            }
            consecutiveErrors = 0
            _isListening.value = true
            _statusText.value = if (utteranceBuffer.isEmpty()) {
                "Dinliyor... Tarif, ürün veya market sorabilirsin"
            } else {
                "Devam edebilirsin… (sessizlikte 5 sn sonra yanıtlanacak)"
            }
        }

        override fun onBeginningOfSpeech() {
            userActivelySpeaking = true
            // Kullanıcı konuşmaya devam ediyor; bekleyen yanıt sayacını iptal et
            mainHandler.removeCallbacks(flushBufferRunnable)
            _statusText.value = "Seni dinliyorum…"
        }

        override fun onRmsChanged(rmsdB: Float) {
            if (_isListening.value) {
                _rmsLevel.value = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            }
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            userActivelySpeaking = false
            _isListening.value = false
            _rmsLevel.value = 0f
        }

        override fun onError(error: Int) {
            userActivelySpeaking = false
            _isListening.value = false
            _rmsLevel.value = 0f
            if (!enabled || suspended || released) return
            when (error) {
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> setEnabled(false)
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                    _statusText.value = if (utteranceBuffer.isEmpty()) {
                        "Dinliyor... Tarif, ürün veya market sorabilirsin"
                    } else {
                        "Konuşman alındı, 5 sn sessizlik bekleniyor…"
                    }
                    scheduleRestart(250L)
                }
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                    cancelSessionOnMain()
                    scheduleRestart(600L)
                }
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                    preferOfflineFallback = true
                    consecutiveErrors += 1
                    scheduleRestart(900L * consecutiveErrors.coerceAtMost(3))
                }
                else -> {
                    consecutiveErrors += 1
                    destroyRecognizerOnMain()
                    scheduleRestart(750L * consecutiveErrors.coerceAtMost(3))
                }
            }
        }

        override fun onResults(results: Bundle?) {
            userActivelySpeaking = false
            _isListening.value = false
            _rmsLevel.value = 0f
            if (!enabled || suspended || released) return

            val matches = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                .orEmpty()
                .filter { it.isNotBlank() }

            if (matches.isNotEmpty()) {
                val first = matches.first()
                // Acil durdurma/kapatma komutlarını 5 sn beklemeden anında uygula
                if (utteranceBuffer.isEmpty() && SpeechUtteranceBuffer.isInstantStopCommand(first)) {
                    val now = SystemClock.elapsedRealtime()
                    if (now - lastDispatchElapsedMs >= 800L) {
                        lastDispatchElapsedMs = now
                        mainHandler.removeCallbacks(flushBufferRunnable)
                        _partialTranscript.value = first
                        onUtterance(matches)
                    }
                    if (enabled && !suspended) {
                        scheduleRestart(600L)
                    }
                    return
                }

                // Konuşma parçasını tampona ekle ve tam 5 saniye sessizlik bekle
                utteranceBuffer.append(matches)
                _partialTranscript.value = utteranceBuffer.previewText()
                _statusText.value = "Konuşmaya devam edebilirsin… (5 sn sessizlikte yanıtlanır)"
                scheduleFlush(SpeechUtteranceBuffer.POST_SPEECH_WAIT_MS)
            }

            if (enabled && !suspended) {
                scheduleRestart(200L)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            if (!enabled || suspended || released) return
            val preview = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                .orEmpty()
            if (preview.isNotBlank()) {
                userActivelySpeaking = true
                // Kullanıcı konuşmaya devam ederken 5 sn sayacını sıfırla (asla sözünü kesme)
                mainHandler.removeCallbacks(flushBufferRunnable)
                val existing = utteranceBuffer.previewText()
                _partialTranscript.value = if (existing.isBlank()) preview else "$existing $preview"
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }
}
