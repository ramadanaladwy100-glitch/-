package com.example.ui.components

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * أصوات السبحة: نغمة قصيرة متولّدة في التطبيق وبتتشغّل بمستوى عالي (اتعملت لها تطبيع
 * لأقصى سعة تقريبًا) بدل نغمات النظام اللي كانت واطية على سماعة الموبايل.
 * ٠ = نقرة، ١ = جرس، ٢ = وتري. كلها قصيرة (أقل من ٢٥٠ مللي) عشان الدوس السريع
 * ما يبقاش صوت متواصل.
 */
internal object TasbeehSound {

    private const val SR = 44100
    private const val PEAK = 0.97

    private val cache = HashMap<Int, ShortArray>()
    private var track: AudioTrack? = null
    private var trackStyle = -1

    /** بيتشغّل لو الصوت مفعّل والموبايل مش على صامت/اهتزاز. */
    fun play(context: android.content.Context, style: Int) {
        try {
            val am = context.getSystemService(android.content.Context.AUDIO_SERVICE) as? AudioManager
            if (am != null && am.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        } catch (_: Exception) {}
        try {
            val data = clip(style)
            var t = track
            if (t == null || trackStyle != style) {
                t?.release()
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val fmt = AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SR)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
                val nt = AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(fmt)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(data.size * 2)
                    .build()
                nt.write(data, 0, data.size)
                track = nt
                trackStyle = style
                t = nt
            }
            try {
                t.stop()
            } catch (_: Exception) {}
            t.reloadStaticData()
            t.play()
        } catch (_: Exception) {}
    }

    fun release() {
        try {
            track?.release()
        } catch (_: Exception) {}
        track = null
        trackStyle = -1
    }

    private fun clip(style: Int): ShortArray = cache.getOrPut(style) {
        when (style) {
            1 -> tone(
                seconds = 0.17,
                decay = 0.085,
                partials = listOf(1046.5 to 1.0, 1568.0 to 0.5, 2093.0 to 0.3, 2637.0 to 0.18)
            )
            2 -> tone(
                seconds = 0.22,
                decay = 0.115,
                partials = listOf(392.0 to 1.0, 784.0 to 0.42, 1176.0 to 0.22, 1568.0 to 0.12)
            )
            else -> tone(
                seconds = 0.06,
                decay = 0.013,
                partials = listOf(1180.0 to 1.0, 2360.0 to 0.35, 3540.0 to 0.15)
            )
        }
    }

    private fun tone(seconds: Double, decay: Double, partials: List<Pair<Double, Double>>): ShortArray {
        val n = (SR * seconds).toInt()
        val raw = DoubleArray(n)
        var peak = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / SR
            var v = 0.0
            for ((freq, amp) in partials) v += amp * sin(2 * PI * freq * t)
            // هجوم سريع جدًا (٢ مللي) عشان النقرة تبان حادة وبعدها سقوط أسّي
            val attack = if (t < 0.002) t / 0.002 else 1.0
            raw[i] = v * attack * exp(-t / decay)
            if (kotlin.math.abs(raw[i]) > peak) peak = kotlin.math.abs(raw[i])
        }
        val scale = if (peak > 0.0) PEAK / peak else 0.0
        return ShortArray(n) { i ->
            (raw[i] * scale * Short.MAX_VALUE).toInt().coerceIn(-32768, 32767).toShort()
        }
    }
}
