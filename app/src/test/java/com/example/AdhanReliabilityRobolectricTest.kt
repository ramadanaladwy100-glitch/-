package com.example

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.PrayerTimeItem
import com.example.data.model.PrayerTimesData
import com.example.data.notifications.AdhanEventLog
import com.example.data.notifications.AdhanNotificationScheduler
import com.example.data.notifications.AdhanReceiver
import com.example.data.notifications.AlarmClock
import com.example.data.notifications.BootReceiver
import com.example.data.notifications.NotificationPrefs
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = AlarmTestApp::class)
class AdhanReliabilityRobolectricTest {

    private val app: Application get() = ApplicationProvider.getApplicationContext()
    private val alarmManager: AlarmManager get() = app.getSystemService(AlarmManager::class.java)

    @Before
    fun setUp() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        AlarmClock.clearLog(app)
        AdhanNotificationScheduler.cancelAll(app)
        AdhanNotificationScheduler.cancelAdhanTest(app)
        // الإلغاءات فوق بتسجّل أحداث CANCELLED في نفس السجل، فالمرح لازم يكون آخر سطر
        // وإلا كل تست بادئ بـ٥ أحداث بدل ٤ ويعدّي/يفشل حسب ترتيب التشغيل.
        AdhanEventLog.clear(app)
    }

    private fun sampleTimes(fajrHour: Int = 5, fajrMin: Int = 10): PrayerTimesData {
        fun item(name: String, en: String, h: Int, m: Int) = PrayerTimeItem(
            nameArabic = name,
            nameEnglish = en,
            timeFormatted = String.format("%02d:%02d", h, m),
            hour24 = h,
            minute = m,
            iconName = en.lowercase()
        )
        return PrayerTimesData(
            fajr = item("الفجر", "Fajr", fajrHour, fajrMin),
            sunrise = item("الشروق", "Sunrise", 6, 30),
            dhuhr = item("الظهر", "Dhuhr", 12, 15),
            asr = item("العصر", "Asr", 15, 45),
            maghrib = item("المغرب", "Maghrib", 18, 20),
            isha = item("العشاء", "Isha", 19, 40),
            nextPrayerName = "الظهر",
            timeRemainingFormatted = "01:00",
            hijriDateFormatted = "1 رمضان 1448",
            gregorianDateFormatted = "28 ديسمبر 2026"
        )
    }

    @Test
    fun scheduleAll_armsExactAlarmsForAllFivePrayers_andLogsLifecycle() {
        AdhanNotificationScheduler.scheduleAll(app, sampleTimes(), adhanEnabled = true, azkarEnabled = false, forceReplace = true)
        for (i in 0..4) {
            assertNotNull("يجب جدولة الصلاة $i", AlarmClock.get(app, AlarmClock.adhanKey(i)))
        }
        val scheduledEvents = AdhanEventLog.recent(app).filter { it.stage == AdhanEventLog.STAGE_SCHEDULED }
        assertTrue("يجب تسجيل أحداث الجدولة في AdhanEventLog", scheduledEvents.size >= 5)
        assertTrue(shadowOf(alarmManager).scheduledAlarms.isNotEmpty())
    }

    @Test
    fun adhanTest_schedules1_5_10Minutes_independentlyFromRealPrayers_andCancelsCleanly() {
        AdhanNotificationScheduler.scheduleAll(app, sampleTimes(), adhanEnabled = true, azkarEnabled = false, forceReplace = true)
        val originalFajr = AlarmClock.get(app, AlarmClock.adhanKey(0))
        val originalIsha = AlarmClock.get(app, AlarmClock.adhanKey(4))

        for (mins in listOf(1, 5, 10)) {
            val res = AdhanNotificationScheduler.scheduleAdhanTest(app, mins)
            assertTrue("يجب أن تنجح جدولة اختبار $mins دقيقة", res.ok)
            assertEquals("alarmclock", res.mode)
            val active = AdhanNotificationScheduler.getActiveAdhanTest(app)
            assertNotNull("يجب حفظ الاختبار النشط", active)
            assertEquals(mins * 60, active!!.delaySeconds)
            assertTrue(active.remainingMs in 1L..(mins * 60_000L + 5_000L))
            // لا يتعارض مع الصلوات الحقيقية
            assertEquals(originalFajr, AlarmClock.get(app, AlarmClock.adhanKey(0)))
            assertEquals(originalIsha, AlarmClock.get(app, AlarmClock.adhanKey(4)))
        }

        AdhanNotificationScheduler.cancelAdhanTest(app)
        assertNull("يجب إزالة الاختبار بعد الإلغاء", AdhanNotificationScheduler.getActiveAdhanTest(app))
        assertNull(AlarmClock.get(app, AdhanNotificationScheduler.KEY_TEST))
        // الصلوات الحقيقية لم تتأثر
        assertEquals(originalFajr, AlarmClock.get(app, AlarmClock.adhanKey(0)))
        assertEquals(originalIsha, AlarmClock.get(app, AlarmClock.adhanKey(4)))
    }

    @Test
    fun adhanTest_reportsClearWarning_whenExactAlarmPermissionDenied() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        val res = AdhanNotificationScheduler.scheduleAdhanTest(app, 1)
        assertTrue("يسقط على setAndAllowWhileIdle بدل التعطل", res.ok)
        assertEquals("inexact", res.mode)
        assertNotNull("يجب عرض سبب/تحذير واضح عند غياب إذن المنبه الدقيق", res.warningOrError)
        assertTrue(res.warningOrError!!.contains("المنبهات الدقيقة"))
    }

    @Test
    fun duplicatePrevention_rejectsSecondFire_andPreservesOriginalArrivalTime() {
        val key = AlarmClock.adhanKey(2)
        val scheduled = System.currentTimeMillis() - 10_000L
        AlarmClock.set(app, key, scheduled)

        AlarmClock.markArrived(app, key, at = scheduled + 1_000L)
        assertTrue("أول تشغيل يجب أن يُقبل", AlarmClock.acceptFire(app, key, now = scheduled + 1_000L))
        assertTrue(AlarmClock.alreadyFired(app, key))

        // منبه الأمان يصل بعد 90 ثانية: لا يُقبل ولا يغيّر وقت الوصول الأصلي
        AlarmClock.markArrived(app, key, at = scheduled + 90_000L, preserveIfFired = true)
        assertFalse("التشغيل المكرر يجب أن يُرفض", AlarmClock.acceptFire(app, key, now = scheduled + 90_000L))
        assertEquals(scheduled + 1_000L, AlarmClock.arrivedAt(app, key))
    }

    @Test
    fun cityChange_forceReplace_overridesOldAlarmEvenInsideGraceWindow() {
        val now = Calendar.getInstance()
        val oldTime = now.timeInMillis - 10 * 60_000L // قبل 10 دقائق (داخل مهلة الـ45 دقيقة)
        AlarmClock.set(app, AlarmClock.adhanKey(0), oldTime)

        val futureCal = (now.clone() as Calendar).apply { add(Calendar.HOUR_OF_DAY, 2) }
        val newTimes = sampleTimes(futureCal.get(Calendar.HOUR_OF_DAY), futureCal.get(Calendar.MINUTE))

        // بدون forceReplace (الحارس الدوري): يحافظ على الموعد اللي لسه في المهلة
        AdhanNotificationScheduler.scheduleAll(app, newTimes, adhanEnabled = true, azkarEnabled = false, forceReplace = false)
        assertEquals(oldTime, AlarmClock.get(app, AlarmClock.adhanKey(0)))

        // مع forceReplace (تغيير مدينة أو مواقيت): يستبدل الموعد القديم فورًا
        AdhanNotificationScheduler.scheduleAll(app, newTimes, adhanEnabled = true, azkarEnabled = false, forceReplace = true)
        val updated = AlarmClock.get(app, AlarmClock.adhanKey(0))!!
        assertTrue("يجب استبدال موعد الفجر القديم بموعد المدينة الجديدة", updated > now.timeInMillis)
    }

    @Test
    fun bootReceiver_handlesRebootQuickbootUpdateTimeTimezoneAndExactPermission() {
        assertTrue(BootReceiver.handles(Intent.ACTION_BOOT_COMPLETED))
        assertTrue(BootReceiver.handles(BootReceiver.ACTION_QUICKBOOT))
        assertTrue(BootReceiver.handles(BootReceiver.ACTION_HTC_QUICKBOOT))
        assertTrue(BootReceiver.handles(Intent.ACTION_MY_PACKAGE_REPLACED))
        assertTrue(BootReceiver.handles(Intent.ACTION_TIME_CHANGED))
        assertTrue(BootReceiver.handles(Intent.ACTION_TIMEZONE_CHANGED))
        assertTrue(BootReceiver.handles(AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED))
        assertFalse(BootReceiver.handles("com.example.UNKNOWN_ACTION"))
    }

    @Test
    fun testMode_preservesPerPrayerMuezzinVolumePreAlertAndIqamaSettings() {
        NotificationPrefs.setPerPrayerVoiceEnabled(app, true)
        NotificationPrefs.setPrayerVoice(app, 0, "tobar")
        NotificationPrefs.setPrayerVoice(app, 3, "makkah")
        NotificationPrefs.setAdhanVolume(app, 0.72f)
        NotificationPrefs.setUseAlarmStream(app, true)
        NotificationPrefs.setPreMinutes(app, 1, 15)
        NotificationPrefs.setIqamaDelay(app, 10)

        AdhanNotificationScheduler.scheduleAdhanTest(app, 5)
        AdhanNotificationScheduler.cancelAdhanTest(app)

        assertEquals("tobar", NotificationPrefs.voiceFor(app, 0))
        assertEquals("makkah", NotificationPrefs.voiceFor(app, 3))
        assertEquals(0.72f, NotificationPrefs.adhanVolume(app), 0.001f)
        assertTrue(NotificationPrefs.useAlarmStream(app))
        assertEquals(15, NotificationPrefs.preMinutes(app, 1))
        assertEquals(10, NotificationPrefs.iqamaDelay(app))
    }

    @Test
    fun receiver_trialBroadcast_clearsActiveTest_logsReceived_andPreservesRealPrayers() {
        AdhanNotificationScheduler.scheduleAll(app, sampleTimes(), adhanEnabled = true, azkarEnabled = false, forceReplace = true)
        val fajrBefore = AlarmClock.get(app, AlarmClock.adhanKey(0))

        AdhanNotificationScheduler.scheduleAdhanTest(app, 1)
        assertNotNull(AdhanNotificationScheduler.getActiveAdhanTest(app))

        val intent = Intent(app, AdhanReceiver::class.java).apply {
            action = AdhanNotificationScheduler.ACTION_ALARM
            putExtra(AdhanNotificationScheduler.EXTRA_KIND, "adhan")
            putExtra(AdhanNotificationScheduler.EXTRA_TITLE, "اختبار الأذان")
            putExtra(AdhanNotificationScheduler.EXTRA_BODY, "تجربة")
            putExtra(AdhanNotificationScheduler.EXTRA_REQ, AdhanNotificationScheduler.REQ_TEST)
            putExtra(AdhanNotificationScheduler.EXTRA_TRIAL, true)
            putExtra(AdhanNotificationScheduler.EXTRA_PRAYER_INDEX, 1)
        }
        AdhanReceiver().onReceive(app, intent)

        assertNull("يجب مسح حالة الاختبار النشط بعد استقبال البث", AdhanNotificationScheduler.getActiveAdhanTest(app))
        assertEquals(fajrBefore, AlarmClock.get(app, AlarmClock.adhanKey(0)))
        assertTrue(AdhanEventLog.recent(app).any { it.stage == AdhanEventLog.STAGE_RECEIVED && it.key == AdhanNotificationScheduler.KEY_TEST })
    }

    @Test
    fun eventLog_recordsFullLifecycleInOrder() {
        AdhanEventLog.record(app, AdhanEventLog.STAGE_SCHEDULED, "adhan_test", "مجدول")
        AdhanEventLog.record(app, AdhanEventLog.STAGE_RECEIVED, "adhan_test", "وصل")
        AdhanEventLog.record(app, AdhanEventLog.STAGE_AUDIO_STARTED, "adhan_test", "بدأ")
        AdhanEventLog.record(app, AdhanEventLog.STAGE_AUDIO_COMPLETED, "adhan_test", "اكتمل")

        val list = AdhanEventLog.recent(app)
        assertEquals(4, list.size)
        assertEquals(AdhanEventLog.STAGE_AUDIO_COMPLETED, list[0].stage)
        assertEquals(AdhanEventLog.STAGE_AUDIO_STARTED, list[1].stage)
        assertEquals(AdhanEventLog.STAGE_RECEIVED, list[2].stage)
        assertEquals(AdhanEventLog.STAGE_SCHEDULED, list[3].stage)
        assertTrue(AdhanEventLog.report(app).contains("اكتمل الأذان بنجاح"))
    }
}
