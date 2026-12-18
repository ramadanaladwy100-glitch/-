package com.example

import android.app.Application
import android.content.Context
import android.media.AudioManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.local.KhatmaEntity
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

        // اليوم الأول: ما ينفعش يتكلم
        vm.completeKhatmaDay(khatma, 0)
        Thread.sleep(2000)
        assertNull("صوت المكافأة اشتغل قبل آخر يوم", FsDiag.get(context, "khatma"))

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
}
