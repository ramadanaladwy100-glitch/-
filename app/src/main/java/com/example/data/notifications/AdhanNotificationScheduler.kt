package com.example.data.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import com.example.R
import com.example.data.model.PrayerTimesData
import java.util.Calendar

object AdhanNotificationScheduler {

    // v2 channels: the old ones had no adhan sound; channel sound can't be changed after creation
    const val CHANNEL_ADHAN = "adhan_alerts_v3"
    const val CHANNEL_ADHAN_CUSTOM = "adhan_custom_v1"
    const val CHANNEL_AZKAR = "azkar_reminders_v2"
    const val CHANNEL_PRE = "prayer_soon_v1"
    const val CHANNEL_PRE_VOICE = "prayer_soon_v2"
    // قناة الإقامة: القناة الأولى تحمل صوت التسجيل، والتانية صامتة تُستخدم لما الخدمة تشغّل الصوت
    const val CHANNEL_IQAMA_SOUND = "iqama_alert_v1"
    const val CHANNEL_IQAMA_SILENT = "iqama_notice_v1"
    const val REQ_PRE_BASE = 107 // 107..111
    const val REQ_IQAMA_BASE = 112 // 112..116
    const val ACTION_ALARM = "com.example.action.PRAYER_ALARM"

    const val EXTRA_KIND = "kind" // "adhan" or "azkar"
    const val EXTRA_TITLE = "title"
    const val EXTRA_BODY = "body"
    const val EXTRA_REQ = "req"
    /** نص الساعة اللي بيتعرض كبير في شاشة الأذان الكاملة، زي "5:04" */
    const val EXTRA_CLOCK = "clock"
    /** اسم الصلاة بس، زي "الظهر" */
    const val EXTRA_PRAYER = "prayer"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // حذف القنوات القديمة من النسخ السابقة حتى لا تظهر في إعدادات النظام
        nm.deleteNotificationChannel("adhan_alerts")
        nm.deleteNotificationChannel("azkar_reminders")

        // القنوات لا تتغير بعد إنشائها؛ أعد إنشاء قنوات الأذان مرة واحدة لكل نسخة
        // حتى تصحّح أي قناة قديمة أُنشئت بصوت مكسور أو صامت
        val sp = context.getSharedPreferences("tarteeli_notifications", Context.MODE_PRIVATE)
        val vc = try { context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode.toInt() } catch (_: Exception) { 0 }
        if (sp.getInt("channels_refreshed_vc", 0) < vc) {
            nm.deleteNotificationChannel(CHANNEL_ADHAN)
            NotificationPrefs.availableVoices(context).forEach { (id, _) -> nm.deleteNotificationChannel("adhan_${id}_v2") }
            nm.deleteNotificationChannel(CHANNEL_ADHAN_CUSTOM)
            sp.edit().putInt("channels_refreshed_vc", vc).apply()
        }

        if (nm.getNotificationChannel(CHANNEL_ADHAN) == null) {
            val adhanSound = NotificationPrefs.soundUri(context, "egypt")
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ADHAN, "تنبيهات الأذان", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "رفع الأذان عند دخول وقت كل صلاة"
                    setSound(
                        adhanSound,
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 300, 200, 300)
                    setShowBadge(true)
                }
            )
        }
        // قنوات لكل صوت ممكن يشتغل: المدمج + المؤذن المختار لكل صلاة
        val channelVoiceIds = (NotificationPrefs.availableVoices(context).map { it.first } +
            (0..4).map { NotificationPrefs.voiceFor(context, it) })
            .filter { it != "egypt" && it != "custom" && !NotificationPrefs.isCustomVoiceId(it) }
            .distinct()
        channelVoiceIds.forEach { id ->
            val name = NotificationPrefs.voiceTitle(context, id)
            val channel = "adhan_${id}_v2"
            if (nm.getNotificationChannel(channel) == null) {
                nm.createNotificationChannel(NotificationChannel(channel, "الأذان: $name", NotificationManager.IMPORTANCE_HIGH).apply {
                    setSound(NotificationPrefs.soundUri(context, id), AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                    enableVibration(true)
                })
            }
        }
        // قناة الإقامة: صوت التسجيل نفسه، حتى تسمع الإقامة حتى لو تعذّر تشغيل الخدمة
        val iqamaRes = context.resources.getIdentifier("iqama_makkah", "raw", context.packageName)
        if (iqamaRes != 0 && nm.getNotificationChannel(CHANNEL_IQAMA_SOUND) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_IQAMA_SOUND, "الإقامة بعد الأذان", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "تسجيل الإقامة بعد الأذان"
                    setSound(
                        Uri.parse("android.resource://${context.packageName}/$iqamaRes"),
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    enableVibration(true)
                }
            )
        }
        if (nm.getNotificationChannel(CHANNEL_IQAMA_SILENT) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_IQAMA_SILENT, "الإقامة (إشعار صامت)", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "إشعار صامت مصاحب لتشغيل تسجيل الإقامة"
                }
            )
        }
        // قناة الأصوات المخصصة: صامتة، الصوت الكامل يشغّله AdhanPlayerService من الملف
        if (nm.getNotificationChannel(CHANNEL_ADHAN_CUSTOM) == null) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL_ADHAN_CUSTOM, "الأذان: صوت مخصص", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "أذان من ملف اخترته أو حمّلته"
                setSound(null, null)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 300, 200, 300)
            })
        }
        if (nm.getNotificationChannel(CHANNEL_PRE) == null) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL_PRE, "الصلاة بعد قليل", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "تنبيه قبل الأذان بـ 10 دقائق"
                enableVibration(true)
            })
        }
        if (nm.getNotificationChannel(CHANNEL_PRE_VOICE) == null) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL_PRE_VOICE, "الصلاة بعد قليل (بصوت)", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "تنبيه قبل الأذان بـ 10 دقائق، والصوت من تسجيل حقيقي"
                setSound(null, null)
                enableVibration(true)
            })
        }
        if (nm.getNotificationChannel(CHANNEL_AZKAR) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_AZKAR, "تذكير الأذكار", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "تذكير يومي بأذكار الصباح والمساء"
                }
            )
        }
    }

    private fun alarmPendingIntent(
        context: Context,
        reqCode: Int,
        kind: String,
        title: String,
        body: String,
        clock: String = "",
        prayer: String = ""
    ): PendingIntent {
        val intent = Intent(context, AdhanReceiver::class.java).apply {
            action = ACTION_ALARM
            putExtra(EXTRA_KIND, kind)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_REQ, reqCode)
            putExtra(EXTRA_CLOCK, clock)
            putExtra(EXTRA_PRAYER, prayer)
        }
        return PendingIntent.getBroadcast(
            context, reqCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun showIntent(context: Context): PendingIntent {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
        return PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun nextOccurrence(hour24: Int, minute: Int, offsetMinutes: Int = 0): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            set(Calendar.HOUR_OF_DAY, hour24)
            set(Calendar.MINUTE, minute)
            add(Calendar.MINUTE, offsetMinutes)
        }
        if (cal.timeInMillis <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    /** هل النظام سامح للمنبهات الدقيقة؟ (مهم لوقت الأذان بالظبط) */
    fun exactAlarmsAllowed(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 31) return true
        return try {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.canScheduleExactAlarms()
        } catch (_: Exception) {
            false
        }
    }

    private fun scheduleExact(context: Context, triggerAt: Long, pi: PendingIntent) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try {
            // setAlarmClock is exact, fires in Doze, and does not require SCHEDULE_EXACT_ALARM
            am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showIntent(context)), pi)
        } catch (e: Exception) {
            try {
                if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                }
            } catch (_: Exception) {
            }
        }
    }

    /** جدولة تنبيه تجريبي بعد [secondsFromNow] ثانية حتى يتأكد المستخدم أن الأذان يعمل */
    private fun testPrayerName(): String {
        val h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        return when {
            h < 6 -> "الفجر"
            h < 12 -> "الظهر"
            h < 16 -> "العصر"
            h < 19 -> "المغرب"
            else -> "العشاء"
        }
    }

    /** نص الساعة لشاشة الأذان الكاملة: "5:04" */
    private fun clockOf(hour24: Int, minute: Int): String =
        java.text.SimpleDateFormat("h:mm", java.util.Locale.US)
            .format(java.util.Date(0L).let { java.util.Calendar.getInstance().apply { set(2024, 0, 1, hour24, minute, 0) }.time })

    private fun testClockText(at: Long = System.currentTimeMillis()): String =
        java.text.SimpleDateFormat("h:mm", java.util.Locale.US).format(java.util.Date(at))

    fun testPre(context: Context, idx: Int) {
        ensureChannels(context)
        val names = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")
        val intent = Intent(context, AdhanReceiver::class.java).apply {
            action = ACTION_ALARM
            putExtra(EXTRA_KIND, "pre")
            putExtra(EXTRA_TITLE, "صلاة ${names[idx]} بعد قليل")
            putExtra(EXTRA_BODY, "تجربة التنبيه قبل الأذان")
            putExtra(EXTRA_REQ, REQ_PRE_BASE + idx)
            putExtra("pre_test", true)
            putExtra("pre_idx", idx)
        }
        context.sendBroadcast(intent)
    }

    /** تجربة الإقامة بنفس المسار الحقيقي: منبه بعد [secondsFromNow] ثانية ثم نفس المستقبل والخدمة */
    fun testIqama(context: Context, idx: Int = 1, secondsFromNow: Int = 15) {
        ensureChannels(context)
        val names = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")
        val triggerAt = System.currentTimeMillis() + secondsFromNow * 1000L
        IqamaDiag.record(context, "receiver", "test scheduled in ${secondsFromNow}s for ${names[idx]}")
        scheduleExact(
            context,
            triggerAt,
            alarmPendingIntent(context, REQ_IQAMA_BASE + idx, "iqama", "إقامة صلاة ${names[idx]}", "حيّ على الصلاة، حيّ على الفلاح")
        )
    }

    /** تجربة الأذان بعد [secondsFromNow] ثانية بنفس مسار المنبه الحقيقي، عشان تقدر تقفل الشاشة قبلها. */
    fun testAdhanDelayed(context: Context, secondsFromNow: Int = 20) {
        ensureChannels(context)
        FsDiag.clear(context)
        scheduleExact(
            context,
            System.currentTimeMillis() + secondsFromNow * 1000L,
            alarmPendingIntent(
                context, 199, "adhan", testPrayerName(),
                "حيّ على الصلاة، حيّ على الفلاح",
                clock = testClockText(System.currentTimeMillis() + secondsFromNow * 1000L),
                prayer = testPrayerName()
            )
        )
    }

    fun testNow(context: Context) {
        ensureChannels(context)
        val intent = Intent(context, AdhanReceiver::class.java).apply {
            action = ACTION_ALARM
            putExtra(EXTRA_KIND, "adhan")
            putExtra(EXTRA_TITLE, testPrayerName())
            putExtra(EXTRA_BODY, testClockText())
            putExtra(EXTRA_REQ, 199)
            putExtra(EXTRA_CLOCK, testClockText())
            putExtra(EXTRA_PRAYER, testPrayerName())
        }
        context.sendBroadcast(intent)
    }

    fun scheduleTestAlarm(context: Context, secondsFromNow: Int = 15) {
        ensureChannels(context)
        val triggerAt = System.currentTimeMillis() + secondsFromNow * 1000L
        scheduleExact(
            context,
            triggerAt,
            alarmPendingIntent(
                context, 199, "adhan", testPrayerName(),
                "حيّ على الصلاة، حيّ على الفلاح",
                clock = testClockText(triggerAt),
                prayer = testPrayerName()
            )
        )
    }

    fun cancelAll(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (req in 100..116) {
            am.cancel(alarmPendingIntent(context, req, "x", "", ""))
        }
    }

    private val MORNING_TEXTS = listOf(
        "أصبحنا وأصبح الملك لله، والحمد لله، لا إله إلا الله وحده لا شريك له. (رواه مسلم)",
        "اللهم بك أصبحنا وبك أمسينا وبك نحيا وبك نموت وإليك النشور. (رواه الترمذي)",
        "بسم الله الذي لا يضر مع اسمه شيء في الأرض ولا في السماء وهو السميع العليم (ثلاث مرات). (رواه أبو داود والترمذي)",
        "من قال: سبحان الله وبحمده، مائة مرة، حُطَّت خطاياه وإن كانت مثل زبد البحر. (رواه البخاري ومسلم)"
    )
    private val EVENING_TEXTS = listOf(
        "أمسينا وأمسى الملك لله، والحمد لله، لا إله إلا الله وحده لا شريك له. (رواه مسلم)",
        "اللهم بك أمسينا وبك أصبحنا وبك نحيا وبك نموت وإليك المصير. (رواه الترمذي)",
        "بسم الله الذي لا يضر مع اسمه شيء في الأرض ولا في السماء وهو السميع العليم (ثلاث مرات). (رواه أبو داود والترمذي)",
        "من قال: سبحان الله وبحمده، مائة مرة، حُطَّت خطاياه وإن كانت مثل زبد البحر. (رواه البخاري ومسلم)"
    )

    fun scheduleAll(context: Context, times: PrayerTimesData, adhanEnabled: Boolean, azkarEnabled: Boolean) {
        ensureChannels(context)
        cancelAll(context)
        for (i in 0..4) { AlarmClock.noteMiss(context, AlarmClock.adhanKey(i)); AlarmClock.clear(context, AlarmClock.adhanKey(i)) }

        if (adhanEnabled) {
            val prayers = listOf(times.fajr, times.dhuhr, times.asr, times.maghrib, times.isha)
            prayers.forEachIndexed { idx, p ->
                if (!NotificationPrefs.prayerEnabled(context, idx)) return@forEachIndexed
                val at = nextOccurrence(p.hour24, p.minute)
                AlarmClock.set(context, AlarmClock.adhanKey(idx), at)
                scheduleExact(
                    context,
                    at,
                    alarmPendingIntent(
                        context, 100 + idx, "adhan",
                        "حان الآن وقت صلاة ${p.nameArabic}",
                        "حيّ على الصلاة، حيّ على الفلاح",
                        clock = clockOf(p.hour24, p.minute),
                        prayer = p.nameArabic
                    )
                )
            }
        }

        if (adhanEnabled) {
            val prayers = listOf(times.fajr, times.dhuhr, times.asr, times.maghrib, times.isha)
            prayers.forEachIndexed { idx, p ->
                if (!NotificationPrefs.prayerEnabled(context, idx) || !NotificationPrefs.prePrayerEnabled(context, idx)) return@forEachIndexed
                val preMin = NotificationPrefs.preMinutes(context, idx)
                scheduleExact(
                    context,
                    nextOccurrence(p.hour24, p.minute, -preMin),
                    alarmPendingIntent(context, REQ_PRE_BASE + idx, "pre", "صلاة ${p.nameArabic} بعد قليل", "باقي $preMin دقيقة على أذان ${p.nameArabic}. استعد للصلاة.")
                )
            }
        }

        if (adhanEnabled) {
            val prayers = listOf(times.fajr, times.dhuhr, times.asr, times.maghrib, times.isha)
            prayers.forEachIndexed { idx, p ->
                if (!NotificationPrefs.prayerEnabled(context, idx) || !NotificationPrefs.iqamaEnabled(context, idx)) return@forEachIndexed
                if (context.resources.getIdentifier("iqama_makkah", "raw", context.packageName) == 0) return@forEachIndexed
                scheduleExact(
                    context,
                    nextOccurrence(p.hour24, p.minute, NotificationPrefs.iqamaDelay(context)),
                    alarmPendingIntent(context, REQ_IQAMA_BASE + idx, "iqama", "إقامة صلاة ${p.nameArabic}", "حيّ على الصلاة، حيّ على الفلاح")
                )
            }
        }

        if (azkarEnabled) {
            // أذكار الصباح بعد الفجر بقليل، وأذكار المساء بعد العصر بقليل
            scheduleExact(
                context,
                nextOccurrence(times.fajr.hour24, times.fajr.minute, 25),
                alarmPendingIntent(context, 105, "azkar", "أذكار الصباح", MORNING_TEXTS[java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR) % MORNING_TEXTS.size])
            )
            scheduleExact(
                context,
                nextOccurrence(times.asr.hour24, times.asr.minute, 25),
                alarmPendingIntent(context, 106, "azkar", "أذكار المساء", EVENING_TEXTS[java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR) % EVENING_TEXTS.size])
            )
        }
    }
}
