package com.example.data.recorder

import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.RandomAccessFile
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sqrt

data class WavInfo(
    val sampleRate: Int,
    val channels: Int,
    val bitsPerSample: Int,
    val dataStart: Int,
    val dataBytes: Long,
    val totalFrames: Int,
    val durationMs: Long
)

data class AudioAnalysis(
    val peakLinear: Float,
    val peakDb: Float,
    val rmsLinear: Float,
    val rmsDb: Float,
    val noiseFloorDb: Float,
    val crestFactorDb: Float,
    val clippingSamples: Int,
    val durationMs: Long
)

/**
 * Multi-rate PCM WAV helpers running 100% locally on device (no network, no paid libraries).
 * Supports 44.1 kHz and 48 kHz mono/stereo 16-bit PCM reading, accurate fmt chunk parsing,
 * safe chunked I/O, and acoustic level/noise-floor analysis for Quran recitation mastering.
 */
object WavTools {

    const val SAMPLE_RATE = 44100
    const val HIGH_RES_SAMPLE_RATE = 48000
    const val HEADER_SIZE = 44

    private fun intLE(v: Int): ByteArray = byteArrayOf(
        (v and 0xFF).toByte(),
        ((v shr 8) and 0xFF).toByte(),
        ((v shr 16) and 0xFF).toByte(),
        ((v shr 24) and 0xFF).toByte()
    )

    private fun shortLE(v: Int): ByteArray = byteArrayOf(
        (v and 0xFF).toByte(),
        ((v shr 8) and 0xFF).toByte()
    )

    private fun readUInt16LE(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 0xFF) or ((bytes[offset + 1].toInt() and 0xFF) shl 8)

    private fun readInt32LE(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 3].toInt() and 0xFF) shl 24)

    /** Patches the 44-byte PCM mono 16-bit header at the start of the file. */
    fun writeHeader(
        raf: RandomAccessFile,
        dataBytes: Long,
        sampleRate: Int = SAMPLE_RATE,
        channels: Int = 1
    ) {
        val sr = sampleRate.coerceIn(8000, 96000)
        val ch = channels.coerceIn(1, 2)
        val blockAlign = ch * 2
        val byteRate = sr * blockAlign
        raf.seek(0)
        raf.writeBytes("RIFF")
        raf.write(intLE((36L + dataBytes).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()))
        raf.writeBytes("WAVE")
        raf.writeBytes("fmt ")
        raf.write(intLE(16))
        raf.write(shortLE(1)) // PCM
        raf.write(shortLE(ch))
        raf.write(intLE(sr))
        raf.write(intLE(byteRate))
        raf.write(shortLE(blockAlign))
        raf.write(shortLE(16))
        raf.writeBytes("data")
        raf.write(intLE(dataBytes.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()))
    }

    /** Parses RIFF/WAVE header without loading the audio payload into memory. */
    fun parseInfo(file: File): WavInfo? {
        if (!file.exists() || file.length() <= HEADER_SIZE) return null
        val fileLen = file.length()
        RandomAccessFile(file, "r").use { raf ->
            val hdr = ByteArray(12)
            if (raf.read(hdr) != 12) return null
            if (String(hdr, 0, 4, Charsets.US_ASCII) != "RIFF") return null
            if (String(hdr, 8, 4, Charsets.US_ASCII) != "WAVE") return null

            var sampleRate = SAMPLE_RATE
            var channels = 1
            var bitsPerSample = 16
            var dataStart = -1
            var dataBytes = 0L

            var offset = 12L
            val chunkHdr = ByteArray(8)
            while (offset + 8 <= fileLen) {
                raf.seek(offset)
                if (raf.read(chunkHdr) != 8) break
                val id = String(chunkHdr, 0, 4, Charsets.US_ASCII)
                val len = readInt32LE(chunkHdr, 4).toLong() and 0xFFFFFFFFL
                if (id == "fmt " && len >= 16) {
                    val fmt = ByteArray(16)
                    if (raf.read(fmt) == 16) {
                        channels = readUInt16LE(fmt, 2).coerceIn(1, 2)
                        sampleRate = readInt32LE(fmt, 4).coerceIn(8000, 96000)
                        bitsPerSample = readUInt16LE(fmt, 14).coerceIn(8, 32)
                    }
                } else if (id == "data") {
                    dataStart = (offset + 8).toInt()
                    val available = (fileLen - (offset + 8)).coerceAtLeast(0L)
                    dataBytes = if (len == 0L || len > available) available else len
                    break
                }
                val step = 8L + len + (len and 1L)
                if (step <= 8L) break
                offset += step
            }
            if (dataStart < 0) return null
            val bytesPerFrame = (channels * (bitsPerSample / 8)).coerceAtLeast(1)
            val totalFrames = (dataBytes / bytesPerFrame).toInt()
            val durationMs = if (sampleRate > 0) totalFrames * 1000L / sampleRate else 0L
            return WavInfo(sampleRate, channels, bitsPerSample, dataStart, dataBytes, totalFrames, durationMs)
        }
    }

    /** Reads mono 16-bit PCM samples (downmixing stereo if needed) safely via buffered stream. */
    fun readPcm(file: File, maxSamples: Int = Int.MAX_VALUE): ShortArray {
        val info = parseInfo(file) ?: return ShortArray(0)
        if (info.bitsPerSample != 16 || info.totalFrames <= 0) return ShortArray(0)
        val count = info.totalFrames.coerceAtMost(maxSamples)
        val out = ShortArray(count)
        BufferedInputStream(FileInputStream(file), 32 * 1024).use { input ->
            var skipped = 0L
            while (skipped < info.dataStart) {
                val s = input.skip(info.dataStart - skipped)
                if (s <= 0) break
                skipped += s
            }
            val bytesPerFrame = info.channels * 2
            val bufFrames = 2048
            val buf = ByteArray(bufFrames * bytesPerFrame)
            var written = 0
            while (written < count) {
                val wantFrames = (count - written).coerceAtMost(bufFrames)
                val wantBytes = wantFrames * bytesPerFrame
                var got = 0
                while (got < wantBytes) {
                    val r = input.read(buf, got, wantBytes - got)
                    if (r < 0) break
                    got += r
                }
                val gotFrames = got / bytesPerFrame
                if (gotFrames <= 0) break
                if (info.channels == 1) {
                    for (i in 0 until gotFrames) {
                        val lo = buf[i * 2].toInt() and 0xFF
                        val hi = buf[i * 2 + 1].toInt() and 0xFF
                        out[written + i] = ((hi shl 8) or lo).toShort()
                    }
                } else {
                    for (i in 0 until gotFrames) {
                        val base = i * bytesPerFrame
                        val l = (((buf[base + 1].toInt() and 0xFF) shl 8) or (buf[base].toInt() and 0xFF)).toShort().toInt()
                        val r = (((buf[base + 3].toInt() and 0xFF) shl 8) or (buf[base + 2].toInt() and 0xFF)).toShort().toInt()
                        out[written + i] = ((l + r) / 2).toShort()
                    }
                }
                written += gotFrames
            }
            return if (written == count) out else out.copyOf(written)
        }
    }

    /** Reads samples together with the file's actual sample rate. */
    fun readPcmWithInfo(file: File, maxSamples: Int = Int.MAX_VALUE): Pair<ShortArray, Int> {
        val info = parseInfo(file) ?: return ShortArray(0) to SAMPLE_RATE
        return readPcm(file, maxSamples) to info.sampleRate
    }

    fun writeWav(file: File, samples: ShortArray, sampleRate: Int = SAMPLE_RATE) {
        file.parentFile?.mkdirs()
        RandomAccessFile(file, "rw").use { raf ->
            raf.setLength(0)
            raf.write(ByteArray(HEADER_SIZE))
            val chunkSamples = 4096
            val bytes = ByteArray(chunkSamples * 2)
            var idx = 0
            while (idx < samples.size) {
                val n = (samples.size - idx).coerceAtMost(chunkSamples)
                for (i in 0 until n) {
                    val s = samples[idx + i].toInt()
                    bytes[i * 2] = (s and 0xFF).toByte()
                    bytes[i * 2 + 1] = ((s shr 8) and 0xFF).toByte()
                }
                raf.write(bytes, 0, n * 2)
                idx += n
            }
            writeHeader(raf, samples.size * 2L, sampleRate = sampleRate, channels = 1)
        }
    }

    fun durationMs(file: File): Long {
        val info = parseInfo(file)
        if (info != null) return info.durationMs
        val dataBytes = (file.length() - HEADER_SIZE).coerceAtLeast(0L)
        return dataBytes * 1000L / (SAMPLE_RATE * 2L)
    }

    fun sampleRateOf(file: File): Int = parseInfo(file)?.sampleRate ?: SAMPLE_RATE

    /** Copies at most [maxSamples] from the start of the recording, for a quick preview. */
    fun head(file: File, maxSamples: Int): ShortArray = readPcm(file, maxSamples)

    /** Builds a compact normalized waveform envelope (0..1) suitable for UI preview bars. */
    fun waveformEnvelope(samples: ShortArray, buckets: Int = 72): List<Float> {
        if (samples.isEmpty() || buckets <= 0) return emptyList()
        val count = buckets.coerceAtLeast(1)
        val step = (samples.size.toFloat() / count).coerceAtLeast(1f)
        val out = ArrayList<Float>(count)
        var maxPeak = 1f
        val rawPeaks = FloatArray(count)
        for (b in 0 until count) {
            val start = (b * step).toInt().coerceIn(0, samples.lastIndex)
            val end = (((b + 1) * step).toInt()).coerceIn(start + 1, samples.size)
            var sumSq = 0.0
            var peak = 0f
            for (i in start until end) {
                val v = abs(samples[i] / 32768f)
                if (v > peak) peak = v
                sumSq += v * v
            }
            val rms = sqrt(sumSq / (end - start).coerceAtLeast(1)).toFloat()
            val blended = (peak * 0.55f + rms * 0.45f)
            rawPeaks[b] = blended
            if (blended > maxPeak) maxPeak = blended
        }
        val norm = maxPeak.coerceAtLeast(0.05f)
        for (b in 0 until count) {
            out.add((rawPeaks[b] / norm).coerceIn(0.06f, 1f))
        }
        return out
    }

    /** Computes peak, RMS, approximate noise floor, crest factor, and clipping count. */
    fun analyze(samples: ShortArray, sampleRate: Int = SAMPLE_RATE): AudioAnalysis {
        if (samples.isEmpty()) {
            return AudioAnalysis(0f, -96f, 0f, -96f, -96f, 0f, 0, 0L)
        }
        var peak = 0f
        var sumSq = 0.0
        var clips = 0
        for (s in samples) {
            val a = abs(s.toInt())
            if (a >= 32760) clips++
            val f = a / 32768f
            if (f > peak) peak = f
            sumSq += f.toDouble() * f.toDouble()
        }
        val rms = sqrt(sumSq / samples.size).toFloat()

        // Measure 25 ms frame energies to estimate stationary noise floor cleanly
        val frameSize = (sampleRate / 40).coerceAtLeast(256)
        val numFrames = samples.size / frameSize
        val noiseFloorDb = if (numFrames >= 4) {
            val frameRms = FloatArray(numFrames)
            for (f in 0 until numFrames) {
                val base = f * frameSize
                var fSq = 0.0
                for (i in 0 until frameSize) {
                    val v = samples[base + i] / 32768f
                    fSq += v * v
                }
                frameRms[f] = sqrt(fSq / frameSize).toFloat()
            }
            frameRms.sort()
            val idx = (numFrames * 0.15f).toInt().coerceIn(0, numFrames - 1)
            linearToDb(frameRms[idx])
        } else {
            linearToDb(rms)
        }

        val peakDb = linearToDb(peak)
        val rmsDb = linearToDb(rms)
        val crestDb = (peakDb - rmsDb).coerceAtLeast(0f)
        val durMs = if (sampleRate > 0) samples.size * 1000L / sampleRate else 0L
        return AudioAnalysis(peak, peakDb, rms, rmsDb, noiseFloorDb, crestDb, clips, durMs)
    }

    fun linearToDb(linear: Float): Float =
        if (linear <= 1e-5f) -96f else (20.0 * log10(linear.toDouble())).toFloat().coerceAtLeast(-96f)
}
