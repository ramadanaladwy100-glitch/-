package com.example.data.more

import android.content.Context

/**
 * التشغيل التلقائي: لما الصفحة تخلص، اللي بعدها تشتغل لوحده.
 * شغّال افتراضيًا، ولو المستخدم قفله بيفضل مقفول بعد ما يقفل التطبيق ويفتحه تاني.
 */
object AutoNextPrefs {
    private const val P = "tarteeli_auto_next"
    private fun sp(c: Context) = c.getSharedPreferences(P, Context.MODE_PRIVATE)

    fun on(c: Context): Boolean = sp(c).getBoolean("on", true)
    fun setOn(c: Context, v: Boolean) = sp(c).edit().putBoolean("on", v).apply()
}
