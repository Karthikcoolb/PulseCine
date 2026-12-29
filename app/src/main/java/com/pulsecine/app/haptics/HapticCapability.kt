package com.pulsecine.app.haptics

import android.content.Context
import android.media.audiofx.HapticGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

enum class HapticTier(val badge: String, val detail: String) {
    PWLE_ENVELOPE(
        badge = "Tier 1 · Android 16 PWLE",
        detail = "Native intensity + sharpness envelopes"
    ),
    PRIMITIVES_AND_WAVEFORM(
        badge = "Tier 2 · Primitives + Waveform",
        detail = "Crisp X-axis taps + amplitude waveforms"
    ),
    AMPLITUDE_WAVEFORM(
        badge = "Tier 3 · Amplitude Waveform",
        detail = "Variable-strength vibration motor"
    ),
    BASIC_PULSE(
        badge = "Tier 4 · Basic Pulse",
        detail = "Standard on/off vibration motor"
    ),
    NONE(
        badge = "No Vibrator",
        detail = "Hardware vibrator not detected"
    )
}

data class HapticCapability(
    val deviceModel: String,
    val androidVersionLabel: String,
    val apiLevel: Int,
    val hasVibrator: Boolean,
    val hasAmplitudeControl: Boolean,
    val supportsPrimitives: Boolean,
    val supportedPrimitiveIds: Set<Int>,
    val supportsEnvelopeEffects: Boolean,
    val supportsHardwareHapticGenerator: Boolean,
    val minEnvelopePointDurationMs: Long,
    val tier: HapticTier
) {
    companion object {
        fun getVibrator(context: Context): Vibrator? {
            return try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                    manager?.defaultVibrator
                        ?: run {
                            @Suppress("DEPRECATION")
                            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                        }
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
            } catch (_: Throwable) {
                null
            }
        }

        fun detect(context: Context): HapticCapability {
            val vibrator = getVibrator(context)
            val model = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}"
            val api = Build.VERSION.SDK_INT
            val androidLabel = "Android ${Build.VERSION.RELEASE} (API $api)"

            val hasVib = try {
                vibrator?.hasVibrator() == true
            } catch (_: Throwable) {
                false
            }
            val hwGenSupported = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                try {
                    HapticGenerator.isAvailable()
                } catch (_: Throwable) {
                    false
                }
            } else {
                false
            }

            if (vibrator == null || !hasVib) {
                return HapticCapability(
                    deviceModel = model,
                    androidVersionLabel = androidLabel,
                    apiLevel = api,
                    hasVibrator = false,
                    hasAmplitudeControl = false,
                    supportsPrimitives = false,
                    supportedPrimitiveIds = emptySet(),
                    supportsEnvelopeEffects = false,
                    supportsHardwareHapticGenerator = hwGenSupported,
                    minEnvelopePointDurationMs = 20L,
                    tier = HapticTier.NONE
                )
            }

            val hasAmp = try {
                vibrator.hasAmplitudeControl()
            } catch (_: Throwable) {
                false
            }

            val candidatePrimitives = mutableListOf<Int>()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                candidatePrimitives += listOf(
                    VibrationEffect.Composition.PRIMITIVE_CLICK,
                    VibrationEffect.Composition.PRIMITIVE_TICK,
                    VibrationEffect.Composition.PRIMITIVE_QUICK_RISE,
                    VibrationEffect.Composition.PRIMITIVE_QUICK_FALL
                )
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                candidatePrimitives += listOf(
                    VibrationEffect.Composition.PRIMITIVE_THUD,
                    VibrationEffect.Composition.PRIMITIVE_LOW_TICK,
                    VibrationEffect.Composition.PRIMITIVE_SPIN
                )
            }

            val supportedIds = mutableSetOf<Int>()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && candidatePrimitives.isNotEmpty()) {
                try {
                    val flags = vibrator.arePrimitivesSupported(*candidatePrimitives.toIntArray())
                    for (i in candidatePrimitives.indices) {
                        if (i < flags.size && flags[i]) {
                            supportedIds.add(candidatePrimitives[i])
                        }
                    }
                } catch (_: Throwable) {
                }
            }

            var envSupported = false
            var minEnvMs = 20L
            if (Build.VERSION.SDK_INT >= 36) {
                try {
                    envSupported = vibrator.areEnvelopeEffectsSupported()
                    if (envSupported) {
                        val info = vibrator.envelopeEffectInfo
                        minEnvMs = info.minControlPointDurationMillis.coerceIn(10L, 40L)
                    }
                } catch (_: Throwable) {
                    envSupported = false
                }
            }

            val tier = when {
                envSupported -> HapticTier.PWLE_ENVELOPE
                supportedIds.isNotEmpty() -> HapticTier.PRIMITIVES_AND_WAVEFORM
                hasAmp -> HapticTier.AMPLITUDE_WAVEFORM
                else -> HapticTier.BASIC_PULSE
            }

            return HapticCapability(
                deviceModel = model,
                androidVersionLabel = androidLabel,
                apiLevel = api,
                hasVibrator = true,
                hasAmplitudeControl = hasAmp,
                supportsPrimitives = supportedIds.isNotEmpty(),
                supportedPrimitiveIds = supportedIds,
                supportsEnvelopeEffects = envSupported,
                supportsHardwareHapticGenerator = hwGenSupported,
                minEnvelopePointDurationMs = minEnvMs,
                tier = tier
            )
        }
    }
}
