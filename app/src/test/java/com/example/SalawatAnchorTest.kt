package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.notifications.SalawatPrefs
import com.example.data.notifications.SalawatScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = AlarmTestApp::class)
class SalawatAnchorTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    private fun setup() {
        SalawatPrefs.resetDefaults(app)
        SalawatPrefs.setQuietEnabled(app, false)
        SalawatPrefs.setIntervalMinutes(app, 10)
        SalawatPrefs.setEnabled(app, true)
    }

    /**
     * TarteeliApp.onCreate بينادي AlarmKeepAlive.rearmSoon اللي بيشغّل fullRearm على ثريد خلفي.
     * لو التست كتب next_at قبل ما الـrearm يخلص، الثريد بيلاقيه صفر ويكتب فوقه "دلوقتي + الفاصل"
     * (وده اللي كان بيخلي الموعد يتزحزح ٥ دقايق). فبنستنى القيمة تثبت الأول، وبنشغّل الـrearm
     * مرة متزامنة عشان نضمن إنه خلص.
     */
    private fun settleRearm() {
        // الأول: استنى الثريد الخلفي بتاع rearmSoon يخلص (بنشوف الستاك بتاعه) — الاستقرار
        // بالعدّ لوحده مش كفاية لأنه ممكن يكتب بعد ما نعدّ ٤ قراءات ثابتة.
        val keepAlivePrefs = app.getSharedPreferences("tarteeli_alarm_keepalive", android.content.Context.MODE_PRIVATE)
        val joinDeadline = System.currentTimeMillis() + 10_000L
        while (System.currentTimeMillis() < joinDeadline) {
            val started = keepAlivePrefs.getLong("last_rearm", 0L) != 0L
            val busy = Thread.getAllStackTraces().entries.any { (t, stack) ->
                t !== Thread.currentThread() && t.isAlive &&
                    stack.any { it.className.contains("AlarmKeepAlive") }
            }
            if (started && !busy) break
            Thread.sleep(25)
        }
        com.example.data.notifications.AlarmKeepAlive.fullRearm(app)
        var last = SalawatPrefs.nextAt(app)
        var stable = 0
        val deadline = System.currentTimeMillis() + 3_000L
        while (System.currentTimeMillis() < deadline) {
            Thread.sleep(50)
            val v = SalawatPrefs.nextAt(app)
            if (v == last) {
                stable++
                if (stable >= 4) return
            } else {
                stable = 0
                last = v
            }
        }
    }

    @Test fun reopen_keeps_the_stored_instant() {
        setup()
        SalawatScheduler.reschedule(app, force = true)
        val first = SalawatPrefs.nextAt(app)
        assertTrue(first > System.currentTimeMillis())
        // simulate: stored due time is 5 minutes away (5 of 10 minutes already passed)
        val anchored = System.currentTimeMillis() + 5 * 60_000L
        SalawatPrefs.setNextAt(app, anchored)
        SalawatScheduler.reschedule(app) // app open / settings open / boot
        SalawatScheduler.reschedule(app)
        assertEquals(anchored, SalawatPrefs.nextAt(app))
        assertEquals(anchored, com.example.data.notifications.AlarmClock.get(app, com.example.data.notifications.AlarmClock.K_SALAWAT))
    }

    @Test fun past_due_advances_from_stored_instant() {
        setup()
        settleRearm()
        val now = System.currentTimeMillis()
        val stored = now - 25 * 60_000L // due 25 min ago, never fired
        SalawatPrefs.setNextAt(app, stored)
        com.example.data.notifications.AlarmClock.set(app, com.example.data.notifications.AlarmClock.K_SALAWAT, stored)
        SalawatScheduler.reschedule(app)
        val next = SalawatPrefs.nextAt(app)
        assertEquals(stored + 30 * 60_000L, next) // 10-minute grid anchored on the stored instant
        assertTrue(next > now)
        assertTrue(com.example.data.notifications.AlarmClock.misses(app).any { it.key == "salawat" && it.scheduledAt == stored })
    }

    /** نفس سيناريو الموعد الفايت ٥ مرات ورا بعض عشان نثبت إنه حتمي مش race. */
    @Test fun past_due_advances_from_stored_instant_repeat5() {
        repeat(5) { round ->
            setup()
            settleRearm()
            val now = System.currentTimeMillis()
            val stored = now - 25 * 60_000L
            SalawatPrefs.setNextAt(app, stored)
            com.example.data.notifications.AlarmClock.set(app, com.example.data.notifications.AlarmClock.K_SALAWAT, stored)
            SalawatScheduler.reschedule(app)
            val next = SalawatPrefs.nextAt(app)
            assertEquals("round $round", stored + 30 * 60_000L, next)
            assertTrue("round $round", next > now)
        }
    }

    @Test fun changing_interval_recomputes() {
        setup()
        SalawatScheduler.reschedule(app, force = true)
        SalawatPrefs.setIntervalMinutes(app, 30)
        SalawatScheduler.reschedule(app, force = true)
        val d = SalawatPrefs.nextAt(app) - System.currentTimeMillis()
        assertTrue(d in 29 * 60_000L..30 * 60_000L + 5_000L)
    }

    @Test fun disabling_clears_stored_instant() {
        setup()
        SalawatScheduler.reschedule(app, force = true)
        SalawatPrefs.setEnabled(app, false)
        SalawatScheduler.reschedule(app, force = true)
        assertEquals(0L, SalawatPrefs.nextAt(app))
    }

    /** نفس انتظار الثريد الخلفي بتاع فتح التطبيق — بدونه ممكن يمسح الموعد اللي التست حاطه */
    private fun awaitAppOpenRearm() {
        val prefs = app.getSharedPreferences("tarteeli_alarm_keepalive", android.content.Context.MODE_PRIVATE)
        val deadline = System.currentTimeMillis() + 10_000L
        while (System.currentTimeMillis() < deadline) {
            val started = prefs.getLong("last_rearm", 0L) != 0L
            val busy = Thread.getAllStackTraces().entries.any { (t, stack) ->
                t !== Thread.currentThread() && t.isAlive &&
                    stack.any { it.className.contains("AlarmKeepAlive") }
            }
            if (started && !busy) return
            Thread.sleep(25)
        }
    }

    @Test fun azkar_past_due_is_recorded_not_silently_skipped() {
        com.example.data.notifications.AlarmClock.clearLog(app)
        awaitAppOpenRearm()
        val key = com.example.data.notifications.AlarmClock.remKey(com.example.data.more.MoreStore.K_MORNING)
        com.example.data.more.MoreStore.setRemEnabled(app, com.example.data.more.MoreStore.K_MORNING, true)
        val past = System.currentTimeMillis() - 60 * 60_000L
        com.example.data.notifications.AlarmClock.set(app, key, past)
        com.example.data.more.ReminderScheduler.rescheduleAll(app) // what app launch does
        assertTrue(com.example.data.notifications.AlarmClock.misses(app).any { it.key == key && it.scheduledAt == past })
        assertTrue((com.example.data.notifications.AlarmClock.get(app, key) ?: 0L) > System.currentTimeMillis())
    }
}
