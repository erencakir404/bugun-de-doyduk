package com.erencakir.bugundedoyduk.data.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class AmbientTrack(
    val id: String,
    val title: String,
    val emoji: String,
    val subtitle: String
) {
    HOTEL_LOUNGE("lounge", "Otel & Yemek Lounge", "🎹", "Sıcak caz Rhodes piyano akorları ve yumuşak melodi"),
    SPA_PIANO("spa", "Spa & Huzur Piyano", "✨", "Nefes alan sıcak yaylı ped ve berrak piyano damlaları"),
    STUDY_KALIMBA("study", "Ders & Odak Kalimba", "📚", "Ritmik, berrak ve rahatlatıcı ahşap kalimba"),
    SHIMMERING_STARS("stars", "Parıldayan Yıldızlar", "🌠", "Rüyamsı kristal yıldız parıltıları ve sıcak gece pedi"),
    SLEEP_CHIMES("sleep", "Uyku & Ninni Arp", "☁️", "Yavaş sıcak arp akorları ve huzurlu kristal ninni çanları"),
    ACOUSTIC_GUITAR("guitar", "Akustik Akşam Gitarı", "🎸", "Sıcak naylon gitar parmak arpeji ve gün batımı huzuru")
}

/**
 * %100 Telifsiz, 0 KB harici dosya, sıfır kuru gürültü, eşit ses seviyeli 5 melodik enstrümantal parça.
 * Varsayılan olarak uygulama açıldığında yumuşakça başlar; kullanıcı Profil'den istediği an kapatabilir.
 */
class AmbientMusicEngine(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _selectedTrack = MutableStateFlow(
        AmbientTrack.entries.firstOrNull { it.id == prefs.getString(KEY_TRACK, null) } ?: AmbientTrack.HOTEL_LOUNGE
    )
    val selectedTrack: StateFlow<AmbientTrack> = _selectedTrack.asStateFlow()

    private val _volume = MutableStateFlow(prefs.getFloat(KEY_VOLUME, 0.52f).coerceIn(0f, 1f))
    val volume: StateFlow<Float> = _volume.asStateFlow()

    private val _autoSequence = MutableStateFlow(prefs.getBoolean(KEY_AUTO_SEQ, true))
    val autoSequence: StateFlow<Boolean> = _autoSequence.asStateFlow()

    @Volatile private var duckFactor: Float = 1.0f
    @Volatile private var pausedByBackground: Boolean = false
    private val running = AtomicBoolean(false)
    private var audioThread: Thread? = null

    /**
     * Uygulama açılışında çağrılır: kullanıcı daha önce özellikle kapatmadıysa müziği otomatik başlatır.
     */
    fun startIfUserEnabled() {
        pausedByBackground = false
        val enabledByUser = prefs.getBoolean(KEY_ENABLED, true)
        if (enabledByUser && !_isPlaying.value) {
            setPlaying(true)
        }
    }

    /**
     * Kullanıcı ana ekrana çıktığında veya başka uygulamaya geçtiğinde (onStop) müziği anında durdurur;
     * kullanıcının açık/kapalı tercihini değiştirmez.
     */
    fun pauseForBackground() {
        if (running.get() || _isPlaying.value) {
            pausedByBackground = true
            _isPlaying.value = false
            stopPlayback()
        }
    }

    /**
     * Kullanıcı uygulamaya geri döndüğünde (onResume) müzik açıksa kaldığı yerden devam ettirir.
     */
    fun resumeFromBackground() {
        if (pausedByBackground && prefs.getBoolean(KEY_ENABLED, true)) {
            pausedByBackground = false
            if (!_isPlaying.value) {
                _isPlaying.value = true
                startPlayback()
            }
        }
    }

    fun setPlaying(play: Boolean) {
        pausedByBackground = false
        prefs.edit().putBoolean(KEY_ENABLED, play).apply()
        if (play == _isPlaying.value) return
        _isPlaying.value = play
        if (play) startPlayback() else stopPlayback()
    }

    fun selectTrack(track: AmbientTrack, autoPlay: Boolean = true) {
        _selectedTrack.value = track
        prefs.edit().putString(KEY_TRACK, track.id).apply()
        if (autoPlay && !_isPlaying.value) {
            setPlaying(true)
        }
    }

    fun nextTrack() {
        val list = AmbientTrack.entries
        val next = list[(list.indexOf(_selectedTrack.value) + 1) % list.size]
        selectTrack(next, autoPlay = _isPlaying.value)
    }

    fun setVolume(vol: Float) {
        val clamped = vol.coerceIn(0f, 1f)
        _volume.value = clamped
        prefs.edit().putFloat(KEY_VOLUME, clamped).apply()
    }

    fun setAutoSequence(enabled: Boolean) {
        _autoSequence.value = enabled
        prefs.edit().putBoolean(KEY_AUTO_SEQ, enabled).apply()
    }

    fun setDucked(ducked: Boolean) {
        duckFactor = if (ducked) 0.16f else 1.0f
    }

    fun release() {
        running.set(false)
        audioThread?.interrupt()
        audioThread = null
        _isPlaying.value = false
    }

    private fun startPlayback() {
        if (!running.compareAndSet(false, true)) return
        audioThread = Thread({
            runAudioLoop()
        }, "AmbientMusicThread").apply {
            priority = Thread.MIN_PRIORITY + 1
            start()
        }
    }

    private fun stopPlayback() {
        running.set(false)
        audioThread?.interrupt()
        audioThread = null
    }

    private fun warmRhodes(hz: Double, t: Double, noteAge: Double): Double {
        val attack = (noteAge / 0.030).coerceIn(0.0, 1.0)
        val decay = exp(-noteAge * 0.68)
        val bell = exp(-noteAge * 4.2) * 0.18 * sin(2.0 * PI * hz * 3.0 * t)
        val body = 0.76 * sin(2.0 * PI * hz * t) + 0.24 * sin(2.0 * PI * hz * 2.0 * t)
        return (body + bell) * attack * decay
    }

    private fun softPluck(hz: Double, t: Double, noteAge: Double): Double {
        val attack = (noteAge / 0.012).coerceIn(0.0, 1.0)
        val decay = exp(-noteAge * 2.3)
        val tone = 0.78 * sin(2.0 * PI * hz * t) + 0.22 * sin(2.0 * PI * hz * 2.0 * t)
        return tone * attack * decay
    }

    private fun silkPad(hz: Double, t: Double): Double {
        return 0.56 * sin(2.0 * PI * hz * t) +
            0.29 * sin(2.0 * PI * (hz + 0.35) * t) +
            0.15 * sin(2.0 * PI * (hz * 2.0) * t)
    }

    private fun runAudioLoop() {
        val sampleRate = 22_050
        val chunkFrames = 1024
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(chunkFrames * 4)

        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(minBuf)
                .build()
        }.getOrNull() ?: run {
            running.set(false)
            _isPlaying.value = false
            return
        }

        val buffer = ShortArray(chunkFrames)

        val loungeChords = arrayOf(
            doubleArrayOf(174.61, 220.00, 261.63, 329.63), // Fmaj7
            doubleArrayOf(164.81, 196.00, 246.94, 293.66), // Em7
            doubleArrayOf(146.83, 174.61, 220.00, 261.63), // Dm7
            doubleArrayOf(130.81, 196.00, 246.94, 293.66)  // Cmaj9
        )
        val loungeMelody = doubleArrayOf(523.25, 493.88, 440.00, 392.00, 440.00, 523.25, 587.33, 523.25)

        val spaChords = arrayOf(
            doubleArrayOf(130.81, 196.00, 261.63, 329.63),
            doubleArrayOf(110.00, 164.81, 220.00, 261.63),
            doubleArrayOf(174.61, 220.00, 261.63, 329.63),
            doubleArrayOf(146.83, 220.00, 293.66, 349.23)
        )
        val spaDrops = doubleArrayOf(659.25, 587.33, 523.25, 440.00, 523.25, 659.25, 783.99, 659.25)

        val kalimbaNotes = doubleArrayOf(
            261.63, 329.63, 392.00, 523.25, 440.00, 392.00, 329.63, 293.66,
            220.00, 261.63, 329.63, 440.00, 392.00, 329.63, 293.66, 261.63
        )

        // Parıldayan Yıldızlar: çok yavaş, büyüleyici, derin nefes alan gökyüzü pedi + yumuşak yıldız ışıltıları
        val starChords = arrayOf(
            doubleArrayOf(130.81, 196.00, 246.94, 329.63), // Cmaj7 (sıcak gökyüzü)
            doubleArrayOf(110.00, 164.81, 220.00, 293.66), // Am9 (büyüleyici derinlik)
            doubleArrayOf(174.61, 220.00, 261.63, 329.63), // Fmaj7 (huzurlu açılım)
            doubleArrayOf(146.83, 220.00, 261.63, 329.63)  // Dm9 (yumuşak dönüş)
        )
        val starSparkles = doubleArrayOf(
            523.25, 659.25, 587.33, 783.99, 659.25, 523.25, 440.00, 587.33
        )

        // Uyku & Ninni Arp: çok farklı tını — yüksek berrak müzik kutusu / arp ninni ezgisi
        val lullabyNotes = doubleArrayOf(
            523.25, 659.25, 783.99, 659.25, 587.33, 659.25, 523.25, 392.00,
            440.00, 523.25, 659.25, 523.25, 587.33, 493.88, 523.25, 523.25
        )
        val lullabyBass = doubleArrayOf(130.81, 130.81, 146.83, 196.00, 110.00, 174.61, 196.00, 130.81)

        // Akustik Akşam Gitarı: sıcak naylon parmak arpeji (Em -> C -> G -> D)
        val guitarChords = arrayOf(
            doubleArrayOf(164.81, 246.94, 329.63, 392.00, 329.63, 246.94), // Em
            doubleArrayOf(130.81, 196.00, 261.63, 329.63, 261.63, 196.00), // C
            doubleArrayOf(196.00, 246.94, 293.66, 392.00, 293.66, 246.94), // G
            doubleArrayOf(146.83, 220.00, 293.66, 369.99, 293.66, 220.00)  // D
        )

        var smoothGain = 0.0
        var sampleIndex = 0L
        var trackStartSample = 0L
        var activeTrack = _selectedTrack.value

        try {
            track.play()
            while (running.get()) {
                if (_autoSequence.value && (sampleIndex - trackStartSample) > sampleRate * 90L) {
                    val list = AmbientTrack.entries
                    val next = list[(list.indexOf(activeTrack) + 1) % list.size]
                    _selectedTrack.value = next
                    trackStartSample = sampleIndex
                }
                if (_selectedTrack.value != activeTrack) {
                    activeTrack = _selectedTrack.value
                    trackStartSample = sampleIndex
                }

                // Tüm 5 parçada eşit, dolgun ve rahatlatıcı ses seviyesi
                val targetGain = (_volume.value * duckFactor * 0.48f).toDouble()

                for (i in 0 until chunkFrames) {
                    val t = sampleIndex.toDouble() / sampleRate
                    sampleIndex++
                    smoothGain += (targetGain - smoothGain) * 0.002

                    val rawSample = when (activeTrack) {
                        AmbientTrack.HOTEL_LOUNGE -> {
                            val barLen = 4.0
                            val chordIdx = (t / barLen).toInt() % loungeChords.size
                            val barAge = t % barLen
                            val chord = loungeChords[chordIdx]
                            var chordSum = 0.0
                            for (idx in chord.indices) {
                                val strumAge = (barAge - idx * 0.06).coerceAtLeast(0.0)
                                chordSum += warmRhodes(chord[idx], t, strumAge)
                            }
                            val melAge = t % 1.0
                            val mel = softPluck(loungeMelody[(t / 1.0).toInt() % loungeMelody.size], t, melAge) * 0.28
                            val bass = sin(2.0 * PI * (chord[0] * 0.5) * t) * exp(-barAge * 0.45) * 0.30
                            (chordSum / chord.size) * 0.70 + mel + bass
                        }

                        AmbientTrack.SPA_PIANO -> {
                            val barLen = 5.6
                            val chordIdx = (t / barLen).toInt() % spaChords.size
                            val barPhase = (t % barLen) / barLen
                            val swell = sin(PI * barPhase).coerceIn(0.0, 1.0)
                            val chord = spaChords[chordIdx]
                            var padSum = 0.0
                            for (hz in chord) padSum += silkPad(hz, t)
                            val dropAge = t % 1.4
                            val pianoDrop = warmRhodes(spaDrops[(t / 1.4).toInt() % spaDrops.size], t, dropAge) * 0.36
                            (padSum / chord.size) * (0.42 + 0.36 * swell) + pianoDrop
                        }

                        AmbientTrack.STUDY_KALIMBA -> {
                            val stepLen = 0.55
                            val noteAge = t % stepLen
                            val pluck = softPluck(kalimbaNotes[(t / stepLen).toInt() % kalimbaNotes.size], t, noteAge) * 0.58
                            val chord = loungeChords[(t / 4.4).toInt() % loungeChords.size]
                            var pad = 0.0
                            for (hz in chord) pad += sin(2.0 * PI * hz * t)
                            val breathe = 0.72 + 0.28 * sin(2.0 * PI * 0.14 * t)
                            pluck + (pad / chord.size) * 0.38 * breathe
                        }

                        AmbientTrack.SHIMMERING_STARS -> {
                            // Slow, büyüleyici, akor geçişleri eriyerek birleşen (crossfade) gökyüzü ambiyansı
                            val barLen = 8.0
                            val chordPos = t / barLen
                            val chordIdx = chordPos.toInt() % starChords.size
                            val nextChordIdx = (chordIdx + 1) % starChords.size
                            val barAge = t % barLen
                            // Son 2.4 saniyede bir sonraki akora ipek gibi pürüzsüz geçiş (sıfır kesinti!)
                            val fadeStart = barLen - 2.4
                            val mix = if (barAge > fadeStart) {
                                val u = ((barAge - fadeStart) / 2.4).coerceIn(0.0, 1.0)
                                0.5 - 0.5 * kotlin.math.cos(PI * u)
                            } else {
                                0.0
                            }
                            val curChord = starChords[chordIdx]
                            val nxtChord = starChords[nextChordIdx]
                            var padCur = 0.0
                            var padNxt = 0.0
                            for (idx in curChord.indices) {
                                padCur += silkPad(curChord[idx], t)
                                padNxt += silkPad(nxtChord[idx], t)
                            }
                            val blendedPad = ((padCur * (1.0 - mix) + padNxt * mix) / curChord.size)
                            // Yavaş nefes alan derin gökyüzü dalgası
                            val slowBreath = 0.72 + 0.28 * sin(2.0 * PI * 0.08 * t)
                            val subCur = sin(2.0 * PI * (curChord[0] * 0.5) * t)
                            val subNxt = sin(2.0 * PI * (nxtChord[0] * 0.5) * t)
                            val deepWarmth = (subCur * (1.0 - mix) + subNxt * mix) * 0.28 * slowBreath

                            // Çok yavaş, kadifemsi ve uzun yankılı yıldız parıltıları (2.4 sn aralıkla)
                            val starStep = 2.4
                            val starIdx = (t / starStep).toInt() % starSparkles.size
                            val starAge = t % starStep
                            val sf = starSparkles[starIdx]
                            val sAttack = (starAge / 0.16).coerceIn(0.0, 1.0)
                            val sDecay = exp(-starAge * 0.78)
                            val shimmer = (0.78 * sin(2.0 * PI * sf * t) +
                                0.16 * sin(2.0 * PI * (sf * 2.0) * t) +
                                0.06 * sin(2.0 * PI * (sf * 1.5) * t)) * sAttack * sDecay * 0.26

                            // Uzaktan gelen yumuşak eko parıltısı (derin uzay hissi)
                            val echoT = (t - 0.95).coerceAtLeast(0.0)
                            val echoIdx = (echoT / starStep).toInt() % starSparkles.size
                            val echoAge = echoT % starStep
                            val ef = starSparkles[echoIdx]
                            val eAttack = (echoAge / 0.20).coerceIn(0.0, 1.0)
                            val eDecay = exp(-echoAge * 0.85)
                            val echoShimmer = sin(2.0 * PI * ef * t) * eAttack * eDecay * 0.10

                            (blendedPad * 0.62 * slowBreath + deepWarmth + shimmer + echoShimmer) * 1.12
                        }

                        AmbientTrack.SLEEP_CHIMES -> {
                            // Sıcak arp + berrak müzik kutusu / kristal ninni melodisi (eşit dolgun ses!)
                            val noteStep = 1.6
                            val noteIdx = (t / noteStep).toInt() % lullabyNotes.size
                            val noteAge = t % noteStep
                            val noteHz = lullabyNotes[noteIdx]
                            val bellAttack = (noteAge / 0.02).coerceIn(0.0, 1.0)
                            val bellDecay = exp(-noteAge * 1.45)
                            val musicBox = (0.72 * sin(2.0 * PI * noteHz * t) + 0.28 * sin(2.0 * PI * noteHz * 2.0 * t)) * bellAttack * bellDecay * 0.52

                            val bassHz = lullabyBass[(t / (noteStep * 2.0)).toInt() % lullabyBass.size]
                            val warmBed = (0.60 * silkPad(bassHz, t) + 0.40 * silkPad(bassHz * 1.5, t)) * 0.55
                            (musicBox + warmBed) * 1.10
                        }

                        AmbientTrack.ACOUSTIC_GUITAR -> {
                            // Sıcak naylon akustik gitar parmak arpeji (6/8 sakin ritim + sıcak gövde bası)
                            val pluckStep = 0.48
                            val chordIdx = (t / (pluckStep * 6.0)).toInt() % guitarChords.size
                            val chord = guitarChords[chordIdx]
                            val noteIdx = (t / pluckStep).toInt() % chord.size
                            val noteAge = t % pluckStep
                            val f = chord[noteIdx]
                            val attack = (noteAge / 0.014).coerceIn(0.0, 1.0)
                            val decay = exp(-noteAge * 2.1)
                            val nylon = (0.68 * sin(2.0 * PI * f * t) +
                                0.24 * sin(2.0 * PI * f * 2.0 * t) +
                                0.08 * sin(2.0 * PI * f * 3.0 * t)) * attack * decay * 0.62
                            val barAge = t % (pluckStep * 6.0)
                            val rootBass = sin(2.0 * PI * (chord[0] * 0.5) * t) * exp(-barAge * 0.55) * 0.36
                            (nylon + rootBass) * 1.05
                        }
                    }

                    val out = (rawSample * smoothGain * Short.MAX_VALUE)
                        .toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    buffer[i] = out.toShort()
                }
                track.write(buffer, 0, chunkFrames)
            }
        } catch (_: InterruptedException) {
            // Normal durdurma
        } finally {
            runCatching {
                track.stop()
                track.release()
            }
            running.set(false)
        }
    }

    companion object {
        private const val PREFS_NAME = "bdd_ambient_music"
        private const val KEY_ENABLED = "music_enabled"
        private const val KEY_TRACK = "selected_track"
        private const val KEY_VOLUME = "volume"
        private const val KEY_AUTO_SEQ = "auto_sequence"
    }
}
