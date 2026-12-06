package com.erencakir.bugundedoyduk.data.voice

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.DataOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class VoiceSettings(
    val baseUrl: String = DEFAULT_BASE_URL,
    val apiKey: String = "",
    val voiceId: String = "",
    val voiceName: String = "",
    val modelId: String = DEFAULT_MODEL_ID,
    val useAi33: Boolean = false,
    val ttsRate: Float = 1.0f,
    val ttsPitch: Float = 1.0f,
    val recordedSamplePath: String = ""
) {
    val isAi33Configured: Boolean
        get() = baseUrl.isNotBlank() && apiKey.isNotBlank() && voiceId.isNotBlank()

    companion object {
        const val DEFAULT_BASE_URL = "https://api.ai33.pro"
        const val DEFAULT_MODEL_ID = "eleven_multilingual_v2"
    }
}

data class RemoteVoiceItem(
    val voiceId: String,
    val name: String,
    val category: String = ""
)

sealed interface Ai33VoicesResult {
    data class Success(val voices: List<RemoteVoiceItem>) : Ai33VoicesResult
    data class Error(val message: String) : Ai33VoicesResult
}

sealed interface Ai33AudioResult {
    data class Success(val file: File, val fromCache: Boolean) : Ai33AudioResult
    data class Error(val message: String) : Ai33AudioResult
}

sealed interface Ai33CloneResult {
    data class Success(val voiceId: String, val voiceName: String) : Ai33CloneResult
    data class Error(val message: String) : Ai33CloneResult
}

/**
 * AI33.pro (ve ElevenLabs uyumlu) ses sentezi + ses listeleme + ses klonlama istemcisi.
 * Hem doğrudan MP3/WAV akışını hem de asenkron task_id kuyruğunu (/v1/task/{id}) destekler.
 * Üretilen sesleri cihaz önbelleğinde saklayarak tekrar dinlemede ek kredi harcamaz.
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

    private fun loadSettings(): VoiceSettings = VoiceSettings(
        baseUrl = prefs.getString(KEY_BASE_URL, VoiceSettings.DEFAULT_BASE_URL)
            ?.ifBlank { VoiceSettings.DEFAULT_BASE_URL } ?: VoiceSettings.DEFAULT_BASE_URL,
        apiKey = prefs.getString(KEY_API_KEY, "").orEmpty(),
        voiceId = prefs.getString(KEY_VOICE_ID, "").orEmpty(),
        voiceName = prefs.getString(KEY_VOICE_NAME, "").orEmpty(),
        modelId = prefs.getString(KEY_MODEL_ID, VoiceSettings.DEFAULT_MODEL_ID)
            ?.ifBlank { VoiceSettings.DEFAULT_MODEL_ID } ?: VoiceSettings.DEFAULT_MODEL_ID,
        useAi33 = prefs.getBoolean(KEY_USE_AI33, false),
        ttsRate = prefs.getFloat(KEY_TTS_RATE, 1.0f).coerceIn(0.6f, 1.5f),
        ttsPitch = prefs.getFloat(KEY_TTS_PITCH, 1.0f).coerceIn(0.7f, 1.4f),
        recordedSamplePath = prefs.getString(KEY_SAMPLE_PATH, "").orEmpty()
    )

    fun saveSettings(updated: VoiceSettings) {
        val cleaned = updated.copy(
            baseUrl = updated.baseUrl.trim().trimEnd('/').ifBlank { VoiceSettings.DEFAULT_BASE_URL },
            apiKey = updated.apiKey.trim(),
            voiceId = updated.voiceId.trim(),
            voiceName = updated.voiceName.trim(),
            modelId = updated.modelId.trim().ifBlank { VoiceSettings.DEFAULT_MODEL_ID },
            ttsRate = updated.ttsRate.coerceIn(0.6f, 1.5f),
            ttsPitch = updated.ttsPitch.coerceIn(0.7f, 1.4f)
        )
        prefs.edit()
            .putString(KEY_BASE_URL, cleaned.baseUrl)
            .putString(KEY_API_KEY, cleaned.apiKey)
            .putString(KEY_VOICE_ID, cleaned.voiceId)
            .putString(KEY_VOICE_NAME, cleaned.voiceName)
            .putString(KEY_MODEL_ID, cleaned.modelId)
            .putBoolean(KEY_USE_AI33, cleaned.useAi33)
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

    suspend fun fetchVoices(
        baseUrlOverride: String = _settings.value.baseUrl,
        apiKeyOverride: String = _settings.value.apiKey
    ): Ai33VoicesResult = withContext(Dispatchers.IO) {
        val base = baseUrlOverride.trim().trimEnd('/')
        val key = apiKeyOverride.trim()
        if (base.isBlank() || key.isBlank()) {
            return@withContext Ai33VoicesResult.Error("Ses listesini almak için önce AI33 API anahtarınızı girin.")
        }
        try {
            val conn = (URL("$base/v1/voices").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 12_000
                setRequestProperty("xi-api-key", key)
                setRequestProperty("Accept", "application/json")
            }
            try {
                val code = conn.responseCode
                val body = readBody(conn, code in 200..299)
                if (code !in 200..299) {
                    return@withContext Ai33VoicesResult.Error("AI33 ses listesi alınamadı (HTTP $code): ${extractError(body)}")
                }
                val voices = parseVoicesJson(body)
                if (voices.isEmpty()) {
                    Ai33VoicesResult.Error("Hesabınızda kayıtlı ses bulunamadı veya ses ID'nizi elle girebilirsiniz.")
                } else {
                    Ai33VoicesResult.Success(voices)
                }
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            Ai33VoicesResult.Error("AI33 bağlantısı kurulamadı: ${e.localizedMessage ?: "İnternet bağlantınızı kontrol edin."}")
        }
    }

    suspend fun synthesizeSpeech(
        text: String,
        settingsOverride: VoiceSettings = _settings.value
    ): Ai33AudioResult = withContext(Dispatchers.IO) {
        val cfg = settingsOverride
        if (!cfg.isAi33Configured) {
            return@withContext Ai33AudioResult.Error("AI33 API anahtarı ve seçili Voice ID tanımlı değil.")
        }
        val cleanText = text.trim()
        if (cleanText.isBlank()) {
            return@withContext Ai33AudioResult.Error("Okunacak metin boş.")
        }

        val cacheKey = sha256("${cfg.baseUrl}|${cfg.voiceId}|${cfg.modelId}|$cleanText")
        val cachedFile = File(audioCacheDir, "$cacheKey.mp3")
        if (cachedFile.exists() && cachedFile.length() > 1024L) {
            return@withContext Ai33AudioResult.Success(cachedFile, fromCache = true)
        }

        try {
            val endpoint = "${cfg.baseUrl}/v1/text-to-speech/${cfg.voiceId}"
            val payload = JSONObject().apply {
                put("text", cleanText)
                put("model_id", cfg.modelId)
                put("with_transcript", false)
            }.toString()

            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 12_000
                readTimeout = 25_000
                setRequestProperty("xi-api-key", cfg.apiKey)
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "audio/mpeg, application/json")
            }

            try {
                conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                val contentType = conn.contentType.orEmpty().lowercase()

                if (code !in 200..299) {
                    val errBody = readBody(conn, false)
                    return@withContext Ai33AudioResult.Error("AI33 ses üretemedi (HTTP $code): ${extractError(errBody)}")
                }

                if (contentType.contains("audio") || contentType.contains("octet-stream")) {
                    conn.inputStream.use { input ->
                        cachedFile.outputStream().use { out -> input.copyTo(out) }
                    }
                    if (cachedFile.length() > 512L) {
                        return@withContext Ai33AudioResult.Success(cachedFile, fromCache = false)
                    }
                    cachedFile.delete()
                    return@withContext Ai33AudioResult.Error("AI33 boş ses verisi döndürdü.")
                }

                val jsonBody = readBody(conn, true)
                val obj = runCatching { JSONObject(jsonBody) }.getOrNull()
                    ?: return@withContext Ai33AudioResult.Error("AI33 yanıtı okunamadı.")

                // 1) Doğrudan audio_url döndüyse indir
                val directUrl = extractAudioUrl(obj)
                if (!directUrl.isNullOrBlank()) {
                    return@withContext downloadAudioFile(directUrl, cfg.apiKey, cachedFile)
                }

                // 2) Asenkron task_id döndüyse /v1/task/{task_id} üzerinden bekle
                val taskId = extractTaskId(obj)
                if (!taskId.isNullOrBlank()) {
                    return@withContext pollTaskAndDownload(cfg.baseUrl, cfg.apiKey, taskId, cachedFile)
                }

                Ai33AudioResult.Error("AI33 yanıtında ses bağlantısı bulunamadı: ${extractError(jsonBody)}")
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            Ai33AudioResult.Error("AI33 ses isteği başarısız: ${e.localizedMessage ?: "Bağlantı hatası"}")
        }
    }

    suspend fun cloneVoiceFromSample(
        voiceName: String,
        sampleFile: File,
        settingsOverride: VoiceSettings = _settings.value
    ): Ai33CloneResult = withContext(Dispatchers.IO) {
        val cfg = settingsOverride
        if (cfg.apiKey.isBlank()) {
            return@withContext Ai33CloneResult.Error("Ses klonlamak için önce AI33 API anahtarınızı girin.")
        }
        if (!sampleFile.exists() || sampleFile.length() < 2048L) {
            return@withContext Ai33CloneResult.Error("Önce en az birkaç saniyelik kendi ses örneğinizi kaydedin.")
        }
        val cleanName = voiceName.trim().ifBlank { "Benim Şef Sesim" }
        val boundary = "----BugundeDoydukVoice${System.currentTimeMillis()}"
        try {
            val conn = (URL("${cfg.baseUrl}/v1/voices/add").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 45_000
                setRequestProperty("xi-api-key", cfg.apiKey)
                setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
                setRequestProperty("Accept", "application/json")
            }
            try {
                DataOutputStream(conn.outputStream).use { out ->
                    out.writeBytes("--$boundary\r\n")
                    out.writeBytes("Content-Disposition: form-data; name=\"name\"\r\n\r\n")
                    out.write(cleanName.toByteArray(Charsets.UTF_8))
                    out.writeBytes("\r\n")

                    out.writeBytes("--$boundary\r\n")
                    out.writeBytes("Content-Disposition: form-data; name=\"files\"; filename=\"${sampleFile.name}\"\r\n")
                    out.writeBytes("Content-Type: audio/mp4\r\n\r\n")
                    sampleFile.inputStream().use { input -> input.copyTo(out) }
                    out.writeBytes("\r\n--$boundary--\r\n")
                    out.flush()
                }
                val code = conn.responseCode
                val body = readBody(conn, code in 200..299)
                if (code !in 200..299) {
                    return@withContext Ai33CloneResult.Error("Ses klonlama isteği reddedildi (HTTP $code): ${extractError(body)}")
                }
                val obj = runCatching { JSONObject(body) }.getOrNull()
                val newVoiceId = obj?.optString("voice_id")?.takeIf { it.isNotBlank() }
                    ?: obj?.optJSONObject("data")?.optString("voice_id")?.takeIf { it.isNotBlank() }
                    ?: obj?.optString("id")?.takeIf { it.isNotBlank() }
                if (newVoiceId.isNullOrBlank()) {
                    return@withContext Ai33CloneResult.Error("Sunucudan voice_id dönmedi: ${extractError(body)}")
                }
                saveSettings(
                    cfg.copy(
                        voiceId = newVoiceId,
                        voiceName = cleanName,
                        useAi33 = true
                    )
                )
                Ai33CloneResult.Success(voiceId = newVoiceId, voiceName = cleanName)
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            Ai33CloneResult.Error("Ses klonlanamadı: ${e.localizedMessage ?: "Bağlantı hatası"}")
        }
    }

    private suspend fun pollTaskAndDownload(
        baseUrl: String,
        apiKey: String,
        taskId: String,
        targetFile: File
    ): Ai33AudioResult {
        repeat(25) {
            delay(1_200L)
            val conn = (URL("$baseUrl/v1/task/$taskId").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 12_000
                setRequestProperty("xi-api-key", apiKey)
                setRequestProperty("Accept", "application/json")
            }
            try {
                val code = conn.responseCode
                val body = readBody(conn, code in 200..299)
                if (code in 200..299) {
                    val obj = runCatching { JSONObject(body) }.getOrNull()
                    if (obj != null) {
                        val status = obj.optString("status").lowercase()
                        val audioUrl = extractAudioUrl(obj)
                        if (!audioUrl.isNullOrBlank()) {
                            return downloadAudioFile(audioUrl, apiKey, targetFile)
                        }
                        if (status == "error" || status == "failed") {
                            return Ai33AudioResult.Error("AI33 ses üretimi başarısız oldu: ${extractError(body)}")
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }
        }
        return Ai33AudioResult.Error("AI33 ses üretimi zaman aşımına uğradı. Tekrar deneyin.")
    }

    private fun downloadAudioFile(audioUrl: String, apiKey: String, targetFile: File): Ai33AudioResult {
        val conn = (URL(audioUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 20_000
            if (audioUrl.contains("ai33.pro", ignoreCase = true)) {
                setRequestProperty("xi-api-key", apiKey)
            }
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                Ai33AudioResult.Error("Üretilen ses dosyası indirilemedi (HTTP $code).")
            } else {
                conn.inputStream.use { input ->
                    targetFile.outputStream().use { out -> input.copyTo(out) }
                }
                if (targetFile.length() > 512L) {
                    Ai33AudioResult.Success(targetFile, fromCache = false)
                } else {
                    targetFile.delete()
                    Ai33AudioResult.Error("İndirilen ses dosyası boş.")
                }
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun parseVoicesJson(body: String): List<RemoteVoiceItem> {
        val out = mutableListOf<RemoteVoiceItem>()
        val root = runCatching { JSONObject(body) }.getOrNull()
        val array: JSONArray? = when {
            root?.has("voices") == true -> root.optJSONArray("voices")
            root?.has("data") == true -> root.optJSONArray("data")
            body.trim().startsWith("[") -> runCatching { JSONArray(body) }.getOrNull()
            else -> null
        }
        if (array != null) {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val id = item.optString("voice_id").ifBlank { item.optString("id") }
                val name = item.optString("name").ifBlank { id }
                val category = item.optString("category")
                if (id.isNotBlank()) {
                    out.add(RemoteVoiceItem(voiceId = id, name = name, category = category))
                }
            }
        }
        return out
    }

    private fun extractAudioUrl(obj: JSONObject): String? {
        val candidates = listOf(
            obj.optString("audio_url"),
            obj.optJSONObject("data")?.optString("audio_url").orEmpty(),
            obj.optJSONObject("metadata")?.optString("audio_url").orEmpty(),
            obj.optJSONObject("result")?.optString("audio_url").orEmpty(),
            obj.optString("url")
        )
        return candidates.firstOrNull { it.startsWith("http", ignoreCase = true) }
    }

    private fun extractTaskId(obj: JSONObject): String? {
        val candidates = listOf(
            obj.optString("task_id"),
            obj.optJSONObject("data")?.optString("task_id").orEmpty(),
            obj.optString("id")
        )
        return candidates.firstOrNull { it.isNotBlank() }
    }

    private fun extractError(raw: String): String {
        val obj = runCatching { JSONObject(raw) }.getOrNull()
        val msg = obj?.optString("message")?.takeIf { it.isNotBlank() }
            ?: obj?.optJSONObject("detail")?.optString("message")?.takeIf { it.isNotBlank() }
            ?: obj?.optString("detail")?.takeIf { it.isNotBlank() }
            ?: obj?.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
            ?: raw.take(120)
        return msg.ifBlank { "Bilinmeyen hata" }
    }

    private fun readBody(conn: HttpURLConnection, isSuccess: Boolean): String {
        val stream = if (isSuccess) conn.inputStream else (conn.errorStream ?: conn.inputStream)
        return stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(24)
    }

    companion object {
        private const val PREFS_NAME = "bugunde_doyduk_voice"
        private const val KEY_BASE_URL = "ai33_base_url"
        private const val KEY_API_KEY = "ai33_api_key"
        private const val KEY_VOICE_ID = "ai33_voice_id"
        private const val KEY_VOICE_NAME = "ai33_voice_name"
        private const val KEY_MODEL_ID = "ai33_model_id"
        private const val KEY_USE_AI33 = "use_ai33"
        private const val KEY_TTS_RATE = "tts_rate"
        private const val KEY_TTS_PITCH = "tts_pitch"
        private const val KEY_SAMPLE_PATH = "voice_sample_path"
    }
}
