package com.example.data.recorder

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

data class ProcessingResult(
    val samples: ShortArray,
    val sampleRate: Int,
    val inputStats: AudioAnalysis,
    val outputStats: AudioAnalysis,
    val tailFramesAdded: Int,
    val processingTimeMs: Long
)

/**
 * محرك المعالجة الصوتية الاحترافي لتلاوة القرآن الكريم (يعمل 100% محليًا بدون إنترنت أو خدمات مدفوعة):
 * - معالجة داخلية بدقة 32-bit Float للحفاظ على نقاء الصوت وتجنب ضجيج التكميم.
 * - لا يغيّر طبقة صوت القارئ (Pitch) أو سرعته إطلاقًا.
 * - يحافظ على بدايات ونهايات الآيات ومخارج الحروف (هـ، ح، خ، ع، ق، ط، ص، س، ش) والمدود.
 *
 * Pipeline stages (each individually toggleable / bypassable):
 * 0. DC offset removal + gentle 65 Hz sub-rumble high-pass
 * 1. Adaptive STFT spectral noise reduction (conservative floor, zero hard gating)
 * 2. Studio vocal EQ (warmth low-shelf, mud cut, presence clarity, harshness dip, air shelf)
 * 3. Soft-knee opto-style vocal compressor (gentle, preserves Tajweed dynamics)
 * 4. Speech-gated RMS auto-leveler (never pumps silent pauses)
 * 5. Mosque algorithmic reverb (32-bit float, pre-delay, early reflections, 8 damped combs,
 *    4 all-pass diffusers, band-limited send, smooth trailing tail)
 * 6. Lookahead true-peak soft-knee limiter (-0.8 dBFS ceiling, zero clipping)
 * 7. Parallel wet/dry master mix + click-free 2 ms micro edge fade
 */
object QuranAudioDspEngine {

    private const val FFT_SIZE = 512
    private const val HOP_SIZE = 256
    private const val PI_D = PI

    private val hannWindow: FloatArray by lazy {
        FloatArray(FFT_SIZE) { i ->
            (0.5 * (1.0 - cos(2.0 * PI_D * i / FFT_SIZE))).toFloat()
        }
    }

    /** Full studio processing returning processed audio plus before/after measured metrics. */
    fun processWithReport(
        input: ShortArray,
        sampleRate: Int,
        settings: QuranAudioSettings,
        appendReverbTail: Boolean = true
    ): ProcessingResult {
        val startNs = System.nanoTime()
        val sr = sampleRate.coerceIn(16000, 96000)
        val inStats = WavTools.analyze(input, sr)

        if (input.isEmpty() || settings.isBypass) {
            val out = input.copyOf()
            val dt = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(0L)
            return ProcessingResult(out, sr, inStats, inStats, 0, dt)
        }

        val preset = settings.preset
        val wetMix = settings.effectsMix.coerceIn(0f, 1f)
        val activeReverbAmount = if (settings.reverbEnabled) settings.reverbAmount.coerceIn(0f, 1f) else 0f
        val tailFrames = if (appendReverbTail && activeReverbAmount > 0.02f && preset.tailSeconds > 0f) {
            (preset.tailSeconds * sr * (0.45f + 0.55f * activeReverbAmount)).toInt()
                .coerceIn(0, (sr * 2.5f).toInt())
        } else 0

        val totalLen = input.size + tailFrames
        val dry = FloatArray(totalLen)
        val work = FloatArray(totalLen)
        for (i in input.indices) {
            val v = input[i] / 32768f
            dry[i] = v
            work[i] = v
        }

        // Stage 0: DC blocker + gentle 65 Hz high-pass (sub-rumble / handling noise only)
        applyDcBlocker(work, input.size, sr)
        applyHighPass(work, input.size, sr, freqHz = 65f, q = 0.707f)

        // Stage 1: Quran-safe adaptive STFT noise reduction (conservative floor, zero hard gating)
        if (settings.denoiseEnabled && settings.denoiseStrength > 0.01f) {
            applyAdaptiveSpectralDenoise(
                buffer = work,
                activeLen = input.size,
                sampleRate = sr,
                strength = settings.denoiseStrength.coerceIn(0f, 1f)
            )
        }

        // Stage 2: Studio Vocal EQ (preserves original pitch and Arabic makharij clarity)
        val clarity = settings.clarity.coerceIn(0f, 1f)
        val warmth = settings.warmth.coerceIn(0f, 1f)
        if (clarity > 0.01f || warmth > 0.01f) {
            applyVocalEq(work, input.size, sr, warmth = warmth, clarity = clarity)
        }

        // Stage 3: Soft-knee gentle vocal compressor (lets consonant attacks breathe)
        if (settings.compressorEnabled) {
            applySoftCompressor(
                buffer = work,
                len = input.size,
                sampleRate = sr,
                thresholdDb = -19.5f,
                ratio = 2.35f,
                kneeDb = 6.0f,
                attackMs = 12f,
                releaseMs = 125f,
                makeupDb = 1.6f
            )
        }

        // Stage 4: Speech-gated auto-leveler (never drags silent noise floor upward)
        if (settings.autoLevelEnabled) {
            applyAutoLevel(
                buffer = work,
                len = input.size,
                sampleRate = sr,
                targetRmsDb = -16.5f,
                maxBoostDb = 10.5f,
                maxCutDb = 6.0f
            )
        }

        // Stage 5: Authentic Mosque Reverb (32-bit float, pre-delay, early reflections, band-limited send)
        if (activeReverbAmount > 0.01f) {
            applyMosqueReverb(
                dryIn = work,
                inputLen = input.size,
                totalLen = totalLen,
                sampleRate = sr,
                amount = activeReverbAmount,
                preset = preset
            )
        }

        // Stage 6: Parallel master wet/dry blend (keeps dry transients crisp & original timbre honest)
        if (wetMix < 0.999f) {
            val dryFactor = 1f - wetMix
            for (i in 0 until totalLen) {
                work[i] = dry[i] * dryFactor + work[i] * wetMix
            }
        }

        // Stage 7: Lookahead true-peak soft-knee limiter (zero clipping / zero distortion)
        if (settings.limiterEnabled) {
            applyLookaheadLimiter(
                buffer = work,
                sampleRate = sr,
                ceilingDb = -0.8f,
                lookaheadMs = 3.0f,
                releaseMs = 65f
            )
        } else {
            // Soft safety clamp so PCM16 never wraps around
            for (i in 0 until totalLen) {
                work[i] = softClipSafety(work[i])
            }
        }

        // Micro click-free fade (2 ms start / 10 ms end if tail exists, else 2 ms end)
        applyEdgeFades(
            buffer = work,
            fadeInSamples = (sr * 0.002f).toInt().coerceAtLeast(8),
            fadeOutSamples = if (tailFrames > 0) (sr * 0.060f).toInt().coerceAtLeast(32)
            else (sr * 0.002f).toInt().coerceAtLeast(8)
        )

        val out = ShortArray(totalLen)
        for (i in 0 until totalLen) {
            out[i] = (work[i].coerceIn(-1f, 1f) * 32767f).toInt().toShort()
        }
        val outStats = WavTools.analyze(out, sr)
        val dt = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(0L)
        return ProcessingResult(out, sr, inStats, outStats, tailFrames, dt)
    }

    fun process(
        input: ShortArray,
        sampleRate: Int,
        settings: QuranAudioSettings,
        appendReverbTail: Boolean = true
    ): ShortArray = processWithReport(input, sampleRate, settings, appendReverbTail).samples

    // -------------------------------------------------------------------------
    // Stage 0: DC Offset Blocker & Sub-Rumble High-Pass
    // -------------------------------------------------------------------------

    private fun applyDcBlocker(buf: FloatArray, len: Int, sampleRate: Int) {
        if (len <= 0) return
        val r = (1.0 - (2.0 * PI_D * 18.0 / sampleRate)).toFloat().coerceIn(0.985f, 0.9995f)
        var prevX = 0f
        var prevY = 0f
        for (i in 0 until len) {
            val x = buf[i]
            val y = x - prevX + r * prevY
            prevX = x
            prevY = y
            buf[i] = y
        }
    }

    private fun applyHighPass(buf: FloatArray, len: Int, sampleRate: Int, freqHz: Float, q: Float) {
        val filter = Biquad.highPass(sampleRate.toDouble(), freqHz.toDouble(), q.toDouble())
        for (i in 0 until len) buf[i] = filter.process(buf[i])
    }

    // -------------------------------------------------------------------------
    // Stage 1: Quran-Safe Adaptive STFT Spectral Subtraction Denoiser
    // -------------------------------------------------------------------------

    /**
     * Gentle spectral-domain noise reduction using 512-pt Hann STFT (50% overlap-add = unity COLA):
     * - Estimates stationary room/fan noise spectrum from the quietest frames (bottom 15%).
     * - Uses conservative oversubtraction with a smooth spectral floor so sibilants (س، ص، ش),
     *   fricatives (ف، ح، هـ، خ، ث), and soft ayah starts/ends stay crisp and natural — never watery.
     */
    private fun applyAdaptiveSpectralDenoise(
        buffer: FloatArray,
        activeLen: Int,
        sampleRate: Int,
        strength: Float
    ) {
        if (activeLen < FFT_SIZE * 2) return
        val numBins = FFT_SIZE / 2 + 1
        val numFrames = ((activeLen - FFT_SIZE) / HOP_SIZE) + 1
        if (numFrames < 6) return

        val re = FloatArray(FFT_SIZE)
        val im = FloatArray(FFT_SIZE)

        // Pass 1: Measure frame energies to find true background-noise frames (quietest 15%)
        val frameEnergy = FloatArray(numFrames)
        for (f in 0 until numFrames) {
            val base = f * HOP_SIZE
            var e = 0f
            for (i in 0 until FFT_SIZE) {
                val v = buffer[base + i]
                e += v * v
            }
            frameEnergy[f] = e / FFT_SIZE
        }
        val sortedEnergy = frameEnergy.copyOf().also { it.sort() }
        val medianNoiseEnergy = sortedEnergy[(numFrames * 0.14f).toInt().coerceIn(0, numFrames - 1)]
        val noiseCutoff = (medianNoiseEnergy * 2.4f).coerceAtLeast(1e-7f)
        val activeRefEnergy = sortedEnergy[(numFrames * 0.85f).toInt().coerceIn(0, numFrames - 1)]

        // If the entire clip is pure silence or ultra-high SNR already, avoid touching it aggressively
        if (activeRefEnergy <= 1e-7f) return

        // Accumulate stationary noise magnitude profile across quiet frames
        val noiseMag = FloatArray(numBins)
        var noiseFrameCount = 0
        for (f in 0 until numFrames) {
            if (frameEnergy[f] > noiseCutoff && noiseFrameCount >= 3) continue
            if (frameEnergy[f] <= noiseCutoff || noiseFrameCount < 3) {
                val base = f * HOP_SIZE
                for (i in 0 until FFT_SIZE) {
                    re[i] = buffer[base + i] * hannWindow[i]
                    im[i] = 0f
                }
                fftInPlace(re, im, inverse = false)
                for (k in 0 until numBins) {
                    noiseMag[k] += sqrt(re[k] * re[k] + im[k] * im[k])
                }
                noiseFrameCount++
            }
        }
        if (noiseFrameCount > 0) {
            val inv = 1f / noiseFrameCount
            for (k in 0 until numBins) noiseMag[k] *= inv
        }

        // Conservative Quran-safe tuning: never kill high-frequency breath/articulation consonants
        val alpha = 0.75f + strength * 1.15f          // mild oversubtraction (0.75..1.90)
        val spectralFloor = (0.36f - strength * 0.18f).coerceIn(0.16f, 0.40f) // max ~ -16 dB cut
        val attackSmooth = 0.55f                      // fast opening preserves ayah beginnings
        val releaseSmooth = 0.22f                     // smooth release avoids pumping

        // Protect critical Arabic consonant intelligibility zone slightly more (1.8 kHz – 6.5 kHz)
        val protectWeight = FloatArray(numBins) { k ->
            val freq = k.toFloat() * sampleRate / FFT_SIZE
            when {
                freq < 140f -> 1.10f                  // slightly firmer on low room hum
                freq in 1800f..6500f -> 0.72f         // gentler on s/sh/h/kh/f makharij!
                freq > 7500f -> 0.90f
                else -> 0.95f
            }
        }

        val prevGain = FloatArray(numBins) { 1f }
        val targetGain = FloatArray(numBins)
        val out = FloatArray(activeLen)
        val winNorm = FloatArray(activeLen)

        // Pass 2: Smooth Wiener-like spectral attenuation with overlap-add synthesis
        for (f in 0 until numFrames) {
            val base = f * HOP_SIZE
            for (i in 0 until FFT_SIZE) {
                re[i] = buffer[base + i] * hannWindow[i]
                im[i] = 0f
            }
            fftInPlace(re, im, inverse = false)

            // Compute raw bin gains
            for (k in 0 until numBins) {
                val mag = sqrt(re[k] * re[k] + im[k] * im[k]) + 1e-9f
                val sub = noiseMag[k] * alpha * protectWeight[k]
                val ratio = ((mag - sub) / mag).coerceIn(spectralFloor, 1f)
                // Soft curve reduces musical-noise ringing
                targetGain[k] = ratio.pow(0.85f)
            }

            // Smooth gain across adjacent frequency bins (3-tap) + time axis
            for (k in 0 until numBins) {
                val left = targetGain[(k - 1).coerceAtLeast(0)]
                val mid = targetGain[k]
                val right = targetGain[(k + 1).coerceAtMost(numBins - 1)]
                val freqSmoothed = 0.2f * left + 0.6f * mid + 0.2f * right
                val coeff = if (freqSmoothed > prevGain[k]) attackSmooth else releaseSmooth
                val g = prevGain[k] + (freqSmoothed - prevGain[k]) * coeff
                prevGain[k] = g

                // Apply identically to positive and conjugate-symmetric negative bin
                re[k] *= g
                im[k] *= g
                if (k in 1 until (FFT_SIZE / 2)) {
                    val sym = FFT_SIZE - k
                    re[sym] *= g
                    im[sym] *= g
                }
            }

            fftInPlace(re, im, inverse = true)
            for (i in 0 until FFT_SIZE) {
                val w = hannWindow[i]
                out[base + i] += re[i] * w
                winNorm[base + i] += w * w
            }
        }

        // Normalize overlap-add strictly (exact reconstruction everywhere including edges)
        for (i in 0 until activeLen) {
            if (winNorm[i] > 1e-4f) {
                buffer[i] = out[i] / winNorm[i]
            }
        }
    }

    // -------------------------------------------------------------------------
    // Stage 2: Studio Vocal EQ (Biquad Cascade)
    // -------------------------------------------------------------------------

    private fun applyVocalEq(
        buf: FloatArray,
        len: Int,
        sampleRate: Int,
        warmth: Float,
        clarity: Float
    ) {
        val sr = sampleRate.toDouble()
        val stages = ArrayList<Biquad>(5)

        if (warmth > 0.01f) {
            // Natural chest warmth at 185 Hz (gentle low shelf)
            stages.add(Biquad.lowShelf(sr, freqHz = 185.0, gainDb = warmth * 3.4, slope = 0.85))
            // Cut boxy phone-room resonance around 330 Hz
            stages.add(Biquad.peaking(sr, freqHz = 330.0, q = 1.25, gainDb = -warmth * 2.4))
        }
        if (clarity > 0.01f) {
            // Lift Arabic articulation & vocal presence gently at 3.1 kHz
            stages.add(Biquad.peaking(sr, freqHz = 3100.0, q = 1.05, gainDb = clarity * 3.8))
            // Subtle de-harsh control around 5.8 kHz so sibilants (س/ص/ش) never bite
            stages.add(Biquad.peaking(sr, freqHz = 5800.0, q = 2.0, gainDb = -clarity * 1.4))
            // Condenser-style open silky air above 9.5 kHz
            if (sampleRate >= 24000) {
                stages.add(Biquad.highShelf(sr, freqHz = 9500.0.coerceAtMost(sr * 0.42), gainDb = clarity * 2.4, slope = 0.8))
            }
        }

        if (stages.isEmpty()) return
        for (i in 0 until len) {
            var x = buf[i]
            for (s in stages) x = s.process(x)
            buf[i] = x
        }
    }

    // -------------------------------------------------------------------------
    // Stage 3: Soft-Knee Opto-Style Vocal Compressor
    // -------------------------------------------------------------------------

    private fun applySoftCompressor(
        buffer: FloatArray,
        len: Int,
        sampleRate: Int,
        thresholdDb: Float,
        ratio: Float,
        kneeDb: Float,
        attackMs: Float,
        releaseMs: Float,
        makeupDb: Float
    ) {
        val attackCoeff = exp(-1.0 / (sampleRate * (attackMs / 1000.0))).toFloat()
        val releaseCoeff = exp(-1.0 / (sampleRate * (releaseMs / 1000.0))).toFloat()
        val makeupLin = dbToLinear(makeupDb)
        val halfKnee = kneeDb * 0.5f
        val invRatioMinusOne = (1f / ratio) - 1f

        var env = 0f
        for (i in 0 until len) {
            val x = buffer[i]
            val rect = abs(x)
            env = if (rect > env) {
                attackCoeff * env + (1f - attackCoeff) * rect
            } else {
                releaseCoeff * env + (1f - releaseCoeff) * rect
            }

            val envDb = WavTools.linearToDb(env)
            val gainDb = when {
                envDb <= thresholdDb - halfKnee -> 0f
                envDb >= thresholdDb + halfKnee -> (envDb - thresholdDb) * invRatioMinusOne
                else -> {
                    val delta = envDb - thresholdDb + halfKnee
                    invRatioMinusOne * (delta * delta) / (2f * kneeDb)
                }
            }
            buffer[i] = x * dbToLinear(gainDb) * makeupLin
        }
    }

    // -------------------------------------------------------------------------
    // Stage 4: Speech-Gated RMS Auto-Leveler
    // -------------------------------------------------------------------------

    private fun applyAutoLevel(
        buffer: FloatArray,
        len: Int,
        sampleRate: Int,
        targetRmsDb: Float,
        maxBoostDb: Float,
        maxCutDb: Float
    ) {
        val frameSize = (sampleRate / 25).coerceAtLeast(256) // 40 ms windows
        val numFrames = len / frameSize
        if (numFrames < 3) return

        val frameDb = FloatArray(numFrames)
        var maxDb = -96f
        for (f in 0 until numFrames) {
            val base = f * frameSize
            var sumSq = 0.0
            for (i in 0 until frameSize) {
                val v = buffer[base + i]
                sumSq += v * v
            }
            val db = WavTools.linearToDb(sqrt(sumSq / frameSize).toFloat())
            frameDb[f] = db
            if (db > maxDb) maxDb = db
        }
        if (maxDb <= -52f) return // practically silent recording; don't amplify hiss

        // Active speech gate: ignore pauses more than 22 dB below active peak frame
        val activeGateDb = (maxDb - 22f).coerceAtLeast(-50f)
        var activeSumSq = 0.0
        var activeCount = 0
        for (f in 0 until numFrames) {
            if (frameDb[f] >= activeGateDb) {
                val lin = dbToLinear(frameDb[f])
                activeSumSq += lin.toDouble() * lin.toDouble()
                activeCount++
            }
        }
        if (activeCount == 0) return

        val activeRmsDb = WavTools.linearToDb(sqrt(activeSumSq / activeCount).toFloat())
        val deltaDb = (targetRmsDb - activeRmsDb).coerceIn(-maxCutDb, maxBoostDb)
        val gain = dbToLinear(deltaDb)
        if (abs(gain - 1f) < 0.01f) return
        for (i in 0 until len) buffer[i] *= gain
    }

    // -------------------------------------------------------------------------
    // Stage 5: Authentic 32-Bit Float Mosque Reverb
    // (Pre-delay + Early Reflections + 8 Damped Combs + 4 All-Pass Diffusers)
    // -------------------------------------------------------------------------

    private fun applyMosqueReverb(
        dryIn: FloatArray,
        inputLen: Int,
        totalLen: Int,
        sampleRate: Int,
        amount: Float,
        preset: RecitationPreset
    ) {
        val srScale = sampleRate / 44100f
        val size = preset.roomSize.coerceIn(0.65f, 1.85f) * srScale

        // Band-limit reverb send so bass stays tight & Arabic sibilance stays silky
        val sendHp = Biquad.highPass(sampleRate.toDouble(), preset.reverbLowCutHz.toDouble(), 0.707)
        val sendLp = Biquad.lowPass(
            sampleRate.toDouble(),
            preset.reverbHighCutHz.toDouble().coerceAtMost(sampleRate * 0.42),
            0.707
        )

        val preDelaySamples = (sampleRate * (preset.preDelayMs / 1000f)).toInt().coerceAtLeast(1)
        val preDelayBuf = FloatArray(preDelaySamples)
        var preDelayPos = 0

        // 6 asymmetric early reflection taps modeling mosque marble walls, columns, and dome
        val erDelaysMs = floatArrayOf(11.3f, 17.9f, 24.7f, 33.1f, 44.3f, 57.6f)
        val erGains = floatArrayOf(0.56f, 0.44f, 0.36f, 0.28f, 0.21f, 0.16f)
        val erScale = preset.roomSize.coerceIn(0.75f, 1.55f)
        val erDelays = IntArray(erDelaysMs.size) {
            (sampleRate * (erDelaysMs[it] * erScale / 1000f)).toInt().coerceAtLeast(1)
        }
        val maxEr = erDelays.maxOrNull() ?: 1
        val erBuf = FloatArray(maxEr + 1)
        var erPos = 0

        // 8 prime-proportioned parallel comb filters (all 32-bit float!)
        val baseCombs = intArrayOf(1116, 1188, 1277, 1356, 1422, 1491, 1557, 1617)
        val combs = Array(baseCombs.size) { FloatArray((baseCombs[it] * size).toInt().coerceAtLeast(128)) }
        val combPos = IntArray(baseCombs.size)
        val combStore = FloatArray(baseCombs.size)
        val feedback = (preset.decayFeedback * (0.86f + 0.18f * amount)).coerceIn(0.25f, 0.89f)
        val damp = preset.damping.coerceIn(0.18f, 0.65f)
        val oneMinusDamp = 1f - damp

        // 4 series all-pass diffusers for smooth, velvety tail (zero metallic ringing)
        val baseAllPass = intArrayOf(225, 341, 441, 556)
        val allPasses = Array(baseAllPass.size) { FloatArray((baseAllPass[it] * size).toInt().coerceAtLeast(48)) }
        val apPos = IntArray(baseAllPass.size)
        val apGain = 0.5f

        val dryMix = (1f - amount * 0.22f).coerceIn(0.72f, 1f) // preserve close direct voice!
        val wetScale = amount * 0.68f
        val erMix = preset.earlyGain * amount * 0.55f

        for (i in 0 until totalLen) {
            val raw = if (i < inputLen) dryIn[i] else 0f
            val filteredSend = sendLp.process(sendHp.process(raw))

            // Pre-delay separates dry articulation from reverb bloom
            val delayedSend = preDelayBuf[preDelayPos]
            preDelayBuf[preDelayPos] = filteredSend
            preDelayPos = if (preDelayPos + 1 >= preDelaySamples) 0 else preDelayPos + 1

            // Early reflections
            erBuf[erPos] = delayedSend
            var erSum = 0f
            for (t in erDelays.indices) {
                var rIdx = erPos - erDelays[t]
                if (rIdx < 0) rIdx += erBuf.size
                erSum += erBuf[rIdx] * erGains[t]
            }
            erPos = if (erPos + 1 >= erBuf.size) 0 else erPos + 1

            // Diffuse late tail via 8 damped combs
            var combSum = 0f
            for (c in combs.indices) {
                val buf = combs[c]
                val p = combPos[c]
                val y = buf[p]
                combStore[c] = y * oneMinusDamp + combStore[c] * damp
                buf[p] = delayedSend + combStore[c] * feedback
                combPos[c] = if (p + 1 >= buf.size) 0 else p + 1
                combSum += y
            }
            var tail = combSum * (1f / combs.size)

            // 4 all-pass stages soften echoes into natural mosque ambiance
            for (a in allPasses.indices) {
                val buf = allPasses[a]
                val p = apPos[a]
                val bufOut = buf[p]
                buf[p] = tail + bufOut * apGain
                tail = bufOut - tail * apGain
                apPos[a] = if (p + 1 >= buf.size) 0 else p + 1
            }

            dryIn[i] = raw * dryMix + erSum * erMix + tail * wetScale
        }
    }

    // -------------------------------------------------------------------------
    // Stage 7: Lookahead True-Peak Soft-Knee Limiter
    // -------------------------------------------------------------------------

    private fun applyLookaheadLimiter(
        buffer: FloatArray,
        sampleRate: Int,
        ceilingDb: Float,
        lookaheadMs: Float,
        releaseMs: Float
    ) {
        val len = buffer.size
        val ceiling = dbToLinear(ceilingDb)
        val lookahead = (sampleRate * (lookaheadMs / 1000f)).toInt().coerceIn(8, 256)
        val releaseCoeff = exp(-1.0 / (sampleRate * (releaseMs / 1000.0))).toFloat()

        // Sliding delay buffer
        val delay = FloatArray(lookahead)
        var pos = 0
        var gain = 1f

        for (i in 0 until len) {
            val aheadSample = buffer[i]
            val delayed = delay[pos]
            delay[pos] = aheadSample
            pos = if (pos + 1 >= lookahead) 0 else pos + 1

            val peak = abs(aheadSample)
            val neededGain = if (peak > ceiling && peak > 1e-6f) ceiling / peak else 1f
            gain = if (neededGain < gain) {
                neededGain // instant attack catches true peaks cleanly
            } else {
                releaseCoeff * gain + (1f - releaseCoeff) * neededGain
            }
            val limited = delayed * gain
            buffer[i] = if (abs(limited) > ceiling) softClipSafety(limited, ceiling) else limited
        }

        // Flush tail of lookahead line into the very end? Keep output length exact for timing alignment.
        val startFlush = (len - lookahead).coerceAtLeast(0)
        for (i in startFlush until len) {
            val v = buffer[i]
            if (abs(v) > ceiling) buffer[i] = softClipSafety(v, ceiling)
        }
    }

    private fun softClipSafety(x: Float, ceiling: Float = 0.96f): Float {
        if (abs(x) <= ceiling * 0.92f) return x
        return (tanh((x / ceiling).toDouble()) * ceiling).toFloat()
    }

    private fun applyEdgeFades(buffer: FloatArray, fadeInSamples: Int, fadeOutSamples: Int) {
        val n = buffer.size
        val fi = fadeInSamples.coerceAtMost(n / 4)
        val fo = fadeOutSamples.coerceAtMost(n / 4)
        for (i in 0 until fi) {
            buffer[i] *= (i.toFloat() / fi)
        }
        for (i in 0 until fo) {
            val idx = n - 1 - i
            buffer[idx] *= (i.toFloat() / fo)
        }
    }

    private fun dbToLinear(db: Float): Float = 10.0.pow(db / 20.0).toFloat()

    // -------------------------------------------------------------------------
    // Radix-2 In-Place Cooley–Tukey FFT (512 points)
    // -------------------------------------------------------------------------

    private fun fftInPlace(re: FloatArray, im: FloatArray, inverse: Boolean) {
        val n = re.size
        // Bit-reversal permutation
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while ((j and bit) != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = re[i]; re[i] = re[j]; re[j] = tr
                val ti = im[i]; im[i] = im[j]; im[j] = ti
            }
        }
        val sign = if (inverse) 1.0 else -1.0
        var len = 2
        while (len <= n) {
            val ang = sign * 2.0 * PI_D / len
            val wlenRe = cos(ang).toFloat()
            val wlenIm = sin(ang).toFloat()
            val half = len shr 1
            var i = 0
            while (i < n) {
                var wRe = 1f
                var wIm = 0f
                for (k in 0 until half) {
                    val uRe = re[i + k]
                    val uIm = im[i + k]
                    val vIdx = i + k + half
                    val vRe = re[vIdx] * wRe - im[vIdx] * wIm
                    val vIm = re[vIdx] * wIm + im[vIdx] * wRe
                    re[i + k] = uRe + vRe
                    im[i + k] = uIm + vIm
                    re[vIdx] = uRe - vRe
                    im[vIdx] = uIm - vIm
                    val nextRe = wRe * wlenRe - wIm * wlenIm
                    val nextIm = wRe * wlenIm + wIm * wlenRe
                    wRe = nextRe
                    wIm = nextIm
                }
                i += len
            }
            len = len shl 1
        }
        if (inverse) {
            val invN = 1f / n
            for (i in 0 until n) {
                re[i] *= invN
                im[i] *= invN
            }
        }
    }

    // -------------------------------------------------------------------------
    // Direct Form II Transposed Biquad Filter
    // -------------------------------------------------------------------------

    private class Biquad(
        private val b0: Float,
        private val b1: Float,
        private val b2: Float,
        private val a1: Float,
        private val a2: Float
    ) {
        private var z1 = 0f
        private var z2 = 0f

        fun process(x: Float): Float {
            val y = b0 * x + z1
            z1 = b1 * x - a1 * y + z2
            z2 = b2 * x - a2 * y
            return y
        }

        companion object {
            fun highPass(sr: Double, freqHz: Double, q: Double): Biquad {
                val w0 = 2.0 * PI_D * freqHz.coerceIn(10.0, sr * 0.45) / sr
                val cosW = cos(w0)
                val alpha = sin(w0) / (2.0 * q.coerceAtLeast(0.1))
                val a0 = 1.0 + alpha
                return Biquad(
                    b0 = ((1.0 + cosW) * 0.5 / a0).toFloat(),
                    b1 = (-(1.0 + cosW) / a0).toFloat(),
                    b2 = ((1.0 + cosW) * 0.5 / a0).toFloat(),
                    a1 = (-2.0 * cosW / a0).toFloat(),
                    a2 = ((1.0 - alpha) / a0).toFloat()
                )
            }

            fun lowPass(sr: Double, freqHz: Double, q: Double): Biquad {
                val w0 = 2.0 * PI_D * freqHz.coerceIn(20.0, sr * 0.45) / sr
                val cosW = cos(w0)
                val alpha = sin(w0) / (2.0 * q.coerceAtLeast(0.1))
                val a0 = 1.0 + alpha
                return Biquad(
                    b0 = ((1.0 - cosW) * 0.5 / a0).toFloat(),
                    b1 = ((1.0 - cosW) / a0).toFloat(),
                    b2 = ((1.0 - cosW) * 0.5 / a0).toFloat(),
                    a1 = (-2.0 * cosW / a0).toFloat(),
                    a2 = ((1.0 - alpha) / a0).toFloat()
                )
            }

            fun peaking(sr: Double, freqHz: Double, q: Double, gainDb: Double): Biquad {
                val a = 10.0.pow(gainDb / 40.0)
                val w0 = 2.0 * PI_D * freqHz.coerceIn(20.0, sr * 0.45) / sr
                val cosW = cos(w0)
                val alpha = sin(w0) / (2.0 * q.coerceAtLeast(0.1))
                val a0 = 1.0 + alpha / a
                return Biquad(
                    b0 = ((1.0 + alpha * a) / a0).toFloat(),
                    b1 = (-2.0 * cosW / a0).toFloat(),
                    b2 = ((1.0 - alpha * a) / a0).toFloat(),
                    a1 = (-2.0 * cosW / a0).toFloat(),
                    a2 = ((1.0 - alpha / a) / a0).toFloat()
                )
            }

            fun lowShelf(sr: Double, freqHz: Double, gainDb: Double, slope: Double): Biquad {
                val a = 10.0.pow(gainDb / 40.0)
                val w0 = 2.0 * PI_D * freqHz.coerceIn(20.0, sr * 0.45) / sr
                val cosW = cos(w0)
                val sinW = sin(w0)
                val alpha = (sinW * 0.5) * sqrt((a + 1.0 / a) * (1.0 / slope - 1.0) + 2.0)
                val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
                val a0 = (a + 1.0) + (a - 1.0) * cosW + twoSqrtAAlpha
                return Biquad(
                    b0 = (a * ((a + 1.0) - (a - 1.0) * cosW + twoSqrtAAlpha) / a0).toFloat(),
                    b1 = (2.0 * a * ((a - 1.0) - (a + 1.0) * cosW) / a0).toFloat(),
                    b2 = (a * ((a + 1.0) - (a - 1.0) * cosW - twoSqrtAAlpha) / a0).toFloat(),
                    a1 = (-2.0 * ((a - 1.0) + (a + 1.0) * cosW) / a0).toFloat(),
                    a2 = ((a + 1.0) + (a - 1.0) * cosW - twoSqrtAAlpha).div(a0).toFloat()
                )
            }

            fun highShelf(sr: Double, freqHz: Double, gainDb: Double, slope: Double): Biquad {
                val a = 10.0.pow(gainDb / 40.0)
                val w0 = 2.0 * PI_D * freqHz.coerceIn(20.0, sr * 0.45) / sr
                val cosW = cos(w0)
                val sinW = sin(w0)
                val alpha = (sinW * 0.5) * sqrt((a + 1.0 / a) * (1.0 / slope - 1.0) + 2.0)
                val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
                val a0 = (a + 1.0) - (a - 1.0) * cosW + twoSqrtAAlpha
                return Biquad(
                    b0 = (a * ((a + 1.0) + (a - 1.0) * cosW + twoSqrtAAlpha) / a0).toFloat(),
                    b1 = (-2.0 * a * ((a - 1.0) + (a + 1.0) * cosW) / a0).toFloat(),
                    b2 = (a * ((a + 1.0) + (a - 1.0) * cosW - twoSqrtAAlpha) / a0).toFloat(),
                    a1 = (2.0 * ((a - 1.0) - (a + 1.0) * cosW) / a0).toFloat(),
                    a2 = ((a + 1.0) - (a - 1.0) * cosW - twoSqrtAAlpha).div(a0).toFloat()
                )
            }
        }
    }
}
