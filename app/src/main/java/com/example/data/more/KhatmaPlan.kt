package com.example.data.more

import com.example.data.local.KhatmaEntity
import com.example.data.quran.QuranDataProvider
import com.example.data.quran.QuranSurahTextProvider

/** خطة الختمة: كم صفحة في اليوم لإنهاء الختمة في موعدها. */
data class KhatmaPlanInfo(
    val pagesToday: Int,      // ورد اليوم (صفحات)
    val daysLeft: Int,
    val remaining: Int,
    val diffPages: Int,       // موجب = متقدم، سالب = متأخر عن الخطة
    val finishDateMillis: Long
)

/** ورد يوم واحد: صفحات + سورة وآيات البداية والنهاية. */
data class WirdRange(
    val startPage: Int,
    val endPage: Int,
    val startSurah: Int,
    val startAyah: Int,
    val endSurah: Int,
    val endAyah: Int
)

object KhatmaPlan {
    private const val DAY = 86_400_000L
    const val TOTAL_PAGES = 604

    fun compute(k: KhatmaEntity, now: Long = System.currentTimeMillis()): KhatmaPlanInfo {
        val target = k.targetDays.coerceAtLeast(1)
        val elapsed = ((now - k.startDate) / DAY).toInt().coerceAtLeast(0)
        val daysLeft = (target - elapsed).coerceAtLeast(1)
        val remaining = (k.totalPages - k.currentPagesRead).coerceAtLeast(0)
        val perDay = if (remaining == 0) 0 else (remaining + daysLeft - 1) / daysLeft
        val expected = (k.totalPages.toLong() * (elapsed + 1).coerceAtMost(target) / target).toInt()
        val finish = k.startDate + target * DAY
        return KhatmaPlanInfo(perDay, daysLeft, remaining, k.currentPagesRead - expected, finish)
    }

    /** رقم اليوم من بداية الختمة (٠ = أول يوم). */
    fun todayIndex(k: KhatmaEntity, now: Long = System.currentTimeMillis()): Int =
        ((now - k.startDate) / DAY).toInt().coerceAtLeast(0)

    /**
     * صفحات ورد اليوم رقم [dayIndex] (يبدأ من ٠): المصحف ٦٠٤ صفحة مقسومة بالتساوي على عدد الأيام،
     * وآخر يوم بياخد الباقي لحد آخر صفحة عشان المجموع يقفل على ٦٠٤ بالظبط.
     */
    fun dayPages(days: Int, dayIndex: Int): IntRange {
        val n = days.coerceIn(1, TOTAL_PAGES)
        val i = dayIndex.coerceIn(0, n - 1)
        val perDay = TOTAL_PAGES / n
        val extra = TOTAL_PAGES % n   // أول (extra) يوم بياخد صفحة زيادة
        val start = i * perDay + minOf(i, extra) + 1
        val end = start + perDay - 1 + if (i < extra) 1 else 0
        val s = start.coerceIn(1, TOTAL_PAGES)
        return s..end.coerceIn(s, TOTAL_PAGES)
    }

    /** الأيام اللي خلصت فعلًا حسب صفحات القراءة المحفوظة (ترحيل تقدم الختمات القديمة). */
    fun daysCovered(k: KhatmaEntity): Set<Int> =
        (0 until k.targetDays.coerceIn(1, TOTAL_PAGES))
            .filter { dayPages(k.targetDays, it).last <= k.currentPagesRead }
            .toSet()

    /** عدد صفحات الورد اليومي لمدة معيّنة. */
    fun pagesPerDay(days: Int): Int = (TOTAL_PAGES + days.coerceIn(1, TOTAL_PAGES) - 1) / days.coerceIn(1, TOTAL_PAGES)

    /** سورة وآيات ورد اليوم، من صفحة البداية لصفحة النهاية. */
    fun wird(k: KhatmaEntity, dayIndex: Int): WirdRange? {
        val pages = dayPages(k.targetDays, dayIndex)
        val start = QuranSurahTextProvider.pageStart(pages.first) ?: return null
        val end: Pair<Int, Int> = if (pages.last >= TOTAL_PAGES) {
            114 to 6
        } else {
            val next = QuranSurahTextProvider.pageStart(pages.last + 1)
            when {
                next == null -> 114 to 6
                next.second > 1 -> next.first to (next.second - 1)
                else -> {
                    val prev = next.first - 1
                    prev to (QuranDataProvider.surahList.firstOrNull { it.number == prev }?.versesCount ?: 1)
                }
            }
        }
        return WirdRange(pages.first, pages.last, start.first, start.second, end.first, end.second)
    }

    fun surahName(number: Int): String =
        QuranDataProvider.surahList.firstOrNull { it.number == number }?.name ?: ""

    fun wirdText(w: WirdRange): String = if (w.startSurah == w.endSurah) {
        if (w.startAyah == w.endAyah) "سورة ${surahName(w.startSurah)} · آية ${w.startAyah}"
        else "سورة ${surahName(w.startSurah)} · آية ${w.startAyah}–${w.endAyah}"
    } else {
        "من سورة ${surahName(w.startSurah)} آية ${w.startAyah} إلى سورة ${surahName(w.endSurah)} آية ${w.endAyah}"
    }

    /** سطر التقدم: كام يوم خلص من إجمالي أيام الختمة. */
    fun daySummary(k: KhatmaEntity, doneDays: Int): String =
        if (k.isCompleted || doneDays >= k.targetDays) "تمت الختمة 🌿"
        else "خلصت $doneDays من ${k.targetDays} يوم"

    fun summaryLine(k: KhatmaEntity, now: Long = System.currentTimeMillis()): String {
        if (k.isCompleted || k.currentPagesRead >= k.totalPages) return "تمت الختمة 🌿"
        val p = compute(k, now)
        return "ورد اليوم ${p.pagesToday} صفحة • باقي ${p.daysLeft} يوم"
    }
}
