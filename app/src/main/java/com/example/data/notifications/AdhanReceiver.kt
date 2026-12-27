package com.example.data.notifications

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.R
import com.example.data.local.TarteeliDatabase
import com.example.data.repository.PrayerRepository
import kotlinx.coroutines.runBlocking

class AdhanReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        // أي استثناء هنا كان بيموت التطبيق كله: بنمسكه ونسجله ونكمل
        try {
            handle(context, intent)
        } catch (t: Throwable) {
            FsDiag.record(context, "receiver", "استثناء: ${t.javaClass.simpleName}")
            try { CrashLog.record(context, "AdhanReceiver", t) } catch (_: Exception) {}
        }
    }

    /** نية فتح التطبيق، ومضمونة مش null حتى لو اللانشر مش متاح */
    private fun launchIntent(context: Context): Intent =
        context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: Intent(context, com.example.MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    private fun handle(context: Context, intent: Intent) {
        val kind = intent.getStringExtra(AdhanNotificationScheduler.EXTRA_KIND) ?: "adhan"
        val title = intent.getStringExtra(AdhanNotificationScheduler.EXTRA_TITLE) ?: "تنبيه الصلاة"
        val body = intent.getStringExtra(AdhanNotificationScheduler.EXTRA_BODY) ?: ""
        val req = intent.getIntExtra(AdhanNotificationScheduler.EXTRA_REQ, 100)
        if (kind == "adhan") FsDiag.record(context, "receiver", "وصل")
        // وقت وصول التنبيه لكل مفتاح — ده اللي بيخلي تقرير الفوات يقول السبب بالدليل
        runCatching { AlarmClock.markArrived(context, AlarmClock.prayerKey(req)) }

        if (kind == "adhan" && req in 100..104 && !NotificationPrefs.prayerEnabled(context, req - 100)) return

        // تجربة ولا أذان حقيقي؟ التجربة نفس الكود بالظبط، بس ما بتلمسش الجدول ولا بتتحسب «متأخرة»
        val trial = intent.getBooleanExtra(AdhanNotificationScheduler.EXTRA_TRIAL, false) || req == 199

        // أذان وصل متأخر: نسمعه بس نقول إنه متأخر
        val scheduledKey = AlarmClock.prayerKey(req)
        val lateMs = if (kind == "adhan" && !trial) AlarmClock.latenessMs(context, scheduledKey) else 0L
        val late = lateMs > AlarmClock.GRACE_MS
        val shownTitle = if (late) "$title (متأخر ${lateMs / 60000} دقيقة)" else title
        if (late) FsDiag.record(context, "late", "أذان متأخر ${lateMs / 60000} دقيقة")

        val preTest = kind == "pre" && intent.getBooleanExtra("pre_test", false)
        val preIdx = if (preTest) intent.getIntExtra("pre_idx", 1) else req - AdhanNotificationScheduler.REQ_PRE_BASE
        if (kind == "pre" && !preTest && (!NotificationPrefs.prayerEnabled(context, req - AdhanNotificationScheduler.REQ_PRE_BASE) || !NotificationPrefs.prePrayerEnabled(context, req - AdhanNotificationScheduler.REQ_PRE_BASE))) return
        if (!preTest && !intent.getBooleanExtra("iqama_test", false) && req in 100..116 &&
            AlarmClock.alreadyFired(context, AlarmClock.prayerKey(req))) {
            // ده منبه الأمان وصل بعد ما المنبه الأساسي اشتغل خلاص: ما نعملش صوت تاني ولا نعلّمه فايت
            FsDiag.record(context, "safety", "منبه الأمان اتلغى: الأساسي اشتغل")
            return
        }
        if (!preTest && !intent.getBooleanExtra("iqama_test", false) && req in 100..116 &&
            !AlarmClock.acceptFire(context, AlarmClock.prayerKey(req))) {
            // المنبه اتأخر أكتر من المهلة: ما نسكتش، نقول للمستخدم إنه فات
            if (kind == "adhan") postMissedAdhan(context, req, title)
            rescheduleAsync(context)
            return
        }
        if (kind == "iqama") {
            val i = req - AdhanNotificationScheduler.REQ_IQAMA_BASE
            IqamaDiag.record(context, "receiver", "fired idx=$i prayer=${NotificationPrefs.prayerEnabled(context, i)} iqama=${NotificationPrefs.iqamaEnabled(context, i)}")
            if (NotificationPrefs.prayerEnabled(context, i) && NotificationPrefs.iqamaEnabled(context, i) && IqamaAudio.selected(context) != null) {
                AdhanNotificationScheduler.ensureChannels(context)
                val started = AdhanPlayerService.start(context, iqama = true)
                IqamaDiag.record(context, "service_start", if (started) "ok" else "فشل تشغيل الخدمة ⚠")
                run {
                    // لو الخدمة اشتغلت الصوت منها والإشعار صامت، ولو فشلت الإشعار نفسه بيحمّل الصوت
                    val channel = if (started) AdhanNotificationScheduler.CHANNEL_IQAMA_SILENT else AdhanNotificationScheduler.iqamaSoundChannel(context)
                    val launch = launchIntent(context)
                    val contentPi = PendingIntent.getActivity(
                        context, req, launch,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    val n = NotificationCompat.Builder(context, channel)
                        .setSmallIcon(R.mipmap.ic_launcher)
                        .setContentTitle(shownTitle)
                        .setContentText(body)
                        .setContentIntent(contentPi)
                        .setAutoCancel(true)
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .build()
                    try {
                        NotificationManagerCompat.from(context).notify(req, n)
                        IqamaDiag.record(context, "notify", "posted on $channel")
                    } catch (e: SecurityException) {
                        IqamaDiag.record(context, "notify", "SecurityException: ${e.message}")
                    }
                }
            }
            rescheduleAsync(context)
            return
        }
        AdhanNotificationScheduler.ensureChannels(context)
        // رقم الصلاة (0..4) عشان كل صلاة تاخد المؤذن بتاعها.
        // التجربة بتاخد رقم الصلاة الحالية، فبتمشي بنفس المؤذن ونفس الملف بتاع الأذان العادي.
        val prayerIdx = when {
            kind == "adhan" && req in 100..104 -> req - 100
            kind == "adhan" && trial -> intent.getIntExtra(
                AdhanNotificationScheduler.EXTRA_PRAYER_INDEX,
                AdhanNotificationScheduler.trialPrayerIndex()
            )
            else -> -1
        }
        val adhanVoiceId = NotificationPrefs.voiceFor(context, prayerIdx)
        val channel = when (kind) {
            "azkar" -> AdhanNotificationScheduler.CHANNEL_AZKAR
            "pre" -> if (NotificationPrefs.preVoiceEnabled(context)) AdhanNotificationScheduler.CHANNEL_PRE_VOICE else AdhanNotificationScheduler.CHANNEL_PRE
            else -> NotificationPrefs.voiceChannelFor(context, prayerIdx)
        }

        val launch = launchIntent(context)
        // الصوت بيشتغل من الخدمة قبل الإشعار، عشان لو الشاشة الكاملة ظهرت نقدر نشيل الإشعار
        // من غير ما نقطع الأذان
        val serviceStarted = kind == "adhan" && AdhanPlayerService.start(context, prayerIndex = prayerIdx, trial = trial)
        if (kind == "adhan") {
            FsDiag.record(context, "service", if (serviceStarted) "طلبت الخدمة: اتقبلت" else "طلبت الخدمة: النظام رفض التشغيل")
        }
        val foregroundAudio = serviceStarted
        var fullScreenPi: PendingIntent? = null
        if (kind == "adhan" && NotificationPrefs.isFullScreenAdhanEnabled(context)) {
            val alertIntent = Intent(context, com.example.ui.screens.AdhanAlertActivity::class.java).apply {
                // اسم الصلاة ونص الساعة بس. مش بنبعت نص الإشعار الطويل هنا،
                // لأنه كان بيتعرض بخط كبير على الشاشة الكاملة فيطلع ملخبط.
                val prayerShort = intent.getStringExtra(AdhanNotificationScheduler.EXTRA_PRAYER) ?: ""
                val clock = intent.getStringExtra(AdhanNotificationScheduler.EXTRA_CLOCK) ?: ""
                putExtra(
                    com.example.ui.screens.AdhanAlertActivity.EXTRA_PRAYER_NAME,
                    prayerShort.ifBlank { title.removePrefix("حان الآن وقت صلاة ").trim() }
                )
                putExtra(com.example.ui.screens.AdhanAlertActivity.EXTRA_PRAYER_TIME, clock)
                putExtra(com.example.ui.screens.AdhanAlertActivity.EXTRA_PRAYER_INDEX, prayerIdx)
                putExtra(com.example.ui.screens.AdhanAlertActivity.EXTRA_AUDIO_IN_SERVICE, foregroundAudio)
                putExtra(AdhanNotificationScheduler.EXTRA_TRIAL, trial)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            fullScreenPi = PendingIntent.getActivity(
                context, req + 1000, alertIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            try {
                val pm = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
                val km = context.getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
                FsDiag.record(context, "state", "شاشة شغالة=${pm.isInteractive} قفل=${km.isKeyguardLocked} إذن الشاشة الكاملة=${FullScreenAdhan.canUse(context)} فوق التطبيقات=${FsDiag.canDrawOverlays(context)}")
            } catch (_: Exception) {}
            try {
                context.startActivity(alertIntent)
                FsDiag.record(context, "direct", "اتبعت (مش معناها ظهرت لو النظام منعها)")
            } catch (e: Exception) {
                FsDiag.record(context, "direct", "فشل: ${e.javaClass.simpleName}")
            }
        }
        val contentPi = PendingIntent.getActivity(
            context, req, launch,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // One audio path: full foreground playback when allowed; channel sound as fallback.
        val builder = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(shownTitle)
            .setContentText(body)
            .apply {
                if (kind == "pre" && NotificationPrefs.preVoiceEnabled(context)) {
                    setSilent(false)
                } else if (kind == "azkar" || kind == "pre") {
                    setSound(android.provider.Settings.System.DEFAULT_NOTIFICATION_URI)
                } else if (!NotificationPrefs.isCustomVoiceId(adhanVoiceId) && adhanVoiceId != "custom") {
                    setSound(NotificationPrefs.soundUri(context, adhanVoiceId))
                } else if (!foregroundAudio) {
                    setSound(NotificationPrefs.soundUri(context, "egypt"))
                }
            }
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .setPriority(if (kind == "azkar") NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_HIGH)
            .apply {
                if (kind == "adhan") {
                    // زي مكالمة جاية: إشعار عالي الأهمية بشاشة كاملة فوق القفل
                    setCategory(NotificationCompat.CATEGORY_ALARM)
                    setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                }
            }
        if (foregroundAudio) builder.setSilent(true)
        if (fullScreenPi != null && FullScreenAdhan.canUse(context)) builder.setFullScreenIntent(fullScreenPi, true)
        val notif = builder.build()

        if (kind == "pre" && NotificationPrefs.preVoiceEnabled(context)) {
            playPreVoice(context, preIdx)
        }
        try {
            NotificationManagerCompat.from(context).notify(req, notif)
            if (kind == "adhan") FsDiag.record(context, "notify", if (fullScreenPi != null) "اتنشر مع شاشة كاملة" else "اتنشر من غير شاشة كاملة (الخيار مقفول)")
        } catch (_: SecurityException) {
            if (kind == "adhan") FsDiag.record(context, "notify", "رفض النظام (إذن الإشعارات)")
        }

        // تشغيل الأذان كاملاً حتى لو قصّ النظام صوت الإشعار الطويل


        // التجربة ما بتعيدش جدولة الأذان العادي — ده الفرق الوحيد بينها وبين الأذان الحقيقي
        if (!trial) rescheduleAsync(context, goAsync())
    }

    private fun playPreVoice(context: Context, idx: Int) {
        val res = when (idx) {
            0 -> R.raw.pre_soon_fajr
            1 -> R.raw.pre_soon_dhuhr
            2 -> R.raw.pre_soon_asr
            3 -> R.raw.pre_soon_maghrib
            4 -> R.raw.pre_soon_isha
            else -> return
        }
        PreVoiceService.start(context, res)
    }


    /** إشعار واضح إن الأذان فات بدل ما يختفي من غير أثر. */
    private fun postMissedAdhan(context: Context, req: Int, title: String) {
        try {
            AdhanNotificationScheduler.ensureChannels(context)
            val launch = launchIntent(context)
            val pi = PendingIntent.getActivity(
                context, req + 5000, launch,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val n = NotificationCompat.Builder(context, AdhanNotificationScheduler.CHANNEL_ADHAN)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("فات الأذان")
                .setContentText(title)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()
            NotificationManagerCompat.from(context).notify(req + 50, n)
            FsDiag.record(context, "missed", "أذان فات: $title")
        } catch (_: Exception) {
        }
    }

    private fun rescheduleAsync(context: Context, existing: PendingResult? = null) {
        val pendingResult = existing ?: goAsync()
        Thread {
            try {
                val db = TarteeliDatabase.getDatabase(context)
                val repo = PrayerRepository(db.tarteeliDao())
                val pair = runBlocking {
                    val settings = repo.getSettingsOnce()
                    val times = repo.loadPrayerTimes(settings)
                    settings to times
                }
                AdhanNotificationScheduler.scheduleAll(
                    context,
                    pair.second,
                    pair.first.notificationsEnabled,
                    NotificationPrefs.isAzkarRemindersEnabled(context)
                )
            } catch (_: Exception) {
            } finally {
                pendingResult.finish()
            }
        }.start()
    }
}
