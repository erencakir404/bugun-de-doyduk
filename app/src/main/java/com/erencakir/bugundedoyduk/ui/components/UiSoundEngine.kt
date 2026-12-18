package com.erencakir.bugundedoyduk.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Uygulama içi doğal, hoş ve tok ahşap/marimba dokunma sesi motoru (0 KB harici dosya).
 * Telefon sessiz veya titreşim modundaysa otomatik olarak ses çalmaz (yurt dostu).
 */
object UiSoundEngine {
    private const val SAMPLE_RATE = 22_050
    private val executor = Executors.newSingleThreadExecutor()

    // 42 ms dolgun, net, tok ve hoş ahşap dokunma sesi (190 Hz temel + 380 Hz sıcak harmonik)
    private val buttonTapPcm: ShortArray by lazy {
        synthesizeWarmThock(durationMs = 42, baseHz = 190.0, harmonicHz = 380.0, gain = 0.52)
    }

    // 26 ms belirgin ama yumuşak klavye/yazı dokunma tıkı
    private val keyTapPcm: ShortArray by lazy {
        synthesizeWarmThock(durationMs = 26, baseHz = 250.0, harmonicHz = 500.0, gain = 0.30)
    }

    private fun synthesizeWarmThock(
        durationMs: Int,
        baseHz: Double,
        harmonicHz: Double,
        gain: Double
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val samples = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / count
            // İlk 2.5 ms yumuşak yükseliş (çıtırtısız), ardından doğal üstel sönüm
            val attack = (progress / 0.08).coerceIn(0.0, 1.0)
            val decay = exp(-progress * 6.5)
            // Hafif aşağı doğru perde kayması tok ve doğal bir "tık/tok" hissi verir
            val freqShift = 1.0 - (0.28 * progress)
            val wave = 0.72 * sin(2.0 * PI * (baseHz * freqShift) * t) +
                0.28 * sin(2.0 * PI * (harmonicHz * freqShift) * t)
            val v = (wave * attack * decay * gain * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            samples[i] = v.toShort()
        }
        return samples
    }

    fun playButtonTap(context: Context) {
        playPcmIfAudible(context, buttonTapPcm)
    }

    fun playKeyTap(context: Context) {
        playPcmIfAudible(context, keyTapPcm)
    }

    private fun playPcmIfAudible(context: Context, pcm: ShortArray) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        if (am.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        executor.execute {
            runCatching {
                val byteSize = pcm.size * 2
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(byteSize)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep(45L)
                track.stop()
                track.release()
            }
        }
    }
}
