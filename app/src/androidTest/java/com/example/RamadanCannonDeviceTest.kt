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
