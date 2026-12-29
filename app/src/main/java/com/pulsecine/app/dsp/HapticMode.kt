package com.pulsecine.app.dsp

enum class HapticMode(
    val displayName: String,
    val subtitle: String,
    val rumbleWeight: Float,
    val impactWeight: Float,
    val sharpnessBoost: Float,
    val noiseGate: Float,
    val attackGain: Float,
    val defaultSpeechSuppression: Boolean,
    val maxIntensity: Float,
    val transientCooldownMs: Long
) {
    CINEMA(
        displayName = "Cinema",
        subtitle = "Deep rumbles + crisp impacts",
        rumbleWeight = 0.78f,
        impactWeight = 1.0f,
        sharpnessBoost = 0.15f,
        noiseGate = 0.08f,
        attackGain = 1.25f,
        defaultSpeechSuppression = true,
        maxIntensity = 1.0f,
        transientCooldownMs = 85L
    ),
    F1_RACING(
        displayName = "F1 Racing",
        subtitle = "RPM sharpness + exhaust growl",
        rumbleWeight = 0.90f,
        impactWeight = 0.95f,
        sharpnessBoost = 0.35f,
        noiseGate = 0.055f,
        attackGain = 1.15f,
        defaultSpeechSuppression = true,
        maxIntensity = 1.0f,
        transientCooldownMs = 65L
    ),
    MUSIC(
        displayName = "Music",
        subtitle = "Punchy beat-synced pulses",
        rumbleWeight = 0.65f,
        impactWeight = 1.1f,
        sharpnessBoost = 0.25f,
        noiseGate = 0.09f,
        attackGain = 1.35f,
        defaultSpeechSuppression = false,
        maxIntensity = 0.95f,
        transientCooldownMs = 95L
    ),
    SUBTLE(
        displayName = "Subtle",
        subtitle = "Gentle background immersion",
        rumbleWeight = 0.55f,
        impactWeight = 0.65f,
        sharpnessBoost = 0.05f,
        noiseGate = 0.11f,
        attackGain = 0.90f,
        defaultSpeechSuppression = true,
        maxIntensity = 0.55f,
        transientCooldownMs = 110L
    )
}

data class HapticSettings(
    val enabled: Boolean = true,
    val mode: HapticMode = HapticMode.F1_RACING,
    val intensity: Float = 0.85f,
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
