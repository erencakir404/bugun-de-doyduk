package com.erencakir.bugundedoyduk.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.SystemClock
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Uygulama içi doğal, hoş ve net duyulabilir ahşap/marimba dokunma sesi motoru — Yerel C++ `SoundPool` mimarisi.
 *
 * Kalıcı duyulabilirlik & akıcılık çözümü (v4):
 * - Akıllı telefon mikro-hoparlörlerinin kesim frekansı (~350 Hz) göz önüne alınarak orta-frekanslı
 *   marimba gövdesi (560 Hz → 370 Hz) + 9 ms'lik temiz ahşap atak (1320 Hz) sentezlenir; orta medya
 *   sesinde bile net, yumuşak ve tok duyulur.
 * - `USAGE_MEDIA` + `CONTENT_TYPE_MUSIC` + `ALLOW_CAPTURE_BY_ALL` sayesinde Xiaomi MIUI/HyperOS
 *   sistem dokunma sesi kapalıyken bile sessize alınmaz.
 * - `FileInputStream.fd` ile Android 8–16 arası %100 güvenilir yükleme ve bağımsız hazır bayrakları.
 */
object UiSoundEngine {
    private const val SAMPLE_RATE = 22_050
    private val initStarted = AtomicBoolean(false)
    @Volatile private var buttonReady = false
    @Volatile private var keyReady = false
    @Volatile private var pendingEarlyButtonTap = false
    @Volatile private var soundPool: SoundPool? = null
    @Volatile private var buttonSoundId: Int = 0
    @Volatile private var keySoundId: Int = 0
    @Volatile private var lastPlayElapsedMs: Long = 0L
    @Volatile private var mutedForVoice: Boolean = false

    private val initExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "UiSoundInit").apply {
            priority = Thread.NORM_PRIORITY - 1
            isDaemon = true
        }
    }

    fun setMutedForVoice(muted: Boolean) {
        mutedForVoice = muted
    }

    fun ensureLoaded(context: Context) {
        if (buttonReady && keyReady) return
        if (!initStarted.compareAndSet(false, true)) return
        val appCtx = context.applicationContext
        initExecutor.execute {
            runCatching {
                val dir = File(appCtx.cacheDir, "ui_sfx").apply { mkdirs() }
                val btnFile = File(dir, "btn_thock_v4.wav")
                val keyFile = File(dir, "key_thock_v4.wav")
                if (!btnFile.exists() || btnFile.length() < 400L) {
                    writeMonoWav(
                        btnFile,
                        synthesizeCrispWoodTap(
                            durationMs = 64,
                            bodyStartHz = 560.0,
                            bodyEndHz = 365.0,
                            clickHz = 1320.0,
                            gain = 0.94
                        )
                    )
                }
                if (!keyFile.exists() || keyFile.length() < 300L) {
                    writeMonoWav(
                        keyFile,
                        synthesizeCrispWoodTap(
                            durationMs = 36,
                            bodyStartHz = 720.0,
                            bodyEndHz = 510.0,
                            clickHz = 1680.0,
                            gain = 0.56
                        )
                    )
                }

                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .apply {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            setAllowedCapturePolicy(AudioAttributes.ALLOW_CAPTURE_BY_ALL)
                        }
                    }
                    .build()

                val sp = SoundPool.Builder()
                    .setMaxStreams(4)
                    .setAudioAttributes(attrs)
                    .build()
                sp.setOnLoadCompleteListener { pool, sampleId, status ->
                    if (status == 0) {
                        if (sampleId == buttonSoundId) {
                            buttonReady = true
                            if (pendingEarlyButtonTap && !mutedForVoice) {
                                pendingEarlyButtonTap = false
                                pool.play(buttonSoundId, 1f, 1f, 1, 0, 1f)
                            }
                        } else if (sampleId == keySoundId) {
                            keyReady = true
                        }
                    }
                }
                soundPool = sp
                buttonSoundId = loadViaFd(sp, btnFile)
                keySoundId = loadViaFd(sp, keyFile)
                if (buttonSoundId == 0 && keySoundId == 0) {
                    initStarted.set(false)
                }
            }.onFailure {
                initStarted.set(false)
            }
        }
    }

    private fun loadViaFd(sp: SoundPool, file: File): Int {
        return runCatching {
            FileInputStream(file).use { fis ->
                sp.load(fis.fd, 0L, file.length(), 1)
            }
        }.getOrElse {
            sp.load(file.absolutePath, 1)
        }
    }

    fun playButtonTap(context: Context) {
        playFast(context, isButton = true, debounceMs = 68L)
    }

    fun playKeyTap(context: Context) {
        playFast(context, isButton = false, debounceMs = 45L)
    }

    private fun playFast(context: Context, isButton: Boolean, debounceMs: Long) {
        if (mutedForVoice) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastPlayElapsedMs < debounceMs) return
        lastPlayElapsedMs = now

        val ready = if (isButton) buttonReady else keyReady
        if (!ready) {
            if (isButton) pendingEarlyButtonTap = true
            ensureLoaded(context)
            return
        }
        val sp = soundPool ?: return
        val id = if (isButton) buttonSoundId else keySoundId
        if (id != 0) {
            sp.play(id, 1f, 1f, 1, 0, 1f)
        }
    }

    /**
     * Akıllı telefon hoparlörleri için optimize edilmiş tok ahşap/marimba tıkı:
     * - Faz-sürekli frekans kayması (560 → 365 Hz) ile sıcak, doğal tını
     * - İlk 9 ms'de yumuşak yüksek harmonik atak (1320 Hz) ile net duyulabilirlik
     */
    private fun synthesizeCrispWoodTap(
        durationMs: Int,
        bodyStartHz: Double,
        bodyEndHz: Double,
        clickHz: Double,
        gain: Double
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val samples = ShortArray(count)
        var bodyPhase = 0.0
        var clickPhase = 0.0
        val dt = 1.0 / SAMPLE_RATE
        for (i in 0 until count) {
            val progress = i.toDouble() / count
            val freq = bodyStartHz + (bodyEndHz - bodyStartHz) * progress
            bodyPhase += 2.0 * PI * freq * dt
            clickPhase += 2.0 * PI * clickHz * dt

            val attack = (progress / 0.04).coerceIn(0.0, 1.0)
            val bodyEnv = exp(-progress * 4.1)
            val clickEnv = exp(-progress * 16.0)

            val wave = (0.68 * sin(bodyPhase) + 0.16 * sin(bodyPhase * 2.0)) * bodyEnv +
                (0.32 * sin(clickPhase)) * clickEnv
            val v = (wave * attack * gain * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            samples[i] = v.toShort()
        }
        return samples
    }

    private fun writeMonoWav(outFile: File, pcm: ShortArray) {
        val dataBytes = pcm.size * 2
        val buf = ByteBuffer.allocate(44 + dataBytes).order(ByteOrder.LITTLE_ENDIAN)
        buf.put("RIFF".toByteArray(Charsets.US_ASCII))
        buf.putInt(36 + dataBytes)
        buf.put("WAVE".toByteArray(Charsets.US_ASCII))
        buf.put("fmt ".toByteArray(Charsets.US_ASCII))
        buf.putInt(16) // PCM chunk size
        buf.putShort(1) // AudioFormat = PCM
        buf.putShort(1) // Mono
        buf.putInt(SAMPLE_RATE)
        buf.putInt(SAMPLE_RATE * 2) // ByteRate
        buf.putShort(2) // BlockAlign
        buf.putShort(16) // BitsPerSample
        buf.put("data".toByteArray(Charsets.US_ASCII))
        buf.putInt(dataBytes)
        for (s in pcm) buf.putShort(s)
        FileOutputStream(outFile).use { it.write(buf.array()) }
    }
}
