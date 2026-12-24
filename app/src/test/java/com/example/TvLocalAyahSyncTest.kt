package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.audio.OfflineAyahTimings
import com.example.data.quran.QuranDataProvider
import com.example.data.tv.TvAdvance
import com.example.data.tv.tvAdvanceDecision
import com.example.data.tv.tvAyahIndexAt
import com.example.data.tv.tvSurahFinished
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * وضع التلفزيون بقى يشغّل السورة المحمّلة **كاملة** ويمشي بالآية على أوقات الآيات
 * (khatma-ayah-starts.bin) بدل ملفات الآية-آية. التست ده بيثبت إن المسارين بيدّوا
 * نفس الآية في نفس اللحظة، وإن الملف اللي مش مطابق بيرجع لملفات الآيات.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TvLocalAyahSyncTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    private val reciters = listOf("minshawi_murattal", "afasy", "hussary")

    @Test fun full_file_timings_pick_the_same_ayah_as_the_ayah_files() {
        val timings = OfflineAyahTimings.get(app)
        for (reciter in reciters) {
            assertTrue("الأوقات ناقصة للقارئ $reciter", timings.hasReciter(reciter))
        }
        for (reciter in reciters) {
            for (surahNumber in listOf(1, 18, 36, 55, 112, 114)) {
                val count = QuranDataProvider.surahList.first { it.number == surahNumber }.versesCount
                val info = timings.recordingInfo(reciter, surahNumber)
                    ?: error("مفيش تسجيل مسجّل لـ $reciter سورة $surahNumber")
                val (durationMs, fileBytes) = info
                val starts = IntArray(count) { i ->
                    timings.startMs(reciter, surahNumber, i + 1, fileBytes.toLong(), durationMs) ?: -1
                }
                assertTrue(
                    "أوقات ناقصة: $reciter سورة $surahNumber — ${starts.count { it < 0 }} آية من غير وقت",
                    starts.all { it >= 0 }
                )
                // الوقت بترتيب: كل آية بتبدأ بعد اللي قبلها
                for (i in 1 until starts.size) {
                    assertTrue(
                        "ترتيب الأوقات غلط: $reciter سورة $surahNumber آية ${i + 1}",
                        starts[i] > starts[i - 1]
                    )
                }
                // اللحظة اللي آية k بتبدأ فيها لازم تطلع نفس آية k — ده اللي ملفات الآية-آية بتعمله بالظبط
                for (k in starts.indices) {
                    assertEquals(
                        "الآية اللي المفروض تظهر عند بداية الآية ${k + 1} — $reciter سورة $surahNumber",
                        k,
                        tvAyahIndexAt(starts, starts[k])
                    )
                }
                // وآخر آية قبل نهاية الملف: الفهرس ما يعديش آخر آية
                assertEquals(starts.size - 1, tvAyahIndexAt(starts, durationMs - 1))
            }
        }
    }

    @Test fun a_file_that_does_not_match_the_timings_falls_back() {
        val timings = OfflineAyahTimings.get(app)
        val (durationMs, fileBytes) = requireNotNull(timings.recordingInfo("minshawi_murattal", 1))
        // نفس الأوقات على ملف بحجم مختلف (زي ملف من مصدر تاني) → مفيش وقت، فالهوست يرجع لملفات الآيات
        assertNull(timings.startMs("minshawi_murattal", 1, 1, fileBytes.toLong() + 1, durationMs))
        // ونفس الحكاية لو المدة مختلفة أكتر من ١.٨ ثانية
        assertNull(timings.startMs("minshawi_murattal", 1, 1, fileBytes.toLong(), durationMs + 5_000))
        // والملف المطابق بالظبط بيشتغل
        assertTrue(timings.startMs("minshawi_murattal", 1, 1, fileBytes.toLong(), durationMs)!! >= 0)
    }

    @Test fun the_last_ayah_hands_over_to_the_next_downloaded_surah() {
        // الانتقال بيتقرر عند آخر آية بس (مش أي آية في النص)
        assertTrue(tvSurahFinished(index = 6, ayahCount = 7))
        assertFalse(tvSurahFinished(index = 5, ayahCount = 7))
        assertFalse(tvSurahFinished(index = 0, ayahCount = 0))

        // السورة اللي بعدها محمّلة → نكمّل عليها
        assertEquals(TvAdvance.Next(19), tvAdvanceDecision(18) { it == 19 })
        // مش محمّلة → وقفة برسالة، مش تنزيل تلقائي ومش تعدية للي بعدها
        assertEquals(TvAdvance.NotDownloaded(19), tvAdvanceDecision(18) { false })
        // آخر سورة في المصحف → وقوف هادي
        assertEquals(TvAdvance.End, tvAdvanceDecision(114) { true })
    }

    @Test fun the_end_of_the_downloaded_file_lands_on_the_last_ayah_and_hands_over() {
        val timings = OfflineAyahTimings.get(app)
        val (durationMs, fileBytes) = requireNotNull(timings.recordingInfo("minshawi_murattal", 18))
        val count = QuranDataProvider.surahList.first { it.number == 18 }.versesCount
        val starts = IntArray(count) { i ->
            timings.startMs("minshawi_murattal", 18, i + 1, fileBytes.toLong(), durationMs) ?: -1
        }
        // آخر لحظة في الملف = آخر آية، وهي اللي بتفتح باب الانتقال للسورة اللي بعدها
        val lastIndex = tvAyahIndexAt(starts, durationMs - 1)
        assertEquals(count - 1, lastIndex)
        assertTrue(tvSurahFinished(lastIndex, count))
        // والآية اللي قبلها مش بتفتح الانتقال
        assertFalse(tvSurahFinished(lastIndex - 1, count))
    }
}
