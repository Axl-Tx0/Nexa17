package com.example.engine.sync

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

private const val TAG = "AudioTrackExtractor"

data class MediaProbeResult(
    val displayName: String,
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val mimeType: String,
    val metadataTitle: String? = null,
    val metadataArtist: String? = null
)

data class ExtractedAudioPayload(
    val bytes: ByteArray,
    val mimeType: String,
    val durationMs: Long
)

object AudioTrackExtractor {
    // Keep raw inline audio well under 9 MB so base64 JSON stays comfortably below Gemini's 20 MB limit.
    private const val MAX_DIRECT_MP3_BYTES = 8 * 1024 * 1024
    private const val MAX_WAV_PAYLOAD_BYTES = 9 * 1024 * 1024

    suspend fun probeMedia(context: Context, uri: Uri): MediaProbeResult = withContext(Dispatchers.IO) {
        val displayName = resolveDisplayName(context, uri)
        val mimeType = context.contentResolver.getType(uri) ?: guessMimeFromName(displayName)
        var durationMs = 0L
        var width = 0
        var height = 0
        var metadataTitle: String? = null
        var metadataArtist: String? = null

        val retriever = MediaMetadataRetriever()
        try {
            setRetrieverDataSource(retriever, context, uri)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val rawWidth = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 0
            val rawHeight = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 0
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                ?.toIntOrNull() ?: 0
            if (rotation == 90 || rotation == 270) {
                width = rawHeight
                height = rawWidth
            } else {
                width = rawWidth
                height = rawHeight
            }
            metadataTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.trim()?.takeIf { it.isNotBlank() }
            metadataArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.trim()?.takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            Log.w(TAG, "Metadata probe warning for $uri", e)
        } finally {
            runCatching { retriever.release() }
        }

        MediaProbeResult(
            displayName = displayName,
            durationMs = durationMs,
            width = width,
            height = height,
            mimeType = mimeType,
            metadataTitle = metadataTitle,
            metadataArtist = metadataArtist
        )
    }

    /**
     * Extracts and normalizes audio from ANY video/audio source (MP4, MP3, WAV, M4A, AAC, OGG, FLAC)
     * strictly within [trimStartMs, trimEndMs] into a Gemini-guaranteed MIME type:
     * - Untrimmed compact MP3 (< 8 MB): direct "audio/mp3"
     * - Everything else (MP4 videos, M4A, large WAV, trimmed clips): downsampled mono 16-bit PCM WAV ("audio/wav")
     *   which is 100% natively supported by Gemini API and avoids "audio/mp4" MIME rejections.
     */
    suspend fun extractAudioForCloud(
        context: Context,
        sourceUri: Uri,
        trimStartMs: Long = 0L,
        trimEndMs: Long = 0L,
        preferWavForClockPrecision: Boolean = false
    ): ExtractedAudioPayload = withContext(Dispatchers.IO) {
        val probe = probeMedia(context, sourceUri)
        val hasTrim = trimStartMs > 0L || (trimEndMs > 0L && probe.durationMs > 0L && trimEndMs < probe.durationMs)
        val isMp3 = probe.displayName.endsWith(".mp3", ignoreCase = true) ||
            probe.mimeType.equals("audio/mpeg", ignoreCase = true) ||
            probe.mimeType.equals("audio/mp3", ignoreCase = true)

        // Universal reliable path first when caller needs exact linear sample timestamps or track is trimmed/non-MP3
        val targetDurationMs = computeTargetDuration(probe.durationMs, trimStartMs, trimEndMs)
        // Pick sample rate dynamically so WAV stays compact (< 9 MB even for long tracks) while preserving vocal clarity (up to 4–8 kHz)
        val targetSampleRate = when {
            targetDurationMs <= 210_000L -> 16_000 // <= 3.5 min -> ~32 KB/s (~6.7 MB max)
            targetDurationMs <= 360_000L -> 12_000 // <= 6 min -> ~24 KB/s (~8.6 MB max)
            else -> 8_000                          // > 6 min -> ~16 KB/s
        }

        if (!isMp3 || hasTrim || (preferWavForClockPrecision && targetDurationMs <= 120_000L)) {
            val wavResult = decodeToMonoWav(
                context = context,
                sourceUri = sourceUri,
                trimStartMs = trimStartMs,
                trimEndMs = trimEndMs,
                targetSampleRate = targetSampleRate
            )
            if (wavResult != null && wavResult.bytes.size > 44) {
                return@withContext wavResult
            }
        }

        // Fast fallback for untrimmed compact MP3 files (or if codec could not decode MP3 locally)
        if (isMp3 && !hasTrim) {
            val rawBytes = readUriBytes(context, sourceUri)
            if (rawBytes != null && rawBytes.isNotEmpty() && rawBytes.size <= MAX_DIRECT_MP3_BYTES) {
                return@withContext ExtractedAudioPayload(
                    bytes = rawBytes,
                    mimeType = "audio/mp3",
                    durationMs = probe.durationMs
                )
            }
        }

        val fallbackWav = decodeToMonoWav(
            context = context,
            sourceUri = sourceUri,
            trimStartMs = trimStartMs,
            trimEndMs = trimEndMs,
            targetSampleRate = targetSampleRate
        )
        if (fallbackWav != null && fallbackWav.bytes.size > 44) {
            return@withContext fallbackWav
        }

        throw IllegalStateException(
            "No se encontró una pista de audio decodificable en el archivo seleccionado. Verifica que el video o audio contenga sonido."
        )
    }

    /**
     * Extracts a compact mono 16-bit WAV slice strictly for [chunkStartMs, chunkEndMs],
     * used for long-song (4–6+ minute) chunked Gemini alignment without token truncation.
     */
    suspend fun extractAudioChunkWav(
        context: Context,
        sourceUri: Uri,
        chunkStartMs: Long,
        chunkEndMs: Long,
        targetSampleRate: Int = 16_000
    ): ExtractedAudioPayload? = withContext(Dispatchers.IO) {
        if (chunkEndMs <= chunkStartMs) return@withContext null
        decodeToMonoWav(
            context = context,
            sourceUri = sourceUri,
            trimStartMs = chunkStartMs,
            trimEndMs = chunkEndMs,
            targetSampleRate = targetSampleRate
        )
    }

    private fun decodeToMonoWav(
        context: Context,
        sourceUri: Uri,
        trimStartMs: Long,
        trimEndMs: Long,
        targetSampleRate: Int
    ): ExtractedAudioPayload? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        val pcmOut = ByteArrayOutputStream(256 * 1024)
        val maxPcmBytes = MAX_WAV_PAYLOAD_BYTES - 44

        try {
            setExtractorDataSource(extractor, context, sourceUri)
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
            if (audioTrackIndex == -1 || inputFormat == null) return null

            extractor.selectTrack(audioTrackIndex)
            val startUs = trimStartMs.coerceAtLeast(0L) * 1000L
            val endUs = if (trimEndMs > trimStartMs) trimEndMs * 1000L else Long.MAX_VALUE
            if (startUs > 0L) {
                extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            }

            val mime = inputFormat.getString(MediaFormat.KEY_MIME)!!
            var srcSampleRate = if (inputFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else 44_100
            var channelCount = if (inputFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else 2

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(inputFormat, null, null, 0)
            codec.start()

            val bufferInfo = MediaCodec.BufferInfo()
            var sawInputEos = false
            var sawOutputEos = false
            var resamplePhase = 0.0
            val timeoutUs = 10_000L
            val sampleOutBuf = ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN)
            var idlePolls = 0

            while (!sawOutputEos && idlePolls < 1_500) {
                var madeProgress = false
                if (!sawInputEos) {
                    val inIdx = codec.dequeueInputBuffer(timeoutUs)
                    if (inIdx >= 0) {
                        madeProgress = true
                        val inBuf = codec.getInputBuffer(inIdx)!!
                        val sampleSize = extractor.readSampleData(inBuf, 0)
                        val sampleTimeUs = extractor.sampleTime
                        if (sampleSize < 0 || (endUs != Long.MAX_VALUE && sampleTimeUs > endUs + 100_000L)) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            sawInputEos = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, sampleTimeUs, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, timeoutUs)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        madeProgress = true
                        val outFmt = codec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            srcSampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channelCount = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                    }
                    outIdx >= 0 -> {
                        madeProgress = true
                        val outBuf = codec.getOutputBuffer(outIdx)
                        val ptsUs = bufferInfo.presentationTimeUs
                        if (outBuf != null && bufferInfo.size > 0 && pcmOut.size() < maxPcmBytes) {
                            val ch = channelCount.coerceAtLeast(1)
                            val frameDurUs = 1_000_000.0 / srcSampleRate.coerceAtLeast(8_000).toDouble()
                            val step = srcSampleRate.toDouble() / targetSampleRate.toDouble()

                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            val shortBuf = outBuf.slice().order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            val frameCount = shortBuf.remaining() / ch

                            var frameIdx = resamplePhase
                            while (frameIdx < frameCount && pcmOut.size() + 2 <= maxPcmBytes) {
                                val f = frameIdx.toInt()
                                val samplePtsUs = ptsUs + (f * frameDurUs).toLong()
                                if (samplePtsUs in startUs..endUs) {
                                    var sum = 0
                                    val base = f * ch
                                    for (c in 0 until ch) {
                                        sum += shortBuf.get(base + c).toInt()
                                    }
                                    val monoSample = (sum / ch).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                                    sampleOutBuf.clear()
                                    sampleOutBuf.putShort(monoSample)
                                    pcmOut.write(sampleOutBuf.array())
                                }
                                frameIdx += step
                            }
                            resamplePhase = (frameIdx - frameCount).coerceAtLeast(0.0)
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            sawOutputEos = true
                        }
                    }
                }
                idlePolls = if (madeProgress) 0 else idlePolls + 1
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error decoding audio to WAV", e)
            return null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }

        val pcmBytes = pcmOut.toByteArray()
        if (pcmBytes.isEmpty()) return null

        val wavBytes = wrapPcmAsWav(pcmBytes, sampleRate = targetSampleRate, channels = 1, bitsPerSample = 16)
        val actualDurationMs = (pcmBytes.size.toLong() / 2L) * 1000L / targetSampleRate.toLong()
        return ExtractedAudioPayload(
            bytes = wavBytes,
            mimeType = "audio/wav",
            durationMs = actualDurationMs
        )
    }

    private fun wrapPcmAsWav(
        pcmData: ByteArray,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int
    ): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val dataSize = pcmData.size
        val chunkSize = 36 + dataSize

        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt(chunkSize)
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16) // PCM fmt chunk size
        header.putShort(1) // AudioFormat = 1 (PCM)
        header.putShort(channels.toShort())
        header.putInt(sampleRate)
        header.putInt(byteRate)
        header.putShort(blockAlign.toShort())
        header.putShort(bitsPerSample.toShort())
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(dataSize)

        val out = ByteArray(44 + dataSize)
        System.arraycopy(header.array(), 0, out, 0, 44)
        System.arraycopy(pcmData, 0, out, 44, dataSize)
        return out
    }

    internal fun setExtractorDataSource(extractor: MediaExtractor, context: Context, uri: Uri) {
        if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
            extractor.setDataSource(uri.path!!)
        } else {
            extractor.setDataSource(context, uri, null)
        }
    }

    private fun setRetrieverDataSource(retriever: MediaMetadataRetriever, context: Context, uri: Uri) {
        if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
            retriever.setDataSource(uri.path!!)
        } else {
            retriever.setDataSource(context, uri)
        }
    }

    private fun readUriBytes(context: Context, uri: Uri): ByteArray? {
        if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
            val file = File(uri.path!!)
            if (file.exists()) return file.readBytes()
        }
        return context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
    }

    private fun computeTargetDuration(fullDurationMs: Long, trimStartMs: Long, trimEndMs: Long): Long {
        if (trimEndMs > trimStartMs) return trimEndMs - trimStartMs
        if (fullDurationMs > trimStartMs) return fullDurationMs - trimStartMs
        return fullDurationMs.coerceAtLeast(60_000L)
    }

    fun resolveDisplayName(context: Context, uri: Uri): String {
        if (uri.scheme != "file") {
            runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (idx >= 0) {
                                val name = cursor.getString(idx)
                                if (!name.isNullOrBlank()) return name
                            }
                        }
                    }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "archivo_multimedia"
    }

    private fun guessMimeFromName(name: String): String = when {
        name.endsWith(".mp4", ignoreCase = true) -> "video/mp4"
        name.endsWith(".mp3", ignoreCase = true) -> "audio/mp3"
        name.endsWith(".wav", ignoreCase = true) -> "audio/wav"
        name.endsWith(".m4a", ignoreCase = true) -> "audio/aac"
        else -> "application/octet-stream"
    }
}
