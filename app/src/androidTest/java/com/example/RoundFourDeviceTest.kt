package com.example

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.data.more.QadaStore
import com.example.data.notifications.AlarmClock
import com.example.data.notifications.PreVoiceService
import com.example.data.notifications.QiyamPrefs
import com.example.data.notifications.QiyamReminder
import com.example.data.notifications.SystemAlarm
import com.example.data.quran.AyahImageRenderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * على جهاز أندرويد حقيقي/محاكي: منبه قيام الليل بيتظبط جوه الليل فعلاً، وبث المنبه
 * بيطلع إشعار، وتسجيل الصوت اللي جوه التطبيق هو نفس التسجيل المعتمد (٣.١٦ ثانية).
 * وكمان: صورة الآية ملف حقيقي، وعدّاد القضاء بيفضل بعد إعادة القراءة.
 */
@RunWith(AndroidJUnit4::class)
class RoundFourDeviceTest {
    private val ctx: Context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun qiyam_alarm_is_armed_inside_the_night() {
        QiyamPrefs.setOn(ctx, true)
        QiyamReminder.reschedule(ctx)
        val armed = AlarmClock.get(ctx, QiyamReminder.KEY)
        val plan = QiyamReminder.plan(ctx)
        assertNotNull("المواقيت لازم تكون متاحة", plan)
        assertNotNull("المنبه لازم يتسجل بعد ما يتظبط", armed)
        assertEquals("الميعاد لازم يكون بداية الثلث الأخير", plan!!.lastThirdAt, armed)
        assertTrue("بعد العشاء", armed!! > plan.ishaAt)
        assertTrue("قبل الفجر", armed < plan.fajrAt)
        assertNull("مفيش خطأ في جدولة قيام الليل", SystemAlarm.issues(ctx)[QiyamReminder.KEY])
        println(
            "QIYAM-ARMED at=${QiyamReminder.clock(armed)} " +
                "isha=${QiyamReminder.clock(plan.ishaAt)} fajr=${QiyamReminder.clock(plan.fajrAt)} " +
                "exact=${SystemAlarm.exactAllowed(ctx)}"
        )
    }

    @Test
    fun firing_the_qiyam_broadcast_posts_the_notification() {
        QiyamPrefs.setOn(ctx, true)
        // نخلي المنبه مستحق دلوقتي، زي ما AlarmManager بيعمل لما الميعاد يوصل
        AlarmClock.set(ctx, QiyamReminder.KEY, System.currentTimeMillis() - 1_000L)
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val before = nm.activeNotifications.size
        ctx.sendBroadcast(Intent(QiyamReminder.ACTION).setClass(ctx, com.example.data.notifications.QiyamReceiver::class.java))
        Thread.sleep(1_500)
        val after = nm.activeNotifications
        val mine = after.filter { it.id == 8301 }
        assertTrue("إشعار قيام الليل لازم يظهر (قبل $before، بعد ${after.size})", mine.isNotEmpty())
        assertTrue("صوت قيام الليل ما اشتغلش", musicPlaying(8_000))
        println("QIYAM-FIRED notifications=${mine.size} total=${after.size} sound=ok")
        assertTrue("المنبه اتعاد ظبطه لليلة الجاية", AlarmClock.get(ctx, QiyamReminder.KEY) != null)
    }

    private fun musicPlaying(timeoutMs: Long): Boolean {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (am.isMusicActive) return true
            Thread.sleep(200)
        }
        return false
    }

    @Test
    fun the_bundled_qiyam_clip_is_the_approved_recording() {
        val retriever = MediaMetadataRetriever()
        val afd = ctx.resources.openRawResourceFd(R.raw.qiyam_voice)
        assertNotNull(afd)
        retriever.setDataSource(afd!!.fileDescriptor, afd.startOffset, afd.length)
        val ms = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        val channels = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_NUM_CHANNELS)
        retriever.release()
        afd.close()
        assertTrue("مدة التسجيل ~٣.١٦ ثانية (طلعت $ms)", ms in 3_000L..3_400L)
        assertEquals("مونو", "1", channels)
        assertTrue("الخدمة بتقبل تشغيل التسجيل", PreVoiceService.start(ctx, R.raw.qiyam_voice, "قيام الليل"))
        println("QIYAM-CLIP ms=$ms channels=$channels")
    }

    @Test
    fun share_ayah_image_is_a_real_png_and_the_share_sheet_can_take_it() {
        val bmp = AyahImageRenderer.bitmap(
            ctx,
            ayahText = "إِنَّ مَعَ الْعُسْرِ يُسْرًا",
            surahName = "الشرح",
            ayahNumber = 6,
            backgroundRes = R.drawable.wall_sea_03,
            quranFontId = "scheherazade"
        )
        assertNotNull(bmp)
        assertEquals(1080, bmp!!.width)
        val file = AyahImageRenderer.save(ctx, bmp)
        assertNotNull(file)
        assertTrue("حجم الصورة معقول (${file!!.length()})", file.length() > 5_000)
        val intent = AyahImageRenderer.share(ctx, file)
        @Suppress("DEPRECATION")
        val uri = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
        assertNotNull(uri)
        val head = ctx.contentResolver.openInputStream(uri!!)!!.use { input ->
            val b = ByteArray(8); input.read(b); b
        }
        assertEquals(0x89.toByte(), head[0])
        assertEquals('P'.code.toByte(), head[1])
        val receivers = ctx.packageManager.queryIntentActivities(intent, 0)
        assertTrue("لازم يكون فيه تطبيق يستقبل الصورة (${receivers.size})", receivers.isNotEmpty())
        println("SHARE-IMAGE bytes=${file.length()} receivers=${receivers.size} pkg=${receivers.firstOrNull()?.activityInfo?.packageName}")
    }

    @Test
    fun qada_counts_survive_a_reload() {
        QadaStore.setCount(ctx, QadaStore.FASTING, 9)
        QadaStore.setCount(ctx, "fajr", 4)
        QadaStore.markDone(ctx, "isha")
        val prefs = ctx.getSharedPreferences("tarteeli_qada", Context.MODE_PRIVATE)
        assertEquals("محفوظ على القرص", 9, prefs.getInt("n_fasting", 0))
        assertEquals(4, QadaStore.count(ctx, "fajr"))
        assertTrue(QadaStore.done(ctx, "isha"))
        assertEquals(13, QadaStore.total(ctx))
        println("QADA total=${QadaStore.total(ctx)} done=${QadaStore.doneCount(ctx)}")
    }
}
