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
 * Uygulama içi orijinal kalın ve tok dokunma sesi motoru (`190 Hz / 380 Hz`) — Yerel C++ `SoundPool`.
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
                val btnFile = File(dir, "btn_thock_deep_v8.wav")
                val keyFile = File(dir, "key_thock_deep_v8.wav")
                if (!btnFile.exists() || btnFile.length() < 300L) {
                    writeMonoWav(
                        btnFile,
                        synthesizeDeepWarmThock(durationMs = 58, baseHz = 190.0, harmonicHz = 380.0, decayRate = 3.5, drive = 1.85, gain = 1.0)
                    )
                }
                if (!keyFile.exists() || keyFile.length() < 200L) {
                    writeMonoWav(
                        keyFile,
                        synthesizeDeepWarmThock(durationMs = 32, baseHz = 240.0, harmonicHz = 480.0, decayRate = 4.2, drive = 1.45, gain = 0.78)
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
     * Orijinal kalın & tok dokunma sesi formülü (`190 Hz → 83 Hz` perde düşüşü + `380 Hz` sıcak harmonik).
     */
    private fun synthesizeDeepWarmThock(
        durationMs: Int,
        baseHz: Double,
        harmonicHz: Double,
        decayRate: Double,
        drive: Double,
        gain: Double
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val samples = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / count
            val attack = (progress / 0.05).coerceIn(0.0, 1.0)
            val decay = exp(-progress * decayRate)
            val freqShift = 1.0 - (0.28 * progress)
            val wave = 0.72 * sin(2.0 * PI * (baseHz * freqShift) * t) +
                0.28 * sin(2.0 * PI * (harmonicHz * freqShift) * t)
            val boosted = tanh(wave * drive)
            val v = (boosted * attack * decay * gain * Short.MAX_VALUE).toInt()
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
