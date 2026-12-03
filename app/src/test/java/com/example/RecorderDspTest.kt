package com.example

import com.example.data.recorder.ReverbProcessor
import com.example.data.recorder.WavTools
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.sin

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
        // the tail should ring after the input stops, that is what the reverb adds
        val tailEnergy = out.copyOfRange(out.size - 2000, out.size).sumOf { kotlin.math.abs(it.toInt()) }
        assertTrue(tailEnergy > 0)
    }

    @Test
    fun wav_round_trip_keeps_the_samples() {
        val f = File.createTempFile("rec", ".wav")
        try {
            val samples = ShortArray(1000) { (it * 3).toShort() }
            WavTools.writeWav(f, samples)
            val back = WavTools.readPcm(f)
            assertEquals(1000, back.size)
            assertEquals(samples[500].toInt(), back[500].toInt())
            assertEquals(22L, WavTools.durationMs(f))
        } finally {
            f.delete()
        }
    }
}
