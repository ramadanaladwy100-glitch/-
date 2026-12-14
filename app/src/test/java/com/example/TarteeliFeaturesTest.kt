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
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class HadithPdfTest {
    @Test fun nawawi_pdf_builds_and_renders() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val list = runBlocking { com.example.data.hadithpdf.HadithPdfBuilder.entries(app, "nawawi40") }
        assertEquals(42, list.size)
        // الكتابة الفعلية لملف PDF تُختبر على محاكي أندرويد حقيقي (HadithPdfDeviceTest) لأن Robolectric لا يدعم PdfDocument
    }
    @Test fun bukhari_splits_into_parts() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val list = runBlocking { com.example.data.hadithpdf.HadithPdfBuilder.entries(app, "bukhari") }
        assertTrue(list.size > 5000)
        val parts = com.example.data.hadithpdf.HadithPdfBuilder.parts("bukhari", list.size)
        assertEquals(list.size, parts.last().to)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KhatmaQiblaLogicTest {
    @org.junit.Test fun khatma_plan_pages_per_day() {
        val day = 86_400_000L
        val k = com.example.data.local.KhatmaEntity(title = "t", currentPagesRead = 0, totalPages = 604, startDate = 0L, targetDays = 30)
        val p = com.example.data.more.KhatmaPlan.compute(k, now = 0L)
        org.junit.Assert.assertEquals(21, p.pagesToday) // ceil(604/30)
        val mid = com.example.data.local.KhatmaEntity(title = "t", currentPagesRead = 300, totalPages = 604, startDate = 0L, targetDays = 30)
        val q = com.example.data.more.KhatmaPlan.compute(mid, now = 15 * day)
        org.junit.Assert.assertEquals(15, q.daysLeft)
        org.junit.Assert.assertEquals(304, q.remaining)
        org.junit.Assert.assertEquals(21, q.pagesToday) // ceil(304/15)
        val done = mid.copy(currentPagesRead = 604)
        org.junit.Assert.assertEquals(0, com.example.data.more.KhatmaPlan.compute(done, 15 * day).pagesToday)
    }
    @org.junit.Test fun qibla_bearing_known_cities() {
        val cairo = com.example.ui.screens.qiblaBearing(30.0444, 31.2357)
        org.junit.Assert.assertEquals(136.0, cairo, 1.5)
        val london = com.example.ui.screens.qiblaBearing(51.5074, -0.1278)
        org.junit.Assert.assertEquals(119.0, london, 1.5)
    }
}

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
        NotificationPrefs.setVoice(ctx, "minshawi")
        assertFalse(NotificationPrefs.prayerEnabled(ctx, 1))
        assertTrue(NotificationPrefs.prayerEnabled(ctx, 0))
        assertEquals(R.raw.adhan_minshawi, NotificationPrefs.voiceRaw(ctx))
        assertEquals("adhan_minshawi_v2", NotificationPrefs.voiceChannel(ctx))
    }
    @Test fun perPrayerVoiceSelection() {
        // الافتراضي: نفس المؤذن للصلوات الخمس
        NotificationPrefs.setPerPrayerVoiceEnabled(ctx, false)
        NotificationPrefs.setVoice(ctx, "minshawi")
        for (i in 0..4) assertEquals("minshawi", NotificationPrefs.voiceFor(ctx, i))
        // تفعيل مؤذن لكل صلاة
        NotificationPrefs.setPerPrayerVoiceEnabled(ctx, true)
        NotificationPrefs.setPrayerVoice(ctx, 0, "refaat")
        assertEquals("refaat", NotificationPrefs.voiceFor(ctx, 0))
        assertEquals(R.raw.adhan_refaat, NotificationPrefs.rawForVoiceFor(ctx, 0))
        assertEquals("adhan_refaat_v2", NotificationPrefs.voiceChannelFor(ctx, 0))
        // باقي الصلوات على المؤذن الأساسي
        assertEquals("minshawi", NotificationPrefs.voiceFor(ctx, 1))
        assertEquals("adhan_minshawi_v2", NotificationPrefs.voiceChannelFor(ctx, 3))
        // الرجوع لصلاة واحدة
        NotificationPrefs.clearPrayerVoice(ctx, 0)
        assertEquals("minshawi", NotificationPrefs.voiceFor(ctx, 0))
        // الإعداد الأساسي ما اتغيّرش
        assertEquals("minshawi", NotificationPrefs.voice(ctx))
        // وقفل الخيار يرجّع الكل للأساسي حتى لو فيه اختيار محفوظ
        NotificationPrefs.setPrayerVoice(ctx, 2, "madinah")
        NotificationPrefs.setPerPrayerVoiceEnabled(ctx, false)
        assertEquals("minshawi", NotificationPrefs.voiceFor(ctx, 2))
        NotificationPrefs.clearPrayerVoice(ctx, 2)
        NotificationPrefs.setVoice(ctx, "egypt")
    }
    @Test fun tobarIsOnlySelectableAndPlayableForFajr() {
        val fajr = NotificationPrefs.FAJR_INDEX
        assertFalse(NotificationPrefs.selectableVoices(ctx).any { it.first == "tobar" })
        assertTrue(NotificationPrefs.selectableVoices(ctx, fajr).any { it.first == "tobar" })
        for (i in 1..4) assertFalse(NotificationPrefs.selectableVoices(ctx, i).any { it.first == "tobar" })
        NotificationPrefs.setVoice(ctx, "minshawi")
        NotificationPrefs.setVoice(ctx, "tobar")
        assertEquals("minshawi", NotificationPrefs.voice(ctx))
        NotificationPrefs.setPerPrayerVoiceEnabled(ctx, true)
        NotificationPrefs.setPrayerVoice(ctx, fajr, "tobar")
        NotificationPrefs.setPrayerVoice(ctx, 1, "refaat")
        NotificationPrefs.setPrayerVoice(ctx, 1, "tobar")
        assertEquals("refaat", NotificationPrefs.voiceFor(ctx, 1))
        assertEquals(R.raw.adhan_tobar, NotificationPrefs.rawForVoiceFor(ctx, fajr))
        assertEquals("adhan_tobar_v2", NotificationPrefs.voiceChannelFor(ctx, fajr))
        NotificationPrefs.setPerPrayerVoiceEnabled(ctx, false)
        assertEquals("minshawi", NotificationPrefs.voiceFor(ctx, fajr))
    }
    @Test fun legacyTobarSettingsCannotPlayOutsideFajr() {
        val prefs = ctx.getSharedPreferences("tarteeli_notifications", Context.MODE_PRIVATE)
        prefs.edit().putString("adhan_voice", "tobar").putString("adhan_voice_p1", "tobar")
            .putBoolean("adhan_per_prayer", false).apply()
        assertEquals("egypt", NotificationPrefs.voice(ctx))
        assertEquals("tobar", NotificationPrefs.voiceFor(ctx, 0))
        assertEquals("egypt", NotificationPrefs.voiceFor(ctx))
        for (i in 1..4) assertEquals("egypt", NotificationPrefs.voiceFor(ctx, i))
        NotificationPrefs.setPerPrayerVoiceEnabled(ctx, true)
        assertEquals(R.raw.adhan_egypt, NotificationPrefs.rawForVoiceFor(ctx, 1))
        assertEquals(com.example.data.notifications.AdhanNotificationScheduler.CHANNEL_ADHAN, NotificationPrefs.voiceChannelFor(ctx, 1))
        NotificationPrefs.setPrayerVoice(ctx, 0, "refaat")
        assertEquals("refaat", NotificationPrefs.voiceFor(ctx, 0))
        NotificationPrefs.clearPrayerVoice(ctx, 0)
        assertEquals("tobar", NotificationPrefs.voiceFor(ctx, 0))
        NotificationPrefs.setVoice(ctx, "minshawi")
        assertEquals("minshawi", NotificationPrefs.voiceFor(ctx, 0))
        assertEquals("minshawi", NotificationPrefs.voiceFor(ctx, 1))
    }
    @Test fun customAdhanVoiceAddListRemove() {
        val mgr = com.example.data.adhan.AdhanVoiceManager(ctx)
        val src = java.io.File(ctx.cacheDir, "picked_adhan_test.mp3")
        src.writeBytes(byteArrayOf(1, 2, 3, 4, 5))
        val voice = mgr.addFromUri(android.net.Uri.fromFile(src), "أذان العفاسي.mp3")
        assertNotNull(voice)
        assertEquals("أذان العفاسي", voice!!.title)
        assertTrue(java.io.File(voice.path).exists())
        // visible through the static loader used by services
        val loaded = com.example.data.adhan.AdhanVoiceManager.loadCustomVoices(ctx)
        assertTrue(loaded.any { it.id == voice.id })
        // NotificationPrefs resolves custom voices
        assertEquals(voice.title, NotificationPrefs.voiceTitle(ctx, voice.id))
        NotificationPrefs.setVoice(ctx, voice.id)
        assertEquals(com.example.data.notifications.AdhanNotificationScheduler.CHANNEL_ADHAN_CUSTOM, NotificationPrefs.voiceChannel(ctx))
        assertNotNull(NotificationPrefs.customVoice(ctx, voice.id))
        mgr.remove(voice.id)
        assertFalse(java.io.File(voice.path).exists())
        NotificationPrefs.setVoice(ctx, "egypt")
    }
    @Test fun adhanDownloadRegistersVoice() {
        val mgr = com.example.data.adhan.AdhanVoiceManager(ctx)
        val target = mgr.localFile("test_dl")
        target.parentFile?.mkdirs()
        target.writeBytes(byteArrayOf(9, 9, 9))
        assertTrue(mgr.isDownloaded("test_dl"))
        assertEquals(com.example.data.adhan.AdhanDownloadStatus.Downloaded, mgr.status("test_dl"))
        target.delete()
        assertEquals(com.example.data.adhan.AdhanDownloadStatus.NotDownloaded, mgr.status("test_dl"))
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

    @Test fun qisasEveryStoryHasSourceAndBody() {
        val all = com.example.data.qisas.QisasDataProvider.all
        assertTrue("لازم ١٥ قصة على الأقل", all.size >= 15)
        assertEquals(all.size, all.map { it.id }.toSet().size)
        all.forEach { q ->
            assertTrue("عنوان فاضي: ${q.id}", q.title.isNotBlank())
            assertTrue("وصف فاضي: ${q.id}", q.tagline.isNotBlank())
            assertTrue("مصدر فاضي: ${q.id}", q.source.isNotBlank())
            assertTrue("متن قصير: ${q.id}", q.body.size >= 2 && q.body.all { it.isNotBlank() })
        }
        assertTrue(com.example.data.qisas.QisasDataProvider.byGroup(com.example.data.qisas.QissaGroup.ANBIYA).isNotEmpty())
        assertTrue(com.example.data.qisas.QisasDataProvider.byGroup(com.example.data.qisas.QissaGroup.SAHABA).isNotEmpty())
    }

    @Test fun hajjStepsHaveSourcesAndOrder() {
        val all = com.example.data.hajj.HajjDataProvider.all
        assertTrue("لازم ١٤ خطوة على الأقل", all.size >= 14)
        assertEquals(all.size, all.map { it.id }.toSet().size)
        all.forEach { st ->
            assertTrue("عنوان فاضي: ${st.id}", st.title.isNotBlank())
            assertTrue("مصدر فاضي: ${st.id}", st.source.isNotBlank())
            assertTrue("تفاصيل قصيرة: ${st.id}", st.details.size >= 2 && st.details.all { it.isNotBlank() })
            assertTrue("رقم غلط: ${st.id}", st.order >= 1)
        }
        val umrah = com.example.data.hajj.HajjDataProvider.byTrack(com.example.data.hajj.HajjTrack.UMRAH)
        val hajj = com.example.data.hajj.HajjDataProvider.byTrack(com.example.data.hajj.HajjTrack.HAJJ)
        assertEquals((1..umrah.size).toList(), umrah.map { it.order })
        assertEquals((1..hajj.size).toList(), hajj.map { it.order })
    }

    @Test fun duasHaveSourceAndCategory() {
        val all = com.example.data.dua.DuaDataProvider.all
        assertTrue("لازم ٤٠ دعاء على الأقل", all.size >= 40)
        assertEquals(all.size, all.map { it.id }.toSet().size)
        all.forEach { d ->
            assertTrue("نص فاضي: ${d.id}", d.text.isNotBlank())
            assertTrue("مصدر فاضي: ${d.id}", d.source.isNotBlank())
            assertTrue("تصنيف مش معروف: ${d.id}", com.example.data.dua.DuaDataProvider.categories.contains(d.category))
        }
        com.example.data.dua.DuaDataProvider.categories.forEach { c ->
            assertTrue("تصنيف فاضي: $c", com.example.data.dua.DuaDataProvider.byCategory(c).isNotEmpty())
        }
        assertTrue(com.example.data.dua.DuaDataProvider.search("ربنا آتنا").isNotEmpty())
    }

    @Test fun fiqhChaptersHaveMatnExplanationAndSource() {
        val chapters = com.example.data.fiqh.FiqhDataProvider.chapters
        assertTrue("لازم ٥ أبواب على الأقل", chapters.size >= 5)
        assertEquals(chapters.size, chapters.map { it.id }.toSet().size)
        chapters.forEach { c ->
            assertTrue("عنوان فاضي: ${c.id}", c.title.isNotBlank())
            assertTrue("متن قصير: ${c.id}", c.matn.length > 200)
            assertTrue("شرح ناقص: ${c.id}", c.explanation.size >= 3)
            assertTrue("مسائل ناقصة: ${c.id}", c.masaail.size >= 4)
            assertTrue("مصدر فاضي: ${c.id}", c.source.contains("عمدة الفقه"))
        }
        val ids = com.example.data.fiqh.FiqhDataProvider.allMasaail().map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue("المصطلحات قليلة", com.example.data.fiqh.FiqhDataProvider.terms.size >= 15)
        assertTrue(com.example.data.fiqh.FiqhDataProvider.searchTerms("النصاب").isNotEmpty())
    }

    @Test fun hijriOccasionsAreSane() {
        val occ = com.example.data.more.HijriUtils.OCCASIONS
        assertTrue("مناسبات قليلة", occ.size >= 10)
        occ.forEach {
            assertTrue("شهر غلط", it.month in 0..11)
            assertTrue("يوم غلط: ${it.title}", it.day in 1..30)
            assertTrue("عنوان فاضي", it.title.isNotBlank())
        }
        assertTrue(com.example.data.more.HijriUtils.occasionsOfMonth(8).any { it.title.contains("رمضان") })
        assertTrue(com.example.data.more.HijriUtils.occasionOn(9, 11)?.title?.contains("عرفة") == true)
    }

    @Test fun rewardTextsHaveSources() {
        val items = com.example.data.reward.RewardShareData.items
        assertTrue("نصوص قليلة", items.size >= 6)
        items.forEach {
            assertTrue("نص فاضي: ${it.id}", it.text.isNotBlank())
            assertTrue("مصدر فاضي: ${it.id}", it.source.isNotBlank())
        }
    }
}
