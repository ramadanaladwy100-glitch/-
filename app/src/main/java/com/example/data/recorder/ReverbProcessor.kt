package com.example.data.recorder

/**
 * Legacy preset enum kept for backwards compatibility with existing callers/tests.
 * Delegates all real DSP processing to [QuranAudioDspEngine].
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
    STUDIO("studio", "استوديو", "دفء قريب كميكروفون استوديو", 0.22f, 0.92f, 0.62f, 0.14f, 0.44f, 0.52f),
    MOSQUE("mosque", "مسجد", "رحابة متوازنة للتلاوة", 0.40f, 1.38f, 0.75f, 0.14f, 0.34f, 0.48f),
    HARAM("haram", "الحرم", "صدى واسع مهيب", 0.52f, 1.56f, 0.80f, 0.13f, 0.28f, 0.50f);

    fun toRecitationPreset(): RecitationPreset = when (this) {
        CLEAN -> RecitationPreset.NATURAL_RAW
        STUDIO -> RecitationPreset.PRO_STUDIO
        MOSQUE -> RecitationPreset.WIDE_MOSQUE
        HARAM -> RecitationPreset.WIDE_MOSQUE
    }
}

/**
 * Compatibility facade forwarding to the upgraded 32-bit float [QuranAudioDspEngine].
 */
object ReverbProcessor {

    fun process(input: ShortArray, wet: Float): ShortArray =
        processPreset(input, wet, AcousticPreset.MOSQUE)

    fun processPreset(
        input: ShortArray,
        wet: Float,
        preset: AcousticPreset,
        sampleRate: Int = WavTools.SAMPLE_RATE
    ): ShortArray {
        if (input.isEmpty()) return input
        val w = wet.coerceIn(0f, 1f)
        if (preset == AcousticPreset.CLEAN || w <= 0.005f) {
            return input.copyOf()
        }
        val mapped = preset.toRecitationPreset()
        val settings = mapped.toDefaultSettings().copy(
            enhanceEnabled = true,
            denoiseEnabled = false,
            compressorEnabled = false,
            autoLevelEnabled = false,
            limiterEnabled = true,
            reverbEnabled = w > 0.005f,
            reverbAmount = w,
            effectsMix = 1.0f
        )
        return QuranAudioDspEngine.process(
            input = input,
            sampleRate = sampleRate,
            settings = settings,
            appendReverbTail = false
        )
    }
}
