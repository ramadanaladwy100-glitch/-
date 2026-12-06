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
@Config(sdk = [34])
class SalawatAnchorTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()

    private fun setup() {
        SalawatPrefs.resetDefaults(app)
        SalawatPrefs.setQuietEnabled(app, false)
        SalawatPrefs.setIntervalMinutes(app, 10)
        SalawatPrefs.setEnabled(app, true)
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
}
