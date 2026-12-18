package com.example.data.more

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object MoreStore {
    private const val PREFS = "tarteeli_more"
    private fun p(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    val PRAYERS = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")

    fun dateKey(cal: Calendar): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(cal.timeInMillis))

    fun dayKey(daysAgo: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return dateKey(cal)
    }

    // ---- prayer tracker: bitmask (5 bits) per day ----
    fun prayerMask(c: Context, key: String): Int = p(c).getInt("pt_$key", 0)

    fun togglePrayer(c: Context, key: String, index: Int) {
        val m = prayerMask(c, key) xor (1 shl index)
        p(c).edit().putInt("pt_$key", m).apply()
    }

    /** بيعلّم الصلاة كمصلّاة (من غير ما يلغيها لو كانت متعلّمة) */
    fun markPrayer(c: Context, key: String, index: Int) {
        if (index < 0 || index > 4) return
        val m = prayerMask(c, key) or (1 shl index)
        p(c).edit().putInt("pt_$key", m).apply()
    }

    fun countBits(m: Int): Int = Integer.bitCount(m and 31)

    /** consecutive days (ending today, or yesterday if today incomplete) with all 5 prayers */
    fun fullDaysStreak(c: Context): Int {
        var streak = 0
        var d = if (countBits(prayerMask(c, dayKey(0))) == 5) 0 else 1
        while (d < 400 && countBits(prayerMask(c, dayKey(d))) == 5) { streak++; d++ }
        return streak
    }

    // ---- reminders ----
    const val K_WIRD = "wird"
    const val K_SLEEP = "sleep"
    const val K_FASTING = "fasting"
    const val K_MORNING = "azkar_morning"
    const val K_EVENING = "azkar_evening"

    // ---- azkar done today ----
    fun azkarDone(c: Context, k: String) = p(c).getBoolean("az_${k}_${dayKey(0)}", false)
    fun setAzkarDone(c: Context, k: String, v: Boolean) = p(c).edit().putBoolean("az_${k}_${dayKey(0)}", v).apply()

    // ---- widget extras (written by the app, read by the widget) ----
    fun saveLocation(c: Context, lat: Double, lng: Double) =
        p(c).edit().putString("w_lat", lat.toString()).putString("w_lng", lng.toString()).apply()
    /** اسم المدينة اللي المستخدم اختارها، للعرض في الويدجت. */
    fun saveLocationLabel(c: Context, label: String) = p(c).edit().putString("w_city", label).apply()

    fun locationLabel(c: Context): String = p(c).getString("w_city", "") ?: ""

    fun savedLocation(c: Context): Pair<Double, Double>? {
        val a = p(c).getString("w_lat", null)?.toDoubleOrNull() ?: return null
        val b = p(c).getString("w_lng", null)?.toDoubleOrNull() ?: return null
        return a to b
    }
    fun saveKhatmaSummary(c: Context, s: String) = p(c).edit().putString("w_khatma", s).apply()
    fun khatmaSummary(c: Context): String = p(c).getString("w_khatma", "") ?: ""
    fun saveKhatmaPercent(c: Context, v: Int) = p(c).edit().putInt("w_khatma_pct", v).apply()
    fun khatmaPercent(c: Context): Int = p(c).getInt("w_khatma_pct", 0)

    // ---- khatma days (يوم بيوم) ----
    fun khatmaDoneDays(c: Context, id: Long): Set<Int> =
        (p(c).getString("kh_done_$id", "") ?: "").split(",").mapNotNull { it.toIntOrNull() }.toSet()

    fun setKhatmaDoneDays(c: Context, id: Long, days: Set<Int>) =
        p(c).edit().putString("kh_done_$id", days.sorted().joinToString(",")).apply()

    fun clearKhatmaDays(c: Context, id: Long) = p(c).edit().remove("kh_done_$id").remove("kh_juz_$id").apply()

    /** أعلى جزء اتقال عنده «بارك الله فيك» في الختمة دي (عشان ما يتكررش لنفس الجزء) */
    fun khatmaJuzAnnounced(c: Context, id: Long): Int = p(c).getInt("kh_juz_$id", 0)

    fun setKhatmaJuzAnnounced(c: Context, id: Long, juz: Int) =
        p(c).edit().putInt("kh_juz_$id", juz).apply()

    fun remEnabled(c: Context, k: String) = p(c).getBoolean("rem_${k}_on", false)
    fun setRemEnabled(c: Context, k: String, v: Boolean) = p(c).edit().putBoolean("rem_${k}_on", v).apply()

    private fun defHour(k: String) = when (k) { K_WIRD -> 21; K_SLEEP -> 22; K_MORNING -> 5; K_EVENING -> 17; else -> 19 }
    private fun defMin(k: String) = when (k) { K_WIRD -> 0; K_SLEEP -> 30; K_MORNING -> 30; K_EVENING -> 15; else -> 30 }
    fun remHour(c: Context, k: String) = p(c).getInt("rem_${k}_h", defHour(k))
    fun remMinute(c: Context, k: String) = p(c).getInt("rem_${k}_m", defMin(k))
    fun setRemTime(c: Context, k: String, h: Int, m: Int) =
        p(c).edit().putInt("rem_${k}_h", h).putInt("rem_${k}_m", m).apply()

    // ---- memorization ----
    fun hifzDone(c: Context, surah: Int): Set<Int> =
        (p(c).getString("hifz_$surah", "") ?: "").split(",").mapNotNull { it.toIntOrNull() }.toSet()

    fun setHifzAyah(c: Context, surah: Int, ayah: Int, done: Boolean) {
        val s = hifzDone(c, surah).toMutableSet()
        if (done) s.add(ayah) else s.remove(ayah)
        p(c).edit().putString("hifz_$surah", s.sorted().joinToString(",")).apply()
    }

    fun hifzSurahsStarted(c: Context): List<Int> =
        (1..114).filter { hifzDone(c, it).isNotEmpty() }

    /** القارئ اللي المستخدم اختاره لقسم الحفظ (مجلد everyayah) */
    fun hifzReciter(c: Context): String =
        p(c).getString("hifz_reciter", "Alafasy_128kbps") ?: "Alafasy_128kbps"

    fun setHifzReciter(c: Context, folder: String) =
        p(c).edit().putString("hifz_reciter", folder).apply()

    fun hifzRepeatTarget(c: Context) = p(c).getInt("hifz_repeat", 10)
    fun setHifzRepeatTarget(c: Context, v: Int) = p(c).edit().putInt("hifz_repeat", v).apply()

    fun cacheSurahText(c: Context, surah: Int, json: String) = p(c).edit().putString("qtext_$surah", json).apply()
    fun cachedSurahText(c: Context, surah: Int): String? = p(c).getString("qtext_$surah", null)

    // ---- widget cache (written by the app, read by the widget) ----
    fun savePrayerTimes(c: Context, names: List<String>, hours: List<Int>, minutes: List<Int>) {
        val e = p(c).edit()
        e.putString("w_names", names.joinToString("|"))
        e.putString("w_h", hours.joinToString(","))
        e.putString("w_m", minutes.joinToString(","))
        e.apply()
    }

    /** returns triples (name, hour, minute) */
    fun loadPrayerTimes(c: Context): List<Triple<String, Int, Int>> {
        val n = p(c).getString("w_names", null)?.split("|") ?: return emptyList()
        val h = p(c).getString("w_h", "")!!.split(",").mapNotNull { it.toIntOrNull() }
        val m = p(c).getString("w_m", "")!!.split(",").mapNotNull { it.toIntOrNull() }
        if (n.size != h.size || n.size != m.size) return emptyList()
        return n.indices.map { Triple(n[it], h[it], m[it]) }
    }
}
