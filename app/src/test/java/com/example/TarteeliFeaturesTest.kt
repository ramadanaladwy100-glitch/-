package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.more.MoreStore
import com.example.data.more.ReminderScheduler
import com.example.data.notifications.NotificationPrefs
import com.example.data.quran.QuranSurahTextProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TarteeliFeaturesTest {
    private val ctx: Context get() = ApplicationProvider.getApplicationContext()
    @Test fun realQuranEveryPageAndSurah() {
        QuranSurahTextProvider.init(ctx)
        assertEquals(6236, (1..114).sumOf { QuranSurahTextProvider.getAyahsForSurah(it).size })
        (1..604).forEach { p ->
            val page = QuranSurahTextProvider.getPage(p)
            assertFalse("Empty page $p", page.ayahs.isEmpty())
            assertTrue("Wrong page $p", page.ayahs.all { it.page == p })
        }
    }
    @Test fun perPrayerAndVoicePersist() {
        NotificationPrefs.setPrayerEnabled(ctx, 1, false)
        NotificationPrefs.setPrayerEnabled(ctx, 0, true)
        NotificationPrefs.setVoice(ctx, "tobar")
        assertFalse(NotificationPrefs.prayerEnabled(ctx, 1))
        assertTrue(NotificationPrefs.prayerEnabled(ctx, 0))
        assertEquals(R.raw.adhan_tobar, NotificationPrefs.voiceRaw(ctx))
        assertEquals("adhan_tobar_v1", NotificationPrefs.voiceChannel(ctx))
    }
    @Test fun prayerTrackerTracksFiveSeparatePrayers() {
        val key = "test-day"
        val before = MoreStore.prayerMask(ctx, key)
        (0..4).forEach { index -> if (before and (1 shl index) != 0) MoreStore.togglePrayer(ctx, key, index) }
        assertEquals(0, MoreStore.countBits(MoreStore.prayerMask(ctx, key)))
        (0..4).forEach { MoreStore.togglePrayer(ctx, key, it) }
        assertEquals(5, MoreStore.countBits(MoreStore.prayerMask(ctx, key)))
    }
    @Test fun mondayAndThursdayFastingReminders() {
        // Search ordinary non-Ramadan Mondays/Thursdays rather than assume a Gregorian date.
        val c = Calendar.getInstance().apply { set(2026, 0, 1) }
        var found = 0
        repeat(300) {
            val day = c.get(Calendar.DAY_OF_WEEK)
            val reason = ReminderScheduler.fastingReasonFor(c)
            if ((day == Calendar.MONDAY || day == Calendar.THURSDAY) && reason != null) found++
            c.add(Calendar.DAY_OF_YEAR, 1)
        }
        assertTrue(found > 40)
    }
}
