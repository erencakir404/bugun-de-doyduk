package com.erencakir.bugundedoyduk.data.voice

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File

class VoiceRecorderHelper(context: Context) {
    private val appContext = context.applicationContext
    private var recorder: MediaRecorder? = null
    private var currentOutputFile: File? = null

    val isRecording: Boolean
        get() = recorder != null

    fun startRecording(subfolder: String, filePrefix: String): Result<File> {
        stopRecording()
        return runCatching {
            val dir = File(appContext.filesDir, subfolder).apply { mkdirs() }
            val outFile = File(dir, "${filePrefix}_${System.currentTimeMillis()}.m4a")
            val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(appContext)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mediaRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128_000)
                setAudioSamplingRate(44_100)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            recorder = mediaRecorder
            currentOutputFile = outFile
            outFile
        }
    }

    fun stopRecording(): File? {
        val active = recorder ?: return null
        val file = currentOutputFile
        recorder = null
        currentOutputFile = null
        return try {
            active.stop()
            active.release()
            file?.takeIf { it.exists() && it.length() > 512L }
        } catch (_: Exception) {
            runCatching { active.release() }
            file?.delete()
            null
        }
    }

    fun cancelRecording() {
        val file = stopRecording()
        file?.delete()
    }
}
