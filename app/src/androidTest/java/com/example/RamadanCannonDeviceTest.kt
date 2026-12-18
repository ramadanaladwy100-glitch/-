package com.example

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.notifications.FsDiag
import com.example.data.ramadan.CannonPlayerService
import com.example.data.ramadan.RamadanPrefs
import com.example.data.ramadan.RamadanReminders
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * مدفع الإفطار على جهاز حقيقي: البث اللي المنبه بيبعته (نفس المستقبل) → الخدمة → الصوت.
 * الاختبار بيفشل لو النظام نفسه مش شايف صوت شغال.
 */
@RunWith(AndroidJUnit4::class)
class RamadanCannonDeviceTest {

    private val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun clean() {
        FsDiag.clear(context)
        context.stopService(Intent(context, CannonPlayerService::class.java))
        Thread.sleep(500)
    }

    private fun musicPlaying(timeoutMs: Long): Boolean {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (am.isMusicActive) return true
            Thread.sleep(200)
        }
        return false
    }

    private fun playAndCheck(iftar: Boolean) {
        RamadanReminders.testCannon(context, iftar)
        assertTrue(
            (if (iftar) "صوت مدفع الإفطار" else "صوت مدفع الفجر") + " ما اشتغلش. السجل: " + FsDiag.get(context, "cannon"),
            musicPlaying(15_000)
        )
        val line = FsDiag.get(context, "cannon")
        println("CANNON-DIAG iftar=$iftar: $line")
        assertNotNull("مفيش أي سطر للمدفع في سجل التطبيق", line)
        context.stopService(Intent(context, CannonPlayerService::class.java))
        Thread.sleep(1000)
    }

    @Test
    fun the_iftar_cannon_plays_its_sound() = playAndCheck(true)

    @Test
    fun the_fajr_cannon_plays_its_sound() = playAndCheck(false)

    /** التهنئة بتيجي بعد مدفع الإفطار بالظبط، مش مع مدفع الفجر */
    @Test
    fun the_greeting_plays_after_the_iftar_cannon() {
        RamadanPrefs.setGreetingOn(context, true)
        RamadanReminders.testCannon(context, true)
        val deadline = System.currentTimeMillis() + 30_000
        var line: String? = null
        while (System.currentTimeMillis() < deadline) {
            line = FsDiag.get(context, "greeting")
            if (line != null) break
            Thread.sleep(400)
        }
        println("GREETING-DIAG: $line")
        assertNotNull("التهنئة ما اشتغلتش بعد المدفع. سجل المدفع: " + FsDiag.get(context, "cannon"), line)
        assertTrue("التهنئة اتسجلت بفشل: $line", line!!.contains("اشتغلت"))
    }

    @Test
    fun the_greeting_does_not_play_with_the_fajr_cannon() {
        RamadanPrefs.setGreetingOn(context, true)
        RamadanReminders.testCannon(context, false)
        Thread.sleep(14_000)
        val line = FsDiag.get(context, "greeting")
        println("FAJR-GREETING-DIAG: $line")
        assertTrue("التهنئة اشتغلت مع مدفع الفجر", line == null)
    }

    @Test
    fun the_greeting_switch_stops_it() {
        RamadanPrefs.setGreetingOn(context, false)
        RamadanReminders.testCannon(context, true)
        Thread.sleep(14_000)
        val line = FsDiag.get(context, "greeting")
        println("GREETING-OFF-DIAG: $line")
        assertTrue("التهنئة اشتغلت وهي متوقفة", line == null || line.contains("متوقفة"))
        RamadanPrefs.setGreetingOn(context, true)
    }

    /** قد إيه قبل المغرب: مجموع مدة المدفع + التهنئة، محسوب من الملفات نفسها */
    @Test
    fun the_iftar_lead_is_the_sum_of_the_two_clips() {
        RamadanPrefs.setGreetingOn(context, true)
        val cannon = RamadanReminders.cannonMs(context)
        val greeting = RamadanReminders.greetingMs(context)
        val lead = RamadanReminders.iftarLeadMs(context)
        println("LEAD-DIAG: cannon=$cannon greeting=$greeting lead=$lead")
        assertTrue("مدة المدفع غريبة: $cannon", cannon in 4_000L..12_000L)
        assertTrue("مدة التهنئة غريبة: $greeting", greeting in 4_000L..12_000L)
        assertEquals("الليد مش مجموع الملفين", cannon + greeting, lead)
        // والتهنئة مقفولة: الليد = المدفع بس
        RamadanPrefs.setGreetingOn(context, false)
        assertEquals("الليد مع التهنئة المقفولة", cannon, RamadanReminders.iftarLeadMs(context))
        RamadanPrefs.setGreetingOn(context, true)
        // المدفع بيتحسب قبل المغرب بالليد ده بالظبط
        val day = 0L
        val maghrib = 18 * 60 + 7
        val fire = RamadanReminders.cannonFireFor(day, maghrib, 5 * 60, true, lead)
        assertEquals("وقت الضرب مش قبل المغرب بالليد", maghrib * 60_000L - lead, fire)
    }

    /** المعاينة الكاملة: مدفع ثم تهنئة ثم أذان المغرب — بالترتيب */
    @Test
    fun the_preview_plays_cannon_then_greeting_then_the_maghrib_adhan() {
        RamadanPrefs.setGreetingOn(context, true)
        FsDiag.clear(context)
        assertTrue("المعاينة ما اشتغلتش", CannonPlayerService.preview(context))
        assertTrue("مفيش صوت", musicPlaying(15_000))
        // المدفع ٦.٣ ثانية + التهنئة ٦.٥ = الأذان يبدأ بعد ~١٣ ثانية
        val deadline = System.currentTimeMillis() + 40_000
        var order = ""
        while (System.currentTimeMillis() < deadline) {
            val cannon = FsDiag.get(context, "cannon") ?: ""
            val greeting = FsDiag.get(context, "greeting") ?: ""
            if (cannon.contains("أذان المغرب") && greeting.contains("اشتغلت")) {
                order = "cannon=$cannon | greeting=$greeting"
                break
            }
            Thread.sleep(500)
        }
        println("PREVIEW-SEQUENCE-DIAG: $order")
        assertTrue("التسلسل ما كملش لآخر خطوة: $order", order.isNotEmpty())
        CannonPlayerService.stop(context)
        Thread.sleep(1500)
    }

    /** زرار المعاينة: بيشغّل نفس صوت المدفع، والزرار التاني بيوقفه */
    @Test
    fun the_preview_button_plays_the_cannon_and_the_stop_button_stops_it() {
        assertTrue("زر المعاينة ما اشتغلش", CannonPlayerService.preview(context))
        assertTrue(
            "صوت المعاينة ما اشتغلش. السجل: " + FsDiag.get(context, "cannon"),
            musicPlaying(15_000)
        )
        val line = FsDiag.get(context, "cannon")
        println("PREVIEW-DIAG: $line")
        assertTrue("المعاينة ما سجّلتش إنها معاينة: $line", line?.contains("معاينة") == true)
        assertTrue("حالة المعاينة ما اتغيّرتش", CannonPlayerService.previewPlaying.value)

        CannonPlayerService.stop(context)
        val deadline = System.currentTimeMillis() + 10_000
        var stopped = false
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        while (System.currentTimeMillis() < deadline) {
            if (am?.isMusicActive != true) { stopped = true; break }
            Thread.sleep(250)
        }
        assertTrue("الصوت ما وقفش بعد زرار الإيقاف", stopped)
        assertTrue("حالة المعاينة لسه شغالة بعد الإيقاف", !CannonPlayerService.previewPlaying.value)
    }

    /** المعاينة ما تلمسش منبهات المدفع ولا إعداداته */
    @Test
    fun the_preview_does_not_touch_the_cannon_alarms_or_settings() {
        RamadanPrefs.setIftarOn(context, true)
        RamadanPrefs.setSuhoorOn(context, true)
        RamadanPrefs.setIftarBefore(context, 15)
        RamadanPrefs.setSuhoorBefore(context, 30)
        RamadanReminders.reschedule(context)
        Thread.sleep(1500)
        val alarmsBefore = FsDiag.get(context, "alarms")
        val before = listOf(
            RamadanPrefs.iftarOn(context), RamadanPrefs.iftarBefore(context),
            RamadanPrefs.suhoorOn(context), RamadanPrefs.suhoorBefore(context)
        )
        CannonPlayerService.preview(context)
        Thread.sleep(4000)
        CannonPlayerService.stop(context)
        Thread.sleep(1000)
        val after = listOf(
            RamadanPrefs.iftarOn(context), RamadanPrefs.iftarBefore(context),
            RamadanPrefs.suhoorOn(context), RamadanPrefs.suhoorBefore(context)
        )
        assertEquals("المعاينة غيّرت إعدادات المدفع", before, after)
        assertEquals("المعاينة غيّرت سجل المنبهات", alarmsBefore, FsDiag.get(context, "alarms"))
    }

    /** المدفع منفصل: تشغيله ما يلغيش تنبيهات الإفطار/السحور اللي المستخدم ظابطها */
    @Test
    fun the_cannon_does_not_change_the_iftar_and_suhoor_settings() {
        RamadanPrefs.setIftarOn(context, true)
        RamadanPrefs.setSuhoorOn(context, true)
        RamadanPrefs.setIftarBefore(context, 15)
        RamadanPrefs.setSuhoorBefore(context, 30)
        val before = listOf(
            RamadanPrefs.iftarOn(context), RamadanPrefs.iftarBefore(context),
            RamadanPrefs.suhoorOn(context), RamadanPrefs.suhoorBefore(context)
        )
        RamadanReminders.testCannon(context, true)
        Thread.sleep(4000)
        val after = listOf(
            RamadanPrefs.iftarOn(context), RamadanPrefs.iftarBefore(context),
            RamadanPrefs.suhoorOn(context), RamadanPrefs.suhoorBefore(context)
        )
        assertEquals("المدفع غيّر إعدادات تنبيهات الإفطار/السحور", before, after)
    }
}
