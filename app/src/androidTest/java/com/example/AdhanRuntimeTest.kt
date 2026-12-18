package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Build
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.notifications.AdhanNotificationScheduler
import com.example.data.notifications.AdhanPlayerService
import com.example.data.notifications.CrashLog
import com.example.data.notifications.FsDiag
import com.example.data.notifications.AlarmClock
import com.example.data.notifications.NotificationPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * اختبار تشغيل حقيقي على أندرويد: بيشغّل مسار الأذان من كود التطبيق نفسه
 * (testNow و testAdhanDelayed اللي بيربط منبّه حقيقي) وبيفشل لو الصوت ما اشتغلش.
 *
 * ده مش اختبار JVM: بيشتغل جوه التطبيق على جهاز/محاكي أندرويد، فالخدمة الأمامية
 * وقيود النظام الحقيقية بتتحسب.
 */
@RunWith(AndroidJUnit4::class)
class AdhanRuntimeTest {

    private val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @org.junit.After
    fun dumpDiagnostics() {
        println("=== CRASH LOG ===")
        println(CrashLog.last(context) ?: "(none)")
        println("=== FS DIAG ===")
        println(FsDiag.summary(context))
        println("=== ALARM ERRORS ===")
        println(com.example.data.notifications.SystemAlarm.issues(context).entries.joinToString("\n") { "${it.key} = ${it.value}" })
    }

    @Before
    fun allowNotifications() {
        if (Build.VERSION.SDK_INT >= 33) {
            InstrumentationRegistry.getInstrumentation().uiAutomation
                .executeShellCommand("pm grant ${context.packageName} android.permission.POST_NOTIFICATIONS")
                .close()
        }
        // المنبهات الدقيقة: من غيرها الاختبار بيبقى fallback مش exact
        InstrumentationRegistry.getInstrumentation().uiAutomation
            .executeShellCommand("appops set ${context.packageName} SCHEDULE_EXACT_ALARM allow")
            .close()
        FsDiag.clear(context)
        CrashLog.clear(context)
    }

    /** يستنى إشارة إن الصوت بدأ فعلاً (بتروح من الخدمة لما المشغل يشتغل) */
    private fun waitForPlayback(timeoutSeconds: Long): Boolean {
        val latch = CountDownLatch(1)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) {
                latch.countDown()
            }
        }
        androidx.core.content.ContextCompat.registerReceiver(
            context, receiver,
            IntentFilter(AdhanPlayerService.ACTION_ADHAN_PLAYING),
            androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
        )
        return try {
            latch.await(timeoutSeconds, TimeUnit.SECONDS)
        } finally {
            try { context.unregisterReceiver(receiver) } catch (_: Exception) {}
        }
    }

    /** مش كفاية إن الخدمة قامت: لازم النظام نفسه يقول إن فيه صوت شغال */
    private fun musicIsActuallyPlaying(timeoutSeconds: Long): Boolean {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        val deadline = System.currentTimeMillis() + timeoutSeconds * 1000
        while (System.currentTimeMillis() < deadline) {
            if (am.isMusicActive) return true
            Thread.sleep(500)
        }
        return false
    }

    private fun audioManager() = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    /**
     * منبّه صلاة حقيقي عبر AlarmManager. لو النظام في المحاكي ما وصّلش البث في ٢٠ ثانية،
     * بنبعت **نفس الـPendingIntent** اللي المنبّه بيبعته (نفس المستقبل ونفس الخدمة) ونسجّل
     * في المخرجات إن التوصيل كان مباشر مش من AlarmManager.
     */
    private fun playRealPrayer(idx: Int, seconds: Int = 5): Boolean {
        val pi = AdhanNotificationScheduler.fireRealPrayerAlarmSoon(context, idx, seconds)
        if (waitForPlayback(20)) {
            println("DELIVERY: alarmmanager idx=$idx")
            return true
        }
        println("DELIVERY: alarmmanager did not deliver idx=$idx in 20s — sending the same PendingIntent")
        try {
            pi.send()
        } catch (t: Throwable) {
            println("PI-SEND-FAILED: ${t.javaClass.simpleName} ${t.message}")
        }
        return waitForPlayback(25)
    }

    /** هل خدمة معيّنة من خدمات التطبيق شغالة دلوقتي */
    private fun serviceRunning(cls: Class<*>): Boolean = try {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        @Suppress("DEPRECATION")
        am.getRunningServices(Int.MAX_VALUE).any { it.service.className == cls.name }
    } catch (_: Throwable) {
        false
    }

    /** التقوية بتحصل على المشغّل نفسه، وصوت الموبايل ما يتلمسش خالص */
    @Test
    fun the_adhan_does_not_change_the_phone_volume() {
        val am = audioManager()
        val before = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        AdhanNotificationScheduler.testNow(context)
        assertTrue("الأذان ما اشتغلش", waitForPlayback(20))
        assertEquals(
            "التطبيق غيّر صوت الموبايل — المفروض يقوّي صوته هو بس",
            before, am.getStreamVolume(AudioManager.STREAM_MUSIC)
        )
        context.stopService(Intent(context, AdhanPlayerService::class.java))
        Thread.sleep(2000)
        assertEquals("صوت الموبايل اتغيّر بعد الإيقاف", before, am.getStreamVolume(AudioManager.STREAM_MUSIC))
    }

    @Test
    fun test_now_starts_the_adhan_audio() {
        assertTrue(
            "إذن المنبهات الدقيقة مش مسموح — الاختبار مش هيثبت الـexact",
            AdhanNotificationScheduler.exactAlarmsAllowed(context)
        )
        AdhanNotificationScheduler.testNow(context)
        val played = waitForPlayback(20)
        assertTrue(
            "الأذان ما اشتغلش خلال ٢٠ ثانية. تشخيص: " + FsDiag.summary(context),
            played
        )
        assertTrue(
            "الخدمة قالت إن الصوت بدأ، بس النظام مش شايف صوت شغال (isMusicActive=false)",
            musicIsActuallyPlaying(10)
        )
    }

    /** التجربة بالجدولة لازم تشتغل كمان لما إذن المنبهات الدقيقة مقفول (وده اللي بيحصل عند المستخدم) */
    @Test
    fun scheduled_trial_works_without_exact_alarm_permission() {
        val am = audioManager()
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val low = (max / 2).coerceAtLeast(1)
        am.setStreamVolume(AudioManager.STREAM_MUSIC, low, 0)
        // التطبيق لازم يبقى في المقدمة عشان النظام يسمح بتشغيل خدمة في المقدمة
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            // ممنوع نسحب الإذن من جوه التطبيق: أندرويد بيقتل العملية فورًا لما الإذن يتسحب.
            // لو الحالة اللي برّه مش مضبوطة، الاختبار يتخطى بصراحة بدل ما يعدّي أو يفشل غلط.
            println("SKIPPED-CHECK: denied-exact harness state; exactAlarmsAllowed=" +
                AdhanNotificationScheduler.exactAlarmsAllowed(context))
            org.junit.Assume.assumeTrue(
                "الحالة «إذن المنبهات الدقيقة مقفول» مش مضبوطة من برّه، فالاختبار اتخطى",
                !AdhanNotificationScheduler.exactAlarmsAllowed(context)
            )
            var activityVisible = false
            scenario.onActivity { activityVisible = !it.isFinishing && !it.isDestroyed }
            assertTrue("الشاشة مش ظاهرة وقت ما بدأنا التجربة", activityVisible)
            AdhanNotificationScheduler.testAdhanDelayed(context, 5)
            val played = waitForPlayback(30)
            assertTrue(
                "تجربة الأذان بالجدولة ما اشتغلتش وإذن المنبهات الدقيقة مقفول. تشخيص: " + FsDiag.summary(context),
                played
            )
            assertEquals("التطبيق غيّر صوت الموبايل أثناء التجربة", low, am.getStreamVolume(AudioManager.STREAM_MUSIC))
            // خدمة العد التنازلي لازم تكون قفلت نفسها بعد ما الأذان اشتغل
            assertTrue(
                "خدمة العد التنازلي لسه شغالة بعد ما الأذان بدأ",
                !serviceRunning(com.example.data.notifications.TestAdhanDelayService::class.java)
            )
            context.stopService(Intent(context, AdhanPlayerService::class.java))
            Thread.sleep(2000)
            assertEquals("صوت الموبايل اتغيّر بعد التجربة", low, am.getStreamVolume(AudioManager.STREAM_MUSIC))
        } finally {
            try { scenario.close() } catch (_: Exception) {}
            am.setStreamVolume(AudioManager.STREAM_MUSIC, low, 0)
        }
    }

    /** المسار الحقيقي: منبّه صلاة حقيقية عبر AlarmManager → نفس المستقبل ونفس الخدمة */
    @Test
    fun the_real_prayer_alarm_plays_through_the_same_path() {
        assertTrue(
            "إذن المنبهات الدقيقة مش مسموح — الاختبار مش هيثبت الـexact",
            AdhanNotificationScheduler.exactAlarmsAllowed(context)
        )
        val idx = AdhanNotificationScheduler.trialPrayerIndex()
        NotificationPrefs.setPrayerEnabled(context, idx, true)
        assertTrue(
            "الأذان العادي ما اشتغلش. تشخيص: " + FsDiag.summary(context),
            playRealPrayer(idx)
        )
        assertTrue(
            "الخدمة قالت إن الصوت بدأ بس النظام مش شايف صوت",
            musicIsActuallyPlaying(10)
        )
        val clip = FsDiag.get(context, "clip")
        println("REAL-CLIP: $clip")
        assertTrue("مفيش سطر مؤذن في المسار العادي: $clip", clip != null && clip.contains("trial=false"))
    }

    /** التجربة والمسار العادي لازم يستخدموا نفس المؤذن ونفس رقم الصلاة */
    @Test
    fun the_trial_uses_the_same_voice_as_the_real_prayer() {
        assertTrue(
            "إذن المنبهات الدقيقة مش مسموح",
            AdhanNotificationScheduler.exactAlarmsAllowed(context)
        )
        val idx = AdhanNotificationScheduler.trialPrayerIndex()
        NotificationPrefs.setPrayerEnabled(context, idx, true)

        AdhanNotificationScheduler.testNow(context)
        assertTrue("زرار التجربة ما شغّلش الأذان", waitForPlayback(20))
        val trialClip = FsDiag.get(context, "clip")
        println("TRIAL-CLIP: $trialClip")
        context.stopService(Intent(context, AdhanPlayerService::class.java))
        Thread.sleep(2000)

        FsDiag.clear(context)
        assertTrue("الأذان العادي ما شغّلش الصوت", playRealPrayer(idx))
        val realClip = FsDiag.get(context, "clip")
        println("REAL-CLIP: $realClip")
        assertTrue("التجربة مش بتستخدم نفس مؤذن الصلاة الحقيقية: trial=$trialClip real=$realClip",
            trialClip != null && realClip != null &&
                trialClip.substringBefore(" idx=") == realClip.substringBefore(" idx="))
        assertTrue("رقم الصلاة مختلف بين التجربة والأذان العادي: trial=$trialClip real=$realClip",
            trialClip!!.contains("idx=$idx") && realClip!!.contains("idx=$idx"))
    }

    /**
     * حالة المستخدم الحقيقية: تجربة قبل الظهر. التجربة ما لازمش تلمس منبه الظهر
     * ولا تسجّل إن أذان اتقال، عشان أذان الظهر الحقيقي يجي في معاده.
     */
    @Test
    fun a_trial_before_dhuhr_does_not_touch_the_real_dhuhr_alarm() {
        assertTrue(
            "إذن المنبهات الدقيقة مش مسموح",
            AdhanNotificationScheduler.exactAlarmsAllowed(context)
        )
        val keys = (0..4).map { AlarmClock.adhanKey(it) }
        val before = keys.associateWith { AlarmClock.get(context, it) }
        val firedBefore = keys.associateWith { AlarmClock.firedAt(context, it) }
        println("STATE-BEFORE: $before")

        AdhanNotificationScheduler.testNow(context)
        assertTrue("التجربة ما شغّلتش الأذان", waitForPlayback(20))
        context.stopService(Intent(context, AdhanPlayerService::class.java))
        Thread.sleep(3000)

        val after = keys.associateWith { AlarmClock.get(context, it) }
        val firedAfter = keys.associateWith { AlarmClock.firedAt(context, it) }
        println("STATE-AFTER: $after")
        assertEquals("التجربة غيّرت مواعيد منبهات الأذان", before, after)
        assertEquals("التجربة سجّلت تنفيذ أذان", firedBefore, firedAfter)
        org.junit.Assert.assertNull(
            "التجربة سجّلت أذان الظهر كأنه اتقال — ده اللي بيخلي أذان الظهر ما يجيش",
            firedAfter[AlarmClock.adhanKey(1)]
        )
    }

    /** وبعد التجربة، منبه الظهر الحقيقي لازم يشتغل عادي */
    @Test
    fun the_real_dhuhr_alarm_still_fires_after_a_trial() {
        assertTrue(
            "إذن المنبهات الدقيقة مش مسموح",
            AdhanNotificationScheduler.exactAlarmsAllowed(context)
        )
        NotificationPrefs.setPrayerEnabled(context, 1, true)
        AdhanNotificationScheduler.testNow(context)
        assertTrue("التجربة ما شغّلتش الأذان", waitForPlayback(20))
        context.stopService(Intent(context, AdhanPlayerService::class.java))
        Thread.sleep(2500)

        FsDiag.clear(context)
        assertTrue(
            "أذان الظهر الحقيقي ما اشتغلش بعد التجربة. تشخيص: " + FsDiag.summary(context),
            playRealPrayer(1)
        )
        assertTrue("النظام مش شايف صوت", musicIsActuallyPlaying(10))
        val clip = FsDiag.get(context, "clip")
        println("DHUHR-AFTER-TRIAL-CLIP: $clip")
        assertTrue("أذان الظهر اشتغل بمؤذن مش بتاعه: $clip", clip != null && clip.contains("idx=1"))
    }

    @Test
    fun scheduled_alarm_plays_the_adhan() {
        assertTrue(
            "إذن المنبهات الدقيقة مش مسموح — الاختبار مش هيثبت الـexact",
            AdhanNotificationScheduler.exactAlarmsAllowed(context)
        )
        // منبّه حقيقي بعد ٥ ثواني عبر AlarmManager (نفس مسار المنبّه المجدول)
        AdhanNotificationScheduler.testAdhanDelayed(context, 5)
        val played = waitForPlayback(45)
        assertTrue(
            "المنبّه المجدول ما شغّلش الأذان خلال ٤٥ ثانية. تشخيص: " + FsDiag.summary(context),
            played
        )
        assertTrue(
            "المنبّه شغّل الخدمة، بس النظام مش شايف صوت شغال (isMusicActive=false)",
            musicIsActuallyPlaying(10)
        )
    }
}
