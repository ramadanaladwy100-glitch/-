package com.example.data.more

import android.content.Context
import com.example.data.audio.RewardSound
import com.example.data.notifications.FsDiag

/**
 * نهاية الختمة: لما آخر يوم في الختمة يتعلّم «خلصت»، بنقول «بارك الله فيك»
 * بنفس الكليب اللي بيشتغل بعد كل ١٠٠ تسبيحة/صلاة على النبي.
 */
object KhatmaCompletion {

    /** بيرجّع true لو الختمة خلصت في النداء ده */
    fun onDayCompleted(c: Context, doneDays: Int, targetDays: Int): Boolean {
        if (targetDays <= 0 || doneDays < targetDays) return false
        return try {
            RewardSound.play(c)
            FsDiag.record(c, "khatma", "الختمة خلصت ($doneDays/$targetDays) — بارك الله فيك")
            true
        } catch (t: Throwable) {
            FsDiag.record(c, "khatma", "فشل صوت الختمة: ${t.javaClass.simpleName}")
            false
        }
    }
}
