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

    /** الصوت لازم يبقى على الآخر وقت التشغيل، ويرجع زي ما كان بعد التوقف */
    @Test
    fun the_adhan_is_loud_and_the_volume_goes_back_afterwards() {
        val am = audioManager()
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val low = (max / 2).coerceAtLeast(1)
        am.setStreamVolume(AudioManager.STREAM_MUSIC, low, 0)
        assertEquals("مقدرتش أظبط الصوت لوضع الاختبار", low, am.getStreamVolume(AudioManager.STREAM_MUSIC))
        try {
            AdhanNotificationScheduler.testNow(context)
            assertTrue("الأذان ما اشتغلش", waitForPlayback(20))
            assertEquals(
                "الصوت مش على الآخر وقت الأذان",
                max, am.getStreamVolume(AudioManager.STREAM_MUSIC)
            )
            // إيقاف الخدمة زي ما بيحصل لما المستخدم يقفل الأذان
            context.stopService(Intent(context, AdhanPlayerService::class.java))
            Thread.sleep(2500)
            assertEquals(
                "الصوت ما رجعش زي ما كان بعد ما الأذان وقف",
                low, am.getStreamVolume(AudioManager.STREAM_MUSIC)
            )
        } finally {
            am.setStreamVolume(AudioManager.STREAM_MUSIC, low, 0)
        }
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
        val ui = InstrumentationRegistry.getInstrumentation().uiAutomation
        // التطبيق لازم يبقى في المقدمة عشان النظام يسمح بتشغيل خدمة في المقدمة
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            ui.executeShellCommand("appops set ${context.packageName} SCHEDULE_EXACT_ALARM ignore").close()
            Thread.sleep(1500)
            assertTrue(
                "الإذن لسه مسموح — الاختبار مش هيثبت حالة الإذن المقفول",
                !AdhanNotificationScheduler.exactAlarmsAllowed(context)
            )
            AdhanNotificationScheduler.testAdhanDelayed(context, 5)
            val played = waitForPlayback(30)
            assertTrue(
                "تجربة الأذان بالجدولة ما اشتغلتش وإذن المنبهات الدقيقة مقفول. تشخيص: " + FsDiag.summary(context),
                played
            )
            assertEquals("الصوت مش على الآخر وقت التجربة", max, am.getStreamVolume(AudioManager.STREAM_MUSIC))
            context.stopService(Intent(context, AdhanPlayerService::class.java))
            Thread.sleep(2500)
            assertEquals("الصوت ما رجعش بعد التجربة", low, am.getStreamVolume(AudioManager.STREAM_MUSIC))
        } finally {
            try { scenario.close() } catch (_: Exception) {}
            ui.executeShellCommand("appops set ${context.packageName} SCHEDULE_EXACT_ALARM allow").close()
            am.setStreamVolume(AudioManager.STREAM_MUSIC, low, 0)
        }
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
