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
        assertEquals("adhan_tobar_v2", NotificationPrefs.voiceChannel(ctx))
    }
    @Test fun prayerTrackerTracksFiveSeparatePrayers() {
        val key = "test-day"
        val before = MoreStore.prayerMask(ctx, key)
        (0..4).forEach { index -> if (before and (1 shl index) != 0) MoreStore.togglePrayer(ctx, key, index) }
        assertEquals(0, MoreStore.countBits(MoreStore.prayerMask(ctx, key)))
        (0..4).forEach { MoreStore.togglePrayer(ctx, key, it) }
        assertEquals(5, MoreStore.countBits(MoreStore.prayerMask(ctx, key)))
    }
    @Test fun portableBackupRoundTrip() = runBlocking {
        val db = com.example.data.local.TarteeliDatabase.getDatabase(ctx)
        val dao = db.tarteeliDao()
        dao.insertOrUpdateUserStats(com.example.data.local.UserStatsEntity(totalPagesRead = 37, streakDays = 3))
        dao.insertBookmark(com.example.data.local.BookmarkEntity(id = 987, surahNumber = 2, surahName = "البقرة", ayahNumber = 10, pageNumber = 3, note = "اختبار", colorHex = "#00AA00"))
        ctx.getSharedPreferences("tarteeli_more", Context.MODE_PRIVATE).edit().putInt("hifz_repeat", 20).commit()
        val f = java.io.File(ctx.cacheDir, "test-backup.json")
        val uri = android.net.Uri.fromFile(f)
        com.example.data.more.BackupStore.export(ctx, uri)
        dao.insertOrUpdateUserStats(com.example.data.local.UserStatsEntity(totalPagesRead = 0))
        dao.clearBackupBookmarks()
        ctx.getSharedPreferences("tarteeli_more", Context.MODE_PRIVATE).edit().putInt("hifz_repeat", 5).commit()
        com.example.data.more.BackupStore.restore(ctx, uri)
        assertEquals(37, dao.getUserStatsOnce()!!.totalPagesRead)
        assertEquals(20, MoreStore.hifzRepeatTarget(ctx))
        val text = f.readText()
        assertTrue(text.contains("tarteeli-backup"))
        assertTrue(text.contains("987"))
    }
    @Test fun hijriConversionMatchesKnownDates() {
        fun d(y: Int, m: Int, day: Int) = Calendar.getInstance().apply { clear(); set(y, m - 1, day, 12, 0) }.timeInMillis
        val anchors = listOf(
            Triple(d(2026, 11, 30), Triple(20, 5, 1448), "2026-11-30 = 20 Jumada II 1448"),
            Triple(d(2026, 6, 16), Triple(1, 0, 1448), "2026-06-16 = 1 Muharram 1448"),
            Triple(d(2027, 2, 8), Triple(1, 8, 1448), "2027-02-08 = 1 Ramadan 1448")
        )
        anchors.forEach { (millis, expected, label) ->
            val h = com.example.data.more.HijriUtils.of(millis)
            assertEquals("$label month", expected.second, h.month)
            assertEquals("$label year", expected.third, h.year)
            assertTrue("$label day ${h.day} near ${expected.first}", kotlin.math.abs(h.day - expected.first) <= 1)
        }
        // white days land mid-Hijri-month and Ramadan is skipped
        val ramadan = Calendar.getInstance().apply { clear(); set(2027, 1, 9, 12, 0) } // 2 Ramadan 1448
        assertNull(ReminderScheduler.fastingReasonFor(ramadan))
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
