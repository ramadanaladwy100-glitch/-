package com.example

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import com.example.data.more.MoreStore
import com.example.data.more.ReminderScheduler
import com.example.data.notifications.AlarmClock
import com.example.data.notifications.BootReceiver
import com.example.data.notifications.SystemAlarm
import com.example.ui.components.AlarmAccessCard
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = AlarmTestApp::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AlarmReliabilityTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val app: Application get() = ApplicationProvider.getApplicationContext()
    private val alarm: AlarmManager get() = app.getSystemService(AlarmManager::class.java)
    private val key get() = AlarmClock.remKey(MoreStore.K_MORNING)
    /**
     * TarteeliApp.onCreate بينادي AlarmKeepAlive.rearmSoon اللي بيشغّل fullRearm على ثريد خلفي.
     * fullRearm بينادي ReminderScheduler.rescheduleAll، واللي بيمسح الموعد (AlarmClock.clear)
     * لو التذكير مقفول. فلو الثريد لسه شغال وقت ما التست بيحط موعد قديم، ممكن يمسحه من تحت إيده
     * وساعتها سجل الفوات بيطلع فاضي والتست بيفشل من غير أي عيب في التطبيق.
     * فبنستنى الثريد يخلص فعلًا (بنشوف الستاك بتاعه) قبل ما نبدأ نجهّز الحالة.
     */
    private fun awaitBackgroundRearm(timeoutMs: Long = 3_000) {
        // مع AlarmTestApp مفيش إعادة جدولة خلفية أصلاً، فبيمشي على طول.
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            val busy = Thread.getAllStackTraces().entries.any { (t, stack) ->
                t !== Thread.currentThread() && t.isAlive &&
                    stack.any { it.className.contains("AlarmKeepAlive") }
            }
            if (!busy) return
            Thread.sleep(25)
        }
    }

    private fun operation(): PendingIntent = PendingIntent.getBroadcast(app, 919, Intent("test.tarteeli.ALARM").setPackage(app.packageName), PendingIntent.FLAG_IMMUTABLE)

    /** كل تست في الكلاس بيبدأ بعد ما الثريد الخلفي بتاع فتح التطبيق يخلص، عشان مفيش سباق. */
    @org.junit.Before
    fun waitForAppOpenRearm() {
        awaitBackgroundRearm()
    }

    @Test fun overdue_replaced_once_and_reported_even_inside_grace() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        // سجل الفوات في SharedPreferences وبيفضل من تست لتست جوه نفس الكلاس، فبنمسحه
        // الأول عشان التست يقيس الفوات اللي هو سببه بس (وإلا بيتقال عليه «اتسجل مرتين»
        // وهو مالوش دخل). مسح للسجل مش تغيير في منطق التنبيهات.
        AlarmClock.clearLog(app)
        awaitBackgroundRearm()
        val old = System.currentTimeMillis() - 30_000
        AlarmClock.set(app, key, old)
        assertEquals("الموعد القديم لازم يكون متسجل قبل إعادة الجدولة", old, AlarmClock.get(app, key))
        MoreStore.setRemEnabled(app, MoreStore.K_MORNING, true)
        ReminderScheduler.rescheduleAll(app)
        ReminderScheduler.rescheduleAll(app)
        val logged = AlarmClock.misses(app).filter { it.key == key }.map { it.scheduledAt }
        assertEquals(
            "الموعد الفايت لازم يتسجل مرة واحدة بس مهما أعادنا الجدولة" +
                " [debug: logged=$logged tracked=${AlarmClock.get(app, key)} old=$old" +
                " fired=${AlarmClock.firedAt(app, key)} enabled=${MoreStore.remEnabled(app, MoreStore.K_MORNING)}" +
                " issues=${SystemAlarm.issues(app)}]",
            listOf(old),
            logged
        )
        assertTrue(AlarmClock.get(app, key)!! > old)
        assertTrue(app.getSystemService(NotificationManager::class.java).activeNotifications.any { it.id == 8200 })
    }

    /**
     * الوضع بقى صريح في ArmResult.mode: غير دقيق بدون الإذن، exact_idle بعده للتذكيرات،
     * وalarmclock للمواعيد الحرجة (الأذان) — والفرق ده مقصود على أجهزة itel/Transsion.
     */
    @Test fun denied_permission_is_explicit_inexact_fallback_then_exact_on_grant() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        val whenDue = System.currentTimeMillis() + 30_000
        val show = PendingIntent.getActivity(app, 1029, Intent(app, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val pi = operation()
        val denied = SystemAlarm.armDetailed(app, key, whenDue, pi, show)
        assertTrue(denied.ok)
        assertEquals("inexact", denied.mode)
        assertNotNull(SystemAlarm.issues(app)[key])
        assertNull("التذكير مش حرج زمنيًا فمش بيتحجز كـAlarmClock", alarm.nextAlarmClock)
        assertTrue(shadowOf(alarm).scheduledAlarms.single().isAllowWhileIdle)

        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        val granted = SystemAlarm.armDetailed(app, key, whenDue, pi, show)
        assertTrue(granted.ok)
        assertEquals("exact_idle", granted.mode)
        assertNull(SystemAlarm.issues(app)[key])
        assertNull(alarm.nextAlarmClock)
        assertEquals(1, shadowOf(alarm).scheduledAlarms.size)

        // الأذان حرج زمنيًا: لازم يتحجز كمنبه نظام رسمي (setAlarmClock)
        val adhan = SystemAlarm.armDetailed(app, "adhan_0", whenDue, operation(), show)
        assertTrue(adhan.ok)
        assertEquals("alarmclock", adhan.mode)
        assertEquals(whenDue, alarm.nextAlarmClock.triggerTime)
    }

    @Test fun boot_reinstalls_local_alarm_after_system_queue_is_cleared() {
        assertTrue(BootReceiver.handles(Intent.ACTION_BOOT_COMPLETED))
        assertTrue(BootReceiver.handles(Intent.ACTION_TIME_CHANGED))
        assertTrue(BootReceiver.handles(Intent.ACTION_TIMEZONE_CHANGED))
        assertTrue(BootReceiver.handles(AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED))
        assertFalse(BootReceiver.handles("invalid"))
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        // الثريد الخلفي ممكن يكون حجز منبهات الصلاة قبل كده: بنفضّي الطابور الأول
        // عشان التست يقيس منبه التذكير اللي هو سببه بس.
        shadowOf(alarm).scheduledAlarms.mapNotNull { it.operation }.forEach { alarm.cancel(it) }
        MoreStore.setRemEnabled(app, MoreStore.K_MORNING, true)
        ReminderScheduler.rescheduleAll(app)
        val scheduled = shadowOf(alarm).scheduledAlarms.single()
        alarm.cancel(requireNotNull(scheduled.operation))
        assertTrue(shadowOf(alarm).scheduledAlarms.isEmpty())
        BootReceiver.rearmLocal(app)
        assertTrue(shadowOf(alarm).scheduledAlarms.any { it.operation == scheduled.operation })
    }

    @Test fun late_receiver_does_not_play_outdated_alarm() {
        AlarmClock.clearLog(app) // نفس السبب: سجل مشترك بين التستات
        awaitBackgroundRearm()
        // مهلة التذكيرات بقت ساعة، فـ«قديم» يعني أقدم من كده
        val old = System.currentTimeMillis() - 70 * 60_000L
        AlarmClock.set(app, key, old)
        assertFalse(AlarmClock.acceptFire(app, key))
        assertEquals(old, AlarmClock.misses(app).first().scheduledAt)
    }

    @Test fun alarm_permission_screen() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        System.setProperty("roborazzi.test.record", "true")
        java.io.File("build/visual").mkdirs()
        compose.setContent { MyApplicationTheme { AlarmAccessCard() } }
        compose.onNodeWithTag("exact_alarm_btn").assertExists()
        compose.onNodeWithTag("battery_exemption_btn").assertExists()
        // سطر «المنبه الجاي في النظام» — دليل إن المنبه مسجل مش مجرد رقم في التطبيق
        compose.onNodeWithTag("alarm_card_next").assertExists()
        // التحذير الصريح اللي بيقول إن الأذان مش هيشتغل والتطبيق مقفول
        compose.onNodeWithTag("alarm_card_warning").assertExists()
        compose.onRoot().captureRoboImage(filePath = "build/visual/alarm-access-denied.png")
    }
}
