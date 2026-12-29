package com.pulsecine.app.dsp

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Second-order Butterworth biquad filter (12 dB/oct rolloff) for clean band isolation.
 */
private class BiquadLowPass {
    private var b0 = 0f
    private var b1 = 0f
    private var b2 = 0f
    private var a1 = 0f
    private var a2 = 0f
    private var z1 = 0f
    private var z2 = 0f

    fun configure(cutoffHz: Float, sampleRateHz: Float, q: Float = 0.7071f) {
        val omega = (2.0 * PI * cutoffHz / sampleRateHz).toFloat()
        val sn = sin(omega)
        val cs = cos(omega)
        val alpha = sn / (2f * q)
        val norm = 1f / (1f + alpha)
        b0 = ((1f - cs) * 0.5f) * norm
        b1 = (1f - cs) * norm
        b2 = b0
        a1 = (-2f * cs) * norm
        a2 = (1f - alpha) * norm
        reset()
    }

    fun process(x: Float): Float {
        val y = b0 * x + z1
        z1 = b1 * x - a1 * y + z2
        z2 = b2 * x - a2 * y
        return y
    }

    fun reset() {
        z1 = 0f
        z2 = 0f
    }
}

/**
 * Real-time audio-to-haptics DSP with strict silence gating and true sub-bass isolation.
 * Uses a 2nd-order 80 Hz low-pass so male speech (90-200 Hz) does not leak as rumble,
 * and enforces a non-zero resting gap between bursts to prevent continuous motor drone.
 */
class AudioToHapticProcessor {

    private val subLp = BiquadLowPass()       // < 80 Hz (explosions, sub drops, heavy growl)
    private val punchLp = BiquadLowPass()     // < 190 Hz (kick/impact body)
    private val voiceLowLp = BiquadLowPass()  // < 260 Hz (subtracted from voiceHigh)
    private val voiceHighLp = BiquadLowPass() // < 3000 Hz (dialogue presence)
    private val rpmLp = BiquadLowPass()       // < 1300 Hz (engine whine sharpness cue)

    private var windowSamples = 1440 // ~30 ms at 48 kHz
    private var count = 0
    private var sumSqSub = 0f
    private var sumSqPunch = 0f
    private var sumSqVoice = 0f
    private var sumSqRpm = 0f
    private var sumSqTotal = 0f

    // Adaptive reference anchored above ambient room noise so quiet scenes stay at 0
    private var adaptivePeak = 0.24f
    private var prevSubRms = 0f
    private var prevPunchRms = 0f
    private var smoothedIntensity = 0f
    private var smoothedSharpness = 0.3f
    private var lastTransientMs = 0L

    fun configure(sampleRateHz: Int) {
        val sr = sampleRateHz.coerceIn(8000, 192000).toFloat()
        subLp.configure(80f, sr)
        punchLp.configure(190f, sr)
        voiceLowLp.configure(260f, sr)
        voiceHighLp.configure(3000f, sr)
        rpmLp.configure(1300f, sr)
        windowSamples = (sr * 0.030f).toInt().coerceAtLeast(320)
        reset()
    }

    fun reset() {
        subLp.reset()
        punchLp.reset()
        voiceLowLp.reset()
        voiceHighLp.reset()
        rpmLp.reset()
        count = 0
        sumSqSub = 0f
        sumSqPunch = 0f
        sumSqVoice = 0f
        sumSqRpm = 0f
        sumSqTotal = 0f
        adaptivePeak = 0.24f
        prevSubRms = 0f
        prevPunchRms = 0f
        smoothedIntensity = 0f
        smoothedSharpness = 0.3f
        lastTransientMs = 0L
    }

    fun processMono(
        samples: FloatArray,
        sampleCount: Int,
        settings: HapticSettings,
        nowMs: Long,
        onFrame: (HapticFrame) -> Unit
    ) {
        for (i in 0 until sampleCount) {
            val x = samples[i].coerceIn(-1f, 1f)

            val sub = subLp.process(x)
            val punchAll = punchLp.process(x)
            val punch = punchAll - sub * 0.55f
            val voice = voiceHighLp.process(x) - voiceLowLp.process(x)
            val rpm = rpmLp.process(x) - sub

            sumSqSub += sub * sub
            sumSqPunch += punch * punch
            sumSqVoice += voice * voice
            sumSqRpm += rpm * rpm
            sumSqTotal += x * x
            count++

            if (count >= windowSamples) {
                onFrame(finalizeWindow(settings, nowMs))
            }
        }
    }

    private fun finalizeWindow(settings: HapticSettings, nowMs: Long): HapticFrame {
        val inv = 1f / max(1, count)
        val subRms = sqrt(sumSqSub * inv)
        val punchRms = sqrt(sumSqPunch * inv)
        val voiceRms = sqrt(sumSqVoice * inv)
        val rpmRms = sqrt(sumSqRpm * inv)
        val totalRms = sqrt(sumSqTotal * inv)

        count = 0
        sumSqSub = 0f
        sumSqPunch = 0f
        sumSqVoice = 0f
        sumSqRpm = 0f
        sumSqTotal = 0f

        val mode = settings.mode
        val feel = settings.feel

        // Map user sensitivity slider [0..1] to threshold multiplier [1.35..0.60]
        val sensScale = 1.35f - settings.sensitivity.coerceIn(0f, 1f) * 0.75f
        val silenceFloor = feel.absSilenceRms * sensScale

        // Hard silence gate: calm scenes, quiet ambience, pauses -> guaranteed 0
        if (totalRms < silenceFloor && subRms < silenceFloor * 0.65f) {
            smoothedIntensity *= 0.25f
            if (smoothedIntensity < 0.04f) smoothedIntensity = 0f
            prevSubRms *= 0.6f
            prevPunchRms *= 0.6f
            return HapticFrame(timestampMs = nowMs)
        }

        // Slow adaptive peak with high minimum floor (0.20) so silence doesn't get boosted
        val peakRef = max(subRms * 1.15f, punchRms * 0.85f)
        adaptivePeak = if (peakRef > adaptivePeak) {
            adaptivePeak * 0.82f + peakRef * 0.18f
        } else {
            max(0.20f, adaptivePeak * 0.994f)
        }

        val normSub = (subRms / adaptivePeak).coerceIn(0f, 1.35f)
        val normPunch = (punchRms / adaptivePeak).coerceIn(0f, 1.35f)

        // Dialogue suppression: compare voice band (260-3000 Hz) against real sub-bass (< 80 Hz)
        val speechRatio = voiceRms / (subRms * 1.35f + punchRms * 0.45f + 0.01f)
        val isSpeechGated = settings.speechSuppression &&
            mode.defaultSpeechSuppression &&
            speechRatio > 1.15f &&
            subRms < adaptivePeak * 0.65f

        // Detect positive low-end onset (bass drops, explosions, gear shifts, kick drums)
        val deltaSub = max(0f, subRms - prevSubRms)
        val deltaPunch = max(0f, punchRms - prevPunchRms)
        prevSubRms = prevSubRms * 0.45f + subRms * 0.55f
        prevPunchRms = prevPunchRms * 0.45f + punchRms * 0.55f

        val combinedDelta = max(deltaSub * 1.35f, deltaPunch * 0.85f)
        val normDelta = (combinedDelta / max(0.055f, adaptivePeak * 0.50f)) * mode.attackGain
        val onsetThreshold = feel.onsetRatioThreshold * sensScale

        val cooldown = max(mode.transientCooldownMs, feel.minGapBetweenBurstsMs + 25L)
        val canFireHit = (nowMs - lastTransientMs) >= cooldown
        val impactStrength = if (
            canFireHit &&
            !isSpeechGated &&
            normDelta >= onsetThreshold &&
            max(subRms, punchRms) > silenceFloor * 0.80f
        ) {
            lastTransientMs = nowMs
            ((normDelta - onsetThreshold * 0.35f) * 0.95f).coerceIn(0.28f, 1.0f)
        } else {
            0f
        }

        // Rumble bed (disabled completely in PUNCHY_ONLY unless true heavy sub-bass surges)
        val relativeFloor = (feel.minRelativeFloor * sensScale).coerceIn(0.20f, 0.92f)
        val rawRumble = if (feel.allowContinuousRumble) {
            val energy = (normSub * mode.rumbleWeight + normPunch * 0.22f).coerceIn(0f, 1f)
            if (isSpeechGated || energy < relativeFloor) 0f
            else ((energy - relativeFloor) / (1f - relativeFloor)).coerceIn(0f, 1f)
        } else {
            // In Punchy Only mode, only allow extreme sub-bass surges (> 0.82 normSub) through
            if (!isSpeechGated && normSub > (0.82f * sensScale).coerceIn(0.55f, 1.08f)) {
                ((normSub - 0.72f) * 1.4f).coerceIn(0f, 0.65f)
            } else {
                0f
            }
        }

        val combined = max(rawRumble, impactStrength * mode.impactWeight)
        val shaped = (combined * combined).coerceIn(0f, 1f) // quadratic curve: calm stays quiet, big hits slam
        val scaled = (shaped * settings.intensity * mode.maxIntensity).coerceIn(0f, 1f)

        smoothedIntensity = if (scaled > smoothedIntensity) {
            scaled
        } else {
            smoothedIntensity * 0.35f + scaled * 0.65f
        }
        if (smoothedIntensity < 0.05f) smoothedIntensity = 0f

        val rpmRatio = (rpmRms / (subRms + rpmRms + 0.01f)).coerceIn(0f, 1f)
        val targetSharpness = (0.14f + rpmRatio * 0.50f + mode.sharpnessBoost + impactStrength * 0.30f)
            .coerceIn(0.05f, 1.0f)
        smoothedSharpness = smoothedSharpness * 0.45f + targetSharpness * 0.55f

        return HapticFrame(
            intensity = smoothedIntensity,
            sharpness = smoothedSharpness,
            impactStrength = if (impactStrength > 0f) (impactStrength * settings.intensity).coerceIn(0f, 1f) else 0f,
            bassEnergy = normSub.coerceIn(0f, 1f),
            midEnergy = rpmRatio,
            isSpeechGated = isSpeechGated,
            isTableMuted = false,
            timestampMs = nowMs
        )
    }
}
