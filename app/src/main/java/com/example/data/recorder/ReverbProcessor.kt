package com.example.data.recorder

import kotlin.math.abs

/**
 * بيئات صوتية مخصّصة لتلاوة القرآن الكريم:
 * تُحاكي دفء الميكروفون الاستوديوي أو رحابة المسجد أو المسجد الحرام بدون إنترنت.
 */
enum class AcousticPreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val defaultWet: Float,
    val delayScale: Float,
    val feedbackBase: Float,
    val feedbackRange: Float,
    val damp: Float,
    val warmth: Float
) {
    CLEAN("clean", "صافي", "صوت نقي بدون صدى", 0.0f, 1.0f, 0.0f, 0.0f, 0.30f, 0.0f),
    STUDIO("studio", "استوديو", "دفء قريب كميكروفون استوديو", 0.24f, 0.72f, 0.62f, 0.14f, 0.44f, 0.24f),
    MOSQUE("mosque", "مسجد", "رحابة متوازنة للتلاوة", 0.40f, 1.15f, 0.75f, 0.14f, 0.30f, 0.16f),
    HARAM("haram", "الحرم", "صدى واسع مهيب", 0.56f, 1.56f, 0.80f, 0.13f, 0.22f, 0.20f)
}

/**
 * A small, offline room reverb (Schroeder: four damped comb filters then two all-pass stages)
 * with optional studio vocal warmth for Quran recitation.
 * [wet] 0 = the recording exactly as recorded, 1 = heavy echo. It only changes the saved copy;
 * the raw recording is kept untouched next to it.
 */
object ReverbProcessor {

    fun process(input: ShortArray, wet: Float): ShortArray =
        processPreset(input, wet, AcousticPreset.MOSQUE)

    fun processPreset(input: ShortArray, wet: Float, preset: AcousticPreset): ShortArray {
        if (input.isEmpty()) return input
        val w = wet.coerceIn(0f, 1f)
        if (preset == AcousticPreset.CLEAN || (w <= 0.01f && preset.warmth <= 0.01f)) {
            return input.copyOf()
        }

        val n = input.size
        val baseCombs = intArrayOf(1116, 1188, 1277, 1356)
        val combDelays = IntArray(baseCombs.size) { (baseCombs[it] * preset.delayScale).toInt().coerceAtLeast(256) }
        val combs = Array(combDelays.size) { ShortArray(combDelays[it]) }
        val combPos = IntArray(combDelays.size)
        val combStore = FloatArray(combDelays.size)
        val feedback = (preset.feedbackBase + preset.feedbackRange * w).coerceIn(0.2f, 0.92f)
        val damp = preset.damp.coerceIn(0.1f, 0.75f)
        val wetSignal = FloatArray(n)

        // Subtle warm vocal shelf (gentle 1-pole low-pass blended into dry path)
        val warmth = preset.warmth.coerceIn(0f, 0.35f)
        var lpState = 0f
        val warmDry = if (warmth > 0f) FloatArray(n) else null

        for (i in 0 until n) {
            val x = input[i] / 32768f
            val drySample = if (warmDry != null) {
                lpState += (x - lpState) * 0.22f
                val shaped = x * (1f - warmth * 0.35f) + lpState * (warmth * 0.55f)
                warmDry[i] = shaped
                shaped
            } else x

            if (w > 0.01f) {
                var acc = 0f
                for (c in combDelays.indices) {
                    val buf = combs[c]
                    val p = combPos[c]
                    val y = buf[p] / 32768f
                    combStore[c] = y * (1f - damp) + combStore[c] * damp
                    val next = drySample + combStore[c] * feedback
                    buf[p] = (next.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                    combPos[c] = if (p + 1 >= buf.size) 0 else p + 1
                    acc += y
                }
                wetSignal[i] = acc / combDelays.size
            }
        }

        if (w > 0.01f) {
            val allPassDelays = intArrayOf(
                (556 * preset.delayScale).toInt().coerceAtLeast(128),
                (441 * preset.delayScale).toInt().coerceAtLeast(96)
            )
            for (d in allPassDelays) {
                val buf = ShortArray(d)
                var p = 0
                val g = 0.5f
                for (i in 0 until n) {
                    val x = wetSignal[i]
                    val delayed = buf[p] / 32768f
                    val y = delayed - g * x
                    buf[p] = ((x + g * y).coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                    p = if (p + 1 >= d) 0 else p + 1
                    wetSignal[i] = y
                }
            }
        }

        val out = ShortArray(n)
        var peak = 0
        val dryGain = 1f - w * 0.45f
        val wetGain = w * if (preset == AcousticPreset.HARAM) 1.85f else 1.55f
        for (i in 0 until n) {
            val dry = warmDry?.get(i) ?: (input[i] / 32768f)
            val v = dry * dryGain + wetSignal[i] * wetGain
            val s = (v.coerceIn(-1f, 1f) * 32767f).toInt()
            out[i] = s.toShort()
            val a = abs(s)
            if (a > peak) peak = a
        }
        if (peak > 32000) {
            val g = 32000f / peak.toFloat()
            for (i in 0 until n) out[i] = (out[i] * g).toInt().toShort()
        }
        return out
    }
}
