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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Uygulama geneli eller serbest Türkçe sesli asistan dinleyicisi.
 * - Uygulama konuşurken veya adım adım GuidedCookingSheet açıkken mikrofonu otomatik askıya alır (yankı ve çakışma önleme).
 * - Konuşma bitiminde 500 ms sonra otomatik '● Dinliyor...' durumuna döner.
 * - Tam N-best Türkçe konuşma adaylarını AppVoiceAssistantEngine'e iletir.
 */
class GlobalVoiceListener(
    context: Context,
    private val onUtterance: (List<String>) -> Unit
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private var recognizer: SpeechRecognizer? = null
    private var enabled = false
    private var suspended = false
    private var released = false
    private var preferOfflineFallback = false
    private var consecutiveErrors = 0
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
                _isEnabled.value = true
                if (suspended) {
                    _statusText.value = "Yanıtlanıyor…"
                } else {
                    _statusText.value = "Dinliyor... Tarif, ürün veya market sorabilirsin"
                    scheduleRestart(250L)
                }
            } else {
                enabled = false
                _isEnabled.value = false
                _isListening.value = false
                _rmsLevel.value = 0f
                _partialTranscript.value = ""
                _statusText.value = "Sesli Asistan kapalı"
                mainHandler.removeCallbacks(restartRunnable)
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
                mainHandler.removeCallbacks(restartRunnable)
                cancelSessionOnMain()
                _isListening.value = false
                _rmsLevel.value = 0f
                _partialTranscript.value = ""
                _statusText.value = "Yanıtlanıyor…"
            } else {
                _statusText.value = "Dinliyor... Tarif, ürün veya market sorabilirsin"
                scheduleRestart(500L)
            }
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
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 2200L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1200L)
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

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            if (!enabled || suspended) {
                cancelSessionOnMain()
                return
            }
            consecutiveErrors = 0
            _isListening.value = true
            _statusText.value = "Dinliyor... Tarif, ürün veya market sorabilirsin"
        }

        override fun onBeginningOfSpeech() {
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
        }

        override fun onError(error: Int) {
            _isListening.value = false
            _rmsLevel.value = 0f
            if (!enabled || suspended || released) return
            when (error) {
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> setEnabled(false)
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                    _statusText.value = "Dinliyor... Tarif, ürün veya market sorabilirsin"
                    scheduleRestart(350L)
                }
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                    cancelSessionOnMain()
                    scheduleRestart(750L)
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
            _isListening.value = false
            _rmsLevel.value = 0f
            if (!enabled || suspended || released) return

            val matches = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                .orEmpty()
                .filter { it.isNotBlank() }

            if (matches.isNotEmpty()) {
                val now = SystemClock.elapsedRealtime()
                if (now - lastDispatchElapsedMs >= 1_000L) {
                    lastDispatchElapsedMs = now
                    _partialTranscript.value = matches.first()
                    onUtterance(matches)
                }
            }
            if (enabled && !suspended) {
                scheduleRestart(750L)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            if (!enabled || suspended || released) return
            val preview = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                .orEmpty()
            if (preview.isNotBlank()) {
                _partialTranscript.value = preview
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }
}
