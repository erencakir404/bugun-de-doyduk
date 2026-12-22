package com.erencakir.bugundedoyduk.data.voice

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

/**
 * Sesli asistan konuşurken (karşılama veya yanıt okurken) kullanıcının sözünü
 * donanımsal yankı engelleme (AEC) ve gürültü bastırma (NS) ile algılayıp
 * asistanın kendi sesini ANINDA kesmesini (barge-in) sağlayan hafif dedektör.
 *
 * - Yalnızca TTS aktifken ve kullanıcı asistan panelindeyken çalışır.
 * - Uygulamanın kendi hoparlör yankısına karşı AEC + 280 ms ilk ısınma penceresi +
 *   dinamik ortam gürültüsü tabanı + insan sesi ZCR aralığı + 4 ardışık çerçeve
 *   onayı kullanır (tek tıkırtı/müzik/uzak ortam uğultusuyla tetiklenmez).
 */
class VoiceBargeInDetector(
    context: Context,
    private val onUserSpeechDetected: () -> Unit
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val running = AtomicBoolean(false)
    private var workerThread: Thread? = null

    fun hasAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    fun start() {
        if (!hasAudioPermission()) return
        if (!running.compareAndSet(false, true)) return
        workerThread = Thread({ runCaptureLoop() }, "VoiceBargeInThread").apply {
            priority = Thread.NORM_PRIORITY
            start()
        }
    }

    fun stop() {
        if (!running.compareAndSet(true, false)) return
        workerThread?.interrupt()
        workerThread = null
    }

    @SuppressLint("MissingPermission")
    private fun runCaptureLoop() {
        val sampleRate = 16_000
        val frameSamples = 512 // 32 ms çerçeve
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) {
            running.set(false)
            return
        }
        val bufferSize = maxOf(minBuf, frameSamples * 4)

        val audioRecord = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
            )
        }.getOrNull()

        if (audioRecord == null || audioRecord.state != AudioRecord.STATE_INITIALIZED) {
            runCatching { audioRecord?.release() }
            running.set(false)
            return
        }

        val sessionId = audioRecord.audioSessionId
        val aec = runCatching {
            if (AcousticEchoCanceler.isAvailable()) {
                AcousticEchoCanceler.create(sessionId)?.apply { enabled = true }
            } else null
        }.getOrNull()
        val ns = runCatching {
            if (NoiseSuppressor.isAvailable()) {
                NoiseSuppressor.create(sessionId)?.apply { enabled = true }
            } else null
        }.getOrNull()
        val agc = runCatching {
            if (AutomaticGainControl.isAvailable()) {
                AutomaticGainControl.create(sessionId)?.apply { enabled = false }
            } else null
        }.getOrNull()

        val pcm = ShortArray(frameSamples)
        var frameCount = 0
        var noiseFloor = 650.0
        var speechStreak = 0
        var speechTriggered = false
        val warmupFrames = 9 // ~288 ms (TTS başlangıç yankısı ve AEC oturma süresi)

        try {
            audioRecord.startRecording()
            while (running.get() && !Thread.currentThread().isInterrupted) {
                val read = audioRecord.read(pcm, 0, frameSamples)
                if (read <= 0) continue

                var energySum = 0.0
                var zeroCrossings = 0
                var prev = pcm[0].toInt()
                for (i in 0 until read) {
                    val v = pcm[i].toInt()
                    energySum += v.toDouble() * v.toDouble()
                    if ((v >= 0 && prev < 0) || (v < 0 && prev >= 0)) {
                        zeroCrossings++
                    }
                    prev = v
                }
                val rms = sqrt(energySum / read)
                val zcr = zeroCrossings.toFloat() / read.toFloat()
                frameCount++

                // İlk ~288 ms içinde ortam/hoparlör tabanını öğren, tetikleme yapma
                if (frameCount <= warmupFrames) {
                    noiseFloor = noiseFloor * 0.6 + rms * 0.4
                    continue
                }

                // Adaptif dinamik eşik: AEC varsa biraz daha duyarlı, yoksa echo payını yüksek tut
                val echoMultiplier = if (aec?.enabled == true) 3.0 else 4.2
                val minThreshold = if (aec?.enabled == true) 1450.0 else 2350.0
                val threshold = maxOf(minThreshold, noiseFloor * echoMultiplier)

                // İnsan konuşması ZCR bandı (~0.02 .. 0.30) — alçak vuruntu ve tiz tıslamayı reddeder
                val looksLikeHumanVoice = rms >= threshold && zcr in 0.02f..0.30f

                if (looksLikeHumanVoice) {
                    speechStreak++
                    if (speechStreak >= REQUIRED_SPEECH_FRAMES) {
                        running.set(false)
                        speechTriggered = true
                        break
                    }
                } else {
                    speechStreak = (speechStreak - 1).coerceAtLeast(0)
                    // Yalnızca sessiz/arka plan çerçevelerinde tabanı güncelle
                    if (rms < threshold * 0.85) {
                        noiseFloor = noiseFloor * 0.92 + rms * 0.08
                    }
                }
            }
        } catch (_: Throwable) {
            // Güvenli çıkış
        } finally {
            runCatching { audioRecord.stop() }
            runCatching { audioRecord.release() }
            runCatching { aec?.release() }
            runCatching { ns?.release() }
            runCatching { agc?.release() }
            running.set(false)
        }
        // Donanım mikrofonu tamamen serbest kaldıktan SONRA dinleyiciyi tetikle (Xiaomi mic çakışmasını önler)
        if (speechTriggered) {
            mainHandler.post { onUserSpeechDetected() }
        }
    }

    companion object {
        // 4 x 32 ms = ~128 ms kesintisiz insan sesi onayı
        private const val REQUIRED_SPEECH_FRAMES = 4
    }
}
