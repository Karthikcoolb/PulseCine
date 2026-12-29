package com.pulsecine.app.haptics

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import com.pulsecine.app.dsp.HapticFrame
import com.pulsecine.app.dsp.HapticSettings
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Tiered hardware haptic driver tailored for modern X-axis linear motors (e.g., Poco F6)
 * on Android 16 (PWLE BasicEnvelopeBuilder) with safe fallbacks down to Android 8.0.
 */
class TieredHapticEngine(context: Context) : SensorEventListener {

    private val appContext = context.applicationContext
    private val vibrator: Vibrator? = HapticCapability.getVibrator(appContext)
    val capability: HapticCapability = HapticCapability.detect(appContext)

    private val sensorManager: SensorManager? =
        appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val workerThread = HandlerThread("PulseCine-Haptics").apply { start() }
    private val handler = Handler(workerThread.looper)

    @Volatile
    private var isFlatAndStill = false
    private var flatSinceMs = 0L
    private var prevAccelMag = 9.81f
    private var sensorRegistered = false

    @Volatile
    private var lastFrameSentMs = 0L
    @Volatile
    private var envelopeRuntimeDisabled = false

    private val mediaVibrationAttributes: VibrationAttributes? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            VibrationAttributes.Builder()
                .setUsage(VibrationAttributes.USAGE_MEDIA)
                .build()
        } else {
            null
        }
    }

    @Suppress("DEPRECATION")
    private val legacyAudioAttributes: AudioAttributes by lazy {
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
    }

    fun startSensors() {
        val sm = sensorManager ?: return
        if (!sensorRegistered && accelerometer != null) {
            sm.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_NORMAL)
            sensorRegistered = true
        }
    }

    fun stopSensors() {
        if (sensorRegistered) {
            sensorManager?.unregisterListener(this)
            sensorRegistered = false
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val mag = sqrt(x * x + y * y + z * z)
        val delta = abs(mag - prevAccelMag)
        prevAccelMag = mag

        // Detect phone resting face-up/face-down on a flat desk with almost zero hand micro-motion
        val flat = abs(x) < 1.3f && abs(y) < 1.3f && abs(z) > 8.6f && delta < 0.16f
        val now = System.currentTimeMillis()
        if (flat) {
            if (flatSinceMs == 0L) flatSinceMs = now
            if (now - flatSinceMs > 1800L) {
                isFlatAndStill = true
            }
        } else {
            flatSinceMs = 0L
            isFlatAndStill = false
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    fun submitFrame(frame: HapticFrame, settings: HapticSettings, onEffectiveFrame: ((HapticFrame) -> Unit)? = null) {
        if (!capability.hasVibrator) return
        if (!settings.enabled) return

        val mutedByTable = settings.tableAutoMute && isFlatAndStill
        val effectiveFrame = if (mutedByTable) {
            frame.copy(intensity = 0f, impactStrength = 0f, isTableMuted = true)
        } else {
            frame
        }
        onEffectiveFrame?.invoke(effectiveFrame)

        if (mutedByTable) return
        if (effectiveFrame.intensity < 0.04f && effectiveFrame.impactStrength < 0.12f) return

        val delay = settings.bluetoothDelayMs.toLong().coerceIn(0L, 450L)
        if (delay > 0L) {
            handler.postDelayed({ dispatchFrame(effectiveFrame) }, delay)
        } else {
            handler.post { dispatchFrame(effectiveFrame) }
        }
    }

    fun playAhapEvent(
        intensity: Float,
        sharpness: Float,
        durationMs: Long,
        isTransient: Boolean,
        settings: HapticSettings
    ) {
        if (!capability.hasVibrator || !settings.enabled) return
        if (settings.tableAutoMute && isFlatAndStill) return

        val scaled = (intensity * settings.intensity).coerceIn(0f, 1f)
        if (scaled < 0.03f) return

        val delay = settings.bluetoothDelayMs.toLong().coerceIn(0L, 450L)
        handler.postDelayed({
            if (isTransient) {
                triggerImpact(scaled, sharpness)
            } else {
                triggerEnvelopeSegment(scaled, sharpness, durationMs.coerceIn(30L, 900L))
            }
        }, delay)
    }

    private fun dispatchFrame(frame: HapticFrame) {
        val now = System.currentTimeMillis()
        // Rate-limit Binder IPC so motor feels fluid without choking Android's vibrator service
        if (frame.impactStrength > 0.25f) {
            if (now - lastFrameSentMs < 35L) return
            lastFrameSentMs = now
            triggerImpact(frame.impactStrength, frame.sharpness)
            return
        }

        if (now - lastFrameSentMs < 38L) return
        lastFrameSentMs = now
        triggerEnvelopeSegment(frame.intensity, frame.sharpness, 46L)
    }

    private fun triggerImpact(strength: Float, sharpness: Float) {
        val clamped = strength.coerceIn(0.08f, 1f)
        // Prefer crisp X-axis primitives on Tier 1/2
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && capability.supportsPrimitives) {
            val primitiveId = pickBestPrimitive(sharpness)
            if (primitiveId != null) {
                try {
                    val effect = VibrationEffect.startComposition()
                        .addPrimitive(primitiveId, clamped)
                        .compose()
                    vibrate(effect)
                    return
                } catch (_: Throwable) {
                    // Fall through to envelope / waveform
                }
            }
        }
        triggerEnvelopeSegment(clamped, sharpness.coerceAtLeast(0.6f), 36L)
    }

    private fun triggerEnvelopeSegment(intensity: Float, sharpness: Float, durationMs: Long) {
        val amp = intensity.coerceIn(0f, 1f)
        if (amp < 0.03f) return

        // Tier 1: Android 16 (API 36) BasicEnvelopeBuilder PWLE
        if (Build.VERSION.SDK_INT >= 36 && capability.supportsEnvelopeEffects && !envelopeRuntimeDisabled) {
            try {
                val minStep = capability.minEnvelopePointDurationMs.coerceAtLeast(12L)
                val attackMs = maxOf(minStep, (durationMs * 0.35f).toLong())
                val releaseMs = maxOf(minStep, durationMs - attackMs)
                val effect = VibrationEffect.BasicEnvelopeBuilder()
                    .setInitialSharpness(sharpness.coerceIn(0.05f, 1f))
                    .addControlPoint(amp, sharpness.coerceIn(0.05f, 1f), attackMs)
                    .addControlPoint(0f, sharpness.coerceIn(0.05f, 1f) * 0.85f, releaseMs)
                    .build()
                vibrate(effect)
                return
            } catch (_: Throwable) {
                // Disable PWLE if vendor ROM throws unexpected exception & fall back cleanly
                envelopeRuntimeDisabled = true
            }
        }

        // Tier 2 / 3: Amplitude-modulated waveform (ramps smoothly to 0 to reduce audible buzz)
        if (capability.hasAmplitudeControl) {
            val aPeak = (amp * 255f).roundToInt().coerceIn(22, 255)
            val aTail = (aPeak * 0.38f).roundToInt().coerceIn(10, 255)
            val attack = (durationMs * 0.45f).toLong().coerceAtLeast(12L)
            val decay = (durationMs * 0.35f).toLong().coerceAtLeast(10L)
            val tail = 10L
            val effect = VibrationEffect.createWaveform(
                longArrayOf(attack, decay, tail),
                intArrayOf(aPeak, aTail, 0),
                -1
            )
            vibrate(effect)
        } else {
            // Tier 4: Simple on/off pulse for ERM motors
            val onMs = (durationMs * amp).toLong().coerceIn(15L, 55L)
            vibrate(VibrationEffect.createOneShot(onMs, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    private fun pickBestPrimitive(sharpness: Float): Int? {
        val ids = capability.supportedPrimitiveIds
        return when {
            sharpness > 0.72f && VibrationEffect.Composition.PRIMITIVE_CLICK in ids ->
                VibrationEffect.Composition.PRIMITIVE_CLICK
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                sharpness < 0.45f && VibrationEffect.Composition.PRIMITIVE_THUD in ids ->
                VibrationEffect.Composition.PRIMITIVE_THUD
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                VibrationEffect.Composition.PRIMITIVE_LOW_TICK in ids ->
                VibrationEffect.Composition.PRIMITIVE_LOW_TICK
            VibrationEffect.Composition.PRIMITIVE_TICK in ids ->
                VibrationEffect.Composition.PRIMITIVE_TICK
            else -> ids.firstOrNull()
        }
    }

    private fun vibrate(effect: VibrationEffect) {
        val vib = vibrator ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = mediaVibrationAttributes
                if (attrs != null) {
                    vib.vibrate(effect, attrs)
                } else {
                    vib.vibrate(effect)
                }
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(effect, legacyAudioAttributes)
            }
        } catch (_: Throwable) {
            // Never crash playback due to vendor haptic service glitches
        }
    }

    fun cancel() {
        handler.removeCallbacksAndMessages(null)
        try {
            vibrator?.cancel()
        } catch (_: Throwable) {
        }
    }

    fun release() {
        stopSensors()
        cancel()
        workerThread.quitSafely()
    }

    // ---- Instant Demo Showcase (so user can feel Poco F6's motor in 1 tap!) ----

    fun playDemoF1Rev() {
        if (!capability.hasVibrator) return
        handler.post {
            if (Build.VERSION.SDK_INT >= 36 && capability.supportsEnvelopeEffects && !envelopeRuntimeDisabled) {
                try {
                    val effect = VibrationEffect.BasicEnvelopeBuilder()
                        .setInitialSharpness(0.18f)
                        .addControlPoint(0.45f, 0.30f, 220L)
                        .addControlPoint(0.75f, 0.58f, 280L)
                        .addControlPoint(0.32f, 0.36f, 60L)  // Gear shift dip!
                        .addControlPoint(0.95f, 0.85f, 340L)
                        .addControlPoint(0.45f, 0.52f, 60L)  // Second upshift!
                        .addControlPoint(1.0f, 0.98f, 360L)
                        .addControlPoint(0.0f, 0.25f, 240L)
                        .build()
                    vibrate(effect)
                    return@post
                } catch (_: Throwable) {
                    envelopeRuntimeDisabled = true
                }
            }
            val timings = longArrayOf(120, 120, 120, 50, 140, 140, 50, 160, 160, 140, 120)
            val amps = intArrayOf(90, 140, 190, 40, 175, 225, 55, 220, 255, 130, 0)
            playSafeWaveform(timings, amps)
        }
    }

    fun playDemoExplosion() {
        if (!capability.hasVibrator) return
        handler.post {
            if (Build.VERSION.SDK_INT >= 36 && capability.supportsEnvelopeEffects && !envelopeRuntimeDisabled) {
                try {
                    val effect = VibrationEffect.BasicEnvelopeBuilder()
                        .setInitialSharpness(0.95f)
                        .addControlPoint(1.0f, 0.90f, 45L)
                        .addControlPoint(0.88f, 0.30f, 140L)
                        .addControlPoint(0.60f, 0.18f, 260L)
                        .addControlPoint(0.28f, 0.12f, 280L)
                        .addControlPoint(0.0f, 0.08f, 260L)
                        .build()
                    vibrate(effect)
                    return@post
                } catch (_: Throwable) {
                    envelopeRuntimeDisabled = true
                }
            }
            val timings = longArrayOf(50, 80, 120, 140, 180, 220)
            val amps = intArrayOf(255, 215, 165, 110, 58, 0)
            playSafeWaveform(timings, amps)
        }
    }

    fun playDemoPitStop() {
        if (!capability.hasVibrator) return
        handler.post {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && capability.supportsPrimitives) {
                val click = pickBestPrimitive(0.9f)
                if (click != null) {
                    try {
                        val comp = VibrationEffect.startComposition()
                            .addPrimitive(click, 0.85f, 0)
                            .addPrimitive(click, 0.95f, 75)
                            .addPrimitive(click, 1.0f, 70)
                            .addPrimitive(click, 0.9f, 65)
                            .addPrimitive(click, 0.8f, 65)
                            .addPrimitive(click, 1.0f, 150)
                            .compose()
                        vibrate(comp)
                        return@post
                    } catch (_: Throwable) {
                    }
                }
            }
            val timings = longArrayOf(40, 45, 40, 45, 40, 45, 40, 45, 80)
            val amps = intArrayOf(230, 0, 245, 0, 255, 0, 235, 0, 255)
            playSafeWaveform(timings, amps)
        }
    }

    fun playDemoHeartbeat() {
        if (!capability.hasVibrator) return
        handler.post {
            if (Build.VERSION.SDK_INT >= 36 && capability.supportsEnvelopeEffects && !envelopeRuntimeDisabled) {
                try {
                    val effect = VibrationEffect.BasicEnvelopeBuilder()
                        .setInitialSharpness(0.18f)
                        .addControlPoint(0.75f, 0.25f, 70L)
                        .addControlPoint(0.0f, 0.15f, 90L)
                        .addControlPoint(0.0f, 0.15f, 90L)
                        .addControlPoint(0.95f, 0.35f, 80L)
                        .addControlPoint(0.0f, 0.12f, 160L)
                        .addControlPoint(0.0f, 0.12f, 360L)
                        .addControlPoint(0.80f, 0.25f, 70L)
                        .addControlPoint(0.0f, 0.15f, 90L)
                        .addControlPoint(0.0f, 0.15f, 90L)
                        .addControlPoint(1.0f, 0.38f, 85L)
                        .addControlPoint(0.0f, 0.12f, 200L)
                        .build()
                    vibrate(effect)
                    return@post
                } catch (_: Throwable) {
                    envelopeRuntimeDisabled = true
                }
            }
            val timings = longArrayOf(65, 110, 80, 380, 65, 110, 80)
            val amps = intArrayOf(185, 0, 255, 0, 195, 0, 255)
            playSafeWaveform(timings, amps)
        }
    }

    private fun playSafeWaveform(timings: LongArray, amplitudes: IntArray) {
        if (capability.hasAmplitudeControl) {
            vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
        } else {
            vibrate(VibrationEffect.createWaveform(timings, -1))
        }
    }
}
