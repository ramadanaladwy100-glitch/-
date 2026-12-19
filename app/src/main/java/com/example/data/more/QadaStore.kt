package com.example.data.more

import android.content.Context

/**
 * عدّاد القضاء: صيام رمضان والصلوات الفايتة. كل رقم بيتحفظ في SharedPreferences،
 * فبيفضل زي ما هو بعد ما التطبيق يتقفل وبعد تحديث التطبيق.
 */
object QadaStore {
    private const val PREFS = "tarteeli_qada"
    const val FASTING = "fasting"
    val prayers = listOf("fajr", "dhuhr", "asr", "maghrib", "isha")
    val all: List<String> = listOf(FASTING) + prayers

    fun title(k: String): String = when (k) {
        FASTING -> "صيام رمضان"
        "fajr" -> "صلاة الفجر"
        "dhuhr" -> "صلاة الظهر"
        "asr" -> "صلاة العصر"
        "maghrib" -> "صلاة المغرب"
        else -> "صلاة العشاء"
    }

    fun unit(k: String): String = if (k == FASTING) "يوم" else "صلاة"

    private fun p(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun count(c: Context, k: String): Int = p(c).getInt("n_$k", 0).coerceAtLeast(0)

    fun setCount(c: Context, k: String, v: Int) {
        val safe = v.coerceAtLeast(0)
        val e = p(c).edit().putInt("n_$k", safe)
        if (safe > 0) e.putBoolean("d_$k", false)
        e.apply()
    }

    fun add(c: Context, k: String, delta: Int) = setCount(c, k, count(c, k) + delta)

    /** المستخدم قال «خلصت» على البند ده. */
    fun done(c: Context, k: String): Boolean = p(c).getBoolean("d_$k", false)

    fun doneAt(c: Context, k: String): Long = p(c).getLong("t_$k", 0L)

    fun markDone(c: Context, k: String) {
        p(c).edit()
            .putInt("n_$k", 0)
            .putBoolean("d_$k", true)
            .putLong("t_$k", System.currentTimeMillis())
            .apply()
    }

    fun reopen(c: Context, k: String) {
        p(c).edit().putBoolean("d_$k", false).remove("t_$k").apply()
    }

    fun total(c: Context): Int = all.sumOf { count(c, it) }

    fun doneCount(c: Context): Int = all.count { done(c, it) }
}
