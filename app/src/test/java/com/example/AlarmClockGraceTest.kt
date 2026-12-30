package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.notifications.AlarmClock
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * منبه الفجر كان بيسكت لما النظام يأخره أكتر من ٣ دقايق (Doze).
 * دلوقتي الأذان بيقبل تأخير لحد ٤٥ دقيقة، وباقي التنبيهات زي ما هي.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class AlarmClockGraceTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    @Test
    fun a_late_fajr_adhan_still_fires() {
        val at = System.currentTimeMillis()
        AlarmClock.set(app, "adhan_0", at)
        assertTrue(AlarmClock.acceptFire(app, "adhan_0", at + 10 * 60_000L))
    }

    @Test
    fun a_very_late_adhan_is_dropped() {
        val at = System.currentTimeMillis()
        AlarmClock.set(app, "adhan_0", at)
        assertFalse(AlarmClock.acceptFire(app, "adhan_0", at + 60 * 60_000L))
    }

    /**
     * العقد الجديد (من مشروع AI Studio): مهلة التذكيرات اليومية بقت ساعة،
     * مش ٣ دقايق. فتذكير متأخر ١٠ دقايق المفروض يشتغل، واللي عدّى الساعة يتشال.
     */
    @Test
    fun a_reminder_late_by_ten_minutes_still_fires() {
        val at = System.currentTimeMillis()
        AlarmClock.set(app, "rem_azkar_morning", at)
        assertTrue(AlarmClock.acceptFire(app, "rem_azkar_morning", at + 10 * 60_000L))
    }

    @Test
    fun a_reminder_past_the_hour_grace_is_rejected() {
        val at = System.currentTimeMillis()
        AlarmClock.set(app, "rem_azkar_morning", at)
        assertFalse(AlarmClock.acceptFire(app, "rem_azkar_morning", at + 70 * 60_000L))
    }

    @Test
    fun a_reminder_on_time_still_fires() {
        val at = System.currentTimeMillis()
        AlarmClock.set(app, "rem_wird", at)
        assertTrue(AlarmClock.acceptFire(app, "rem_wird", at + 5_000L))
    }
}
