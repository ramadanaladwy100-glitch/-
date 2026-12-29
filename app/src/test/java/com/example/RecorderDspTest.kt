package com.example

import com.example.data.recorder.QuranAudioDspEngine
import com.example.data.recorder.QuranAudioSettings
import com.example.data.recorder.RecitationPreset
import com.example.data.recorder.ReverbProcessor
import com.example.data.recorder.WavTools
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class RecorderDspTest {

    @Test
    fun dry_keeps_the_recording_as_it_is() {
        val input = ShortArray(4410) { (it % 100).toShort() }
        val out = ReverbProcessor.process(input, 0f)
        assertEquals(input.size, out.size)
        assertEquals(input[10].toInt(), out[10].toInt())
    }

    @Test
    fun reverb_keeps_length_and_stays_inside_the_sample_range() {
        val input = ShortArray(44100) { (sin(it / 20.0) * 20000).toInt().toShort() }
        val out = ReverbProcessor.process(input, 0.8f)
        assertEquals(input.size, out.size)
        assertTrue(out.all { it >= -32768 && it <= 32767 })
        assertTrue(out.any { it.toInt() != 0 })
        val tailEnergy = out.copyOfRange(out.size - 2000, out.size).sumOf { abs(it.toInt()) }
        assertTrue(tailEnergy > 0)
    }

    @Test
    fun wav_round_trip_keeps_samples_and_48khz_sample_rate() {
        val f = File.createTempFile("rec48", ".wav")
        try {
            val samples = ShortArray(2400) { (sin(it * 2.0 * PI * 220.0 / 48000.0) * 14000).toInt().toShort() }
            WavTools.writeWav(f, samples, sampleRate = 48000)
            val info = WavTools.parseInfo(f)
            assertEquals(48000, info?.sampleRate)
            assertEquals(1, info?.channels)
            assertEquals(50L, WavTools.durationMs(f))
            val back = WavTools.readPcm(f)
            assertEquals(samples.size, back.size)
            assertEquals(samples[500].toInt(), back[500].toInt())
        } finally {
            f.delete()
        }
    }

    @Test
    fun natural_raw_preset_is_exact_bypass() {
        val clip = synthesizeRecitation(sampleRate = 44100, seconds = 2f, noiseAmp = 0.01f, voiceAmp = 0.35f)
        val rawSettings = RecitationPreset.NATURAL_RAW.toDefaultSettings()
        val result = QuranAudioDspEngine.processWithReport(clip, 44100, rawSettings)
        assertEquals(clip.size, result.samples.size)
        assertEquals(0, result.tailFramesAdded)
        for (i in clip.indices step 73) {
            assertEquals(clip[i].toInt(), result.samples[i].toInt())
        }
    }

    @Test
    fun denoise_reduces_room_noise_without_destroying_soft_start_or_consonants() {
        val sr = 44100
        // Recitation with stationary hiss/hum noise + quiet pauses + voiced harmonic + sibilants
        val noisy = synthesizeRecitation(sampleRate = sr, seconds = 3.0f, noiseAmp = 0.032f, voiceAmp = 0.38f)

        val denoiseOnly = QuranAudioSettings(
            preset = RecitationPreset.PURE_QURAN,
            enhanceEnabled = true,
            denoiseEnabled = true,
            denoiseStrength = 0.65f,
            clarity = 0f,
            warmth = 0f,
            reverbEnabled = false,
            reverbAmount = 0f,
            effectsMix = 1f,
            compressorEnabled = false,
            limiterEnabled = true,
            autoLevelEnabled = false
        )
        val res = QuranAudioDspEngine.processWithReport(noisy, sr, denoiseOnly, appendReverbTail = false)

        // Quiet pause region (0.05s..0.35s) must have measurably lower RMS after denoising
        val pauseStart = (sr * 0.05f).toInt()
        val pauseEnd = (sr * 0.35f).toInt()
        val inPauseRms = rmsOf(noisy, pauseStart, pauseEnd)
        val outPauseRms = rmsOf(res.samples, pauseStart, pauseEnd)
        assertTrue(
            "Expected denoise to reduce quiet room noise (in=$inPauseRms, out=$outPauseRms)",
            outPauseRms < inPauseRms * 0.72f
        )

        // Active voiced + sibilant region (1.0s..1.4s) must remain strongly preserved
        val voiceStart = (sr * 1.0f).toInt()
        val voiceEnd = (sr * 1.4f).toInt()
        val inVoiceRms = rmsOf(noisy, voiceStart, voiceEnd)
        val outVoiceRms = rmsOf(res.samples, voiceStart, voiceEnd)
        assertTrue(
            "Expected active recitation voice to remain preserved (in=$inVoiceRms, out=$outVoiceRms)",
            outVoiceRms > inVoiceRms * 0.78f
        )

        // High-frequency consonant sibilant burst (2.15s..2.30s) must NOT be deleted
        val sibStart = (sr * 2.15f).toInt()
        val sibEnd = (sr * 2.30f).toInt()
        val inSibRms = rmsOf(noisy, sibStart, sibEnd)
        val outSibRms = rmsOf(res.samples, sibStart, sibEnd)
        assertTrue(
            "Expected Arabic sibilant/fricative articulation to be preserved (in=$inSibRms, out=$outSibRms)",
            outSibRms > inSibRms * 0.65f
        )

        // Soft ayah onset (0.52s..0.60s) must not be gated to silence
        val onsetRms = rmsOf(res.samples, (sr * 0.52f).toInt(), (sr * 0.60f).toInt())
        assertTrue("Expected ayah start not to be clipped/gated (rms=$onsetRms)", onsetRms > 0.03f)
    }

    @Test
    fun pitch_remains_unchanged_after_full_studio_mastering() {
        val sr = 44100
        val f0 = 146.83 // D3 natural male recitation fundamental
        val n = sr * 2
        val pureTone = ShortArray(n) { i ->
            val t = i.toDouble() / sr
            val env = if (i < sr / 10) i / (sr / 10.0) else if (i > n - sr / 10) (n - i) / (sr / 10.0) else 1.0
            val sig = 0.35 * sin(2.0 * PI * f0 * t) + 0.14 * sin(2.0 * PI * f0 * 2 * t)
            (sig * env * 32767.0).toInt().toShort()
        }
        val mastered = QuranAudioDspEngine.process(
            pureTone,
            sr,
            RecitationPreset.PRO_STUDIO.toDefaultSettings(),
            appendReverbTail = false
        )
        val inPitch = estimatePitchByZeroCrossings(pureTone, sr, sr / 2, sr + sr / 2)
        val outPitch = estimatePitchByZeroCrossings(mastered, sr, sr / 2, sr + sr / 2)
        assertTrue(
            "Pitch should remain identical (in=$inPitch Hz, out=$outPitch Hz)",
            abs(outPitch - inPitch) < 3.5
        )
    }

    @Test
    fun mosque_reverb_creates_natural_decaying_tail_without_clipping() {
        val sr = 44100
        val clip = synthesizeRecitation(sampleRate = sr, seconds = 2.0f, noiseAmp = 0.002f, voiceAmp = 0.45f)
        val mosque = RecitationPreset.WIDE_MOSQUE.toDefaultSettings()
        val pure = RecitationPreset.PURE_QURAN.toDefaultSettings()

        val resMosque = QuranAudioDspEngine.processWithReport(clip, sr, mosque, appendReverbTail = true)
        val resPure = QuranAudioDspEngine.processWithReport(clip, sr, pure, appendReverbTail = true)

        assertTrue("Expected mosque preset to append trailing decay tail", resMosque.tailFramesAdded > sr / 2)
        assertEquals(0, resMosque.outputStats.clippingSamples)

        val earlyTail = rmsOf(resMosque.samples, clip.size + 1000, clip.size + sr / 4)
        val lateTail = rmsOf(resMosque.samples, resMosque.samples.size - sr / 4, resMosque.samples.size - 1)
        assertTrue("Mosque reverb tail should ring naturally (early=$earlyTail)", earlyTail > 0.001f)
        assertTrue("Mosque reverb tail should decay smoothly (early=$earlyTail, late=$lateTail)", lateTail < earlyTail)

        val mosqueTailEnergy = rmsOf(resMosque.samples, clip.size, (clip.size + sr / 2).coerceAtMost(resMosque.samples.size))
        val pureTailEnergy = rmsOf(resPure.samples, clip.size, (clip.size + sr / 2).coerceAtMost(resPure.samples.size))
        assertTrue(
            "Wide mosque tail should be richer than pure quran tail (mosque=$mosqueTailEnergy, pure=$pureTailEnergy)",
            mosqueTailEnergy > pureTailEnergy
        )
    }

    @Test
    fun eq_clarity_lifts_presence_band_energy() {
        val sr = 44100
        val n = sr
        val midFreqTone = ShortArray(n) { i ->
            (sin(2.0 * PI * 3100.0 * i / sr) * 0.20 * 32767.0).toInt().toShort()
        }
        val flat = QuranAudioSettings(
            enhanceEnabled = true, denoiseEnabled = false, clarity = 0f, warmth = 0f,
            reverbEnabled = false, compressorEnabled = false, limiterEnabled = true, autoLevelEnabled = false
        )
        val bright = flat.copy(clarity = 0.85f)
        val flatOut = QuranAudioDspEngine.process(midFreqTone, sr, flat, appendReverbTail = false)
        val brightOut = QuranAudioDspEngine.process(midFreqTone, sr, bright, appendReverbTail = false)
        assertTrue(
            "Clarity EQ should boost 3.1 kHz vocal articulation band",
            rmsOf(brightOut, sr / 4, 3 * sr / 4) > rmsOf(flatOut, sr / 4, 3 * sr / 4) * 1.15f
        )
    }

    @Test
    fun compressor_and_auto_level_lift_quiet_recitation_and_limiter_stops_clipping() {
        val sr = 44100
        val quiet = synthesizeRecitation(sampleRate = sr, seconds = 2.0f, noiseAmp = 0.001f, voiceAmp = 0.06f)
        val resQuiet = QuranAudioDspEngine.processWithReport(quiet, sr, RecitationPreset.PURE_QURAN.toDefaultSettings())
        assertTrue(
            "Auto-level + compressor should raise quiet recitation (in=${resQuiet.inputStats.rmsDb}, out=${resQuiet.outputStats.rmsDb})",
            resQuiet.outputStats.rmsDb > resQuiet.inputStats.rmsDb + 3.0f
        )

        // Extreme overloaded signal (peaks at full scale)
        val hot = ShortArray(sr) { i ->
            val v = sin(2.0 * PI * 220.0 * i / sr) * 32760.0
            v.toInt().toShort()
        }
        val resHot = QuranAudioDspEngine.processWithReport(hot, sr, RecitationPreset.PRO_STUDIO.toDefaultSettings())
        assertEquals("Limiter must prevent all digital clipping", 0, resHot.outputStats.clippingSamples)
        assertTrue(
            "Peak must stay below -0.4 dBFS ceiling (actual=${resHot.outputStats.peakDb} dB)",
            resHot.outputStats.peakDb <= -0.4f
        )
    }

    @Test
    fun full_studio_pipeline_processes_3s_recitation_quickly() {
        val sr = 48000
        val clip = synthesizeRecitation(sampleRate = sr, seconds = 3.0f, noiseAmp = 0.015f, voiceAmp = 0.30f)
        val res = QuranAudioDspEngine.processWithReport(clip, sr, RecitationPreset.PURE_QURAN.toDefaultSettings())
        assertTrue("Processing 3s 48kHz audio should be fast (took ${res.processingTimeMs} ms)", res.processingTimeMs < 2000L)
        assertEquals(0, res.outputStats.clippingSamples)
    }

    /** Synthesizes a realistic recitation-like signal with pauses, soft onset, formants, and consonant burst. */
    private fun synthesizeRecitation(
        sampleRate: Int,
        seconds: Float,
        noiseAmp: Float,
        voiceAmp: Float
    ): ShortArray {
        val n = (sampleRate * seconds).toInt()
        val rng = Random(42L)
        val out = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val f0 = 135.0 + 10.0 * sin(2.0 * PI * 1.6 * t)
            phase += 2.0 * PI * f0 / sampleRate
            // Stationary room hiss + gentle 50 Hz mains hum
            var sample = (rng.nextGaussian().toFloat() * 0.45f + sin(2.0 * PI * 50.0 * t).toFloat() * 0.15f) * noiseAmp

            // Voiced ayah phrase from 0.5s to 2.0s with soft onset & natural fade
            if (t in 0.5f..2.0f) {
                val env = when {
                    t < 0.62f -> (t - 0.5f) / 0.12f
                    t > 1.80f -> (2.0f - t) / 0.20f
                    else -> 1f
                }
                val voiced =
                    0.50 * sin(phase) +
                        0.28 * sin(phase * 2.0) +
                        0.15 * sin(phase * 4.0) +
                        0.08 * cos(2.0 * PI * 2800.0 * t)
                sample += (voiced * voiceAmp * env).toFloat()
            }

            // High-frequency consonant sibilant burst (simulating س / ص / ش / ح) at 2.10s..2.35s
            if (t in 2.10f..2.35f) {
                val sib = (sin(2.0 * PI * 4200.0 * t) + rng.nextGaussian() * 0.4).toFloat() * (voiceAmp * 0.35f)
                sample += sib
            }

            out[i] = (sample.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
        }
        return out
    }

    private fun rmsOf(samples: ShortArray, from: Int, to: Int): Float {
        val a = from.coerceIn(0, samples.lastIndex)
        val b = to.coerceIn(a + 1, samples.size)
        var sumSq = 0.0
        for (i in a until b) {
            val v = samples[i] / 32768.0
            sumSq += v * v
        }
        return sqrt(sumSq / (b - a)).toFloat()
    }

    private fun estimatePitchByZeroCrossings(samples: ShortArray, sr: Int, from: Int, to: Int): Double {
        var crossings = 0
        for (i in from.coerceAtLeast(1) until to.coerceAtMost(samples.size)) {
            if (samples[i - 1] <= 0 && samples[i] > 0) crossings++
        }
        val durationSec = (to - from).toDouble() / sr
        return crossings / durationSec
    }
}
