package com.example.data.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import com.example.R

/**
 * صوت المكافأة «بارك الله فيك» — بيتشغّل كل ما عدّاد السبحة أو الصلاة على النبي يوصل ١٠٠.
 * على ستريم الميديا بمستوى كامل، زي باقي أصوات التطبيق (مش ستريم المنبه).
 */
object RewardSound {
    private var player: MediaPlayer? = null

    fun play(context: Context) {
        try {
            player?.release()
            val p = MediaPlayer.create(context.applicationContext, R.raw.reward_barakallah) ?: return
            p.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            p.setVolume(1f, 1f)
            p.setOnCompletionListener { it.release() }
            p.start()
            player = p
        } catch (_: Exception) {
            // لو الصوت مش متاح لأي سبب، مفيش حاجة تتعطّل
        }
    }

    fun release() {
        try {
            player?.release()
        } catch (_: Exception) {
        }
        player = null
    }
}
