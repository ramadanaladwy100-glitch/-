package com.example.data.ramadan

import android.icu.util.IslamicCalendar
import com.example.data.model.PrayerSettings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/** يوم واحد في إمساكية رمضان. */
data class RamadanDay(
    val day: Int,
    val weekday: String,
    val dateLabel: String,
    val dateMillis: Long,
    val imsak: String,
    val fajr: String,
    val maghrib: String,
    val isha: String,
    val imsakMinutes: Int,
    val fajrMinutes: Int,
    val maghribMinutes: Int,
    val ishaMinutes: Int
)

/**
 * حسابات رمضان: بداية الشهر الهجري (أم القرى)، عدّاد الأيام، والإمساكية لكل يوم
 * بنفس معادلات حساب المواقيت اللي التطبيق بيستخدمها أوفلاين (بدون إنترنت).
 */
object RamadanCalc {

    private const val DAY = 86_400_000L
    private val RAMADAN_MONTH = 8 // في android.icu الشهر ٠ = محرم، فرمز رمضان = ٨

    private fun hijriCalendar(now: Long): IslamicCalendar = IslamicCalendar().apply {
        calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
        timeInMillis = now
    }

    /** (السنة، الشهر ٠-based، اليوم) بالهجري. */
    fun hijri(now: Long = System.currentTimeMillis()): Triple<Int, Int, Int> {
        val c = hijriCalendar(now)
        return Triple(
            c.get(Calendar.YEAR),
            c.get(Calendar.MONTH),
            c.get(Calendar.DAY_OF_MONTH)
        )
    }

    /** أول يوم من رمضان لسنة هجرية معيّنة (منتصف ليل اليوم الأول). */
    fun ramadanStart(hijriYear: Int): Long {
        val c = IslamicCalendar().apply {
            calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
            clear()
            set(hijriYear, RAMADAN_MONTH, 1, 0, 0, 0)
        }
        return c.timeInMillis
    }

    /** عدد أيام رمضان في السنة (٢٩ أو ٣٠). */
    fun ramadanLength(hijriYear: Int): Int {
        val diff = (ramadanStart(hijriYear + 1) - ramadanStart(hijriYear)) / DAY
        return diff.toInt().coerceIn(29, 30)
    }

    /** سنة رمضان اللي إحنا جواها، أو القادمة لو لسه. */
    fun currentOrNextYear(now: Long = System.currentTimeMillis()): Int {
        val (y, m, _) = hijri(now)
        return when {
            m == RAMADAN_MONTH -> y
            now < ramadanStart(y) -> y
            else -> y + 1
        }
    }

    /** يوم رمضان الحالي (١..٣٠)، أو null لو إحنا مش في رمضان. */
    fun dayOfRamadan(now: Long = System.currentTimeMillis()): Int? {
        val (_, m, d) = hijri(now)
        return if (m == RAMADAN_MONTH) d else null
    }

    fun millisToRamadan(now: Long = System.currentTimeMillis()): Long =
        (ramadanStart(currentOrNextYear(now)) - now).coerceAtLeast(0)

    /** الإمساكية: كل أيام رمضان بمواقيت الإمساك والفجر والإفطار (المغرب) والعشاء. */
    fun timetable(settings: PrayerSettings, hijriYear: Int): List<RamadanDay> {
        val length = ramadanLength(hijriYear)
        val start = ramadanStart(hijriYear)
        val weekdayFmt = SimpleDateFormat("EEEE", Locale("ar"))
        val dateFmt = SimpleDateFormat("d MMMM", Locale("ar"))
        val out = ArrayList<RamadanDay>(length)
        for (i in 0 until length) {
            val millis = start + i * DAY + 12 * 3_600_000L // منتصف اليوم عشان التوقيت الصيفي
            val t = timesFor(millis, settings)
            out.add(
                RamadanDay(
                    day = i + 1,
                    weekday = weekdayFmt.format(Date(millis)),
                    dateLabel = dateFmt.format(Date(millis)),
                    dateMillis = millis,
                    imsak = formatTime(t[0]),
                    fajr = formatTime(t[1]),
                    maghrib = formatTime(t[2]),
                    isha = formatTime(t[3]),
                    imsakMinutes = t[0],
                    fajrMinutes = t[1],
                    maghribMinutes = t[2],
                    ishaMinutes = t[3]
                )
            )
        }
        return out
    }

    /** مواقيت يوم واحد: [الإمساك، الفجر، المغرب، العشاء] بالدقائق من منتصف الليل. */
    fun timesFor(dateMillis: Long, settings: PrayerSettings): IntArray {
        val cal = Calendar.getInstance().apply { timeInMillis = dateMillis }
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        val lat = settings.latitude
        val lng = settings.longitude
        val tzOffsetHours = TimeZone.getDefault().getOffset(dateMillis) / 3_600_000.0

        val gamma = 2.0 * PI / 365.0 * (dayOfYear - 1)
        val eqtime = 229.18 * (
            0.000075 + 0.001868 * cos(gamma) - 0.032077 * sin(gamma) -
                0.014615 * cos(2 * gamma) - 0.040849 * sin(2 * gamma)
            )
        val decl = 0.006918 - 0.399912 * cos(gamma) + 0.070257 * sin(gamma) -
            0.006758 * cos(2 * gamma) + 0.000907 * sin(2 * gamma) -
            0.002697 * cos(3 * gamma) + 0.00148 * sin(3 * gamma)

        val solarNoonMinutes = 12.0 * 60.0 + tzOffsetHours * 60.0 - lng * 4.0 - eqtime

        val (fajrAngle, ishaAngle, ishaFixedMinutes) = when (settings.calculationMethodId) {
            4 -> Triple(18.5, 0.0, 90.0)   // أم القرى
            3 -> Triple(18.0, 17.0, 0.0)   // رابطة العالم الإسلامي
            2 -> Triple(15.0, 15.0, 0.0)   // ISNA
            1 -> Triple(18.0, 18.0, 0.0)   // كراتشي
            8 -> Triple(18.2, 0.0, 90.0)   // دبي
            13 -> Triple(18.0, 17.0, 0.0)  // ديانت
            12 -> Triple(12.0, 12.0, 0.0)  // UOIF
            else -> Triple(19.5, 17.5, 0.0) // الهيئة المصرية العامة للمساحة
        }

        fun hourAngle(angleDegrees: Double): Double {
            val latRad = Math.toRadians(lat)
            val angleRad = Math.toRadians(-angleDegrees)
            val cosHA = (sin(angleRad) - sin(latRad) * sin(decl)) / (cos(latRad) * cos(decl))
            return Math.toDegrees(acos(cosHA.coerceIn(-1.0, 1.0))) * 4.0
        }

        val sunriseSunsetHA = hourAngle(0.8333)
        val maghribMins = (solarNoonMinutes + sunriseSunsetHA).toInt() + settings.maghribAdjustmentMinutes
        val fajrMins = (solarNoonMinutes - hourAngle(fajrAngle)).toInt() + settings.fajrAdjustmentMinutes
        val ishaMins = if (ishaFixedMinutes > 0.0) {
            maghribMins + ishaFixedMinutes.toInt() + settings.ishaAdjustmentMinutes
        } else {
            (solarNoonMinutes + hourAngle(ishaAngle)).toInt() + settings.ishaAdjustmentMinutes
        }
        // الإمساك قبل الفجر بعشر دقايق (زي المعتاد في الإمساكيات)
        val imsakMins = fajrMins - 10
        return intArrayOf(imsakMins, fajrMins, maghribMins, ishaMins)
    }

    /** يحوّل الأرقام لعربية-هندية عشان القسم كله يبقى بنفس الشكل. */
    fun ar(value: Any): String {
        val map = charArrayOf('٠','١','٢','٣','٤','٥','٦','٧','٨','٩')
        return value.toString().map { c -> if (c in '0'..'9') map[c - '0'] else c }.joinToString("")
    }

    /** نفس صيغة المواقيت المستخدمة في باقي التطبيق: "٥:١٢ ص". */
    fun formatTime(minutes: Int): String {
        val m0 = (minutes % (24 * 60) + 24 * 60) % (24 * 60)
        val h = m0 / 60
        val m = m0 % 60
        val isPm = h >= 12
        val h12 = if (h % 12 == 0) 12 else h % 12
        val mStr = if (m < 10) "0$m" else "$m"
        return ar("$h12:$mStr ${if (isPm) "م" else "ص"}")
    }

    /** فرق زمني مقروء: "٢ ساعة و١٤ دقيقة". */
    fun humanLeft(millis: Long): String {
        val total = (millis / 1000).coerceAtLeast(0)
        val h = total / 3600
        val m = (total % 3600) / 60
        return when {
            h > 0 && m > 0 -> "$h ساعة و$m دقيقة"
            h > 0 -> "$h ساعة"
            m > 0 -> "$m دقيقة"
            else -> "أقل من دقيقة"
        }
    }

    /** جزء من اليوم بين لحظتين (٠..١) لعرض شريط التقدم. */
    fun fractionBetween(now: Long, fromMillis: Long, toMillis: Long): Float {
        if (toMillis <= fromMillis) return 0f
        return ((now - fromMillis).toFloat() / (toMillis - fromMillis)).coerceIn(0f, 1f)
    }
}
