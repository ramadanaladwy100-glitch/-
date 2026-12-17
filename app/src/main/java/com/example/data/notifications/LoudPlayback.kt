package com.example.data.notifications

import android.content.Context
import android.media.AudioManager
import android.os.Handler
import android.os.Looper

/**
 * يرفع صوت الميديا لأقصى درجة النظام وقت تشغيل الأذان/الإقامة/الصلاة على النبي بس،
 * وبيرجّعه زي ما كان أول ما الصوت يخلص أو يتوقف أو يحصل خطأ.
 *
 * قواعد الأمان:
 * - بنرفع ستريم الميديا فقط (اللي بيشغّل الصوت ده)، مش الرنين ولا الإشعارات.
 * - عدّاد: لو أكتر من صوت شغال في نفس الوقت، الرجوع بيحصل لما آخر واحد يخلص.
 * - لو المستخدم غيّر الصوت بنفسه أثناء التشغيل، مش بنرجّعه غصب عنه.
 * - مؤقّت أمان: لو حصل أي طريق مسدود والرجوع ما حصلش، بنرجّع الصوت بعد ١٥ دقيقة.
 */
internal object LoudPlayback {

    private const val WATCHDOG_MS = 15L * 60L * 1000L

    private val lock = Any()
    private var active = 0
    private var savedVolume = -1
    private var raisedTo = -1

    private val handler = Handler(Looper.getMainLooper())
    private val watchdog = Runnable { forceReleaseAll() }

    private const val PREFS = "tarteeli_loud_playback"
    private const val KEY_SAVED = "saved_volume"
    private const val KEY_RAISED = "raised_to"

    private fun audio(c: Context) = c.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /**
     * لو العملية اتقتلت والصوت كان مرفوع، الرجوع اللي في الذاكرة بيضيع.
     * بنحفظ القيم على القرص فأول ما التطبيق يقوم تاني بيرجّع الصوت زي ما كان.
     */
    fun restoreIfStuck(c: Context) {
        val p = prefs(c)
        val previous = p.getInt(KEY_SAVED, -1)
        val raised = p.getInt(KEY_RAISED, -1)
        if (previous < 0 || raised < 0) return
        val am = audio(c) ?: return
        try {
            if (am.getStreamVolume(AudioManager.STREAM_MUSIC) == raised) {
                am.setStreamVolume(AudioManager.STREAM_MUSIC, previous, 0)
            }
        } catch (_: Throwable) {
        }
        p.edit().remove(KEY_SAVED).remove(KEY_RAISED).apply()
    }

    /** يبدأ التشغيل بأعلى صوت. بيتنادى قبل ما الصوت يبدأ فعلاً. */
    fun acquire(c: Context) {
        synchronized(lock) {
            val am = audio(c) ?: return
            if (active == 0) {
                try {
                    val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                    val current = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                    if (current < max) {
                        savedVolume = current
                        am.setStreamVolume(AudioManager.STREAM_MUSIC, max, 0)
                        raisedTo = max
                        prefs(c).edit().putInt(KEY_SAVED, current).putInt(KEY_RAISED, max).apply()
                        handler.removeCallbacks(watchdog)
                        handler.postDelayed(watchdog, WATCHDOG_MS)
                    } else {
                        // أصلاً على الآخر: مفيش حاجة نرجّعها
                        savedVolume = -1
                        raisedTo = -1
                    }
                } catch (_: Throwable) {
                    savedVolume = -1
                    raisedTo = -1
                }
            }
            active++
        }
    }

    /** خلص الصوت أو اتوقف أو حصل خطأ: نرجّع الصوت زي ما كان. */
    fun release(c: Context) {
        synchronized(lock) {
            if (active == 0) return
            active--
            if (active == 0) restore(c)
        }
    }

    private fun restore(c: Context) {
        val am = audio(c) ?: return
        handler.removeCallbacks(watchdog)
        val previous = savedVolume
        val raised = raisedTo
        savedVolume = -1
        raisedTo = -1
        prefs(c).edit().remove(KEY_SAVED).remove(KEY_RAISED).apply()
        if (previous < 0 || raised < 0) return
        try {
            // لو المستخدم ظبّط الصوت بنفسه أثناء التشغيل، سيب اختياره
            if (am.getStreamVolume(AudioManager.STREAM_MUSIC) == raised) {
                am.setStreamVolume(AudioManager.STREAM_MUSIC, previous, 0)
            }
        } catch (_: Throwable) {
        }
    }

    /** للطوارئ: يرجّع الصوت ويفضي العدّاد */
    fun forceReleaseAll(c: Context) {
        synchronized(lock) {
            active = 0
            restore(c)
        }
    }

    private fun forceReleaseAll() {
        synchronized(lock) {
            active = 0
            savedVolume = -1
            raisedTo = -1
        }
    }
}
