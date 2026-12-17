package com.example

import android.app.Application
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.data.notifications.AdhanNotificationScheduler
import com.example.data.notifications.AdhanReceiver
import com.example.data.notifications.NotificationPrefs
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

/**
 * يشغّل مسار الأذان الحقيقي (الريسيفر) عشان أي استثناء يظهر كـstack trace
 * بدل ما التطبيق يقفل عند المستخدم من غير أثر.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class AdhanFlowCrashTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        for (i in 0..4) NotificationPrefs.setPrayerEnabled(app, i, true)
    }

    @Test
    fun adhan_receiver_runs_without_throwing() {
        val intent = Intent(app, AdhanReceiver::class.java).apply {
            action = AdhanNotificationScheduler.ACTION_ALARM
            putExtra(AdhanNotificationScheduler.EXTRA_KIND, "adhan")
            putExtra(AdhanNotificationScheduler.EXTRA_TITLE, "حان الآن وقت صلاة الفجر")
            putExtra(AdhanNotificationScheduler.EXTRA_BODY, "5:06")
            putExtra(AdhanNotificationScheduler.EXTRA_REQ, 100)
            putExtra(AdhanNotificationScheduler.EXTRA_CLOCK, "5:06")
            putExtra(AdhanNotificationScheduler.EXTRA_PRAYER, "الفجر")
        }
        AdhanReceiver().onReceive(app, intent)
        ShadowLooper.idleMainLooper()
    }

    @Test
    fun iqama_receiver_runs_without_throwing() {
        val intent = Intent(app, AdhanReceiver::class.java).apply {
            action = AdhanNotificationScheduler.ACTION_ALARM
            putExtra(AdhanNotificationScheduler.EXTRA_KIND, "iqama")
            putExtra(AdhanNotificationScheduler.EXTRA_TITLE, "إقامة صلاة الفجر")
            putExtra(AdhanNotificationScheduler.EXTRA_REQ, AdhanNotificationScheduler.REQ_IQAMA_BASE)
            putExtra("iqama_test", true)
        }
        AdhanReceiver().onReceive(app, intent)
        ShadowLooper.idleMainLooper()
    }
}
