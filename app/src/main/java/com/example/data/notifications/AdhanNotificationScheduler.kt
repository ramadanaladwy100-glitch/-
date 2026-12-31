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
    // قناة صامتة تماماً لإشعار الأذان عند تشغيل الصوت عبر AdhanPlayerService حتى لا يعزف النظام صوت القناة المدمج مع صوت المؤذن المختار
    const val CHANNEL_ADHAN_SILENT = "adhan_alert_silent_v1"
    // قناة صامتة لإشعار "فات الأذان" حتى لا يُشغَّل أذان افتراضي بعد فوات الوقت
    const val CHANNEL_ADHAN_MISSED = "adhan_missed_silent_v1"
    const val CHANNEL_AZKAR = "azkar_reminders_v2"
    const val CHANNEL_PRE = "prayer_soon_v1"
    const val CHANNEL_PRE_VOICE = "prayer_soon_v2"
    // قناة الإقامة: الأولى تحمل صوت التسجيل المدمج، والثانية نغمة افتراضية عند عدم وجود ملف، والثالثة صامتة مع الخدمة
    const val CHANNEL_IQAMA_SOUND = "iqama_alert_v1"
    const val CHANNEL_IQAMA_FALLBACK = "iqama_fallback_v1"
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
    /** التجربة ماشية على نفس مسار الأذان العادي؛ العلامة دي بتفرّقها عنه في الحاجات الجانبية بس */
    const val EXTRA_TRIAL = "trial"
    const val EXTRA_PRAYER_INDEX = "prayer_index"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // حذف القنوات القديمة من النسخ السابقة حتى لا تظهر في إعدادات النظام
        nm.deleteNotificationChannel("adhan_alerts")
        nm.deleteNotificationChannel("azkar_reminders")

        // لا نحذف قنوات الأذان عند كل تحديث حتى لا تضيع تخصيصات المستخدم (الصوت والأهمية)؛
        // ننشئ فقط القنوات غير الموجودة، ويمكن تغيير الصوت بإنشاء قناة جديدة عند الحاجة.
        // القنوات القديمة "adhan_alerts" و"azkar_reminders" حُذفت أعلاه.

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
        val iqama = IqamaAudio.selected(context)
        val iqamaUri = iqama?.uri(context)
        val iqamaChannel = iqamaSoundChannel(context)
        if (iqamaUri != null && nm.getNotificationChannel(iqamaChannel) == null) {
            nm.createNotificationChannel(
                NotificationChannel(iqamaChannel, "الإقامة بعد الأذان: ${iqama?.label.orEmpty()}", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "تسجيل الإقامة بعد الأذان"
                    setSound(
                        iqamaUri,
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    enableVibration(true)
                }
            )
        }
        if (nm.getNotificationChannel(CHANNEL_IQAMA_FALLBACK) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_IQAMA_FALLBACK, "الإقامة (نغمة تنبيه قياسية)", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "تنبيه الإقامة عند عدم توفر ملف صوتي مدمج أو مخصص"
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
        // قناة صامتة تماماً مصاحبة لتشغيل الأذان عبر الخدمة: تمنع أنظمة أندرويد/Transsion من تشغيل صوت قناة آخر فوق المؤذن المختار
        if (nm.getNotificationChannel(CHANNEL_ADHAN_SILENT) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ADHAN_SILENT, "تنبيه الأذان (صوت من التطبيق)", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "إشعار الأذان المرئي أثناء تشغيل صوت المؤذن المختار من التطبيق"
                    setSound(null, null)
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 300, 200, 300)
                    setShowBadge(true)
                }
            )
        }
        if (nm.getNotificationChannel(CHANNEL_ADHAN_MISSED) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ADHAN_MISSED, "تنبيهات الأذان الفائتة", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "إشعار نصي عند فوات موعد الأذان دون تشغيل صوت أذان افتراضي"
                    setSound(null, null)
                    enableVibration(false)
                }
            )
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

    /**
     * اختيار قناة إشعار الأذان بشكل جذري يمنع ازدواج الصوت:
     * - عند تشغيل الخدمة (المصدر الوحيد للصوت): قناة صامتة تماماً بدون أي صوت مدمج.
     * - فقط عند فشل الخدمة بالكامل: قناة المؤذن الذي اختاره المستخدم (أو المخصصة الصامتة).
     */
    fun resolveAdhanNotificationChannel(
        serviceStarted: Boolean,
        fallbackVoiceChannel: String
    ): String = if (serviceStarted) CHANNEL_ADHAN_SILENT else fallbackVoiceChannel

    fun iqamaSoundChannel(context: Context): String {
        val source = IqamaAudio.selected(context)
        return when {
            source != null && source.rawId != 0 -> CHANNEL_IQAMA_SOUND
            source == null && NotificationPrefs.iqamaFallbackToneEnabled(context) -> CHANNEL_IQAMA_FALLBACK
            else -> CHANNEL_IQAMA_SILENT
        }
    }

    private fun alarmPendingIntent(
        context: Context,
        reqCode: Int,
        kind: String,
        title: String,
        body: String,
        clock: String = "",
        prayer: String = "",
        testIqama: Boolean = false,
        piRequestCode: Int = -1,
        trial: Boolean = false,
        prayerIndex: Int = -1
    ): PendingIntent {
        val intent = Intent(context, AdhanReceiver::class.java).apply {
            action = ACTION_ALARM
            putExtra(EXTRA_KIND, kind)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_REQ, reqCode)
            putExtra(EXTRA_CLOCK, clock)
            putExtra(EXTRA_PRAYER, prayer)
            putExtra("iqama_test", testIqama)
            if (trial) putExtra(EXTRA_TRIAL, true)
            if (prayerIndex in 0..4) putExtra(EXTRA_PRAYER_INDEX, prayerIndex)
        }
        val requestCode = when {
            testIqama -> 299
            piRequestCode >= 0 -> piRequestCode
            else -> reqCode
        }
        return PendingIntent.getBroadcast(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun showIntent(context: Context, req: Int = 0): PendingIntent {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: Intent(context, com.example.MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(
            context, 3000 + req, intent,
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
    fun exactAlarmsAllowed(context: Context): Boolean = SystemAlarm.exactAllowed(context)

    /** مهلة منبه الأمان (يعمل عبر setExactAndAllowWhileIdle كبديل مستقل لـ setAlarmClock). */
    private const val SAFETY_DELAY_MS = 45_000L

    const val REQ_TEST = 199
    const val KEY_TEST = "adhan_test"
    private const val TEST_PREFS = "tarteeli_adhan_test_state"
    private const val K_TEST_TRIGGER_AT = "trigger_at"
    private const val K_TEST_DELAY_SEC = "delay_sec"
    private const val K_TEST_MODE = "mode"
    private const val K_TEST_ERROR = "error"
    private const val K_TEST_VOICE = "voice"
    private const val K_TEST_STATUS = "status"

    data class TestScheduleResult(
        val ok: Boolean,
        val triggerAtMs: Long,
        val mode: String,
        val warningOrError: String? = null
    )

    data class ActiveTestInfo(
        val triggerAtMs: Long,
        val delaySeconds: Int,
        val mode: String,
        val voiceTitle: String,
        val warningOrError: String?,
        val remainingMs: Long
    )

    private fun scheduleExact(
        context: Context,
        triggerAt: Long,
        pi: PendingIntent,
        req: Int = REQ_TEST,
        safety: PendingIntent? = null,
        skipIfIdentical: Boolean = false
    ): SystemAlarm.ArmResult {
        val real = req in 100..116
        val key = if (req == REQ_TEST) KEY_TEST else AlarmClock.prayerKey(req)
        val result = SystemAlarm.armDetailed(
            context, key, triggerAt, pi, showIntent(context, req),
            tracked = true, logEvent = true, skipIfIdentical = skipIfIdentical
        )
        // منبه أمان للصلوات الحقيقية فقط عبر setExactAndAllowWhileIdle لتحقيق ازدواجية بين واجهتين مختلفتين.
        if (result.ok && real && safety != null && !skipIfIdentical) {
            SystemAlarm.armDetailed(
                context, key, triggerAt + SAFETY_DELAY_MS, safety, show = null,
                tracked = false, logEvent = false, skipIfIdentical = false
            )
        }
        return result
    }

    private val prayerNames = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")

    /**
     * رقم الصلاة الحالية (0..4). التجربة بتستخدمه عشان تمشي بنفس مؤذن الصلاة دي
     * ونفس ملف الصوت اللي الأذان العادي بيستخدمه، مش مؤذن افتراضي تاني.
     */
    fun trialPrayerIndex(): Int {
        val h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        return when {
            h < 6 -> 0
            h < 12 -> 1
            h < 16 -> 2
            h < 19 -> 3
            else -> 4
        }
    }

    /** اسم الصلاة اللي التجربة هتستخدمه */
    fun trialPrayerName(): String = prayerNames[trialPrayerIndex()]

    /** رقم صلاة المغرب في ترتيب prayerNames (للمعاينة) */
    fun maghribIndex(): Int = prayerNames.indexOf("المغرب").coerceAtLeast(3)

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
        SystemAlarm.arm(context, "iqama_test", triggerAt,
            alarmPendingIntent(context, REQ_IQAMA_BASE + idx, "iqama", "إقامة صلاة ${names[idx]}", "حيّ على الصلاة، حيّ على الفلاح", testIqama = true),
            tracked = false)
    }

    /**
     * جدولة اختبار أذان حقيقي عبر AlarmManager + AdhanReceiver + AdhanPlayerService
     * بنفس المسار المستخدم للصلوات الفعلية تمامًا، وبمفتاح مستقل (adhan_test / req 199)
     * حتى لا يتعارض مع جدول الصلوات الحقيقي.
     */
    fun scheduleAdhanTest(context: Context, delayMinutes: Int): TestScheduleResult =
        scheduleAdhanTestSeconds(context, (delayMinutes.coerceIn(1, 60)) * 60)

    fun scheduleAdhanTestSeconds(context: Context, secondsFromNow: Int): TestScheduleResult {
        ensureChannels(context)
        val safeSeconds = secondsFromNow.coerceIn(10, 3600)
        val triggerAt = System.currentTimeMillis() + safeSeconds * 1000L
        val idx = trialPrayerIndex()
        val voiceTitle = NotificationPrefs.voiceTitleFor(context, idx)
        val pi = alarmPendingIntent(
            context = context,
            reqCode = REQ_TEST,
            kind = "adhan",
            title = "اختبار الأذان — ${prayerNames[idx]}",
            body = "اختبار حقيقي عبر AlarmManager • المؤذن: $voiceTitle",
            clock = testClockText(triggerAt),
            prayer = prayerNames[idx],
            trial = true,
            prayerIndex = idx
        )
        val readiness = OemPowerHelper.inspect(context)
        val result = scheduleExact(context, triggerAt, pi, req = REQ_TEST, safety = null)
        val warnings = buildList {
            result.error?.let { add(it) }
            if (!readiness.notificationsEnabled) add("إشعارات التطبيق مقفولة — لن يظهر إشعار الاختبار.")
            if (!readiness.batteryExempt) add("تحسين البطارية مفعّل — قد يتأخر الاختبار أو يُمنع عند قفل الشاشة.")
            readiness.volumeWarning?.let { add(it) }
        }
        val warningText = warnings.joinToString(" • ").ifBlank { null }
        context.getSharedPreferences(TEST_PREFS, Context.MODE_PRIVATE).edit()
            .putLong(K_TEST_TRIGGER_AT, if (result.ok) triggerAt else 0L)
            .putInt(K_TEST_DELAY_SEC, safeSeconds)
            .putString(K_TEST_MODE, result.mode)
            .putString(K_TEST_ERROR, warningText)
            .putString(K_TEST_VOICE, voiceTitle)
            .putString(K_TEST_STATUS, if (result.ok) "scheduled" else "failed")
            .apply()
        return TestScheduleResult(result.ok, triggerAt, result.mode, warningText)
    }

    fun cancelAdhanTest(context: Context) {
        val identity = Intent(context, AdhanReceiver::class.java).setAction(ACTION_ALARM)
        val pending = PendingIntent.getBroadcast(
            context,
            REQ_TEST,
            identity,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        SystemAlarm.cancel(context, KEY_TEST, pending, logEvent = true)
        context.getSharedPreferences(TEST_PREFS, Context.MODE_PRIVATE).edit()
            .remove(K_TEST_TRIGGER_AT)
            .remove(K_TEST_DELAY_SEC)
            .remove(K_TEST_MODE)
            .remove(K_TEST_ERROR)
            .putString(K_TEST_STATUS, "cancelled")
            .apply()
    }

    fun markAdhanTestFired(context: Context) {
        context.getSharedPreferences(TEST_PREFS, Context.MODE_PRIVATE).edit()
            .putLong(K_TEST_TRIGGER_AT, 0L)
            .putString(K_TEST_STATUS, "fired")
            .apply()
    }

    fun getActiveAdhanTest(context: Context, now: Long = System.currentTimeMillis()): ActiveTestInfo? {
        val sp = context.getSharedPreferences(TEST_PREFS, Context.MODE_PRIVATE)
        val triggerAt = sp.getLong(K_TEST_TRIGGER_AT, 0L)
        if (triggerAt <= 0L) return null
        val remaining = (triggerAt - now).coerceAtLeast(0L)
        val status = sp.getString(K_TEST_STATUS, null)
        if (status != "scheduled") return null
        return ActiveTestInfo(
            triggerAtMs = triggerAt,
            delaySeconds = sp.getInt(K_TEST_DELAY_SEC, 60),
            mode = sp.getString(K_TEST_MODE, "unknown") ?: "unknown",
            voiceTitle = sp.getString(K_TEST_VOICE, "") ?: "",
            warningOrError = sp.getString(K_TEST_ERROR, null),
            remainingMs = remaining
        )
    }

    fun lastTestError(context: Context): String? =
        context.getSharedPreferences(TEST_PREFS, Context.MODE_PRIVATE).getString(K_TEST_ERROR, null)

    /** تجربة الأذان بعد [secondsFromNow] ثانية عبر AlarmManager الحقيقي (بدون خدمة انتظار مؤقتة). */
    fun testAdhanDelayed(context: Context, secondsFromNow: Int = 20): TestScheduleResult {
        FsDiag.clear(context)
        return scheduleAdhanTestSeconds(context, secondsFromNow)
    }

    /**
     * زرار «اختبار الأذان الآن»: بيبعت **نفس** النية اللي المنبّه الحقيقي بيبعتها لنفس المستقبل
     * ونفس الخدمة ونفس المؤذن. الفرق الوحيد إن EXTRA_TRIAL معلّم عليها، فما بتلمسش جدول الأذان العادي.
     */
    fun testNow(context: Context) {
        ensureChannels(context)
        val idx = trialPrayerIndex()
        val intent = Intent(context, AdhanReceiver::class.java).apply {
            action = ACTION_ALARM
            putExtra(EXTRA_KIND, "adhan")
            putExtra(EXTRA_TITLE, prayerNames[idx])
            putExtra(EXTRA_BODY, testClockText())
            putExtra(EXTRA_REQ, 199)
            putExtra(EXTRA_CLOCK, testClockText())
            putExtra(EXTRA_PRAYER, prayerNames[idx])
            putExtra(EXTRA_PRAYER_INDEX, idx)
            putExtra(EXTRA_TRIAL, true)
        }
        context.sendBroadcast(intent)
    }

    /**
     * للمراجعة على المحاكي: بتربط منبّه **حقيقي** لصلاة حقيقية بعد ثواني، بنفس الدالة اللي
     * جدولة الصلوات بتستخدمها. ده بيستبدل منبّه الصلاة دي على جهاز الاختبار بس.
     */
    fun fireRealPrayerAlarmSoon(context: Context, idx: Int = 2, secondsFromNow: Int = 5): android.app.PendingIntent {
        ensureChannels(context)
        val at = System.currentTimeMillis() + secondsFromNow * 1000L
        val pi = alarmPendingIntent(
            context, 100 + idx, "adhan",
            "حان الآن وقت صلاة ${prayerNames[idx]}",
            "حيّ على الصلاة، حيّ على الفلاح",
            clock = testClockText(at),
            prayer = prayerNames[idx]
        )
        cancelSafety(context, 100 + idx)
        scheduleExact(context, at, pi, req = 100 + idx)
        return pi
    }

    fun scheduleTestAlarm(context: Context, secondsFromNow: Int = 15): TestScheduleResult =
        scheduleAdhanTestSeconds(context, secondsFromNow)

    /** إلغاء منبه الأمان فقط بعد نجاح المنبه الأساسي لمنع التكرار والاستيقاظ الزائد. */
    fun cancelSafety(context: Context, req: Int) {
        if (req !in 100..116) return
        val identity = Intent(context, AdhanReceiver::class.java).setAction(ACTION_ALARM)
        val safety = PendingIntent.getBroadcast(
            context,
            req + 1000,
            identity,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (safety != null) {
            runCatching { context.getSystemService(AlarmManager::class.java).cancel(safety) }
        }
    }

    private fun cancel(context: Context, req: Int) {
        val identity = Intent(context, AdhanReceiver::class.java).setAction(ACTION_ALARM)
        val pending = PendingIntent.getBroadcast(context, req, identity, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
        SystemAlarm.cancel(context, AlarmClock.prayerKey(req), pending)
        cancelSafety(context, req)
    }

    fun cancelAll(context: Context) {
        for (req in 100..116) cancel(context, req)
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

    /** بيحجز المنبه الأساسي + منبه أمان بعده ٤٥ ثانية عبر واجهة بديلة، ويتجنب التكرار إذا كان نفس الموعد محجوزاً بالفعل. */
    private fun armWithSafety(
        context: Context,
        at: Long,
        req: Int,
        kind: String,
        title: String,
        body: String,
        clock: String = "",
        prayer: String = "",
        forceReplace: Boolean = false
    ) {
        val key = AlarmClock.prayerKey(req)
        val existing = AlarmClock.get(context, key)
        val now = System.currentTimeMillis()
        // إذا كان الموعد قد حلّ وما زال ضمن مهلة الإنقاذ ولم يُسلّم بعد، نتركه ليتم إنقاذه بدلاً من نقله للغد.
        if (!forceReplace && existing != null && existing <= now &&
            now < existing + AlarmClock.graceFor(key) &&
            !AlarmClock.alreadyFired(context, key)
        ) return

        // إذا كان نفس الموعد محجوزاً بالفعل وما زال PendingIntent موجوداً في النظام، لا نُنهك AlarmManager ولا السجل.
        val mainIdentity = Intent(context, AdhanReceiver::class.java).setAction(ACTION_ALARM)
        val existingPi = PendingIntent.getBroadcast(
            context, req, mainIdentity, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        val safetyExistingPi = PendingIntent.getBroadcast(
            context, req + 1000, mainIdentity, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        val identicalArmed = !forceReplace && existing == at && existingPi != null && !AlarmClock.isMissed(context, key, now)
        if (identicalArmed && safetyExistingPi != null) return

        if (forceReplace) {
            cancelSafety(context, req)
        }
        val main = alarmPendingIntent(context, req, kind, title, body, clock, prayer)
        val safety = alarmPendingIntent(context, req, kind, title, body, clock, prayer, piRequestCode = req + 1000)
        scheduleExact(context, at, main, req, safety, skipIfIdentical = false)
    }

    /**
     * إنقاذ فوري لأي تنبيه حان موعده وتأخر تسليمه من AlarmManager (مهم جدًا لهواتف itel/Transsion).
     * يمر عبر نفس AdhanReceiver مع حماية منع التكرار الكاملة.
     */
    fun rescueDuePrayerAlarms(context: Context): Int {
        val now = System.currentTimeMillis()
        val keys = (100..116).map { AlarmClock.prayerKey(it) }
        val due = AlarmClock.dueUndeliveredKeys(context, keys, now)
        if (due.isEmpty()) return 0
        var rescued = 0
        for (key in due) {
            val req = when {
                key.startsWith("adhan_") -> 100 + (key.removePrefix("adhan_").toIntOrNull() ?: continue)
                key.startsWith("prayer_") -> key.removePrefix("prayer_").toIntOrNull() ?: continue
                else -> continue
            }
            val kind = when (req) {
                in 100..104 -> "adhan"
                105, 106 -> "azkar"
                in 107..111 -> "pre"
                in 112..116 -> "iqama"
                else -> continue
            }
            val idx = when (req) {
                in 100..104 -> req - 100
                in 107..111 -> req - 107
                in 112..116 -> req - 112
                else -> -1
            }
            val prayerName = if (idx in 0..4) prayerNames[idx] else ""
            val title = when (kind) {
                "adhan" -> "حان الآن وقت صلاة $prayerName"
                "pre" -> "صلاة $prayerName بعد قليل"
                "iqama" -> "إقامة صلاة $prayerName"
                else -> if (req == 105) "أذكار الصباح" else "أذكار المساء"
            }
            val body = when (kind) {
                "adhan" -> "حيّ على الصلاة، حيّ على الفلاح"
                "pre" -> "استعد للصلاة، باقي قليل على أذان $prayerName."
                "iqama" -> "حيّ على الصلاة، حيّ على الفلاح"
                else -> "تذكير بذكر الله"
            }
            val at = AlarmClock.get(context, key) ?: continue
            val lateMin = ((now - at) / 60_000L).coerceAtLeast(0L)
            AdhanEventLog.record(context, AdhanEventLog.STAGE_SYSTEM, key, "إنقاذ تنبيه متأخر من الحارس (${lateMin} د)")
            val intent = Intent(context, AdhanReceiver::class.java).apply {
                action = ACTION_ALARM
                putExtra(EXTRA_KIND, kind)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_BODY, body)
                putExtra(EXTRA_REQ, req)
                putExtra(EXTRA_CLOCK, testClockText(at))
                putExtra(EXTRA_PRAYER, prayerName)
                putExtra("rescued", true)
            }
            runCatching {
                context.sendBroadcast(intent)
                rescued++
            }
        }
        return rescued
    }

    fun scheduleAll(
        context: Context,
        times: PrayerTimesData,
        adhanEnabled: Boolean,
        azkarEnabled: Boolean,
        forceReplace: Boolean = false
    ) {
        ensureChannels(context)
        val armed = mutableSetOf<Int>()

        if (adhanEnabled) {
            val prayers = listOf(times.fajr, times.dhuhr, times.asr, times.maghrib, times.isha)
            prayers.forEachIndexed { idx, p ->
                if (!NotificationPrefs.prayerEnabled(context, idx)) return@forEachIndexed
                val at = nextOccurrence(p.hour24, p.minute)
                armed += 100 + idx
                armWithSafety(
                    context, at, 100 + idx, "adhan",
                    "حان الآن وقت صلاة ${p.nameArabic}",
                    "حيّ على الصلاة، حيّ على الفلاح",
                    clock = clockOf(p.hour24, p.minute),
                    prayer = p.nameArabic,
                    forceReplace = forceReplace
                )
            }
        }

        if (adhanEnabled) {
            val prayers = listOf(times.fajr, times.dhuhr, times.asr, times.maghrib, times.isha)
            prayers.forEachIndexed { idx, p ->
                if (!NotificationPrefs.prayerEnabled(context, idx) || !NotificationPrefs.prePrayerEnabled(context, idx)) return@forEachIndexed
                val preMin = NotificationPrefs.preMinutes(context, idx)
                armed += REQ_PRE_BASE + idx
                armWithSafety(
                    context, nextOccurrence(p.hour24, p.minute, -preMin), REQ_PRE_BASE + idx, "pre",
                    "صلاة ${p.nameArabic} بعد قليل",
                    "باقي $preMin دقيقة على أذان ${p.nameArabic}. استعد للصلاة.",
                    forceReplace = forceReplace
                )
            }
        }

        if (adhanEnabled) {
            val prayers = listOf(times.fajr, times.dhuhr, times.asr, times.maghrib, times.isha)
            prayers.forEachIndexed { idx, p ->
                if (!NotificationPrefs.prayerEnabled(context, idx) || !NotificationPrefs.iqamaEnabled(context, idx)) return@forEachIndexed
                if (!IqamaAudio.canSchedule(context)) return@forEachIndexed
                armed += REQ_IQAMA_BASE + idx
                armWithSafety(
                    context, nextOccurrence(p.hour24, p.minute, NotificationPrefs.iqamaDelay(context)), REQ_IQAMA_BASE + idx, "iqama",
                    "إقامة صلاة ${p.nameArabic}", "حيّ على الصلاة، حيّ على الفلاح",
                    forceReplace = forceReplace
                )
            }
        }

        if (azkarEnabled) {
            armed += listOf(105, 106)
            // أذكار الصباح بعد الفجر بقليل، وأذكار المساء بعد العصر بقليل
            armWithSafety(
                context, nextOccurrence(times.fajr.hour24, times.fajr.minute, 25), 105, "azkar",
                "أذكار الصباح", MORNING_TEXTS[java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR) % MORNING_TEXTS.size],
                forceReplace = forceReplace
            )
            armWithSafety(
                context, nextOccurrence(times.asr.hour24, times.asr.minute, 25), 106, "azkar",
                "أذكار المساء", EVENING_TEXTS[java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR) % EVENING_TEXTS.size],
                forceReplace = forceReplace
            )
        }
        // Replace active alarms in place; cancel only reminders that were disabled.
        for (req in 100..116) if (req !in armed) cancel(context, req)
    }
}
