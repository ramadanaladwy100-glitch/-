package com.example.data.recorder

import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.RandomAccessFile
import kotlin.math.abs

/**
 * Records the microphone straight to a WAV file, with the phone's own noise suppression and
 * automatic gain control switched on when the device supports them. Nothing is uploaded.
 */
class VoiceRecorder(private val context: Context) {

    private var record: AudioRecord? = null
    private var thread: Thread? = null
    private var target: File? = null
    private var noise: NoiseSuppressor? = null
    private var agc: AutomaticGainControl? = null

    @Volatile
    private var running = false

    private val _level = MutableStateFlow(0f)
    val level: StateFlow<Float> = _level.asStateFlow()

    private val _elapsedMs = MutableStateFlow(0L)
    val elapsedMs: StateFlow<Long> = _elapsedMs.asStateFlow()

    val isRecording: Boolean get() = running

    fun start(): File? {
        if (running) return null
        val dir = File(context.filesDir, "recordings/raw").apply { mkdirs() }
        val file = File(dir, "rec_" + System.currentTimeMillis() + ".wav")

        val minBuf = AudioRecord.getMinBufferSize(
            WavTools.SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        val rec = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                WavTools.SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                maxOf(minBuf, 4096) * 4
            )
        } catch (t: Throwable) {
            return null
        }
        if (rec.state != AudioRecord.STATE_INITIALIZED) {
            try { rec.release() } catch (_: Throwable) {}
            return null
        }

        noise = try {
            NoiseSuppressor.create(rec.audioSessionId)?.also { it.enabled = true }
        } catch (t: Throwable) {
            null
        }
        agc = try {
            AutomaticGainControl.create(rec.audioSessionId)?.also { it.enabled = true }
        } catch (t: Throwable) {
            null
        }

        try {
            rec.startRecording()
        } catch (t: Throwable) {
            try { rec.release() } catch (_: Throwable) {}
            releaseEffects()
            return null
        }

        record = rec
        target = file
        running = true
        _level.value = 0f
        _elapsedMs.value = 0L

        thread = Thread {
            val raf = try {
                RandomAccessFile(file, "rw")
            } catch (t: Throwable) {
                null
            }
            try {
                if (raf != null) {
                    raf.setLength(0)
                    raf.write(ByteArray(44))
                    val buf = ShortArray(2048)
                    val bytes = ByteArray(buf.size * 2)
                    var total = 0L
                    while (running) {
                        val read = try { rec.read(buf, 0, buf.size) } catch (t: Throwable) { -1 }
                        if (read < 0) break
                        if (read == 0) continue
                        var peak = 0
                        for (i in 0 until read) {
                            val s = buf[i].toInt()
                            bytes[i * 2] = (s and 0xFF).toByte()
                            bytes[i * 2 + 1] = ((s shr 8) and 0xFF).toByte()
                            val a = abs(s)
                            if (a > peak) peak = a
                        }
                        raf.write(bytes, 0, read * 2)
                        total += read * 2L
                        _level.value = peak / 32768f
                        _elapsedMs.value = total * 1000L / (WavTools.SAMPLE_RATE * 2L)
                    }
                    WavTools.writeHeader(raf, total)
                }
            } catch (t: Throwable) {
                // keep whatever was written; stop() patches nothing else
            } finally {
                try { raf?.close() } catch (_: Throwable) {}
            }
        }.also { it.start() }

        return file
    }

    /** Stops recording and returns the raw WAV file. */
    fun stop(): File? {
        if (!running && record == null) return null
        running = false
        try { thread?.join(2000) } catch (_: Throwable) {}
        thread = null
        try { record?.stop() } catch (_: Throwable) {}
        try { record?.release() } catch (_: Throwable) {}
        record = null
        releaseEffects()
        _level.value = 0f
        val f = target
        target = null
        return f
    }

    private fun releaseEffects() {
        try { noise?.release() } catch (_: Throwable) {}
        try { agc?.release() } catch (_: Throwable) {}
        noise = null
        agc = null
    }

    fun cancel() {
        val f = stop()
        try { f?.delete() } catch (_: Throwable) {}
    }
}
