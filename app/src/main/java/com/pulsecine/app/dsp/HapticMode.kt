package com.pulsecine.app.dsp

enum class HapticFeel(
    val displayName: String,
    val subtitle: String,
    val allowContinuousRumble: Boolean,
    val absSilenceRms: Float,
    val minRelativeFloor: Float,
    val onsetRatioThreshold: Float,
    val minGapBetweenBurstsMs: Long,
    val maxBurstDurationMs: Long
) {
    PUNCHY_ONLY(
        displayName = "Punchy Only",
        subtitle = "Silent during calm scenes; fires only on real hits",
        allowContinuousRumble = false,
        absSilenceRms = 0.045f,
        minRelativeFloor = 0.62f,
        onsetRatioThreshold = 0.72f,
        minGapBetweenBurstsMs = 95L,
        maxBurstDurationMs = 38L
    ),
    BALANCED(
        displayName = "Balanced",
        subtitle = "Clean hits plus light sub-bass rumble",
        allowContinuousRumble = true,
        absSilenceRms = 0.030f,
        minRelativeFloor = 0.44f,
        onsetRatioThreshold = 0.54f,
        minGapBetweenBurstsMs = 70L,
        maxBurstDurationMs = 46L
    ),
    IMMERSIVE(
        displayName = "Immersive",
        subtitle = "Stronger rumble bed for racing & action",
        allowContinuousRumble = true,
        absSilenceRms = 0.020f,
        minRelativeFloor = 0.30f,
        onsetRatioThreshold = 0.42f,
        minGapBetweenBurstsMs = 58L,
        maxBurstDurationMs = 52L
    )
}

enum class HapticEngineMode(val displayName: String, val subtitle: String) {
    SMART_DSP("Smart DSP", "2nd-order sub-bass & impact filter"),
    HARDWARE_ACCEL("HW Accel", "Android audio-coupled HapticGenerator")
}

enum class HapticMode(
    val displayName: String,
    val subtitle: String,
    val rumbleWeight: Float,
    val impactWeight: Float,
    val sharpnessBoost: Float,
    val attackGain: Float,
    val defaultSpeechSuppression: Boolean,
    val maxIntensity: Float,
    val transientCooldownMs: Long
) {
    CINEMA(
        displayName = "Cinema",
        subtitle = "Impacts & low booms",
        rumbleWeight = 0.75f,
        impactWeight = 1.0f,
        sharpnessBoost = 0.12f,
        attackGain = 1.15f,
        defaultSpeechSuppression = true,
        maxIntensity = 1.0f,
        transientCooldownMs = 115L
    ),
    F1_RACING(
        displayName = "Racing",
        subtitle = "RPM & exhaust shifts",
        rumbleWeight = 0.88f,
        impactWeight = 0.95f,
        sharpnessBoost = 0.32f,
        attackGain = 1.10f,
        defaultSpeechSuppression = true,
        maxIntensity = 1.0f,
        transientCooldownMs = 85L
    ),
    MUSIC(
        displayName = "Music",
        subtitle = "Kick & bass drops",
        rumbleWeight = 0.65f,
        impactWeight = 1.08f,
        sharpnessBoost = 0.22f,
        attackGain = 1.25f,
        defaultSpeechSuppression = true,
        maxIntensity = 0.95f,
        transientCooldownMs = 120L
    ),
    SUBTLE(
        displayName = "Subtle",
        subtitle = "Light accents only",
        rumbleWeight = 0.45f,
        impactWeight = 0.60f,
        sharpnessBoost = 0.05f,
        attackGain = 0.90f,
        defaultSpeechSuppression = true,
        maxIntensity = 0.55f,
        transientCooldownMs = 150L
    )
}

data class HapticSettings(
    val enabled: Boolean = true,
    val feel: HapticFeel = HapticFeel.PUNCHY_ONLY,
    val engineMode: HapticEngineMode = HapticEngineMode.SMART_DSP,
    val mode: HapticMode = HapticMode.CINEMA,
    val intensity: Float = 0.80f,
    val sensitivity: Float = 0.50f, // 0 = strictest (biggest hits only), 1 = most sensitive
    val bluetoothDelayMs: Int = 0,
    val speechSuppression: Boolean = true,
    val tableAutoMute: Boolean = true
)

data class HapticFrame(
    val intensity: Float = 0f,
    val sharpness: Float = 0.3f,
    val impactStrength: Float = 0f,
    val bassEnergy: Float = 0f,
    val midEnergy: Float = 0f,
    val isSpeechGated: Boolean = false,
    val isTableMuted: Boolean = false,
    val timestampMs: Long = 0L
)
