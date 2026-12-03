package com.example.data.recorder

import kotlin.math.abs

/**
 * A small, offline room reverb (Schroeder: four damped comb filters then two all-pass stages).
 * [wet] 0 = the recording exactly as recorded, 1 = heavy echo. It only changes the saved copy;
 * the raw recording is kept untouched next to it.
 */
object ReverbProcessor {

    fun process(input: ShortArray, wet: Float): ShortArray {
        if (input.isEmpty()) return input
        val w = wet.coerceIn(0f, 1f)
        if (w <= 0.01f) return input.copyOf()

        val n = input.size
        val combDelays = intArrayOf(1116, 1188, 1277, 1356)
        val combs = Array(combDelays.size) { ShortArray(combDelays[it]) }
        val combPos = IntArray(combDelays.size)
        val combStore = FloatArray(combDelays.size)
        val feedback = 0.72f + 0.16f * w
        val damp = 0.30f
        val wetSignal = FloatArray(n)

        for (i in 0 until n) {
            val x = input[i] / 32768f
            var acc = 0f
            for (c in combDelays.indices) {
                val buf = combs[c]
                val p = combPos[c]
                val y = buf[p] / 32768f
                combStore[c] = y * (1f - damp) + combStore[c] * damp
                val next = x + combStore[c] * feedback
                buf[p] = (next.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                combPos[c] = if (p + 1 >= buf.size) 0 else p + 1
                acc += y
            }
            wetSignal[i] = acc / combDelays.size
        }

        val allPassDelays = intArrayOf(556, 441)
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

        val out = ShortArray(n)
        var peak = 0
        val dryGain = 1f - w * 0.55f
        val wetGain = w * 1.7f
        for (i in 0 until n) {
            val dry = input[i] / 32768f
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
