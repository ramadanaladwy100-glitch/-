package com.example.data.recorder

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import android.os.Build
import android.os.Process
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.io.RandomAccessFile
import kotlin.math.abs
import kotlin.math.sqrt

data class CaptureTelemetry(
    val level: Float = 0f,
    val peakDb: Float = -96f,
    val rmsDb: Float = -96f,
    val clipping: Boolean = false,
    val noiseFloorHint: String = "هادئ",
    val sampleRate: Int = WavTools.SAMPLE_RATE,
    val sourceLabel: String = "ميكروفون نقي",
    val hardwareNsActive: Boolean = false,
    val bars: List<Float> = List(24) { 0.12f }
)

/**
 * Low-latency Quran recitation microphone recorder writing straight to uncompressed PCM WAV
 * (48 kHz studio when supported, cleanly falling back to 44.1 kHz).
 *
 * Crucially avoids blindly forcing phone-call DSP (VOICE_COMMUNICATION / AGC / AEC / NS)
 * which damages Arabic makharij and soft ayah beginnings/endings.
 * Hardware NoiseSuppressor is OFF by default and only enabled when explicitly requested.
 */
class VoiceRecorder(private val context: Context) {

    private var record: AudioRecord? = null
    private var thread: Thread? = null
    private var target: File? = null
    private var noise: NoiseSuppressor? = null
    private var agc: AutomaticGainControl? = null
    private var aec: AcousticEchoCanceler? = null

    @Volatile
    private var running = false

    @Volatile
    private var capturedSampleRate = WavTools.SAMPLE_RATE

    private val _level = MutableStateFlow(0f)
    val level: StateFlow<Float> = _level.asStateFlow()

    private val _elapsedMs = MutableStateFlow(0L)
    val elapsedMs: StateFlow<Long> = _elapsedMs.asStateFlow()

    private val _telemetry = MutableStateFlow(CaptureTelemetry())
    val telemetry: StateFlow<CaptureTelemetry> = _telemetry.asStateFlow()

    val isRecording: Boolean get() = running
    val activeSampleRate: Int get() = capturedSampleRate

    @SuppressLint("MissingPermission")
    fun start(
        preferHighRes48k: Boolean = true,
        enableHardwareNs: Boolean = false
    ): File? {
        if (running) return null
        val dir = File(context.filesDir, "recordings/raw").apply { mkdirs() }
        val file = File(dir, "rec_" + System.currentTimeMillis() + ".wav")

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val supportsUnprocessed = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
            audioManager?.getProperty(AudioManager.PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED) == "true"

        // Priority order: clean unprocessed -> VOICE_RECOGNITION (no call AGC/EQ on most phones) -> MIC
        val candidateSources = buildList {
            if (supportsUnprocessed) add(MediaRecorder.AudioSource.UNPROCESSED to "خام غير معالَج (احترافي)")
            add(MediaRecorder.AudioSource.VOICE_RECOGNITION to "التقاط نقي للتلاوة")
            add(MediaRecorder.AudioSource.MIC to "ميكروفون قياسي")
        }
        val candidateRates = if (preferHighRes48k) {
            intArrayOf(WavTools.HIGH_RES_SAMPLE_RATE, WavTools.SAMPLE_RATE)
        } else {
            intArrayOf(WavTools.SAMPLE_RATE)
        }

        var chosenRec: AudioRecord? = null
        var chosenRate = WavTools.SAMPLE_RATE
        var chosenSourceLabel = "ميكروفون قياسي"

        outer@ for (rate in candidateRates) {
            val minBuf = AudioRecord.getMinBufferSize(
                rate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) continue
            val bufBytes = maxOf(minBuf, 4096) * 4

            for ((src, label) in candidateSources) {
                val attempt = try {
                    AudioRecord(
                        src,
                        rate,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                        bufBytes
                    )
                } catch (_: Throwable) {
                    null
                }
                if (attempt != null && attempt.state == AudioRecord.STATE_INITIALIZED) {
                    chosenRec = attempt
                    chosenRate = rate
                    chosenSourceLabel = label
                    break@outer
                } else {
                    try { attempt?.release() } catch (_: Throwable) {}
                }
            }
        }

        val rec = chosenRec ?: return null
        capturedSampleRate = chosenRate

        // Explicitly turn OFF call-style hardware processing unless user opted into hardware NS
        var hwNsActive = false
        try {
            if (NoiseSuppressor.isAvailable()) {
                noise = NoiseSuppressor.create(rec.audioSessionId)?.also {
                    it.enabled = enableHardwareNs
                    hwNsActive = enableHardwareNs && it.enabled
                }
            }
        } catch (_: Throwable) {
            noise = null
        }
        try {
            if (AutomaticGainControl.isAvailable()) {
                agc = AutomaticGainControl.create(rec.audioSessionId)?.also {
                    it.enabled = false
                }
            }
        } catch (_: Throwable) {
            agc = null
        }
        try {
            if (AcousticEchoCanceler.isAvailable()) {
                aec = AcousticEchoCanceler.create(rec.audioSessionId)?.also {
                    it.enabled = false
                }
            }
        } catch (_: Throwable) {
            aec = null
        }

        try {
            rec.startRecording()
        } catch (_: Throwable) {
            try { rec.release() } catch (_: Throwable) {}
            releaseEffects()
            return null
        }

        record = rec
        target = file
        running = true
        _level.value = 0f
        _elapsedMs.value = 0L
        _telemetry.value = CaptureTelemetry(
            sampleRate = chosenRate,
            sourceLabel = chosenSourceLabel,
            hardwareNsActive = hwNsActive
        )

        thread = Thread({
            try { Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO) } catch (_: Throwable) {}
            val raf = try {
                RandomAccessFile(file, "rw")
            } catch (_: Throwable) {
                null
            }
            try {
                if (raf != null) {
                    raf.setLength(0)
                    raf.write(ByteArray(WavTools.HEADER_SIZE))
                    val readFrames = 1024 // ~21-23 ms latency, zero dropouts even on low-end CPUs
                    val buf = ShortArray(readFrames)
                    val bytes = ByteArray(readFrames * 2)
                    val barHistory = FloatArray(24) { 0.10f }
                    var barIdx = 0
                    var totalBytes = 0L
                    var clipHoldFrames = 0
                    var quietEstimate = 0.004f
                    var uiTick = 0

                    while (running) {
                        val read = try { rec.read(buf, 0, readFrames) } catch (_: Throwable) { -1 }
                        if (read < 0) break
                        if (read == 0) continue

                        var peak = 0
                        var sumSq = 0.0
                        for (i in 0 until read) {
                            val s = buf[i].toInt()
                            bytes[i * 2] = (s and 0xFF).toByte()
                            bytes[i * 2 + 1] = ((s shr 8) and 0xFF).toByte()
                            val a = abs(s)
                            if (a > peak) peak = a
                            val f = a / 32768f
                            sumSq += f.toDouble() * f.toDouble()
                        }
                        raf.write(bytes, 0, read * 2)
                        totalBytes += read * 2L

                        val rmsLin = sqrt(sumSq / read).toFloat()
                        val peakLin = peak / 32768f
                        if (peak >= 31500) clipHoldFrames = 18 else if (clipHoldFrames > 0) clipHoldFrames--

                        // Track ambient floor lightly on low frames
                        if (rmsLin < quietEstimate * 1.8f && rmsLin > 0.0002f) {
                            quietEstimate = quietEstimate * 0.92f + rmsLin * 0.08f
                        }

                        val normLevel = (rmsLin * 3.8f).coerceIn(0f, 1f)
                        barHistory[barIdx] = normLevel.coerceAtLeast(0.08f)
                        barIdx = (barIdx + 1) % barHistory.size

                        uiTick++
                        if (uiTick % 2 == 0) {
                            val rotated = ArrayList<Float>(24)
                            for (k in 0 until 24) {
                                rotated.add(barHistory[(barIdx + k) % 24])
                            }
                            val floorDb = WavTools.linearToDb(quietEstimate)
                            val hint = when {
                                floorDb > -32f -> "ضوضاء مرتفعة — اقترب قليلًا أو فعّل الإزالة"
                                floorDb > -42f -> "بيئة متوسطة الهدوء"
                                else -> "بيئة هادئة ممتازة"
                            }
                            _level.value = normLevel
                            _elapsedMs.value = totalBytes * 1000L / (chosenRate * 2L)
                            _telemetry.value = CaptureTelemetry(
                                level = normLevel,
                                peakDb = WavTools.linearToDb(peakLin),
                                rmsDb = WavTools.linearToDb(rmsLin),
                                clipping = clipHoldFrames > 0,
                                noiseFloorHint = hint,
                                sampleRate = chosenRate,
                                sourceLabel = chosenSourceLabel,
                                hardwareNsActive = hwNsActive,
                                bars = rotated
                            )
                        }
                    }
                    WavTools.writeHeader(raf, totalBytes, sampleRate = chosenRate, channels = 1)
                }
            } catch (_: Throwable) {
                // Keep whatever audio was safely written
            } finally {
                try { raf?.close() } catch (_: Throwable) {}
            }
        }, "TarteelyAudioCapture").also { it.start() }

        return file
    }

    /** Stops recording and returns the untouched raw WAV file. */
    fun stop(): File? {
        if (!running && record == null) return null
        running = false
        try { thread?.join(2500) } catch (_: Throwable) {}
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
        try { aec?.release() } catch (_: Throwable) {}
        noise = null
        agc = null
        aec = null
    }

    fun cancel() {
        val f = stop()
        try { f?.delete() } catch (_: Throwable) {}
    }
}
