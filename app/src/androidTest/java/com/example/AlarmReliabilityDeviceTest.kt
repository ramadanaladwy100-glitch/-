package com.example

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.notifications.AdhanNotificationScheduler
import com.example.data.notifications.AdhanReceiver
import com.example.data.notifications.AlarmClock
import com.example.data.notifications.AlarmKeepAlive
import com.example.data.notifications.ApiDiag
import com.example.data.notifications.FsDiag
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * دليل موثوقية المنبهات: بأي واجهة اتحجز كل منبه، وإن منبه الأمان ما بيكررش الصوت،
 * وإن إعادة الجدولة الكاملة بترجّع المنبهات بعد ما تتشال.
 */
@RunWith(AndroidJUnit4::class)
class AlarmReliabilityDeviceTest {

    private val app get() = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext

    /** كل منبهات الصلاة (أذان + قبل الأذان + إقامة) لازم تتحجز بـsetAlarmClock */
    @Test
    fun every_prayer_alarm_is_armed_with_the_alarm_clock_api() {
        AlarmKeepAlive.fullRearm(app)
        val modes = ApiDiag.all(app)
        println("ARM-MODES: " + modes.entries.sortedBy { it.key }.joinToString { "${it.key}=${it.value}" })
        val prayer = modes.filterKeys { it.startsWith("adhan_") || it.startsWith("prayer_") }
        assertTrue("مفيش منبهات صلاة متسجلة خالص", prayer.isNotEmpty())
        val weak = prayer.filterValues { it != "alarmclock" }
        assertTrue("منبهات مش setAlarmClock: $weak", weak.isEmpty())
        println("ARM-COUNT: ${prayer.size} prayer alarms, all alarmclock")
    }

    /** منبه الأمان لما الأساسي يشتغل: ما يشغّلش صوت تاني ولا يسجّل «فات» */
    @Test
    fun the_safety_alarm_does_not_fire_after_the_main_one() {
        val key = AlarmClock.prayerKey(102)
        // المنبه الأساسي كان معاده قبل ٥ ثواني واشتغل فعلاً
        AlarmClock.set(app, key, System.currentTimeMillis() - 5_000)
        AlarmClock.markFired(app, key)
        assertTrue("السجل مش شايف إنه اشتغل", AlarmClock.alreadyFired(app, key))
        assertFalse("المستقبل قبل نية تانية لنفس المنبه", AlarmClock.acceptFire(app, key))

        FsDiag.clear(app)
        val intent = Intent(app, AdhanReceiver::class.java).apply {
            action = AdhanNotificationScheduler.ACTION_ALARM
            putExtra(AdhanNotificationScheduler.EXTRA_KIND, "adhan")
            putExtra(AdhanNotificationScheduler.EXTRA_TITLE, "حان الآن وقت صلاة العصر")
            putExtra(AdhanNotificationScheduler.EXTRA_REQ, 102)
        }
        app.sendBroadcast(intent)
        Thread.sleep(3000)
        val guard = FsDiag.get(app, "safety")
        println("SAFETY-GUARD: $guard")
        assertTrue("منبه الأمان مااتلغاش: $guard", guard?.contains("منبه الأمان") == true)
    }

    /** إعادة الجدولة الكاملة بترجّع المنبهات بعد ما تتشال من النظام */
    @Test
    fun the_keepalive_rearm_puts_the_alarms_back() {
        AlarmKeepAlive.fullRearm(app)
        val before = ApiDiag.all(app).filterKeys { it.startsWith("adhan_") || it.startsWith("prayer_") }.size
        assertTrue("مفيش منبهات قبل الاختبار", before > 0)
        // نمسح كل منبهات الصلاة من النظام (زي ما بيحصل لما النظام يقتل التطبيق)
        val db = com.example.data.local.TarteeliDatabase.getDatabase(app)
        val repo = com.example.data.repository.PrayerRepository(db.tarteeliDao())
        val settings = kotlinx.coroutines.runBlocking { repo.getSettingsOnce() }
        val times = kotlinx.coroutines.runBlocking { repo.loadPrayerTimes(settings) }
        AdhanNotificationScheduler.cancelAll(app)
        val modesAfterCancel = ApiDiag.all(app).filterKeys { it.startsWith("adhan_") || it.startsWith("prayer_") }.size
        println("REARM: before=$before afterCancel=$modesAfterCancel")
        // الحارس يعيدها من غير ما المستخدم يفتح حاجة
        AlarmKeepAlive.fullRearm(app)
        val after = ApiDiag.all(app).filterKeys { it.startsWith("adhan_") || it.startsWith("prayer_") }.size
        println("REARM-AFTER: $after")
        assertTrue("الحارس ما رجّعش المنبهات (كان $before، بعد المسح $modesAfterCancel، بعد الإعادة $after)", after > 0)
    }
}
