package com.erencakir.bugundedoyduk.data.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.erencakir.bugundedoyduk.domain.RecipeNarrator
import com.erencakir.bugundedoyduk.domain.TurkishText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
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

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingSpeakText: String? = null
    private var pendingOnComplete: (() -> Unit)? = null
    private var mediaPlayer: MediaPlayer? = null
    private var activeJob: Job? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isLoadingAudio = MutableStateFlow(false)
    val isLoadingAudio: StateFlow<Boolean> = _isLoadingAudio.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private fun ensureTtsInitialized() {
        if (tts != null) return
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                tts?.language = TurkishText.LOCALE
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                    }

                    override fun onDone(utteranceId: String?) {
                        _isSpeaking.value = false
                        val cb = pendingOnComplete
                        pendingOnComplete = null
                        if (cb != null) {
                            scope.launch { cb() }
                        }
                    }

                    @Deprecated("Deprecated in Android API")
                    override fun onError(utteranceId: String?) {
                        _isSpeaking.value = false
                    }
                })
                val queued = pendingSpeakText
                if (queued != null) {
                    pendingSpeakText = null
                    speakWithDeviceTts(queued, pendingOnComplete)
                }
            } else {
                _statusMessage.value = "Cihaz Türkçe ses motoru başlatılamadı."
            }
        }
    }

    fun speak(text: String, forceAi33: Boolean = false, onComplete: (() -> Unit)? = null) {
        stop()
        val fluentText = RecipeNarrator.prepareForNaturalTurkishSpeech(text)
        val settings = ai33Client.settings.value
        val shouldUseAi33 = (forceAi33 || settings.useAi33) && settings.isAi33Configured

        if (shouldUseAi33) {
            activeJob = scope.launch {
                _isLoadingAudio.value = true
                _statusMessage.value = "AI33 seçili ses hazırlanıyor…"
                when (val result = ai33Client.synthesizeSpeech(fluentText, settings)) {
                    is Ai33AudioResult.Success -> {
                        _isLoadingAudio.value = false
                        _statusMessage.value = if (result.fromCache) {
                            "AI33 seçili ses (önbellekten)"
                        } else {
                            "AI33 seçili ses oynatılıyor"
                        }
                        playAudioFile(result.file, onComplete)
                    }
                    is Ai33AudioResult.Error -> {
                        _isLoadingAudio.value = false
                        _statusMessage.value = "${result.message} • Cihaz sesine geçildi."
                        speakWithDeviceTts(fluentText, onComplete)
                    }
                }
            }
        } else {
            _statusMessage.value = null
            speakWithDeviceTts(fluentText, onComplete)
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
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(file.absolutePath)
                setOnPreparedListener {
                    _isSpeaking.value = true
                    it.start()
                }
                setOnCompletionListener {
                    _isSpeaking.value = false
                    releasePlayer()
                    onComplete?.invoke()
                }
                setOnErrorListener { _, _, _ ->
                    _isSpeaking.value = false
                    _statusMessage.value = "Ses dosyası oynatılamadı."
                    releasePlayer()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (e: Exception) {
            _isSpeaking.value = false
            _statusMessage.value = "Ses oynatma hatası: ${e.localizedMessage ?: "Bilinmeyen hata"}"
        }
    }

    private fun speakWithDeviceTts(text: String, onComplete: (() -> Unit)?) {
        ensureTtsInitialized()
        pendingOnComplete = onComplete
        if (!ttsReady) {
            pendingSpeakText = text
            return
        }
        val settings = ai33Client.settings.value
        tts?.setSpeechRate(settings.ttsRate)
        tts?.setPitch(settings.ttsPitch)
        tts?.language = TurkishText.LOCALE
        val utteranceId = UUID.randomUUID().toString()
        _isSpeaking.value = true
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stop() {
        activeJob?.cancel()
        activeJob = null
        pendingSpeakText = null
        pendingOnComplete = null
        _isLoadingAudio.value = false
        _isSpeaking.value = false
        runCatching { tts?.stop() }
        releasePlayer()
    }

    private fun releasePlayer() {
        runCatching {
            mediaPlayer?.stop()
        }
        runCatching {
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }
}
