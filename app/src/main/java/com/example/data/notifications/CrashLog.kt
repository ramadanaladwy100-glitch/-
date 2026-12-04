package com.example.data.notifications

import android.content.Context
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * مسجّل أخطاء بسيط: بيكتب آخر خطأ (أو آخر فشل في خدمة التشغيل) في
 * SharedPreferences عشان يبان في كارت التشخيص، ونعرف السبب الحقيقي بدل التخمين.
 */
object CrashLog {
    private const val PREFS = "tarteeli_crash_log"
    private const val KEY_LAST = "last"

    private fun p(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun stamp(): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())

    /** بيسجّل استثناء بالكامل (أول ٤٠٠٠ حرف) */
    fun record(c: Context, where: String, t: Throwable) {
        try {
            val sw = StringWriter()
            t.printStackTrace(PrintWriter(sw))
            val body = sw.toString().take(4000)
            p(c).edit().putString(KEY_LAST, "${stamp()} [$where]\n$body").commit()
        } catch (_: Throwable) {
        }
    }

    /** بيسجّل نص قصير من غير استثناء */
    fun note(c: Context, where: String, text: String) {
        try {
            p(c).edit().putString(KEY_LAST, "${stamp()} [$where] $text").commit()
        } catch (_: Throwable) {
        }
    }

    fun last(c: Context): String? = try {
        p(c).getString(KEY_LAST, null)
    } catch (_: Throwable) {
        null
    }

    fun clear(c: Context) {
        try {
            p(c).edit().clear().commit()
        } catch (_: Throwable) {
        }
    }

    /** بيتثبّت مرة واحدة عند بدء التطبيق: أي crash بيتحفظ قبل ما التطبيق يقفل */
    fun install(context: Context) {
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        if (previous is Handler) return
        Thread.setDefaultUncaughtExceptionHandler(Handler(app, previous))
    }

    private class Handler(
        private val app: Context,
        private val previous: Thread.UncaughtExceptionHandler?
    ) : Thread.UncaughtExceptionHandler {
        override fun uncaughtException(thread: Thread, throwable: Throwable) {
            try {
                record(app, "crash/${thread.name}", throwable)
            } catch (_: Throwable) {
            }
            previous?.uncaughtException(thread, throwable)
        }
    }
}
