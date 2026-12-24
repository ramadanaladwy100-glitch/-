package com.example.data.audio

import android.content.Context
import java.io.DataInputStream
import java.io.InputStream
import kotlin.math.abs

/** Millisecond start positions for the original MP3Quran Hafs files used by Khatma Downloads. */
internal data class AyahSegment(val startMs: Int, val endMs: Int)

internal class OfflineAyahTimings private constructor(private val records: Map<String, List<Recording>>) {
    private data class Recording(val durationMs: Int, val fileBytes: Int, val ranges: IntArray)

    fun startMs(reciterId: String, surah: Int, ayah: Int, fileBytes: Long, durationMs: Int): Int? =
        segment(reciterId, surah, ayah, fileBytes, durationMs)?.startMs

    fun hasReciter(reciterId: String): Boolean = reciterId in records

    /** (المدة بالملي ثانية, حجم الملف بالبايت) اللي الأوقات دي اتحسبت عليه — للاختبارات وللمطابقة */
    internal fun recordingInfo(reciterId: String, surah: Int): Pair<Int, Int>? =
        records[reciterId]?.getOrNull(surah - 1)?.let { it.durationMs to it.fileBytes }

    // null fileBytes is reserved for the known original MP3Quran stream URL, not user files.
    fun segment(reciterId: String, surah: Int, ayah: Int, fileBytes: Long?, durationMs: Int): AyahSegment? {
        val entry = records[reciterId]?.getOrNull(surah - 1) ?: return null
        if (ayah !in 1..286 || durationMs <= 0 ||
            (fileBytes != null && entry.fileBytes.toLong() != fileBytes) ||
            abs(durationMs.toLong() - entry.durationMs) > DURATION_TOLERANCE_MS) return null
        val offset = (ayah - 1) * 2
        val start = entry.ranges.getOrNull(offset) ?: return null
        val end = entry.ranges.getOrNull(offset + 1)?.coerceAtMost(durationMs) ?: return null
        return if (start in 0 until end) AyahSegment(start, end) else null
    }

    companion object {
        internal const val ASSET = "khatma-ayah-starts.bin"
        private const val DURATION_TOLERANCE_MS = 1800L
        @Volatile private var instance: OfflineAyahTimings? = null

        fun get(context: Context): OfflineAyahTimings = instance ?: synchronized(this) {
            instance ?: context.assets.open(ASSET).use(::read).also { instance = it }
        }

        internal fun read(stream: InputStream): OfflineAyahTimings = DataInputStream(stream.buffered()).use { data ->
            check(data.readInt() == 0x5154494D && data.readInt() == 2)
            val count = data.readInt().also { check(it in 1..30) }
            OfflineAyahTimings(buildMap {
                repeat(count) {
                    val id = data.readUTF()
                    check(id !in this)
                    put(id, List(114) {
                        val duration = data.readInt()
                        val bytes = data.readInt()
                        val length = data.readInt().also { check(it in 0..286) }
                        Recording(duration, bytes, IntArray(length * 2) { data.readInt() })
                    })
                }
            }).also { check(data.read() == -1) }
        }
    }
}
