package com.example.data.audio

import android.content.Context
import java.io.DataInputStream
import java.io.InputStream
import kotlin.math.abs

/** Millisecond start positions for the original MP3Quran Hafs files used by Khatma Downloads. */
internal class OfflineAyahTimings private constructor(private val records: Map<String, List<Recording>>) {
    private data class Recording(val durationMs: Int, val fileBytes: Int, val starts: IntArray)

    fun startMs(reciterId: String, surah: Int, ayah: Int, fileBytes: Long, durationMs: Int): Int? {
        val entry = records[reciterId]?.getOrNull(surah - 1) ?: return null
        // Provider duration is rounded to seconds; avoid even an apparently close
        // recording when the file size differs from the original audio download.
        if (durationMs <= 0 || entry.fileBytes.toLong() != fileBytes ||
            abs(durationMs.toLong() - entry.durationMs) > DURATION_TOLERANCE_MS) return null
        return entry.starts.getOrNull(ayah - 1)?.takeIf { it in 0 until durationMs }
    }

    companion object {
        internal const val ASSET = "khatma-ayah-starts.bin"
        private const val DURATION_TOLERANCE_MS = 1800L
        @Volatile private var instance: OfflineAyahTimings? = null

        fun get(context: Context): OfflineAyahTimings = instance ?: synchronized(this) {
            instance ?: context.assets.open(ASSET).use(::read).also { instance = it }
        }

        internal fun read(stream: InputStream): OfflineAyahTimings = DataInputStream(stream.buffered()).use { data ->
            check(data.readInt() == 0x5154494D && data.readInt() == 1)
            val count = data.readInt().also { check(it in 1..30) }
            OfflineAyahTimings(buildMap {
                repeat(count) {
                    val id = data.readUTF()
                    check(id !in this)
                    put(id, List(114) {
                        val duration = data.readInt()
                        val bytes = data.readInt()
                        val length = data.readInt().also { check(it in 0..286) }
                        Recording(duration, bytes, IntArray(length) { data.readInt() })
                    })
                }
            }).also { check(data.read() == -1) }
        }
    }
}
