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

    data class Occasion(val day: Int, val month: Int, val title: String, val note: String = "")

    /** مناسبات هجرية معروفة. التواريخ على تقويم أم القرى الحسابي وقد تختلف يومًا بحسب الرؤية. */
    val OCCASIONS = listOf(
        Occasion(1, 0, "رأس السنة الهجرية"),
        Occasion(10, 0, "يوم عاشوراء", "يُسن صيامه، وصيام يوم قبله"),
        Occasion(12, 2, "المولد النبوي", "ذكرى مولد النبي ﷺ عند من يحييها"),
        Occasion(27, 6, "الإسراء والمعراج", "الذكرى عند من يذكّرها"),
        Occasion(15, 7, "ليلة النصف من شعبان", "اختلف العلماء في تخصيصها"),
        Occasion(1, 8, "أول رمضان"),
        Occasion(27, 8, "ليلة القدر المرجوة", "تُلتمس في العشر الأواخر"),
        Occasion(1, 9, "عيد الفطر"),
        Occasion(9, 11, "يوم عرفة", "أفضل أيام السنة، ويُسن صيامه لغير الحاج"),
        Occasion(10, 11, "عيد الأضحى"),
        Occasion(11, 11, "أيام التشريق", "أيام أكل وشرب وذكر، ويُسن التكبير"),
        Occasion(12, 11, "أيام التشريق"),
        Occasion(13, 11, "أيام التشريق")
    )

    fun occasionsOfMonth(month: Int): List<Occasion> = OCCASIONS.filter { it.month == month }.sortedBy { it.day }

    fun occasionOn(day: Int, month: Int): Occasion? = OCCASIONS.firstOrNull { it.day == day && it.month == month }

    fun formatted(cal: Calendar): String {
        val h = of(cal)
        return "${h.day} ${MONTHS_AR[h.month]} ${h.year} هـ"
    }
}
