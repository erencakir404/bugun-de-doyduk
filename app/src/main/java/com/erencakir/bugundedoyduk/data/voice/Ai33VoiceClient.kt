package com.erencakir.bugundedoyduk.data.voice

import android.content.Context
import android.util.Base64
import com.erencakir.bugundedoyduk.BuildConfig
import com.erencakir.bugundedoyduk.data.remote.FirebaseBootstrap
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import com.google.firebase.functions.HttpsCallableOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Sesli rehber ayarları. AI33 API anahtarı, ses kimliği ve uç nokta adresi artık
 * uygulamada TUTULMAZ: hepsi sunucu tarafındaki `ai33Tts` Cloud Function'ında durur.
 */
data class VoiceSettings(
    val ai33Speed: Float = DEFAULT_SPEED,
    val useAi33: Boolean = false,
    val ttsRate: Float = 1.0f,
    val ttsPitch: Float = 1.0f,
    val recordedSamplePath: String = ""
) {
    /** Sunucu proxy'si bu derlemede açıksa uzak ses kullanılabilir. */
    val isAi33Configured: Boolean
        get() = useAi33

    companion object {
        const val DEFAULT_SPEED = 1.00f
    }
}

sealed interface Ai33AudioResult {
    data class Success(val file: File, val fromCache: Boolean) : Ai33AudioResult
    data class Error(val message: String) : Ai33AudioResult
}

/**
 * AI33 metin-okuma istemcisi — sunucu proxy'si üzerinden.
 *
 * - İstek, Firebase Callable Function `ai33Tts`'e gider. Fonksiyon Firebase App Check
 *   (Play Integrity) belirtecini zorunlu tutar ve tek kullanımlık belirteçle tekrar oynatmayı engeller.
 * - Fonksiyon oturum ister (gerekirse anonim oturum açılır) ve kullanıcı başına günlük kota uygular.
 * - Üretilen ses cihazda SHA-256 anahtarıyla önbelleklenir; tekrar dinlemede istek atılmaz.
 */
class Ai33VoiceClient(context: Context) {
    private val appContext = context.applicationContext
    private val prefs by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    private val audioCacheDir by lazy {
        File(appContext.cacheDir, "ai33_tts_cache").apply { mkdirs() }
    }

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<VoiceSettings> = _settings.asStateFlow()

    private fun loadSettings(): VoiceSettings {
        if (prefs.getInt(KEY_SCHEMA_VERSION, 0) < CURRENT_SCHEMA_VERSION) {
            clearAudioCache()
            // Eski sürümlerin yerelde bıraktığı anahtar/uç nokta kalıntılarını sil
            prefs.edit()
                .putInt(KEY_SCHEMA_VERSION, CURRENT_SCHEMA_VERSION)
                .remove(LEGACY_KEY_API_KEY)
                .remove(LEGACY_KEY_BASE_URL)
                .remove(LEGACY_KEY_VOICE_ID)
                .remove(LEGACY_KEY_VOICE_NAME)
                .remove(LEGACY_KEY_USE_AI33)
                .apply()
        }
        val savedSpeed = prefs.getFloat(KEY_AI33_SPEED, VoiceSettings.DEFAULT_SPEED).coerceIn(0.5f, 1.5f)
        return VoiceSettings(
            ai33Speed = savedSpeed,
            useAi33 = BuildConfig.AI33_PROXY_ENABLED,
            ttsRate = prefs.getFloat(KEY_TTS_RATE, savedSpeed).coerceIn(0.6f, 1.5f),
            ttsPitch = prefs.getFloat(KEY_TTS_PITCH, 1.0f).coerceIn(0.7f, 1.4f),
            recordedSamplePath = prefs.getString(KEY_SAMPLE_PATH, "").orEmpty()
        )
    }

    fun saveSettings(updated: VoiceSettings) {
        val cleaned = updated.copy(
            ai33Speed = updated.ai33Speed.coerceIn(0.5f, 1.5f),
            useAi33 = BuildConfig.AI33_PROXY_ENABLED,
            ttsRate = updated.ttsRate.coerceIn(0.6f, 1.5f),
            ttsPitch = updated.ttsPitch.coerceIn(0.7f, 1.4f)
        )
        prefs.edit()
            .putInt(KEY_SCHEMA_VERSION, CURRENT_SCHEMA_VERSION)
            .putFloat(KEY_AI33_SPEED, cleaned.ai33Speed)
            .putFloat(KEY_TTS_RATE, cleaned.ttsRate)
            .putFloat(KEY_TTS_PITCH, cleaned.ttsPitch)
            .putString(KEY_SAMPLE_PATH, cleaned.recordedSamplePath)
            .apply()
        _settings.value = cleaned
    }

    fun updateRecordedSample(path: String) {
        saveSettings(_settings.value.copy(recordedSamplePath = path))
    }

    fun clearAudioCache() {
        audioCacheDir.listFiles()?.forEach { it.delete() }
    }

    suspend fun synthesizeSpeech(
        text: String,
        settingsOverride: VoiceSettings = _settings.value
    ): Ai33AudioResult = withContext(Dispatchers.IO) {
        val cfg = settingsOverride
        if (!cfg.isAi33Configured) {
            return@withContext Ai33AudioResult.Error("Sesli rehber yapılandırması bulunamadı.")
        }
        val cleanText = text.trim()
        if (cleanText.isBlank()) {
            return@withContext Ai33AudioResult.Error("Okunacak metin boş.")
        }
        if (cleanText.length > MAX_TEXT_CHARS) {
            return@withContext Ai33AudioResult.Error("Metin sesli rehber için çok uzun.")
        }

        val speedStr = String.format(Locale.US, "%.2f", cfg.ai33Speed.coerceIn(0.5f, 1.5f))
        val cacheKey = sha256("proxy|$speedStr|$cleanText")
        val cachedFile = File(audioCacheDir, "$cacheKey.mp3")
        if (cachedFile.exists() && cachedFile.length() > 1024L) {
            return@withContext Ai33AudioResult.Success(cachedFile, fromCache = true)
        }

        if (!FirebaseBootstrap.configureIfAvailable(appContext)) {
            return@withContext Ai33AudioResult.Error("Bulut ses servisi kullanılamıyor.")
        }

        try {
            ensureSignedIn()
            val callable = FirebaseFunctions.getInstance(FUNCTIONS_REGION)
                .getHttpsCallable(
                    FUNCTION_NAME,
                    HttpsCallableOptions.Builder()
                        .setLimitedUseAppCheckTokens(true)
                        .build()
                )
                .apply { setTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS) }

            val response = callable.call(
                mapOf("text" to cleanText, "speed" to speedStr.toDouble())
            ).await()

            val data = response.data as? Map<*, *>
                ?: return@withContext Ai33AudioResult.Error("Ses yanıtı okunamadı.")
            val audioB64 = data["audioBase64"] as? String
                ?: return@withContext Ai33AudioResult.Error("Ses verisi alınamadı.")
            if (audioB64.length > MAX_AUDIO_BASE64_CHARS) {
                return@withContext Ai33AudioResult.Error("Ses verisi beklenenden büyük.")
            }
            val bytes = Base64.decode(audioB64, Base64.DEFAULT)
            if (bytes.size <= 512) {
                return@withContext Ai33AudioResult.Error("Ses verisi alınamadı.")
            }
            cachedFile.writeBytes(bytes)
            Ai33AudioResult.Success(cachedFile, fromCache = false)
        } catch (e: FirebaseFunctionsException) {
            when (e.code) {
                // "quota" kelimesi VoiceGuideManager'ın oturum boyunca cihaz TTS'ine geçmesini sağlar
                FirebaseFunctionsException.Code.RESOURCE_EXHAUSTED ->
                    Ai33AudioResult.Error("Günlük ses kotası doldu (quota).")
                FirebaseFunctionsException.Code.UNAUTHENTICATED,
                FirebaseFunctionsException.Code.PERMISSION_DENIED ->
                    Ai33AudioResult.Error("Ses servisi bu cihazı doğrulayamadı.")
                else -> Ai33AudioResult.Error("Sesli rehber bağlantısı kurulamadı.")
            }
        } catch (e: Exception) {
            Ai33AudioResult.Error("Sesli rehber bağlantısı kurulamadı.")
        }
    }

    private suspend fun ensureSignedIn() {
        val auth = FirebaseAuth.getInstance()
        if (auth.currentUser == null) {
            withTimeout(AUTH_TIMEOUT_MS) { auth.signInAnonymously().await() }
        }
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(24)
    }

    companion object {
        private const val PREFS_NAME = "bugunde_doyduk_voice"
        private const val CURRENT_SCHEMA_VERSION = 5
        private const val FUNCTIONS_REGION = "europe-west1"
        private const val FUNCTION_NAME = "ai33Tts"
        private const val CALL_TIMEOUT_SECONDS = 70L
        private const val AUTH_TIMEOUT_MS = 10_000L
        private const val MAX_TEXT_CHARS = 1_200
        private const val MAX_AUDIO_BASE64_CHARS = 6 * 1024 * 1024
        private const val KEY_SCHEMA_VERSION = "ai33_schema_version"
        private const val KEY_AI33_SPEED = "ai33_speed"
        private const val KEY_TTS_RATE = "tts_rate"
        private const val KEY_TTS_PITCH = "tts_pitch"
        private const val KEY_SAMPLE_PATH = "voice_sample_path"
        private const val LEGACY_KEY_BASE_URL = "ai33_base_url"
        private const val LEGACY_KEY_API_KEY = "ai33_api_key"
        private const val LEGACY_KEY_VOICE_ID = "ai33_voice_id"
        private const val LEGACY_KEY_VOICE_NAME = "ai33_voice_name"
        private const val LEGACY_KEY_USE_AI33 = "use_ai33"
    }
}
