package com.example.engine.render

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.roundToInt

/**
 * Media3 AudioProcessor that applies master volume gain and smooth fade-in / fade-out
 * ramps directly to exported 16-bit PCM audio frames inside Transformer.
 */
@UnstableApi
class AudioFadeAndGainProcessor(
    private val gain: Float,
    private val fadeInMs: Long,
    private val fadeOutMs: Long,
    private val totalDurationMs: Long
) : BaseAudioProcessor() {

    private var processedFrames: Long = 0L

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            return AudioProcessor.AudioFormat.NOT_SET
        }
        return inputAudioFormat
    }

    override fun isActive(): Boolean {
        val hasGainChange = kotlin.math.abs(gain - 1.0f) > 0.01f
        return super.isActive() && (hasGainChange || fadeInMs > 0L || fadeOutMs > 0L)
    }

    override fun onFlush() {
        processedFrames = 0L
    }

    override fun onReset() {
        processedFrames = 0L
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val outBuffer = replaceOutputBuffer(remaining)
        val channels = inputAudioFormat.channelCount.coerceAtLeast(1)
        val sampleRate = inputAudioFormat.sampleRate.coerceAtLeast(8_000)
        val frameSize = channels * 2
        val totalFrames = remaining / frameSize
        val safeTotalDurationUs = totalDurationMs.coerceAtLeast(0L) * 1000L
        val fadeInUs = fadeInMs.coerceAtLeast(0L) * 1000L
        val fadeOutUs = fadeOutMs.coerceAtLeast(0L) * 1000L
        val clampedGain = gain.coerceIn(0f, 1.5f)

        for (f in 0 until totalFrames) {
            val framePosUs = ((processedFrames + f).toDouble() * 1_000_000.0 / sampleRate.toDouble()).toLong()
            var env = clampedGain
            if (fadeInUs > 0L && framePosUs < fadeInUs) {
                env *= (framePosUs.toFloat() / fadeInUs.toFloat()).coerceIn(0f, 1f)
            }
            if (fadeOutUs > 0L && safeTotalDurationUs > 0L) {
                val remainingUs = safeTotalDurationUs - framePosUs
                if (remainingUs < fadeOutUs) {
                    env *= (remainingUs.toFloat() / fadeOutUs.toFloat()).coerceIn(0f, 1f)
                }
            }

            for (c in 0 until channels) {
                val sample = inputBuffer.short.toInt()
                val scaled = (sample * env).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                outBuffer.putShort(scaled.toShort())
            }
        }
        processedFrames += totalFrames
        outBuffer.flip()
    }
}
