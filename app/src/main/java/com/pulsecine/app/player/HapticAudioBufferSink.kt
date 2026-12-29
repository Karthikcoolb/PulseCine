package com.pulsecine.app.player

import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.TeeAudioProcessor
import com.pulsecine.app.dsp.AudioToHapticProcessor
import com.pulsecine.app.dsp.HapticFrame
import com.pulsecine.app.dsp.HapticSettings
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Non-blocking TeeAudioProcessor sink that copies decoded PCM audio from ExoPlayer
 * to a dedicated background DSP thread so video/audio playback is never stalled.
 */
@UnstableApi
class HapticAudioBufferSink(
    private val settingsProvider: () -> HapticSettings,
    private val activePredicate: () -> Boolean,
    private val onHapticFrame: (HapticFrame) -> Unit
) : TeeAudioProcessor.AudioBufferSink {

    private class PcmChunk(val data: FloatArray, val count: Int, val timeMs: Long)

    private val processor = AudioToHapticProcessor()
    private val queue = ArrayBlockingQueue<PcmChunk>(24)
    private val running = AtomicBoolean(true)

    @Volatile
    private var sampleRateHz = 48000
    @Volatile
    private var channelCount = 2
    @Volatile
    private var encoding = C.ENCODING_PCM_16BIT

    // Reusable scratch buffer on audio callback thread to minimize allocations
    private var monoScratch = FloatArray(4096)

    private val worker = Thread({
        while (running.get()) {
            try {
                val chunk = queue.take()
                if (!activePredicate()) continue
                processor.processMono(
                    samples = chunk.data,
                    sampleCount = chunk.count,
                    settings = settingsProvider(),
                    nowMs = chunk.timeMs,
                    onFrame = onHapticFrame
                )
            } catch (_: InterruptedException) {
                break
            } catch (_: Throwable) {
                // Keep DSP worker alive even on unusual codec streams
            }
        }
    }, "PulseCine-AudioDSP").apply {
        isDaemon = true
        start()
    }

    override fun flush(sampleRateHz: Int, channelCount: Int, encoding: Int) {
        this.sampleRateHz = sampleRateHz
        this.channelCount = channelCount.coerceAtLeast(1)
        this.encoding = encoding
        queue.clear()
        processor.configure(sampleRateHz)
    }

    override fun handleBuffer(buffer: ByteBuffer) {
        if (!activePredicate() || !settingsProvider().enabled) return
        val remaining = buffer.remaining()
        if (remaining <= 0) return

        // Use duplicate so we never advance ExoPlayer's own ByteBuffer position
        val dup = buffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        val ch = channelCount
        val monoCount: Int

        when (encoding) {
            C.ENCODING_PCM_16BIT -> {
                val frameBytes = ch * 2
                monoCount = remaining / frameBytes
                if (monoCount <= 0) return
                ensureScratch(monoCount)
                for (i in 0 until monoCount) {
                    var sum = 0f
                    for (c in 0 until ch) {
                        sum += dup.short / 32768f
                    }
                    monoScratch[i] = sum / ch
                }
            }
            C.ENCODING_PCM_FLOAT -> {
                val frameBytes = ch * 4
                monoCount = remaining / frameBytes
                if (monoCount <= 0) return
                ensureScratch(monoCount)
                for (i in 0 until monoCount) {
                    var sum = 0f
                    for (c in 0 until ch) {
                        sum += dup.float
                    }
                    monoScratch[i] = sum / ch
                }
            }
            else -> return
        }

        val copy = monoScratch.copyOf(monoCount)
        val chunk = PcmChunk(copy, monoCount, System.currentTimeMillis())
        // Non-blocking offer: drop oldest frame if DSP falls behind so audio never stutters
        if (!queue.offer(chunk)) {
            queue.poll()
            queue.offer(chunk)
        }
    }

    private fun ensureScratch(size: Int) {
        if (monoScratch.size < size) {
            monoScratch = FloatArray(size)
        }
    }

    fun release() {
        running.set(false)
        worker.interrupt()
        queue.clear()
    }
}
