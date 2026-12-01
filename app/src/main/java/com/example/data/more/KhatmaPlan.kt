package com.example.data.more

import com.example.data.local.KhatmaEntity

/** خطة الختمة: كم صفحة في اليوم لإنهاء الختمة في موعدها. */
data class KhatmaPlanInfo(
    val pagesToday: Int,      // ورد اليوم (صفحات)
    val daysLeft: Int,
    val remaining: Int,
    val diffPages: Int,       // موجب = متقدم، سالب = متأخر عن الخطة
    val finishDateMillis: Long
)

object KhatmaPlan {
    private const val DAY = 86_400_000L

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

    fun summaryLine(k: KhatmaEntity, now: Long = System.currentTimeMillis()): String {
        if (k.isCompleted || k.currentPagesRead >= k.totalPages) return "تمت الختمة 🌿"
        val p = compute(k, now)
        return "ورد اليوم ${p.pagesToday} صفحة • باقي ${p.daysLeft} يوم"
    }
}
