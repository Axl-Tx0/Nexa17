package com.example.engine.sync

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import com.example.domain.model.DiagnosticSeverity
import com.example.domain.model.LyricPhrase
import com.example.domain.model.SyncDiagnostic
import com.example.domain.model.WordTiming
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Real on-device DSP vocal activity (VAD) and onset alignment engine for Offline Mode.
 * Decodes real PCM samples with MediaExtractor + MediaCodec, filters vocal frequencies (300Hz-3400Hz),
 * detects actual vocal activity regions and energy peaks, and aligns pasted phrases/words to those
 * detected vocal regions (never blindly distributing words across the whole song duration).
 */
class OfflineVocalAligner(private val context: Context) {

    private data class VocalRegion(
        val startMs: Long,
        val endMs: Long,
        val peakEnergy: Float
    )

    private data class AudioEnvelope(
        val frameDurationMs: Int,
        val vocalRmsFrames: FloatArray,
        val onsetFluxFrames: FloatArray,
        val totalDurationMs: Long
    )

    suspend fun alignOffline(
        audioUri: Uri,
        rawLyrics: String,
        usePhoneticWeights: Boolean,
        trimStartMs: Long = 0L,
        trimEndMs: Long = 0L,
        onStatus: (String) -> Unit
    ): ValidatedSyncOutput = withContext(Dispatchers.IO) {
        val lines = rawLyrics
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }

        if (lines.isEmpty()) {
            throw IllegalArgumentException("Pega la letra antes de ejecutar la sincronización offline.")
        }

        onStatus("Decodificando onda PCM del audio localmente...")
        val envelope = extractVocalBandEnvelope(audioUri, trimStartMs, trimEndMs)
        if (envelope.vocalRmsFrames.isEmpty() || envelope.totalDurationMs <= 0L) {
            throw IllegalStateException(
                "No se pudo decodificar la pista de audio localmente. Verifica que el formato sea MP4, MP3, WAV o M4A."
            )
        }

        onStatus("Detectando regiones vocales (VAD 300Hz–3400Hz)...")
        val regions = detectVocalRegions(envelope)
        if (regions.isEmpty()) {
            throw IllegalStateException(
                "No se detectó actividad vocal clara en el audio (posible pista silenciosa). Utiliza el modo Tap-to-Sync manual."
            )
        }

        onStatus("Alineando frases y sílabas a los inicios vocales detectados...")
        val phrases = mapLinesToVocalRegions(
            lines = lines,
            regions = regions,
            envelope = envelope,
            usePhoneticWeights = usePhoneticWeights
        )

        val diagnostics = mutableListOf(
            SyncDiagnostic(
                severity = DiagnosticSeverity.INFO,
                title = "Alineación acústica offline (NEXA VAD)",
                detail = "Se detectaron ${regions.size} bloques de actividad vocal real en ${SyncValidator.formatMs(envelope.totalDurationMs)}. Revisa los tiempos o ajústalos con Tap-to-Sync si la música de fondo es muy alta."
            )
        )
        if (!usePhoneticWeights) {
            diagnostics.add(
                SyncDiagnostic(
                    severity = DiagnosticSeverity.INFO,
                    title = "Perfil Fonético ES/EN no instalado",
                    detail = "Instala el Perfil Fonético en Descargas Offline para mejorar los tiempos palabra por palabra."
                )
            )
        }

        SyncValidator.validateAndClean(
            rawPhrases = phrases,
            rawLyrics = rawLyrics,
            audioDurationMs = envelope.totalDurationMs,
            extraDiagnostics = diagnostics
        )
    }

    private fun extractVocalBandEnvelope(
        uri: Uri,
        trimStartMs: Long,
        trimEndMs: Long
    ): AudioEnvelope {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        val frameMs = 25
        val rmsList = ArrayList<Float>(4096)

        try {
            AudioTrackExtractor.setExtractorDataSource(extractor, context, uri)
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
            if (audioTrackIndex == -1 || inputFormat == null) {
                return AudioEnvelope(frameMs, FloatArray(0), FloatArray(0), 0L)
            }

            extractor.selectTrack(audioTrackIndex)
            val startUs = trimStartMs.coerceAtLeast(0L) * 1000L
            val endUs = if (trimEndMs > trimStartMs) trimEndMs * 1000L else Long.MAX_VALUE
            if (startUs > 0L) {
                extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            }

            val mime = inputFormat.getString(MediaFormat.KEY_MIME)!!
            var sampleRate = if (inputFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else 44100
            var channelCount = if (inputFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else 2

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(inputFormat, null, null, 0)
            codec.start()

            val bufferInfo = MediaCodec.BufferInfo()
            var sawInputEos = false
            var sawOutputEos = false

            // First-order vocal band-pass filter state (~300Hz HPF + ~3400Hz LPF)
            var hpPrevIn = 0f
            var hpPrevOut = 0f
            var lpPrevOut = 0f

            var samplesPerFrame = (sampleRate * frameMs / 1000).coerceAtLeast(1)
            var frameSumSq = 0.0
            var frameSampleCount = 0

            val timeoutUs = 10_000L
            while (!sawOutputEos) {
                if (!sawInputEos) {
                    val inIdx = codec.dequeueInputBuffer(timeoutUs)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)!!
                        val sampleSize = extractor.readSampleData(inBuf, 0)
                        val samplePtsUs = extractor.sampleTime
                        if (sampleSize < 0 || (endUs != Long.MAX_VALUE && samplePtsUs > endUs + 100_000L)) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            sawInputEos = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, samplePtsUs, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, timeoutUs)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = codec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channelCount = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                        samplesPerFrame = (sampleRate * frameMs / 1000).coerceAtLeast(1)
                    }
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        val ptsUs = bufferInfo.presentationTimeUs
                        if (outBuf != null && bufferInfo.size > 0) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            val shortBuf = outBuf.slice().order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            val totalShorts = shortBuf.remaining()
                            val ch = channelCount.coerceAtLeast(1)
                            val frameCount = totalShorts / ch
                            val frameDurUs = 1_000_000.0 / sampleRate.coerceAtLeast(8_000).toDouble()
                            val hpAlpha = 0.94f
                            val lpAlpha = 0.35f

                            for (f in 0 until frameCount) {
                                val samplePtsUs = ptsUs + (f * frameDurUs).toLong()
                                if (samplePtsUs < startUs || samplePtsUs > endUs) continue
                                var mono = 0f
                                val base = f * ch
                                for (c in 0 until ch) {
                                    mono += shortBuf.get(base + c) / 32768f
                                }
                                mono /= ch

                                // Vocal band-pass approximation
                                val hp = hpAlpha * (hpPrevOut + mono - hpPrevIn)
                                hpPrevIn = mono
                                hpPrevOut = hp
                                val bp = lpPrevOut + lpAlpha * (hp - lpPrevOut)
                                lpPrevOut = bp

                                frameSumSq += (bp * bp).toDouble()
                                frameSampleCount++
                                if (frameSampleCount >= samplesPerFrame) {
                                    val rms = sqrt(frameSumSq / frameSampleCount).toFloat()
                                    rmsList.add(rms)
                                    frameSumSq = 0.0
                                    frameSampleCount = 0
                                }
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            sawOutputEos = true
                        }
                    }
                }
            }

            if (frameSampleCount > 0) {
                rmsList.add(sqrt(frameSumSq / frameSampleCount).toFloat())
            }
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }

        val rms = rmsList.toFloatArray()
        val flux = FloatArray(rms.size)
        for (i in 1 until rms.size) {
            flux[i] = max(0f, rms[i] - rms[i - 1])
        }
        val totalMs = rms.size.toLong() * frameMs
        return AudioEnvelope(frameMs, rms, flux, totalMs)
    }

    private fun detectVocalRegions(envelope: AudioEnvelope): List<VocalRegion> {
        val rms = envelope.vocalRmsFrames
        if (rms.isEmpty()) return emptyList()

        // Smooth RMS over ~125ms window (5 frames)
        val smoothed = FloatArray(rms.size)
        for (i in rms.indices) {
            var sum = 0f
            var count = 0
            for (k in (i - 2).coerceAtLeast(0)..(i + 2).coerceAtMost(rms.lastIndex)) {
                sum += rms[k]
                count++
            }
            smoothed[i] = sum / count
        }

        val sorted = smoothed.sortedArray()
        val noiseFloor = sorted[(sorted.size * 0.18).toInt().coerceIn(0, sorted.lastIndex)]
        val highRef = sorted[(sorted.size * 0.85).toInt().coerceIn(0, sorted.lastIndex)]
        if (highRef < 0.004f) return emptyList() // Practically silent track

        val threshold = noiseFloor + (highRef - noiseFloor) * 0.28f
        val minGapFrames = 260 / envelope.frameDurationMs // Merge gaps shorter than 260ms
        val minRegionFrames = 220 / envelope.frameDurationMs

        val active = BooleanArray(smoothed.size) { smoothed[it] >= threshold }

        // Morphological closing for brief consonant/breath dips
        var i = 0
        while (i < active.size) {
            if (!active[i]) {
                val gapStart = i
                while (i < active.size && !active[i]) i++
                val gapLen = i - gapStart
                if (gapStart > 0 && i < active.size && gapLen <= minGapFrames) {
                    for (j in gapStart until i) active[j] = true
                }
            } else {
                i++
            }
        }

        val regions = mutableListOf<VocalRegion>()
        var idx = 0
        while (idx < active.size) {
            if (active[idx]) {
                val startFrame = idx
                var peak = 0f
                while (idx < active.size && active[idx]) {
                    if (smoothed[idx] > peak) peak = smoothed[idx]
                    idx++
                }
                val endFrame = idx
                if (endFrame - startFrame >= minRegionFrames) {
                    regions.add(
                        VocalRegion(
                            startMs = startFrame.toLong() * envelope.frameDurationMs,
                            endMs = endFrame.toLong() * envelope.frameDurationMs,
                            peakEnergy = peak
                        )
                    )
                }
            } else {
                idx++
            }
        }

        return regions
    }

    private fun mapLinesToVocalRegions(
        lines: List<String>,
        regions: List<VocalRegion>,
        envelope: AudioEnvelope,
        usePhoneticWeights: Boolean
    ): List<LyricPhrase> {
        val lineWeights = lines.map { estimateLineWeight(it, usePhoneticWeights) }
        val totalLineWeight = lineWeights.sum().coerceAtLeast(1f)
        val totalVocalMs = regions.sumOf { (it.endMs - it.startMs).coerceAtLeast(100L) }

        // Map cumulative lyric weight onto cumulative active vocal timeline (skipping instrumental silence!)
        val result = mutableListOf<LyricPhrase>()
        var cumWeight = 0f

        lines.forEachIndexed { lineIdx, line ->
            val w = lineWeights[lineIdx]
            val startVocalPos = ((cumWeight / totalLineWeight) * totalVocalMs).toLong()
            cumWeight += w
            val endVocalPos = ((cumWeight / totalLineWeight) * totalVocalMs).toLong()

            val mappedStartMs = vocalTimelineToRealMs(startVocalPos, regions)
            val mappedEndMs = vocalTimelineToRealMs(endVocalPos, regions)
                .coerceAtLeast(mappedStartMs + 250L)
                .coerceAtMost(envelope.totalDurationMs)

            // Snap phrase start gently to nearest positive onset flux within ±180ms
            val snappedStart = snapToNearbyOnset(mappedStartMs, envelope, windowMs = 180)
                .coerceAtMost(mappedEndMs - 150L)
                .coerceAtLeast(if (result.isEmpty()) 0L else result.last().endMs)

            val words = alignWordsInsidePhrase(
                line = line,
                phraseStartMs = snappedStart,
                phraseEndMs = mappedEndMs,
                envelope = envelope,
                usePhoneticWeights = usePhoneticWeights
            )

            // Confidence reflects how cleanly the phrase sat inside a single vocal region
            val regionSpans = regions.count { it.endMs > snappedStart && it.startMs < mappedEndMs }
            val confidence = when {
                regionSpans == 1 -> if (usePhoneticWeights) 0.78f else 0.70f
                regionSpans > 1 -> 0.58f
                else -> 0.50f
            }

            result.add(
                LyricPhrase(
                    text = line,
                    startMs = snappedStart,
                    endMs = mappedEndMs,
                    words = words,
                    confidence = confidence,
                    warning = if (confidence < 0.65f) "Alineación acústica local: verifica este verso" else null
                )
            )
        }
        return result
    }

    private fun alignWordsInsidePhrase(
        line: String,
        phraseStartMs: Long,
        phraseEndMs: Long,
        envelope: AudioEnvelope,
        usePhoneticWeights: Boolean
    ): List<WordTiming> {
        val tokens = line.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return emptyList()

        val weights = tokens.map { estimateWordWeight(it, usePhoneticWeights) }
        val totalWeight = weights.sum().coerceAtLeast(1f)
        val spanMs = (phraseEndMs - phraseStartMs).coerceAtLeast(tokens.size * 60L)

        val words = mutableListOf<WordTiming>()
        var acc = 0f
        tokens.forEachIndexed { idx, token ->
            val rawStart = phraseStartMs + ((acc / totalWeight) * spanMs).toLong()
            acc += weights[idx]
            val rawEnd = phraseStartMs + ((acc / totalWeight) * spanMs).toLong()

            val snappedStart = if (idx == 0) {
                phraseStartMs
            } else {
                snapToNearbyOnset(rawStart, envelope, windowMs = 90)
                    .coerceIn(words.last().startMs + 50L, rawEnd - 40L)
            }
            val finalEnd = if (idx == tokens.lastIndex) phraseEndMs else rawEnd.coerceAtLeast(snappedStart + 60L)

            words.add(
                WordTiming(
                    text = token,
                    startMs = snappedStart,
                    endMs = finalEnd,
                    confidence = if (usePhoneticWeights) 0.75f else 0.66f
                )
            )
        }
        return words
    }

    private fun vocalTimelineToRealMs(vocalOffsetMs: Long, regions: List<VocalRegion>): Long {
        var remaining = vocalOffsetMs.coerceAtLeast(0L)
        for (region in regions) {
            val dur = (region.endMs - region.startMs).coerceAtLeast(1L)
            if (remaining <= dur) {
                return region.startMs + remaining
            }
            remaining -= dur
        }
        return regions.last().endMs
    }

    private fun snapToNearbyOnset(targetMs: Long, envelope: AudioEnvelope, windowMs: Int): Long {
        val centerIdx = (targetMs / envelope.frameDurationMs).toInt()
            .coerceIn(0, envelope.onsetFluxFrames.lastIndex)
        val radius = (windowMs / envelope.frameDurationMs).coerceAtLeast(1)
        val from = (centerIdx - radius).coerceAtLeast(0)
        val to = (centerIdx + radius).coerceAtMost(envelope.onsetFluxFrames.lastIndex)

        var bestIdx = centerIdx
        var bestScore = envelope.onsetFluxFrames[centerIdx]
        for (i in from..to) {
            val distancePenalty = 1f - (abs(i - centerIdx).toFloat() / (radius + 1f)) * 0.35f
            val score = envelope.onsetFluxFrames[i] * distancePenalty
            if (score > bestScore * 1.15f) {
                bestScore = score
                bestIdx = i
            }
        }
        return bestIdx.toLong() * envelope.frameDurationMs
    }

    private fun estimateLineWeight(line: String, phonetic: Boolean): Float {
        val tokens = line.split(Regex("\\s+")).filter { it.isNotBlank() }
        val wordSum = tokens.sumOf { estimateWordWeight(it, phonetic).toDouble() }.toFloat()
        val pauseBonus = if (line.endsWith(".") || line.endsWith("!") || line.endsWith("?")) 1.1f else 0.4f
        return wordSum + pauseBonus
    }

    private fun estimateWordWeight(word: String, phonetic: Boolean): Float {
        val clean = word.lowercase()
        val vowels = "aeiouáéíóúü"
        var syllables = 0
        var prevWasVowel = false
        for (ch in clean) {
            val isVowel = ch in vowels
            if (isVowel && !prevWasVowel) {
                syllables++
            }
            prevWasVowel = isVowel
        }
        val baseSyllables = syllables.coerceAtLeast(1).toFloat()
        if (!phonetic) return baseSyllables + 0.3f

        val accentedBonus = if (clean.any { it in "áéíóú" }) 0.35f else 0f
        val commaPause = if (word.endsWith(",") || word.endsWith(";")) 0.55f else 0f
        val endPause = if (word.endsWith(".") || word.endsWith("!") || word.endsWith("?")) 0.85f else 0f
        return baseSyllables * 1.1f + accentedBonus + commaPause + endPause
    }
}
