package com.example.data.recorder

/**
 * أنماط صوتية جاهزة مخصّصة لتلاوة القرآن الكريم بدون تغيير طبقة صوت القارئ أو تقليد أصوات أخرى.
 * كل نمط يضبط إزالة الضوضاء الآمنة لمخارج الحروف، والـ EQ، والضاغط، ومستوى الصوت التلقائي، وصدى المسجد.
 */
enum class RecitationPreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val defaultEnhance: Boolean,
    val defaultDenoise: Boolean,
    val defaultDenoiseStrength: Float,
    val defaultClarity: Float,
    val defaultWarmth: Float,
    val defaultReverbEnabled: Boolean,
    val defaultReverbAmount: Float,
    val defaultEffectsMix: Float,
    val defaultCompressor: Boolean,
    val defaultLimiter: Boolean,
    val defaultAutoLevel: Boolean,
    // Acoustic reverb geometry (internal studio parameters)
    val preDelayMs: Float,
    val roomSize: Float,
    val decayFeedback: Float,
    val damping: Float,
    val earlyGain: Float,
    val tailSeconds: Float,
    val reverbLowCutHz: Float,
    val reverbHighCutHz: Float
) {
    PURE_QURAN(
        id = "pure_quran",
        label = "صوت قرآني نقي",
        subtitle = "نقاء ودفء طبيعي مع وضوح تام لمخارج الحروف",
        defaultEnhance = true,
        defaultDenoise = true,
        defaultDenoiseStrength = 0.50f,
        defaultClarity = 0.58f,
        defaultWarmth = 0.45f,
        defaultReverbEnabled = true,
        defaultReverbAmount = 0.16f,
        defaultEffectsMix = 0.90f,
        defaultCompressor = true,
        defaultLimiter = true,
        defaultAutoLevel = true,
        preDelayMs = 18f,
        roomSize = 0.80f,
        decayFeedback = 0.62f,
        damping = 0.48f,
        earlyGain = 0.24f,
        tailSeconds = 0.9f,
        reverbLowCutHz = 240f,
        reverbHighCutHz = 4600f
    ),
    WIDE_MOSQUE(
        id = "wide_mosque",
        label = "صدى مسجد واسع",
        subtitle = "رحابة مسجدية متزنة لا تغطّي على التجويد",
        defaultEnhance = true,
        defaultDenoise = true,
        defaultDenoiseStrength = 0.45f,
        defaultClarity = 0.64f,
        defaultWarmth = 0.50f,
        defaultReverbEnabled = true,
        defaultReverbAmount = 0.42f,
        defaultEffectsMix = 0.95f,
        defaultCompressor = true,
        defaultLimiter = true,
        defaultAutoLevel = true,
        preDelayMs = 34f,
        roomSize = 1.38f,
        decayFeedback = 0.81f,
        damping = 0.34f,
        earlyGain = 0.40f,
        tailSeconds = 1.9f,
        reverbLowCutHz = 230f,
        reverbHighCutHz = 4400f
    ),
    PRO_STUDIO(
        id = "pro_studio",
        label = "تسجيل استوديو احترافي",
        subtitle = "موازنة استوديو دقيقة وتوحيد ديناميكي ناعم",
        defaultEnhance = true,
        defaultDenoise = true,
        defaultDenoiseStrength = 0.55f,
        defaultClarity = 0.72f,
        defaultWarmth = 0.58f,
        defaultReverbEnabled = true,
        defaultReverbAmount = 0.22f,
        defaultEffectsMix = 1.0f,
        defaultCompressor = true,
        defaultLimiter = true,
        defaultAutoLevel = true,
        preDelayMs = 22f,
        roomSize = 0.92f,
        decayFeedback = 0.68f,
        damping = 0.44f,
        earlyGain = 0.28f,
        tailSeconds = 1.1f,
        reverbLowCutHz = 250f,
        reverbHighCutHz = 5000f
    ),
    NATURAL_RAW(
        id = "natural_raw",
        label = "صوت طبيعي بدون مؤثرات",
        subtitle = "التسجيل الأصلي كما التقطه الميكروفون تمامًا",
        defaultEnhance = false,
        defaultDenoise = false,
        defaultDenoiseStrength = 0f,
        defaultClarity = 0f,
        defaultWarmth = 0f,
        defaultReverbEnabled = false,
        defaultReverbAmount = 0f,
        defaultEffectsMix = 0f,
        defaultCompressor = false,
        defaultLimiter = false,
        defaultAutoLevel = false,
        preDelayMs = 0f,
        roomSize = 1.0f,
        decayFeedback = 0f,
        damping = 0.4f,
        earlyGain = 0f,
        tailSeconds = 0f,
        reverbLowCutHz = 240f,
        reverbHighCutHz = 4500f
    );

    fun toDefaultSettings(
        useHighRes48k: Boolean = true,
        useHardwareNs: Boolean = false
    ): QuranAudioSettings = QuranAudioSettings(
        preset = this,
        enhanceEnabled = defaultEnhance,
        denoiseEnabled = defaultDenoise,
        denoiseStrength = defaultDenoiseStrength,
        clarity = defaultClarity,
        warmth = defaultWarmth,
        reverbEnabled = defaultReverbEnabled,
        reverbAmount = defaultReverbAmount,
        effectsMix = defaultEffectsMix,
        compressorEnabled = defaultCompressor,
        limiterEnabled = defaultLimiter,
        autoLevelEnabled = defaultAutoLevel,
        useHighRes48k = useHighRes48k,
        useHardwareNs = useHardwareNs
    )

    companion object {
        fun fromId(id: String?): RecitationPreset =
            entries.firstOrNull { it.id == id } ?: PURE_QURAN
    }
}

/** Complete, fully optional control state for Tarteely's real Quran recitation audio engine. */
data class QuranAudioSettings(
    val preset: RecitationPreset = RecitationPreset.PURE_QURAN,
    val enhanceEnabled: Boolean = preset.defaultEnhance,
    val denoiseEnabled: Boolean = preset.defaultDenoise,
    val denoiseStrength: Float = preset.defaultDenoiseStrength,
    val clarity: Float = preset.defaultClarity,
    val warmth: Float = preset.defaultWarmth,
    val reverbEnabled: Boolean = preset.defaultReverbEnabled,
    val reverbAmount: Float = preset.defaultReverbAmount,
    val effectsMix: Float = preset.defaultEffectsMix,
    val compressorEnabled: Boolean = preset.defaultCompressor,
    val limiterEnabled: Boolean = preset.defaultLimiter,
    val autoLevelEnabled: Boolean = preset.defaultAutoLevel,
    val useHighRes48k: Boolean = true,
    /** Hardware NoiseSuppressor is OFF by default so call-tuned DSP never harms Tajweed articulation. */
    val useHardwareNs: Boolean = false
) {
    /** True when output should be an exact untouched copy of the captured audio. */
    val isBypass: Boolean
        get() = !enhanceEnabled || effectsMix <= 0.005f || (
            !denoiseEnabled &&
                !reverbEnabled &&
                !compressorEnabled &&
                !limiterEnabled &&
                !autoLevelEnabled &&
                clarity <= 0.01f &&
                warmth <= 0.01f
            )

    fun resetToPresetDefaults(target: RecitationPreset = RecitationPreset.PURE_QURAN): QuranAudioSettings =
        target.toDefaultSettings(useHighRes48k = useHighRes48k, useHardwareNs = useHardwareNs)
}
