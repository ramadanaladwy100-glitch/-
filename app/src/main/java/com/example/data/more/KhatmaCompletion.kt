package com.example.data.more

import android.content.Context
import com.example.data.audio.RewardSound
import com.example.data.notifications.FsDiag

/**
 * نهاية الختمة: لما آخر يوم في الختمة يتعلّم «خلصت»، بنقول «بارك الله فيك»
 * بنفس الكليب اللي بيشتغل بعد كل ١٠٠ تسبيحة/صلاة على النبي.
 */
object KhatmaCompletion {

    /** الجزء = ٢٠ صفحة من المصحف (٦٠٤ صفحة = ٣٠ جزء) */
    const val JUZ_PAGES = 20
    const val TOTAL_PAGES = 604

    /** رقم الجزء اللي بتقع فيه الصفحة دي (١..٣٠) */
    fun juzOf(page: Int): Int = ((page.coerceIn(1, TOTAL_PAGES) - 1) / JUZ_PAGES + 1).coerceIn(1, 30)

    /**
     * النداء بيحصل لما يوم من الختمة يتعلّم خلص.
     * - اليوم اللي بتخلص فيه الختمة كلها: صوت واحد بس، بتاع الختمة.
     * - غيره: صوت واحد لو ورد اليوم عدّى حد جزء جديد، ومايتكررش لنفس الجزء.
     * بيرجّع true لو اشتغل صوت في النداء ده.
     */
    fun onDayCompleted(c: Context, khatmaId: Long, lastPage: Int, doneDays: Int, targetDays: Int): Boolean {
        val finished = targetDays > 0 && doneDays >= targetDays
        if (finished) {
            MoreStore.setKhatmaJuzAnnounced(c, khatmaId, 30)
            return try {
                RewardSound.play(c)
                FsDiag.record(c, "khatma", "الختمة خلصت ($doneDays/$targetDays) — بارك الله فيك")
                true
            } catch (t: Throwable) {
                FsDiag.record(c, "khatma", "فشل صوت الختمة: ${t.javaClass.simpleName}")
                false
            }
        }
        val juz = juzOf(lastPage)
        val announced = MoreStore.khatmaJuzAnnounced(c, khatmaId)
        if (juz <= announced) return false
        MoreStore.setKhatmaJuzAnnounced(c, khatmaId, juz)
        return try {
            RewardSound.play(c)
            FsDiag.record(c, "khatma", "خلص جزء $juz (صفحة $lastPage) — بارك الله فيك")
            true
        } catch (t: Throwable) {
            FsDiag.record(c, "khatma", "فشل صوت الجزء: ${t.javaClass.simpleName}")
            false
        }
    }
}
