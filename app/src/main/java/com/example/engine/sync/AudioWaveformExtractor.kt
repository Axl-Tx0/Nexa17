package com.example.engine.sync

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.math.abs

private const val TAG = "AudioWaveformExtractor"

object AudioWaveformExtractor {

    /**
     * Decodes normalized amplitude peaks in [0f, 1f] across [bucketCount] buckets for UI waveform
     * visualization (used in Trim and Tap-to-Sync scrubbers). Runs off the main thread and
     * handles any video/audio format decodable by Android MediaCodec.
     */
    suspend fun extractWaveformPeaks(
        context: Context,
        sourceUri: Uri,
        bucketCount: Int = 96
    ): List<Float> = withContext(Dispatchers.IO) {
        val safeBuckets = bucketCount.coerceIn(24, 180)
        val peaks = FloatArray(safeBuckets)
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null

        try {
            AudioTrackExtractor.setExtractorDataSource(extractor, context, sourceUri)
            var audioTrackIndex = -1
            var inputFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    inputFormat = fmt
                    break
                }
            }
            if (audioTrackIndex == -1 || inputFormat == null) return@withContext emptyList()

            extractor.selectTrack(audioTrackIndex)
            val mime = inputFormat.getString(MediaFormat.KEY_MIME) ?: return@withContext emptyList()
            val durationUs = if (inputFormat.containsKey(MediaFormat.KEY_DURATION)) {
                inputFormat.getLong(MediaFormat.KEY_DURATION).coerceAtLeast(1_000_000L)
            } else {
                AudioTrackExtractor.probeMedia(context, sourceUri).durationMs.coerceAtLeast(1_000L) * 1000L
            }
            var sampleRate = if (inputFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8_000)
            } else {
                44_100
            }
            var channelCount = if (inputFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            } else {
                2
            }

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(inputFormat, null, null, 0)
            codec.start()

            val bufferInfo = MediaCodec.BufferInfo()
            var sawInputEos = false
            var sawOutputEos = false
            val timeoutUs = 8_000L

            while (!sawOutputEos) {
                currentCoroutineContext().ensureActive()

                if (!sawInputEos) {
                    val inIdx = codec.dequeueInputBuffer(timeoutUs)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)!!
                        val sampleSize = extractor.readSampleData(inBuf, 0)
                        val ptsUs = extractor.sampleTime.coerceAtLeast(0L)
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            sawInputEos = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, ptsUs, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, timeoutUs)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = codec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8_000)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channelCount = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                        }
                    }
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && bufferInfo.size > 0) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            val shortBuf = outBuf.slice().order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            val frames = shortBuf.remaining() / channelCount
                            val ptsUs = bufferInfo.presentationTimeUs.coerceAtLeast(0L)
                            val stride = (frames / 12).coerceAtLeast(1)
                            val frameDurUs = 1_000_000.0 / sampleRate.toDouble()

                            var f = 0
                            while (f < frames) {
                                var ampSum = 0f
                                val base = f * channelCount
                                for (c in 0 until channelCount) {
                                    ampSum += abs(shortBuf.get(base + c).toInt()).toFloat()
                                }
                                val norm = (ampSum / channelCount) / 32768f
                                val samplePts = ptsUs + (f * frameDurUs).toLong()
                                val bucket = ((samplePts.toDouble() / durationUs.toDouble()) * safeBuckets)
                                    .toInt()
                                    .coerceIn(0, safeBuckets - 1)
                                if (norm > peaks[bucket]) {
                                    peaks[bucket] = norm
                                }
                                f += stride
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            sawOutputEos = true
                        }
                    }
                }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Waveform extraction skipped for $sourceUri", e)
            return@withContext emptyList()
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }

        val maxPeak = peaks.maxOrNull()?.coerceAtLeast(0.05f) ?: 1f
        peaks.map { (it / maxPeak).coerceIn(0.06f, 1f) }
    }
}
