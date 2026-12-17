package com.example.data.notifications

import android.content.Context
import android.media.MediaPlayer
import android.media.audiofx.LoudnessEnhancer

/**
 * أعلى صوت ممكن من غير ما نلمس صوت الموبايل نفسه.
 *
 * الطريقة: مضخّم صوت (LoudnessEnhancer) على جلسة المشغّل نفسه بس. بيقوّي صوت الأذان/الإقامة/
 * الصلاة على النبي لوحدهم، وبيتقفل لوحده أول ما المشغّل يتقفل. مش بنغيّر ستريم الميديا ولا
 * الرنين ولا المنبه، فمفيش خطر إن صوت الموبايل يفضل مرفوع لو التطبيق اتقفل أو الموبايل عمل
 * force-stop.
 *
 * الحد: النظام مش بيسمح لتطبيق إنه يعلّى فوق مستوى الصوت اللي المستخدم ظبّطه؛ المضخّم بيزوّد
 * الجين اللي التطبيق بيطلّعه، فالنتيجة أعلى بكتير من غير المضخّم، لكن لو صوت الميديا على الآخر
 * واطي جدًا مش هيبقى زي الموبايل على أعلى صوت.
 */
internal object LoudPlayback {

    /** أقصى تقوية بالديسيبل. +١٠ ديسيبل حوالي ٣ أضعاف الجين، وده أعلى من إنه يتشوّه. */
    private const val MAX_GAIN_DB = 10f

    private var enhancer: LoudnessEnhancer? = null

    /** يتنادى بعد ما المشغّل يتجهّز، قبل التشغيل. */
    fun attach(context: Context, player: MediaPlayer, gainDb: Float = MAX_GAIN_DB): Boolean {
        detach()
        return try {
            val e = LoudnessEnhancer(player.audioSessionId)
            e.setTargetGain((gainDb.coerceIn(0f, MAX_GAIN_DB) * 100).toInt())
            e.enabled = true
            enhancer = e
            FsDiag.record(context, "loud", "مضخّم الصوت اتشغّل +${gainDb.toInt()}dB")
            true
        } catch (_: Throwable) {
            // بعض الأجهزة مش بتدعم المؤثر؛ الصوت يشتغل عادي من غير تقوية
            enhancer = null
            false
        }
    }

    fun detach() {
        val e = enhancer ?: return
        enhancer = null
        try {
            e.enabled = false
            e.release()
        } catch (_: Throwable) {
        }
    }
}
