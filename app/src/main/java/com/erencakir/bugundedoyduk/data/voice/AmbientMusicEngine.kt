package com.erencakir.bugundedoyduk.data.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.SystemClock
import androidx.annotation.RawRes
import com.erencakir.bugundedoyduk.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs

/**
 * 12 adet %100 telifsiz (CC0 1.0 Public Domain VSCO-2-CE) gerçek stüdyo akustik parça:
 * 6 özgün slow keman parçası + 6 tamamen farklı enstrümantal slow parça (piyano, kontrbas,
 * konser flütü, klarnet, ahşap marimba, konser arpı, glockenspiel) karışık sırada.
 * Sıralı çalma (autoSequence) açıkken slow keman ve diğer akustik slow müzikler doğal akışla dönüşür.
 */
enum class AmbientTrack(
    val id: String,
    val title: String,
    val emoji: String,
    val subtitle: String,
    @RawRes val rawAudioRes: Int
) {
    HERCAI_VIOLIN(
        "hercai_violin",
        "Hercai Esintisi • Slow Keman",
        "🎻",
        "Gerçek akustik solo keman (Re Kürdi), sıcak çello ve yumuşak arp",
        R.raw.violin_01_hercai
    ),
    HOTEL_LOUNGE(
        "lounge",
        "Otel & Yemek Lounge",
        "🎹",
        "Gerçek akustik piyano caz akorları, kontrbas pizzicato ve kadife klarnet",
        R.raw.slow_01_lounge
    ),
    MIDNIGHT_VIOLIN(
        "midnight_violin",
        "Gece Kemanı & Kadife Eşlik",
        "🎼",
        "Gerçek akustik La Minör romantik keman, konser arpı ve çello",
        R.raw.violin_02_midnight
    ),
    SHIMMERING_STARS(
        "stars",
        "Parıldayan Yıldızlar",
        "🌠",
        "Gerçek yaylı orkestra bulutları, konser arpı ve kristal glockenspiel çanları",
        R.raw.slow_02_stars
    ),
    ANATOLIAN_DUSK_VIOLIN(
        "anatolian_violin",
        "Anadolu Akşamı • Hüzünlü Keman",
        "🎻",
        "Gerçek akustik Mi Hicaz solo keman ve derin yaylı çello",
        R.raw.violin_03_anatolian
    ),
    SPA_PIANO(
        "spa",
        "Spa & Huzur Piyano",
        "✨",
        "Yumuşak keçe piyano, sıcak konser flütü ve dingin yaylı nefes",
        R.raw.slow_03_spa
    ),
    RAIN_WINDOW_VIOLIN(
        "rain_violin",
        "Pencere Kenarı • Sakin Keman",
        "🌧️",
        "Gerçek akustik Mi Minör dingin keman ve huzurlu konser arpı",
        R.raw.violin_04_rain
    ),
    ACOUSTIC_GUITAR(
        "guitar",
        "Akşam Akustik Oda Müziği",
        "🎸",
        "Sıcak arpejli arp, çello/kontrbas pizzicato ve gün batımı klarneti",
        R.raw.slow_04_guitar
    ),
    BOSPHORUS_MOON_VIOLIN(
        "bosphorus_violin",
        "Boğazda Mehtap • Slow Keman",
        "🌙",
        "Gerçek akustik Nihavend solo keman, kadife çello ve arp",
        R.raw.violin_05_bosphorus
    ),
    STUDY_KALIMBA(
        "study",
        "Ders & Odak Marimba",
        "📚",
        "Gerçek gül ağacı marimba akışı, yumuşak piyano ve sakin pizzicato",
        R.raw.slow_05_study
    ),
    DAWN_HOPE_VIOLIN(
        "dawn_violin",
        "Sabah Esintisi • Huzur Kemanı",
        "🌅",
        "Gerçek akustik sıcak umutlu solo keman, çello ve konser arpı",
        R.raw.violin_06_dawn
    ),
    SLEEP_CHIMES(
        "sleep",
        "Uyku & Ninni Arp",
        "☁️",
        "6/8 konser arpı beşiği, kristal ninni çanları, çello ve fısıltı flüt",
        R.raw.slow_06_sleep
    )
}

/**
 * %100 Telifsiz (CC0 1.0 Public Domain gerçek stüdyo orkestra kayıtları + özgün besteler),
 * donanım AAC çözücülü (`MediaPlayer`) 12 parçalık sıfır-CPU ambiyans müzik motoru.
 *
 * Performans & pil mimarisi:
 * - Java PCM sentez iş parçacığı tamamen kaldırıldı (%0 CPU ses üretimi, sıfır ısınma).
 * - Olay-güdümlü (`Object.wait`) bekleme ile sabit durumda saniyede 0 Binder IPC çağrısı yapar.
 * - Sesli asistan mikrofonu açıldığında 0 ms'de donanım duraklatması yapar.
 */
class AmbientMusicEngine(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    @Suppress("PLATFORM_CLASS_MAPPED_TO_KOTLIN")
    private val wakeLockObj = Object()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _selectedTrack = MutableStateFlow(
        AmbientTrack.entries.firstOrNull { it.id == prefs.getString(KEY_TRACK, null) } ?: AmbientTrack.HERCAI_VIOLIN
    )
    val selectedTrack: StateFlow<AmbientTrack> = _selectedTrack.asStateFlow()

    private val _volume = MutableStateFlow(prefs.getFloat(KEY_VOLUME, 0.52f).coerceIn(0f, 1f))
    val volume: StateFlow<Float> = _volume.asStateFlow()

    private val _autoSequence = MutableStateFlow(prefs.getBoolean(KEY_AUTO_SEQ, true))
    val autoSequence: StateFlow<Boolean> = _autoSequence.asStateFlow()

    @Volatile private var duckFactor: Float = 1.0f
    @Volatile private var hardMuted: Boolean = false
    @Volatile private var pausedByBackground: Boolean = false
    @Volatile private var activeMediaPlayer: MediaPlayer? = null
    private val running = AtomicBoolean(false)
    private var audioThread: Thread? = null

    fun startIfUserEnabled() {
        pausedByBackground = false
        val enabledByUser = prefs.getBoolean(KEY_ENABLED, true)
        if (enabledByUser && !_isPlaying.value) {
            setPlaying(true)
        }
    }

    fun pauseForBackground() {
        if (running.get() || _isPlaying.value) {
            pausedByBackground = true
            _isPlaying.value = false
            stopPlayback()
        }
    }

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
        signalWorker()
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
        if (!hardMuted) {
            val mpGain = computeMediaPlayerGain(clamped)
            runCatching { activeMediaPlayer?.setVolume(mpGain, mpGain) }
        }
        signalWorker()
    }

    fun setAutoSequence(enabled: Boolean) {
        _autoSequence.value = enabled
        prefs.edit().putBoolean(KEY_AUTO_SEQ, enabled).apply()
        signalWorker()
    }

    fun setDucked(ducked: Boolean) {
        hardMuted = ducked
        duckFactor = if (ducked) 0.0f else 1.0f
        if (ducked) {
            runCatching {
                activeMediaPlayer?.let { mp ->
                    if (mp.isPlaying) mp.pause()
                }
            }
        }
        signalWorker()
    }

    fun release() {
        running.set(false)
        signalWorker()
        audioThread?.interrupt()
        audioThread = null
        releaseActiveMediaPlayer()
        _isPlaying.value = false
    }

    private fun signalWorker() {
        synchronized(wakeLockObj) {
            wakeLockObj.notifyAll()
        }
    }

    private fun waitInterruptibly(ms: Long) {
        synchronized(wakeLockObj) {
            wakeLockObj.wait(ms.coerceAtLeast(10L))
        }
    }

    private fun startPlayback() {
        if (!running.compareAndSet(false, true)) return
        audioThread = Thread({
            runMasterLoop()
        }, "AmbientMusicThread").apply {
            priority = Thread.MIN_PRIORITY + 1
            isDaemon = true
            start()
        }
    }

    private fun stopPlayback() {
        running.set(false)
        signalWorker()
        audioThread?.interrupt()
        audioThread = null
        releaseActiveMediaPlayer()
    }

    private fun releaseActiveMediaPlayer() {
        val mp = activeMediaPlayer
        activeMediaPlayer = null
        if (mp != null) {
            runCatching {
                if (mp.isPlaying) mp.stop()
            }
            runCatching { mp.release() }
        }
    }

    private fun computeMediaPlayerGain(vol: Float): Float =
        (vol * duckFactor * 0.72f).coerceIn(0f, 1f)

    private fun advanceToNextTrack(current: AmbientTrack) {
        val list = AmbientTrack.entries
        val next = list[(list.indexOf(current) + 1) % list.size]
        _selectedTrack.value = next
        prefs.edit().putString(KEY_TRACK, next.id).apply()
    }

    private fun runMasterLoop() {
        try {
            while (running.get()) {
                val track = _selectedTrack.value
                playRawAcousticTrack(track, track.rawAudioRes)
            }
        } catch (_: InterruptedException) {
            // Normal durdurma
        } finally {
            releaseActiveMediaPlayer()
            running.set(false)
        }
    }

    private fun playRawAcousticTrack(targetTrack: AmbientTrack, @RawRes resId: Int) {
        val mp = runCatching {
            val afd = appContext.resources.openRawResourceFd(resId)
            try {
                MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .apply {
                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                                    setAllowedCapturePolicy(AudioAttributes.ALLOW_CAPTURE_BY_ALL)
                                }
                            }
                            .build()
                    )
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    isLooping = true
                    setVolume(0f, 0f)
                    prepare()
                }
            } finally {
                runCatching { afd.close() }
            }
        }.getOrNull() ?: run {
            waitInterruptibly(250L)
            return
        }

        activeMediaPlayer = mp
        val trackStartMs = SystemClock.elapsedRealtime()
        var currentGain = 0f
        var lastAppliedGain = -1f

        try {
            while (running.get() && _selectedTrack.value == targetTrack) {
                if (hardMuted) {
                    currentGain = 0f
                    lastAppliedGain = 0f
                    runCatching {
                        if (mp.isPlaying) mp.pause()
                    }
                    waitInterruptibly(500L)
                    continue
                }

                runCatching {
                    if (!mp.isPlaying) {
                        mp.setVolume(0f, 0f)
                        lastAppliedGain = 0f
                        mp.start()
                    }
                }

                val desired = computeMediaPlayerGain(_volume.value)
                val diff = desired - currentGain
                val isRamping = abs(diff) > 0.008f
                currentGain = if (isRamping) currentGain + diff * 0.20f else desired

                if (abs(currentGain - lastAppliedGain) > 0.003f) {
                    runCatching { mp.setVolume(currentGain, currentGain) }
                    lastAppliedGain = currentGain
                }

                val elapsed = SystemClock.elapsedRealtime() - trackStartMs
                if (_autoSequence.value && elapsed >= AUTO_ADVANCE_MS) {
                    for (step in 10 downTo 0) {
                        if (!running.get() || _selectedTrack.value != targetTrack) break
                        val f = currentGain * (step / 10f)
                        runCatching { mp.setVolume(f, f) }
                        waitInterruptibly(35L)
                    }
                    if (running.get() && _selectedTrack.value == targetTrack) {
                        advanceToNextTrack(targetTrack)
                    }
                    break
                }

                // Sabit seste olay-güdümlü uzun bekleme (0 gereksiz CPU uyanması / 0 Binder IPC)
                val sleepMs = if (isRamping) {
                    35L
                } else if (_autoSequence.value) {
                    (AUTO_ADVANCE_MS - elapsed).coerceIn(100L, 1_500L)
                } else {
                    2_000L
                }
                waitInterruptibly(sleepMs)
            }
        } finally {
            if (activeMediaPlayer === mp) {
                activeMediaPlayer = null
            }
            runCatching {
                if (mp.isPlaying) mp.stop()
            }
            runCatching { mp.release() }
        }
    }

    companion object {
        private const val PREFS_NAME = "bdd_ambient_music"
        private const val KEY_ENABLED = "music_enabled"
        private const val KEY_TRACK = "selected_track"
        private const val KEY_VOLUME = "volume"
        private const val KEY_AUTO_SEQ = "auto_sequence"
        private const val AUTO_ADVANCE_MS = 95_000L
    }
}
