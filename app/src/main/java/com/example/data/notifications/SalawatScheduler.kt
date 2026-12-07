package com.example.data.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object SalawatScheduler {
    const val ACTION = "com.example.action.SALAWAT_ALARM"
    const val EXTRA_TEST = "test"
    private const val REQ = 300

    const val CH_DEFAULT = "salawat_default_v1"
    const val CH_VIBRATE = "salawat_vibrate_v1"
    const val CH_SILENT = "salawat_silent_v1"

    // النقشبندي + تسجيل المستخدم (٧ ثواني) + ١٥ مقطع من تسجيل المستخدم
    val CLIP_RAW = listOf(6, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24)
    val CLIP_RES = listOf(
        com.example.R.raw.salawat_6,
        com.example.R.raw.salawat_9,
        com.example.R.raw.salawat_10,
        com.example.R.raw.salawat_11,
        com.example.R.raw.salawat_12,
        com.example.R.raw.salawat_13,
        com.example.R.raw.salawat_14,
        com.example.R.raw.salawat_15,
        com.example.R.raw.salawat_16,
        com.example.R.raw.salawat_17,
        com.example.R.raw.salawat_18,
        com.example.R.raw.salawat_19,
        com.example.R.raw.salawat_20,
        com.example.R.raw.salawat_21,
        com.example.R.raw.salawat_22,
        com.example.R.raw.salawat_23,
        com.example.R.raw.salawat_24
    )
    val CLIP_NAMES = listOf(
        "اللهم صلِّ وسلم على نبينا محمد (النقشبندي)",
        "تسجيلك الخاص (٧ ثواني)",
        "1 - صل على محمد",
        "2 - اللهم صل وسلم على سيدنا محمد",
        "3 - اللهم صل على محمد وعلى آل محمد",
        "4 - اللهم صل وسلم على نبينا محمد",
        "5 - اللهم صل على سيدنا محمد",
        "6 - اللهم صل على سيدنا محمد",
        "7 - اللهم صل على النبي المختار",
        "8 - اللهم صل على سيدنا ونبينا محمد",
        "9 - وصل اللهم وسلم وبارك على سيدنا ونبينا محمد",
        "10 - اللهم صل على محمد",
        "11 - اللهم صل على محمد وآل محمد",
        "12 - اللهم صل وسلم على نبينا محمد",
        "13 - تذكركم بالصلاة على الحبيب",
        "14 - إن الله وملائكته يصلون على النبي",
        "15 - صل على النبي"
    )
    const val CH_CUSTOM = "salawat_custom_v1"
    const val CH_FG = "salawat_fg_v1"
    // مقاطع المنشاوي المضمّنة — بتظهر في اختيار صوت التذكير زي الباقي
    val MINSHAWI_RES = listOf(
        com.example.R.raw.minshawi_salawat_1,
        com.example.R.raw.minshawi_salawat_2,
        com.example.R.raw.minshawi_salawat_3,
        com.example.R.raw.minshawi_salawat_4,
        com.example.R.raw.minshawi_salawat_5
    )
    val MINSHAWI_NAMES = listOf(
        "المنشاوي — مقطع ١ (٣٢ ثانية)",
        "المنشاوي — مقطع ٢ (١٢ ثانية)",
        "المنشاوي — مقطع ٣ (١١ ثانية)",
        "المنشاوي — مقطع ٤ (١٠ ثواني)",
        "المنشاوي — مقطع ٥ (١٣ ثانية)"
    )

    /** رقم المورد للتسجيل المختار: "builtin:<i>" أو "minshawi:<i>"، أو null لو ملف/عشوائي */
    fun resForSelection(selection: String): Int? = when {
        selection.startsWith("builtin:") -> selection.removePrefix("builtin:").toIntOrNull()?.let { CLIP_RES.getOrNull(it) }
        selection.startsWith("minshawi:") -> selection.removePrefix("minshawi:").toIntOrNull()?.let { MINSHAWI_RES.getOrNull(it) }
        else -> null
    }

    /** عنوان التسجيل المختار للعرض */
    fun titleForSelection(selection: String): String = when {
        selection.startsWith("builtin:") -> selection.removePrefix("builtin:").toIntOrNull()?.let { CLIP_NAMES.getOrNull(it) } ?: "تسجيل مدمج"
        selection.startsWith("minshawi:") -> selection.removePrefix("minshawi:").toIntOrNull()?.let { MINSHAWI_NAMES.getOrNull(it) } ?: "المنشاوي"
        selection == SalawatPrefs.CLIP_RANDOM -> "عشوائي — تسجيل مختلف كل مرة"
        else -> "تسجيل من الموبايل"
    }

    /**
     * قناة إشعار مستقلة لكل تسجيل مختار: قنوات أندرويد ٨+ بتجمّد الصوت بعد أول إنشاء،
     * فأي تغيير في الصوت لازم قناة برقم جديد وإلا الاختيار بيتجاهل بصمت.
     */
    fun soundChannel(selection: String) = "salawat_snd_" + selection.replace(':', '_').replace('.', '_') + "_v1"

    /** رابط المورد بالرقم مش بالاسم: الأسماء بتتغيّر وقت ضغط الموارد فالرابط الاسمي مابيتحلّش */
    fun clipUri(context: Context, resId: Int): android.net.Uri =
        android.net.Uri.parse("android.resource://${context.packageName}/$resId")

    fun channelFor(mode: Int) = when (mode) {
        SalawatPrefs.SOUND_VIBRATE -> CH_VIBRATE
        SalawatPrefs.SOUND_SILENT -> CH_SILENT
        else -> CH_DEFAULT
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.deleteNotificationChannel(CH_DEFAULT)
        for (n in 1..8) nm.deleteNotificationChannel("salawat_clip${n}_v2")
        for (raw in CLIP_RAW) nm.deleteNotificationChannel("salawat_clip${raw}_v3")
        val attrs = android.media.AudioAttributes.Builder()
            .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        val sounds = CLIP_RES.indices.map { "builtin:$it" to CLIP_RES[it] } +
            MINSHAWI_RES.indices.map { "minshawi:$it" to MINSHAWI_RES[it] }
        for ((sel, resId) in sounds) {
            if (nm.getNotificationChannel(soundChannel(sel)) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(soundChannel(sel), "الصلاة على النبي — " + titleForSelection(sel), NotificationManager.IMPORTANCE_DEFAULT).apply {
                        description = "تذكير دوري بالصلاة على النبي ﷺ مع تسجيل صوتي"
                        setSound(clipUri(context, resId), attrs)
                    }
                )
            }
        }
        if (nm.getNotificationChannel(CH_VIBRATE) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CH_VIBRATE, "الصلاة على النبي (اهتزاز فقط)", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "تذكير بالاهتزاز بدون صوت"
                    setSound(null, null)
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 250, 150, 250)
                }
            )
        }
        if (nm.getNotificationChannel(CH_FG) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CH_FG, "تشغيل الصلاة على النبي (خلفية)", NotificationManager.IMPORTANCE_MIN).apply {
                    description = "إشعار صامت يظهر ثواني أثناء تشغيل الصوت فقط"
                    setSound(null, null)
                    enableVibration(false)
                    setShowBadge(false)
                    lockscreenVisibility = android.app.Notification.VISIBILITY_SECRET
                }
            )
        }
        if (nm.getNotificationChannel(CH_CUSTOM) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CH_CUSTOM, "الصلاة على النبي (تسجيل مخصص)", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "التسجيل المختار من الموبايل أو المحمّل من الإنترنت — يُشغَّل مباشرة"
                    setSound(null, null)
                }
            )
        }
        if (nm.getNotificationChannel(CH_SILENT) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CH_SILENT, "الصلاة على النبي (صامت)", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "إشعار هادئ بدون صوت ولا اهتزاز"
                    setSound(null, null)
                    enableVibration(false)
                }
            )
        }
    }

    private fun pending(context: Context, test: Boolean = false): PendingIntent {
        val i = Intent(context, SalawatReceiver::class.java).apply {
            action = ACTION
            putExtra(EXTRA_TEST, test)
        }
        return PendingIntent.getBroadcast(
            context, if (test) REQ + 1 else REQ, i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun isQuiet(context: Context, cal: Calendar): Boolean {
        if (!SalawatPrefs.quietEnabled(context)) return false
        val s = SalawatPrefs.quietStartHour(context)
        val e = SalawatPrefs.quietEndHour(context)
        val h = cal.get(Calendar.HOUR_OF_DAY)
        return when {
            s == e -> false
            s < e -> h in s until e
            else -> h >= s || h < e
        }
    }

    private fun pushOutOfQuiet(context: Context, t: Long, now: Long): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = t }
        if (!isQuiet(context, cal)) return t
        val end = SalawatPrefs.quietEndHour(context)
        cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        cal.set(Calendar.HOUR_OF_DAY, end)
        if (cal.timeInMillis <= now) cal.add(Calendar.DAY_OF_YEAR, 1)
        // guard: if still quiet (odd settings), fall back to the plain time
        return if (isQuiet(context, cal)) t else cal.timeInMillis
    }

    /** موعد جديد من "دلوقتي": بيتحسب بس لما المستخدم يغيّر الفاصل أو الصوت أو يشغّل التذكير. */
    fun nextTrigger(context: Context, now: Long = System.currentTimeMillis()): Long =
        pushOutOfQuiet(context, now + SalawatPrefs.intervalMinutes(context) * 60_000L, now)

    /** الموعد اللي بعد الموعد المخزّن: نكمّل من الموعد نفسه بخطوات الفاصل، مش من دلوقتي. */
    fun nextAfter(context: Context, base: Long, now: Long = System.currentTimeMillis()): Long {
        val step = SalawatPrefs.intervalMinutes(context) * 60_000L
        var t = base + step
        if (t <= now) t += ((now - t) / step + 1) * step
        return pushOutOfQuiet(context, t, now)
    }

    /** هل النظام سامح للمنبهات الدقيقة؟ (أندرويد ١٢+، ومن أندرويد ١٤ مرفوض افتراضيًا) */
    fun exactAlarmsAllowed(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 31) return true
        return try {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.canScheduleExactAlarms()
        } catch (_: Exception) {
            false
        }
    }

    private fun set(context: Context, at: Long, pi: PendingIntent) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try {
            // setAlarmClock: exact, fires in Doze, no SCHEDULE_EXACT_ALARM needed (same as the adhan)
            val show = PendingIntent.getActivity(
                context, 302, Intent(context, com.example.MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            am.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), pi)
            SalawatDiag.record(context, "api", "منبه دقيق (alarm clock)")
        } catch (e: Exception) {
            SalawatDiag.record(context, "api", "alarm clock مرفوض: ${e.javaClass.simpleName}")
            try {
                if (exactAlarmsAllowed(context)) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                    SalawatDiag.record(context, "api", "منبه دقيق (بديل)")
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                    SalawatDiag.record(context, "api", "منبه غير دقيق! إذن المنبهات الدقيقة ناقص")
                }
            } catch (_: Exception) {}
        }
    }

    fun isScheduled(context: Context): Boolean {
        val i = Intent(context, SalawatReceiver::class.java).apply { action = ACTION }
        return PendingIntent.getBroadcast(context, REQ, i, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE) != null
    }

    fun cancel(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pending(context))
    }

    /**
     * الموعد التالي مخزّن كوقت مطلق. فتح التطبيق أو الإعدادات أو الإقلاع بيقرأ المخزّن بس.
     * force=true بس لما المستخدم يغيّر الفاصل أو الصوت أو يشغّل/يطفّي التذكير.
     * لو المخزّن عدّى والتنبيه ماوصلش: نسجّله فايت في سجل الفوات ونكمّل من الموعد المخزّن.
     */
    fun reschedule(context: Context, force: Boolean = false) {
        if (!SalawatPrefs.isEnabled(context)) {
            cancel(context)
            AlarmClock.clear(context, AlarmClock.K_SALAWAT)
            SalawatPrefs.clearNextAt(context)
            return
        }
        ensureChannels(context)
        val now = System.currentTimeMillis()
        var at = SalawatPrefs.nextAt(context)
        if (force || at <= 0L) {
            at = nextTrigger(context, now)
            cancel(context)
            AlarmClock.clear(context, AlarmClock.K_SALAWAT)
            store(context, at)
        } else if (at <= now) {
            // مرّ الموعد: لو وصل فعلًا الـreceiver كان خدّم الموعد التالي، فالوصول هنا معناه إنه ماوصلش
            if (AlarmClock.get(context, AlarmClock.K_SALAWAT) != at) AlarmClock.set(context, AlarmClock.K_SALAWAT, at)
            AlarmClock.noteMiss(context, AlarmClock.K_SALAWAT)
            val within = now < at + AlarmClock.GRACE_MS && AlarmClock.firedAt(context, AlarmClock.K_SALAWAT)?.let { it >= at - 90_000L } != true
            if (within) {
                // لسه في مهلة النظام: نسيب المنبه يشتغل (موعد فات = يشتغل فورًا)
                set(context, at, pending(context)); return
            }
            at = nextAfter(context, at, now)
            cancel(context)
            store(context, at)
        } else {
            if (AlarmClock.get(context, AlarmClock.K_SALAWAT) != at) AlarmClock.set(context, AlarmClock.K_SALAWAT, at)
        }
        set(context, at, pending(context))
    }

    private fun store(context: Context, at: Long) {
        SalawatPrefs.setNextAt(context, at)
        AlarmClock.set(context, AlarmClock.K_SALAWAT, at)
        SalawatDiag.record(context, "next", java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date(at)))
    }

    /** بعد ما التنبيه يشتغل: الموعد التالي = الموعد اللي اشتغل + الفاصل (مش دلوقتي + الفاصل). */
    fun advanceAfterFire(context: Context) {
        if (!SalawatPrefs.isEnabled(context)) return
        val now = System.currentTimeMillis()
        val base = SalawatPrefs.nextAt(context).takeIf { it > 0L } ?: now
        val at = nextAfter(context, base, now)
        cancel(context)
        store(context, at)
        set(context, at, pending(context))
    }

    fun testNow(context: Context) {
        ensureChannels(context)
        val intent = Intent(context, SalawatReceiver::class.java).apply {
            action = ACTION
            putExtra(EXTRA_TEST, true)
        }
        context.sendBroadcast(intent)
    }

    fun scheduleTest(context: Context, seconds: Int = 8) {
        ensureChannels(context)
        set(context, System.currentTimeMillis() + seconds * 1000L, pending(context, true))
    }
}
