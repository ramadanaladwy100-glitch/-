package com.example.data.more

import android.icu.util.IslamicCalendar
import java.util.Calendar

/** Shared Umm al-Qura Hijri conversion. Used by the calendar screen, fasting
 *  reminders and the offline prayer-times fallback so they never disagree. */
object HijriUtils {
    val MONTHS_AR = listOf("محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة")

    data class HijriDate(val day: Int, val month: Int, val year: Int) // month is 0-based

    fun of(timeMillis: Long): HijriDate {
        val h = IslamicCalendar()
        h.calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
        h.timeInMillis = timeMillis
        return HijriDate(h.get(Calendar.DAY_OF_MONTH), h.get(Calendar.MONTH), h.get(Calendar.YEAR))
    }

    fun of(cal: Calendar): HijriDate = of(cal.timeInMillis)

    fun formatted(cal: Calendar): String {
        val h = of(cal)
        return "${h.day} ${MONTHS_AR[h.month]} ${h.year} هـ"
    }
}
