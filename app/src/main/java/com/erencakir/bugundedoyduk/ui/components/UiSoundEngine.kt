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
import kotlin.math.tanh

/**
 * Uygulama içi güçlü, sıcak ve tok dokunma sesi motoru — Yerel C++ `SoundPool`.
 *
 * Akustik iyileştirme (v6 — Orijinal Tok Karakter × 3× Hoparlör Duyulabilirliği):
 * - Orijinal tok derin tınıyı (`245 Hz` taban) korurken telefon mikro-hoparlörlerinin güçlü
 *   ürettiği 2. ve 3. sıcak harmonikleri (`490 Hz` + `735 Hz`) dengeli katmanlayarak
 *   ("missing-fundamental" psikoakustiği) kulakta hâlâ derin ve tok duyulmasını, hoparlörde ise
 *   orta medya sesinde bile net ve dolgun çıkmasını sağlar.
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
                val btnFile = File(dir, "btn_thock_loud_v6.wav")
                val keyFile = File(dir, "key_thock_loud_v6.wav")
                if (!btnFile.exists() || btnFile.length() < 300L) {
                    writeMonoWav(
                        btnFile,
                        synthesizeAudibleWarmThock(durationMs = 60, baseHz = 245.0, drive = 1.65, gain = 0.98)
                    )
                }
                if (!keyFile.exists() || keyFile.length() < 200L) {
                    writeMonoWav(
                        keyFile,
                        synthesizeAudibleWarmThock(durationMs = 34, baseHz = 310.0, drive = 1.35, gain = 0.68)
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

    private fun synthesizeAudibleWarmThock(
        durationMs: Int,
        baseHz: Double,
        drive: Double,
        gain: Double
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val samples = ShortArray(count)
        var phase = 0.0
        val dt = 1.0 / SAMPLE_RATE
        for (i in 0 until count) {
            val progress = i.toDouble() / count
            val freq = baseHz * (1.0 - 0.30 * progress)
            phase += 2.0 * PI * freq * dt

            val attack = (progress / 0.05).coerceIn(0.0, 1.0)
            val decay = exp(-progress * 4.1)
            val raw = 0.50 * sin(phase) +
                0.35 * sin(phase * 2.0) +
                0.15 * sin(phase * 3.0)
            // Sıcak analog yumuşak doygunluk (soft-clip) ile telefon hoparlöründe güçlü tok tını
            val saturated = tanh(raw * drive)
            val v = (saturated * attack * decay * gain * Short.MAX_VALUE).toInt()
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
        buf.putInt(16)
        buf.putShort(1)
        buf.putShort(1)
        buf.putInt(SAMPLE_RATE)
        buf.putInt(SAMPLE_RATE * 2)
        buf.putShort(2)
        buf.putShort(16)
        buf.put("data".toByteArray(Charsets.US_ASCII))
        buf.putInt(dataBytes)
        for (s in pcm) buf.putShort(s)
        FileOutputStream(outFile).use { it.write(buf.array()) }
    }
}
