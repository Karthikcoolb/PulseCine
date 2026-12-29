package com.pulsecine.app.dsp

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Lightweight, real-time audio-to-haptics DSP processor inspired by cinematic haptic authoring.
 * Separates sub-bass rumble, impact punch, engine/RPM texture, and human dialogue bands.
 */
class AudioToHapticProcessor {

    private var sampleRate = 48000f

    // Simple one-pole filters for fast, allocation-free band splitting
    private var lpSub = 0f       // < ~120 Hz (explosions, exhaust rumble)
    private var lpPunch = 0f     // < ~320 Hz (kick drum, crash punch, gear shifts)
    private var lpVoiceLow = 0f  // < ~350 Hz (subtracted to isolate speech band)
    private var lpVoiceHigh = 0f // < ~2600 Hz (dialogue presence)
    private var lpRpmHigh = 0f   // < ~1400 Hz (F1 engine whine/texture)

    private var aSub = 0.015f
    private var aPunch = 0.041f
    private var aVoiceLow = 0.045f
    private var aVoiceHigh = 0.29f
    private var aRpmHigh = 0.17f

    // Window accumulator (~25 ms hop -> 40 Hz haptic stream)
    private var windowSamples = 1200
    private var count = 0
    private var sumSqSub = 0f
    private var sumSqPunch = 0f
    private var sumSqVoice = 0f
    private var sumSqRpm = 0f
    private var sumSqTotal = 0f

    // Adaptive gain & onset tracking
    private var adaptivePeak = 0.12f
    private var prevPunchRms = 0f
    private var smoothedIntensity = 0f
    private var smoothedSharpness = 0.3f
    private var lastTransientMs = 0L

    fun configure(sampleRateHz: Int) {
        val sr = sampleRateHz.coerceIn(8000, 192000).toFloat()
        sampleRate = sr
        aSub = onePoleCoeff(120f, sr)
        aPunch = onePoleCoeff(320f, sr)
        aVoiceLow = onePoleCoeff(350f, sr)
        aVoiceHigh = onePoleCoeff(2600f, sr)
        aRpmHigh = onePoleCoeff(1400f, sr)
        windowSamples = (sr * 0.025f).toInt().coerceAtLeast(256)
        reset()
    }

    fun reset() {
        lpSub = 0f
        lpPunch = 0f
        lpVoiceLow = 0f
        lpVoiceHigh = 0f
        lpRpmHigh = 0f
        count = 0
        sumSqSub = 0f
        sumSqPunch = 0f
        sumSqVoice = 0f
        sumSqRpm = 0f
        sumSqTotal = 0f
        adaptivePeak = 0.12f
        prevPunchRms = 0f
        smoothedIntensity = 0f
        smoothedSharpness = 0.3f
        lastTransientMs = 0L
    }

    /**
     * Feeds normalized mono samples in [-1f, 1f]. Invokes [onFrame] every ~25 ms window.
     */
    fun processMono(
        samples: FloatArray,
        sampleCount: Int,
        settings: HapticSettings,
        nowMs: Long,
        onFrame: (HapticFrame) -> Unit
    ) {
        for (i in 0 until sampleCount) {
            val x = samples[i].coerceIn(-1f, 1f)

            lpSub += aSub * (x - lpSub)
            lpPunch += aPunch * (x - lpPunch)
            lpVoiceLow += aVoiceLow * (x - lpVoiceLow)
            lpVoiceHigh += aVoiceHigh * (x - lpVoiceHigh)
            lpRpmHigh += aRpmHigh * (x - lpRpmHigh)

            val sub = lpSub
            val punch = lpPunch - lpSub * 0.35f
            val voice = lpVoiceHigh - lpVoiceLow
            val rpmBand = lpRpmHigh - lpSub

            sumSqSub += sub * sub
            sumSqPunch += punch * punch
            sumSqVoice += voice * voice
            sumSqRpm += rpmBand * rpmBand
            sumSqTotal += x * x
            count++

            if (count >= windowSamples) {
                val frame = finalizeWindow(settings, nowMs)
                onFrame(frame)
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

        // AGC-lite adaptive peak tracker so quiet trailers & loud movies both feel punchy
        val energyRef = max(subRms, punchRms * 0.9f)
        adaptivePeak = if (energyRef > adaptivePeak) {
            adaptivePeak * 0.85f + energyRef * 0.15f
        } else {
            max(0.08f, adaptivePeak * 0.996f)
        }

        val normSub = (subRms / adaptivePeak).coerceIn(0f, 1.3f)
        val normPunch = (punchRms / adaptivePeak).coerceIn(0f, 1.3f)
        val normTotal = (totalRms / max(0.10f, adaptivePeak * 1.15f)).coerceIn(0f, 1.2f)

        // Dialogue suppression: when speech band strongly dominates low-end & punch, gate softly
        val speechRatio = voiceRms / (subRms + punchRms * 0.75f + 0.004f)
        val isSpeechGated = settings.speechSuppression &&
            mode.defaultSpeechSuppression &&
            speechRatio > 1.45f &&
            subRms < adaptivePeak * 0.55f

        val speechGateFactor = when {
            !isSpeechGated -> 1.0f
            speechRatio > 2.4f -> 0.08f
            else -> 0.25f
        }

        // Transient / onset detector (positive energy jump in punch + sub)
        val deltaPunch = max(0f, punchRms - prevPunchRms)
        prevPunchRms = prevPunchRms * 0.45f + punchRms * 0.55f
        val normDelta = (deltaPunch / max(0.03f, adaptivePeak * 0.55f)) * mode.attackGain

        val canTriggerTransient = (nowMs - lastTransientMs) >= mode.transientCooldownMs
        val impactStrength = if (canTriggerTransient && normDelta > 0.48f && (!isSpeechGated || normDelta > 1.05f)) {
            lastTransientMs = nowMs
            (normDelta * 0.85f).coerceIn(0.2f, 1.0f)
        } else {
            0f
        }

        // Combine rumble + impact into raw target intensity
        val rumble = (normSub * mode.rumbleWeight + normPunch * 0.30f).coerceIn(0f, 1f)
        val rawCombined = max(rumble, impactStrength * mode.impactWeight) * speechGateFactor

        // Apply soft noise gate
        val gated = if (rawCombined < mode.noiseGate) {
            0f
        } else {
            ((rawCombined - mode.noiseGate) / (1f - mode.noiseGate)).coerceIn(0f, 1f)
        }

        // Slight exponential curve makes low moments calm & explosions massive
        val curved = (gated * (0.45f + 0.55f * gated)).coerceIn(0f, 1f)
        val scaled = (curved * settings.intensity * mode.maxIntensity).coerceIn(0f, 1f)

        // Smooth attack fast, decay gently
        smoothedIntensity = if (scaled > smoothedIntensity) {
            smoothedIntensity * 0.22f + scaled * 0.78f
        } else {
            smoothedIntensity * 0.55f + scaled * 0.45f
        }
        if (smoothedIntensity < 0.02f) smoothedIntensity = 0f

        // Sharpness: in F1 mode, mid/high engine texture drives continuous RPM crispness
        val rpmRatio = (rpmRms / (subRms + rpmRms + 0.005f)).coerceIn(0f, 1f)
        val targetSharpness = (0.12f + rpmRatio * 0.58f + mode.sharpnessBoost + impactStrength * 0.32f)
            .coerceIn(0.05f, 1.0f)
        smoothedSharpness = smoothedSharpness * 0.45f + targetSharpness * 0.55f

        return HapticFrame(
            intensity = smoothedIntensity,
            sharpness = smoothedSharpness,
            impactStrength = (impactStrength * settings.intensity * speechGateFactor).coerceIn(0f, 1f),
            bassEnergy = normSub.coerceIn(0f, 1f),
            midEnergy = (normTotal * abs(rpmRatio)).coerceIn(0f, 1f),
            isSpeechGated = isSpeechGated,
            isTableMuted = false,
            timestampMs = nowMs
        )
    }

    private fun onePoleCoeff(cutoffHz: Float, sampleRateHz: Float): Float {
        val rc = 1.0f / (2.0f * PI.toFloat() * cutoffHz)
        val dt = 1.0f / sampleRateHz
        return (dt / (rc + dt)).coerceIn(0.001f, 0.99f)
    }
}
