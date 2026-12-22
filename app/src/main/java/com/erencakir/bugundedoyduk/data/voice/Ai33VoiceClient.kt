package com.erencakir.bugundedoyduk.data.voice

import android.content.Context
import com.erencakir.bugundedoyduk.BuildConfig
import com.erencakir.bugundedoyduk.data.security.AppIntegrityGuard
import com.erencakir.bugundedoyduk.domain.NetworkSecurityPolicy
import com.erencakir.bugundedoyduk.domain.RuntimeSecretVault
import com.google.firebase.FirebaseApp
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.DataOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.Proxy
import java.net.URL
import java.security.MessageDigest
import java.util.Locale
import javax.net.ssl.HttpsURLConnection

data class VoiceSettings(
    val baseUrl: String = DEFAULT_BASE_URL,
    val apiKey: String = "",
    val voiceId: String = "",
    val voiceName: String = "",
    val modelId: String = DEFAULT_MODEL_ID,
    val ai33Speed: Float = DEFAULT_SPEED,
    val useAi33: Boolean = false,
    val ttsRate: Float = 1.0f,
    val ttsPitch: Float = 1.0f,
    val recordedSamplePath: String = ""
) {
    val isAi33Configured: Boolean
        get() = baseUrl.isNotBlank() && apiKey.isNotBlank() && voiceId.isNotBlank()

    val isV3ProviderVoice: Boolean
        get() = V3_PREFIXES.any { voiceId.startsWith(it, ignoreCase = true) } ||
            baseUrl.contains("ai33.pro", ignoreCase = true)

    companion object {
        const val DEFAULT_BASE_URL = "https://api.ai33.pro"
        const val DEFAULT_MODEL_ID = "eleven_multilingual_v2"
        const val DEFAULT_SPEED = 1.00f
        val V3_PREFIXES = listOf(
            "elevenlabs_",
            "minimax_",
            "clone_",
            "edge_",
            "kokoro_",
            "vbee_"
        )
    }
}

data class RemoteVoiceItem(
    val voiceId: String,
    val name: String,
    val category: String = "",
    val description: String = ""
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
 * AI33.pro V3 (Fish Audio, ElevenLabs, MiniMax, Clone vb.) ve ElevenLabs uyumlu ses istemcisi.
 * - V3 uç noktası: POST /v3/text-to-speech (multipart/form-data: voice_id, text, speed, with_transcript)
 * - Görev sorgulama: GET /v1/task/{task_id} -> metadata.audio_url (cdn.ai33.pro MP3)
 * - Üretilen sesleri cihazda SHA-256 ile önbellekler; tekrar dinlemede ek kredi harcamaz.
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

    private fun resolveVaultSecret(hexVault: String): String {
        if (hexVault.isBlank()) return ""
        if (!AppIntegrityGuard.isAuthenticInstall(appContext)) return ""
        val certs = AppIntegrityGuard.getRuntimeVaultCerts(appContext)
        return runCatching {
            RuntimeSecretVault.decryptFromHex(
                hexVault = hexVault,
                runtimePackageName = appContext.packageName,
                runtimeCertSha256List = certs
            )
        }.getOrDefault("")
    }

    private fun openSecureVoiceConnection(endpoint: String): HttpsURLConnection {
        if (!AppIntegrityGuard.isAuthenticInstall(appContext)) {
            throw SecurityException("Bütünlük doğrulaması başarısız.")
        }
        if (!NetworkSecurityPolicy.isAllowedVoiceUrl(endpoint)) {
            throw SecurityException("İzin verilmeyen ses sunucusu engellendi.")
        }
        val sysHost = System.getProperty("https.proxyHost") ?: System.getProperty("http.proxyHost")
        val sysPort = (System.getProperty("https.proxyPort") ?: System.getProperty("http.proxyPort"))?.toIntOrNull()
        val useDirect = NetworkSecurityPolicy.isSuspiciousMitmProxy(sysHost, sysPort)
        val urlObj = URL(endpoint)
        val raw = if (useDirect) urlObj.openConnection(Proxy.NO_PROXY) else urlObj.openConnection()
        return (raw as HttpsURLConnection).apply {
            instanceFollowRedirects = false
        }
    }

    private fun pruneAudioCacheIfNeeded(maxFiles: Int = 40) {
        runCatching {
            val files = audioCacheDir.listFiles()?.sortedByDescending { it.lastModified() } ?: return
            if (files.size > maxFiles) {
                files.drop(maxFiles).forEach { it.delete() }
            }
        }
    }

    private fun loadSettings(): VoiceSettings {
        val defaultBase = BuildConfig.DEFAULT_AI33_BASE_URL.ifBlank { VoiceSettings.DEFAULT_BASE_URL }
        val defaultKey = resolveVaultSecret(BuildConfig.DEFAULT_AI33_KEY_VAULT)
        val defaultVoiceId = resolveVaultSecret(BuildConfig.DEFAULT_AI33_VOICE_VAULT)
        val defaultSpeed = BuildConfig.DEFAULT_AI33_SPEED.toFloatOrNull()?.coerceIn(0.5f, 1.5f)
            ?: VoiceSettings.DEFAULT_SPEED
        val hasBuiltInVoice = BuildConfig.DEFAULT_AI33_USE_REMOTE &&
            defaultKey.isNotBlank() &&
            defaultVoiceId.isNotBlank()

        // Eski çoklu ses seçimlerini, eski hız/önbellek verilerini temizleyip temiz 1.00x tek sese kilitle
        if (prefs.getInt(KEY_SCHEMA_VERSION, 0) < CURRENT_SCHEMA_VERSION) {
            clearAudioCache()
            prefs.edit()
                .putInt(KEY_SCHEMA_VERSION, CURRENT_SCHEMA_VERSION)
                .remove(KEY_VOICE_ID)
                .remove(KEY_VOICE_NAME)
                .remove(KEY_USE_AI33)
                .remove(KEY_API_KEY)
                .remove(KEY_BASE_URL)
                .remove(KEY_AI33_SPEED)
                .remove(KEY_TTS_RATE)
                .remove(KEY_TTS_PITCH)
                .apply()
        }

        val savedSpeed = prefs.getFloat(KEY_AI33_SPEED, defaultSpeed).coerceIn(0.5f, 1.5f)

        return VoiceSettings(
            baseUrl = defaultBase,
            apiKey = defaultKey,
            voiceId = defaultVoiceId,
            voiceName = "Ses",
            modelId = VoiceSettings.DEFAULT_MODEL_ID,
            ai33Speed = savedSpeed,
            useAi33 = hasBuiltInVoice,
            ttsRate = prefs.getFloat(KEY_TTS_RATE, savedSpeed).coerceIn(0.6f, 1.5f),
            ttsPitch = prefs.getFloat(KEY_TTS_PITCH, 1.0f).coerceIn(0.7f, 1.4f),
            recordedSamplePath = prefs.getString(KEY_SAMPLE_PATH, "").orEmpty()
        )
    }

    fun saveSettings(updated: VoiceSettings) {
        val defaultBase = BuildConfig.DEFAULT_AI33_BASE_URL.ifBlank { VoiceSettings.DEFAULT_BASE_URL }
        val defaultKey = resolveVaultSecret(BuildConfig.DEFAULT_AI33_KEY_VAULT)
        val defaultVoiceId = resolveVaultSecret(BuildConfig.DEFAULT_AI33_VOICE_VAULT)
        val hasBuiltInVoice = BuildConfig.DEFAULT_AI33_USE_REMOTE &&
            defaultKey.isNotBlank() &&
            defaultVoiceId.isNotBlank()

        val cleaned = updated.copy(
            baseUrl = defaultBase,
            apiKey = defaultKey,
            voiceId = defaultVoiceId,
            voiceName = "Ses",
            modelId = VoiceSettings.DEFAULT_MODEL_ID,
            ai33Speed = updated.ai33Speed.coerceIn(0.5f, 1.5f),
            useAi33 = hasBuiltInVoice,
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

    suspend fun fetchCredits(
        baseUrlOverride: String = _settings.value.baseUrl,
        apiKeyOverride: String = _settings.value.apiKey
    ): Int? = withContext(Dispatchers.IO) {
        val base = baseUrlOverride.trim().trimEnd('/')
        val key = apiKeyOverride.trim()
        if (base.isBlank() || key.isBlank()) return@withContext null
        runCatching {
            val conn = openSecureVoiceConnection("$base/v1/credits").apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("xi-api-key", key)
                setRequestProperty("User-Agent", MOBILE_USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }
            try {
                if (conn.responseCode in 200..299) {
                    val obj = JSONObject(readBody(conn, true))
                    if (obj.has("credits")) obj.optInt("credits", -1).takeIf { it >= 0 } else null
                } else null
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    fun updateRecordedSample(path: String) {
        saveSettings(_settings.value.copy(recordedSamplePath = path))
    }

    fun clearAudioCache() {
        audioCacheDir.listFiles()?.forEach { it.delete() }
    }

    suspend fun fetchVoices(
        baseUrlOverride: String = _settings.value.baseUrl,
        apiKeyOverride: String = _settings.value.apiKey,
        provider: String = "fishaudio",
        searchQuery: String = "tr"
    ): Ai33VoicesResult = withContext(Dispatchers.IO) {
        val base = baseUrlOverride.trim().trimEnd('/')
        val key = apiKeyOverride.trim()
        if (base.isBlank() || key.isBlank()) {
            return@withContext Ai33VoicesResult.Error("Ses listesini almak için önce AI33 API anahtarınızı girin.")
        }
        val encodedProvider = java.net.URLEncoder.encode(provider.trim().take(32), "UTF-8")
        val encodedSearch = java.net.URLEncoder.encode(searchQuery.trim().take(64), "UTF-8")
        val endpoint = if (base.contains("ai33.pro", ignoreCase = true)) {
            if (encodedSearch.isNotBlank()) {
                "$base/v3/voices?provider=$encodedProvider&search=$encodedSearch&page_size=30"
            } else {
                "$base/v3/voices?provider=$encodedProvider&page_size=30"
            }
        } else {
            "$base/v1/voices"
        }
        try {
            val conn = openSecureVoiceConnection(endpoint).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 12_000
                setRequestProperty("xi-api-key", key)
                setRequestProperty("User-Agent", MOBILE_USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }
            try {
                val code = conn.responseCode
                val body = readBody(conn, code in 200..299)
                if (code !in 200..299) {
                    return@withContext Ai33VoicesResult.Error("AI33 ses listesi alınamadı (HTTP $code): ${extractError(body)}")
                }
                val parsed = parseVoicesJson(body)
                val voices = parsed.sortedWith(
                    compareByDescending<RemoteVoiceItem> { it.category.equals("tr", ignoreCase = true) }
                        .thenByDescending {
                            it.name.contains("türk", ignoreCase = true) ||
                                it.name.contains("turk", ignoreCase = true) ||
                                it.description.contains("turkish", ignoreCase = true) ||
                                it.description.contains("türkçe", ignoreCase = true)
                        }
                )
                if (voices.isEmpty()) {
                    Ai33VoicesResult.Error("Ses bulunamadı; seçili Voice ID'yi doğrudan girebilirsiniz.")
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
        val cleanText = text.trim()
        if (cleanText.isBlank()) {
            return@withContext Ai33AudioResult.Error("Okunacak metin boş.")
        }

        val speedStr = String.format(Locale.US, "%.2f", cfg.ai33Speed.coerceIn(0.7f, 1.3f))
        val cacheKey = sha256("${if (cfg.isAi33Configured) cfg.baseUrl else "proxy"}|${cfg.voiceId}|$speedStr|${cfg.modelId}|$cleanText")
        val cachedFile = File(audioCacheDir, "$cacheKey.bin")
        if (cachedFile.exists() && cachedFile.length() > 1024L) {
            return@withContext Ai33AudioResult.Success(cachedFile, fromCache = true)
        }
        pruneAudioCacheIfNeeded()

        // SIFIR-SIR SUNUCU PROXY'Sİ: İstemcide API anahtarı yoksa App Check korumalı Cloud Function (ttsProxy) kullanılır
        if (!cfg.isAi33Configured) {
            return@withContext synthesizeViaServerProxy(cleanText, cfg.ai33Speed.coerceIn(0.7f, 1.3f), cachedFile)
        }

        if (cfg.isV3ProviderVoice) {
            synthesizeViaV3Multipart(cfg, cleanText, speedStr, cachedFile)
        } else {
            synthesizeViaLegacyV1Json(cfg, cleanText, cachedFile)
        }
    }

    private suspend fun synthesizeViaServerProxy(
        cleanText: String,
        speed: Float,
        cachedFile: File
    ): Ai33AudioResult {
        if (!AppIntegrityGuard.isAuthenticInstall(appContext)) {
            return Ai33AudioResult.Error("Bütünlük doğrulaması başarısız.")
        }
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            return Ai33AudioResult.Error("Sunucu ses servisi yapılandırılmamış.")
        }
        return runCatching {
            val payload = hashMapOf(
                "text" to cleanText.take(600),
                "speed" to speed.toDouble()
            )
            val result = FirebaseFunctions.getInstance("europe-west3")
                .getHttpsCallable("ttsProxy")
                .call(payload)
                .await()
            val data = result.getData() as? Map<*, *>
            val audioUrl = data?.get("audioUrl")?.toString()?.trim().orEmpty()
            if (audioUrl.isBlank()) {
                Ai33AudioResult.Error("Sunucu ses adresi alınamadı.")
            } else {
                downloadAudioFile(audioUrl, cachedFile)
            }
        }.getOrElse {
            Ai33AudioResult.Error("Sunucu ses proxy bağlantısı şu an aktif değil.")
        }
    }

    private suspend fun synthesizeViaV3Multipart(
        cfg: VoiceSettings,
        cleanText: String,
        speedStr: String,
        cachedFile: File
    ): Ai33AudioResult {
        val boundary = "----BddAi33V3_${System.currentTimeMillis()}"
        return try {
            val endpoint = "${cfg.baseUrl}/v3/text-to-speech"
            val conn = openSecureVoiceConnection(endpoint).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 12_000
                readTimeout = 25_000
                setRequestProperty("xi-api-key", cfg.apiKey)
                setRequestProperty("User-Agent", MOBILE_USER_AGENT)
                setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
                setRequestProperty("Accept", "application/json, audio/mpeg")
            }
            try {
                DataOutputStream(conn.outputStream).use { out ->
                    writeFormField(out, boundary, "voice_id", cfg.voiceId)
                    writeFormField(out, boundary, "text", cleanText)
                    writeFormField(out, boundary, "speed", speedStr)
                    writeFormField(out, boundary, "with_transcript", "false")
                    out.writeBytes("--$boundary--\r\n")
                    out.flush()
                }
                handleTtsResponse(conn, cfg, cachedFile)
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            Ai33AudioResult.Error("Sesli rehber bağlantısı kurulamadı.")
        }
    }

    private suspend fun synthesizeViaLegacyV1Json(
        cfg: VoiceSettings,
        cleanText: String,
        cachedFile: File
    ): Ai33AudioResult {
        return try {
            val endpoint = "${cfg.baseUrl}/v1/text-to-speech/${cfg.voiceId}"
            val payload = JSONObject().apply {
                put("text", cleanText)
                put("model_id", cfg.modelId)
                put("with_transcript", false)
            }.toString()

            val conn = openSecureVoiceConnection(endpoint).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 12_000
                readTimeout = 25_000
                setRequestProperty("xi-api-key", cfg.apiKey)
                setRequestProperty("User-Agent", MOBILE_USER_AGENT)
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "audio/mpeg, application/json")
            }
            try {
                conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                handleTtsResponse(conn, cfg, cachedFile)
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            Ai33AudioResult.Error("Ses isteği başarısız: ${e.localizedMessage ?: "Bağlantı hatası"}")
        }
    }

    private suspend fun handleTtsResponse(
        conn: HttpURLConnection,
        cfg: VoiceSettings,
        cachedFile: File
    ): Ai33AudioResult {
        val code = conn.responseCode
        val contentType = conn.contentType.orEmpty().lowercase()

        if (code !in 200..299) {
            val errBody = readBody(conn, false)
            return Ai33AudioResult.Error("AI33 HTTP $code: ${extractError(errBody)}")
        }

        if (contentType.contains("audio") || contentType.contains("octet-stream")) {
            conn.inputStream.use { input ->
                cachedFile.outputStream().use { out ->
                    NetworkSecurityPolicy.copyBoundedBytes(input, out)
                }
            }
            if (cachedFile.length() > 512L) {
                return Ai33AudioResult.Success(cachedFile, fromCache = false)
            }
            cachedFile.delete()
            return Ai33AudioResult.Error("Ses verisi alınamadı.")
        }

        val jsonBody = readBody(conn, true)
        val obj = runCatching { JSONObject(jsonBody) }.getOrNull()
            ?: return Ai33AudioResult.Error("Ses yanıtı okunamadı.")

        val directUrl = extractAudioUrl(obj)
        if (!directUrl.isNullOrBlank()) {
            return downloadAudioFile(directUrl, cachedFile)
        }

        val taskId = extractTaskId(obj)
        if (!taskId.isNullOrBlank()) {
            return pollTaskAndDownload(cfg.baseUrl, cfg.apiKey, taskId, cachedFile)
        }

        return Ai33AudioResult.Error("Ses bağlantısı alınamadı.")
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
        if (sampleFile.length() > MAX_UPLOAD_SAMPLE_BYTES) {
            return@withContext Ai33CloneResult.Error("Ses örneği 5 MB güvenlik sınırını aşıyor.")
        }
        val cleanName = voiceName.replace(Regex("[\\r\\n\\u0000-\\u001F]"), " ").trim().take(48).ifBlank { "Benim Şef Sesim" }
        val safeFilename = sampleFile.name.replace(Regex("[^A-Za-z0-9._-]"), "_").take(64).ifBlank { "sample.m4a" }
        val boundary = "----BugundeDoydukVoice${System.currentTimeMillis()}"
        try {
            val conn = openSecureVoiceConnection("${cfg.baseUrl}/v1/voices/add").apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 45_000
                setRequestProperty("xi-api-key", cfg.apiKey)
                setRequestProperty("User-Agent", MOBILE_USER_AGENT)
                setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
                setRequestProperty("Accept", "application/json")
            }
            try {
                DataOutputStream(conn.outputStream).use { out ->
                    writeFormField(out, boundary, "name", cleanName)
                    out.writeBytes("--$boundary\r\n")
                    out.writeBytes("Content-Disposition: form-data; name=\"files\"; filename=\"$safeFilename\"\r\n")
                    out.writeBytes("Content-Type: audio/mp4\r\n\r\n")
                    sampleFile.inputStream().use { input ->
                        NetworkSecurityPolicy.copyBoundedBytes(input, out, maxBytes = MAX_UPLOAD_SAMPLE_BYTES.toInt())
                    }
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
        val cleanTaskId = taskId.trim()
        if (!SAFE_TASK_ID_REGEX.matches(cleanTaskId)) {
            return Ai33AudioResult.Error("Geçersiz ses görev kimliği reddedildi.")
        }
        val encodedTaskId = java.net.URLEncoder.encode(cleanTaskId, "UTF-8")
        repeat(25) {
            delay(1_100L)
            val conn = openSecureVoiceConnection("$baseUrl/v1/task/$encodedTaskId").apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 12_000
                setRequestProperty("xi-api-key", apiKey)
                setRequestProperty("User-Agent", MOBILE_USER_AGENT)
                setRequestProperty("Content-Type", "application/json")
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
                        if (!audioUrl.isNullOrBlank() && (status == "done" || status == "completed" || status == "success")) {
                            return downloadAudioFile(audioUrl, targetFile)
                        }
                        if (status == "error" || status == "failed") {
                            val errMsg = obj.optString("error_message").ifBlank { obj.optString("message") }
                            return Ai33AudioResult.Error(
                                if (errMsg.isNotBlank()) "AI33 hatası: $errMsg" else "AI33 ses hazırlanamadı."
                            )
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }
        }
        return Ai33AudioResult.Error("Ses hazırlama zaman aşımına uğradı.")
    }

    private fun downloadAudioFile(audioUrl: String, targetFile: File): Ai33AudioResult {
        val conn = openSecureVoiceConnection(audioUrl).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 20_000
            setRequestProperty("User-Agent", MOBILE_USER_AGENT)
            setRequestProperty("Accept", "audio/mpeg, audio/*;q=0.9, */*;q=0.8")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                Ai33AudioResult.Error("Üretilen ses dosyası indirilemedi (HTTP $code).")
            } else {
                conn.inputStream.use { input ->
                    targetFile.outputStream().use { out ->
                        NetworkSecurityPolicy.copyBoundedBytes(input, out)
                    }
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

    private fun writeFormField(
        out: DataOutputStream,
        boundary: String,
        name: String,
        value: String
    ) {
        out.writeBytes("--$boundary\r\n")
        out.writeBytes("Content-Disposition: form-data; name=\"$name\"\r\n\r\n")
        out.write(value.toByteArray(Charsets.UTF_8))
        out.writeBytes("\r\n")
    }

    private fun parseVoicesJson(body: String): List<RemoteVoiceItem> {
        val out = mutableListOf<RemoteVoiceItem>()
        val root = runCatching { JSONObject(body) }.getOrNull()
        val array: JSONArray? = when {
            root?.has("data") == true -> root.optJSONArray("data")
            root?.has("voices") == true -> root.optJSONArray("voices")
            body.trim().startsWith("[") -> runCatching { JSONArray(body) }.getOrNull()
            else -> null
        }
        if (array != null) {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val id = item.optString("voice_id").ifBlank { item.optString("id") }
                val name = item.optString("name").ifBlank { id }
                val category = item.optString("language").ifBlank { item.optString("category") }
                val description = item.optString("description")
                if (id.isNotBlank()) {
                    out.add(RemoteVoiceItem(voiceId = id, name = name, category = category, description = description))
                }
            }
        }
        return out
    }

    private fun extractAudioUrl(obj: JSONObject): String? {
        val candidates = listOf(
            obj.optJSONObject("metadata")?.optString("audio_url").orEmpty(),
            obj.optString("audio_url"),
            obj.optJSONObject("data")?.optString("audio_url").orEmpty(),
            obj.optJSONObject("result")?.optString("audio_url").orEmpty(),
            obj.optString("url")
        )
        return candidates.firstOrNull { NetworkSecurityPolicy.isAllowedVoiceUrl(it) }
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
        val msg = obj?.optString("error_message")?.takeIf { it.isNotBlank() }
            ?: obj?.optString("message")?.takeIf { it.isNotBlank() }
            ?: obj?.optJSONObject("detail")?.optString("message")?.takeIf { it.isNotBlank() }
            ?: obj?.optString("detail")?.takeIf { it.isNotBlank() }
            ?: obj?.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
            ?: raw.take(120)
        return msg.ifBlank { "Bilinmeyen hata" }
    }

    private fun readBody(conn: HttpURLConnection, isSuccess: Boolean): String {
        val stream = if (isSuccess) conn.inputStream else (conn.errorStream ?: conn.inputStream)
        return stream?.use { NetworkSecurityPolicy.readBoundedUtf8(it) }.orEmpty()
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(24)
    }

    companion object {
        private val SAFE_TASK_ID_REGEX = Regex("^[A-Za-z0-9_-]{1,128}$")
        private const val MAX_UPLOAD_SAMPLE_BYTES = 5L * 1024L * 1024L
        private const val PREFS_NAME = "bugunde_doyduk_voice"
        private const val CURRENT_SCHEMA_VERSION = 5
        private const val KEY_SCHEMA_VERSION = "ai33_schema_version"
        private const val KEY_BASE_URL = "ai33_base_url"
        private const val KEY_API_KEY = "ai33_api_key"
        private const val KEY_VOICE_ID = "ai33_voice_id"
        private const val KEY_VOICE_NAME = "ai33_voice_name"
        private const val KEY_MODEL_ID = "ai33_model_id"
        private const val KEY_AI33_SPEED = "ai33_speed"
        private const val KEY_USE_AI33 = "use_ai33"
        private const val KEY_TTS_RATE = "tts_rate"
        private const val KEY_TTS_PITCH = "tts_pitch"
        private const val KEY_SAMPLE_PATH = "voice_sample_path"
        private const val MOBILE_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
    }
}
