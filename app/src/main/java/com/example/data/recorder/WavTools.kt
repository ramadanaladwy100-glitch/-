package com.example.data.recorder

import java.io.File
import java.io.RandomAccessFile

/** Small WAV helpers: everything here runs on the phone, no network, no library. */
object WavTools {

    const val SAMPLE_RATE = 44100
    private const val HEADER_SIZE = 44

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

    /** Patches the 44 byte PCM mono 16 bit header at the start of the file. */
    fun writeHeader(raf: RandomAccessFile, dataBytes: Long) {
        raf.seek(0)
        raf.writeBytes("RIFF")
        raf.write(intLE((36 + dataBytes).toInt()))
        raf.writeBytes("WAVE")
        raf.writeBytes("fmt ")
        raf.write(intLE(16))
        raf.write(shortLE(1))
        raf.write(shortLE(1))
        raf.write(intLE(SAMPLE_RATE))
        raf.write(intLE(SAMPLE_RATE * 2))
        raf.write(shortLE(2))
        raf.write(shortLE(16))
        raf.writeBytes("data")
        raf.write(intLE(dataBytes.toInt()))
    }

    fun readPcm(file: File): ShortArray {
        if (!file.exists() || file.length() <= HEADER_SIZE) return ShortArray(0)
        val bytes = file.readBytes()
        var offset = 12
        var dataStart = -1
        var dataLen = 0
        while (offset + 8 <= bytes.size) {
            val id = String(bytes, offset, 4, Charsets.US_ASCII)
            val len = (bytes[offset + 4].toInt() and 0xFF) or
                ((bytes[offset + 5].toInt() and 0xFF) shl 8) or
                ((bytes[offset + 6].toInt() and 0xFF) shl 16) or
                ((bytes[offset + 7].toInt() and 0xFF) shl 24)
            if (id == "data") {
                dataStart = offset + 8
                dataLen = if (len <= 0 || dataStart + len > bytes.size) bytes.size - dataStart else len
                break
            }
            if (len <= 0) break
            offset += 8 + len
        }
        if (dataStart < 0) return ShortArray(0)
        val count = dataLen / 2
        val out = ShortArray(count)
        for (i in 0 until count) {
            val lo = bytes[dataStart + i * 2].toInt() and 0xFF
            val hi = bytes[dataStart + i * 2 + 1].toInt() and 0xFF
            out[i] = ((hi shl 8) or lo).toShort()
        }
        return out
    }

    fun writeWav(file: File, samples: ShortArray) {
        file.parentFile?.mkdirs()
        RandomAccessFile(file, "rw").use { raf ->
            raf.setLength(0)
            raf.write(ByteArray(HEADER_SIZE))
            val bytes = ByteArray(samples.size * 2)
            for (i in samples.indices) {
                val s = samples[i].toInt()
                bytes[i * 2] = (s and 0xFF).toByte()
                bytes[i * 2 + 1] = ((s shr 8) and 0xFF).toByte()
            }
            raf.write(bytes)
            writeHeader(raf, bytes.size.toLong())
        }
    }

    fun durationMs(file: File): Long {
        val dataBytes = (file.length() - HEADER_SIZE).coerceAtLeast(0)
        return dataBytes * 1000L / (SAMPLE_RATE * 2L)
    }

    /** Copies at most [maxSamples] from the start of the recording, for a quick preview. */
    fun head(file: File, maxSamples: Int): ShortArray {
        val all = readPcm(file)
        return if (all.size <= maxSamples) all else all.copyOfRange(0, maxSamples)
    }
}
