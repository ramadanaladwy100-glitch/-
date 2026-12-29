package com.example.data.notifications

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build

/**
 * تركيز الصوت على ستريم الميديا.
 *
 * الأذان والتذكيرات كانت بتشتغل بـ USAGE_ALARM، يعني صوتها بيتحكم فيه سلايدر المنبه
 * (وغالبًا واطي أو في وضع الصامت بيتكتم)، مش سلايدر الميديا اللي المستخدم بيعلّيه.
 * هنا بنطلب تركيز مؤقت على الميديا فالصوت يطلع من السماعة بأعلى مستوى، وبنرجّع
 * التركيز بعد ما يخلص.
 */
internal object MediaFocus {

    private var request: AudioFocusRequest? = null

    fun acquire(
        context: Context,
        contentType: Int = AudioAttributes.CONTENT_TYPE_MUSIC,
        useAlarmStream: Boolean = true,
        duckOnly: Boolean = false
    ): Boolean {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        val usage = if (useAlarmStream) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA
        val stream = if (useAlarmStream) AudioManager.STREAM_ALARM else AudioManager.STREAM_MUSIC
        val gain = if (duckOnly) {
            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
        } else {
            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
        }
        return try {
            if (Build.VERSION.SDK_INT >= 26) {
                val attrs = AudioAttributes.Builder()
                    .setUsage(usage)
                    .setContentType(contentType)
                    .build()
                val r = AudioFocusRequest.Builder(gain)
                    .setAudioAttributes(attrs)
                    .setWillPauseWhenDucked(false)
                    .setOnAudioFocusChangeListener { }
                    .build()
                request = r
                am.requestAudioFocus(r) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(null, stream, gain) ==
                    AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            }
        } catch (_: Exception) {
            false
        }
    }

    fun abandon(context: Context) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                request?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(null)
            }
        } catch (_: Exception) {
        }
        request = null
    }
}
