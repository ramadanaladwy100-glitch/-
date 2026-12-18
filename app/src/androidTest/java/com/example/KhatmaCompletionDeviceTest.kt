package com.example

import android.app.Application
import android.content.Context
import android.media.AudioManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.local.KhatmaEntity
import com.example.data.more.KhatmaCompletion
import com.example.data.more.MoreStore
import com.example.data.notifications.FsDiag
import com.example.ui.viewmodel.TarteeliViewModel
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * ختمة قصيرة (يومين) بتتخلّص من نفس دالة التطبيق، ولازم يقول «بارك الله فيك» في آخر يوم بس.
 */
@RunWith(AndroidJUnit4::class)
class KhatmaCompletionDeviceTest {

    private val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val app: Application get() = context.applicationContext as Application

    private fun musicPlaying(timeoutMs: Long): Boolean {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (am.isMusicActive) return true
            Thread.sleep(150)
        }
        return false
    }

    @Test
    fun finishing_the_last_day_of_a_short_khatma_says_barak_allahu_feek() {
        val khatma = KhatmaEntity(id = 999_001L, title = "ختمة اختبار", totalPages = 604, targetDays = 2)
        MoreStore.clearKhatmaDays(context, khatma.id)
        FsDiag.clear(context)
        val vm = TarteeliViewModel(app)

        // اليوم الأول (نص المصحف): ما ينفعش يقول «الختمة خلصت» — ممكن يقول صوت جزء لو عدّى حد جزء
        vm.completeKhatmaDay(khatma, 0)
        Thread.sleep(2000)
        val early = FsDiag.get(context, "khatma") ?: ""
        assertTrue("صوت الختمة اشتغل قبل آخر يوم: $early", !early.contains("الختمة خلصت"))

        // اليوم الأخير: لازم يقول «بارك الله فيك»
        vm.completeKhatmaDay(khatma, 1)
        val played = musicPlaying(12_000)
        val line = FsDiag.get(context, "khatma")
        println("KHATMA-DIAG: $line played=$played")
        assertNotNull("مفيش أي أثر لصوت الختمة", line)
        assertTrue("الختمة سجّلت فشل: $line", line!!.contains("بارك الله فيك"))
        assertTrue("الكليب مسجّل إنه اشتغل بس النظام مش شايف صوت", played)

        MoreStore.clearKhatmaDays(context, khatma.id)
    }

    /** يوم عدّى حد جزء: صوت مرة واحدة، ومايتكررش لنفس الجزء */
    @Test
    fun a_day_that_crosses_a_juz_boundary_plays_once_and_never_twice() {
        val id = 999_002L
        MoreStore.clearKhatmaDays(context, id)
        FsDiag.clear(context)
        // صفحة 20 = نهاية الجزء الأول
        val first = KhatmaCompletion.onDayCompleted(context, id, 20, 1, 30)
        assertTrue("مفيش صوت عند إتمام الجزء الأول", first)
        val line = FsDiag.get(context, "khatma")
        println("JUZ-DIAG: $line")
        assertNotNull("مفيش سطر للجزء في السجل", line)
        assertTrue("السطر مش بيقول جزء: $line", line!!.contains("جزء"))

        // نفس اليوم تاني: ممنوع يتكرر
        val again = KhatmaCompletion.onDayCompleted(context, id, 20, 1, 30)
        assertTrue("الجزء اشتغل مرتين", !again)

        // يوم تاني لسه جوه نفس الجزء (صفحة ١٨ = الجزء الأول): ممنوع
        val sameJuz = KhatmaCompletion.onDayCompleted(context, id, 18, 2, 30)
        assertTrue("صوت في نص الجزء", !sameJuz)

        // عدّى الجزء التاني: صوت تاني مرة واحدة
        val next = KhatmaCompletion.onDayCompleted(context, id, 40, 3, 30)
        assertTrue("مفيش صوت عند الجزء التاني", next)
    }

    /** يوم الختمة الكاملة: صوت واحد للختمة، ومش صوت جزء كمان */
    @Test
    fun the_finishing_day_plays_only_the_khatma_sound() {
        val id = 999_003L
        MoreStore.clearKhatmaDays(context, id)
        MoreStore.setKhatmaJuzAnnounced(context, id, 0)
        FsDiag.clear(context)
        val played = KhatmaCompletion.onDayCompleted(context, id, 600, 30, 30)
        assertTrue("مفيش صوت في يوم الختمة", played)
        val line = FsDiag.get(context, "khatma") ?: ""
        println("KHATMA-END-DIAG: $line")
        assertTrue("السطر مش بيقول إن الختمة خلصت: $line", line.contains("الختمة خلصت"))
        assertTrue("اتقال صوت جزء في يوم الختمة: $line", !line.contains("خلص جزء"))
        assertTrue(
            "الجزء ما اتقفلش بعد الختمة",
            MoreStore.khatmaJuzAnnounced(context, id) == 30
        )
    }
}
