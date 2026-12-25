package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.domain.model.AspectRatioFormat
import com.example.domain.model.CinematicLyricsConfig
import com.example.domain.model.ExportQuality
import com.example.domain.model.FlameColorPreset
import com.example.domain.model.InvertedBoldConfig
import com.example.domain.model.LyricPhrase
import com.example.domain.model.SubtitleAnimation
import com.example.domain.model.SubtitleFont
import com.example.domain.model.SubtitlePosition
import com.example.domain.model.SubtitlePreset
import com.example.domain.model.SubtitleStyle
import com.example.domain.model.SyncEngineType
import com.example.domain.model.SyncGranularity
import com.example.domain.model.TextBackdropStyle
import com.example.domain.model.TextFillStyle
import com.example.domain.model.VideoFitMode
import com.example.domain.model.VideoProject
import com.example.domain.model.WordTiming
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.json.Json

private const val TAG = "ProjectCloudRepository"

class ProjectCloudRepository(private val appContext: Context) {

    private val jsonCodec = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val db: FirebaseFirestore by lazy {
        val dbId = appContext.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(dbId)
    }

    fun observeCloudBackups(userId: String): Flow<List<VideoProject>> = callbackFlow {
        if (userId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "users/$userId/projects"
        val registration = db.collection("users")
            .document(userId)
            .collection("projects")
            .addSnapshotListener(MetadataChanges.EXCLUDE) { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    close(error)
                    return@addSnapshotListener
                }
                val restored = snapshot?.documents.orEmpty().mapNotNull { doc ->
                    runCatching { snapshotToVideoProject(doc, userId) }.getOrNull()
                }
                trySend(restored)
            }
        awaitClose {
            registration.remove()
        }
    }

    suspend fun upsertProjectBackup(userId: String, project: VideoProject): Result<Unit> {
        if (userId.isBlank() || project.id.isBlank()) {
            return Result.failure(IllegalArgumentException("Usuario o proyecto inválido."))
        }
        val path = "users/$userId/projects/${project.id}"
        val docRef = db.collection("users")
            .document(userId)
            .collection("projects")
            .document(project.id)

        val mutableFields = buildMutableBackupFields(userId, project)
        return try {
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val createPayload = LinkedHashMap<String, Any>(mutableFields).apply {
                    put("projectId", project.id)
                    put("userId", userId)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(createPayload).await()
            } else {
                val updatePayload = LinkedHashMap<String, Any>(mutableFields).apply {
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Log.w(TAG, "Cloud project backup skipped for $path", e)
            Result.failure(e)
        }
    }

    suspend fun deleteProjectBackup(userId: String, projectId: String): Result<Unit> {
        if (userId.isBlank() || projectId.isBlank()) return Result.success(Unit)
        val path = "users/$userId/projects/$projectId"
        return try {
            db.collection("users")
                .document(userId)
                .collection("projects")
                .document(projectId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Log.w(TAG, "Cloud project delete warning for $path", e)
            Result.failure(e)
        }
    }

    private fun buildMutableBackupFields(userId: String, project: VideoProject): Map<String, Any> {
        val style = project.subtitleStyle
        val styleMap = linkedMapOf<String, Any>(
            "preset" to style.preset.name,
            "font" to style.font.name,
            "primaryColorArgb" to style.primaryColorArgb,
            "highlightColorArgb" to style.highlightColorArgb,
            "outlineEnabled" to style.outlineEnabled,
            "outlineColorArgb" to style.outlineColorArgb,
            "outlineWidthDp" to style.outlineWidthDp.toDouble(),
            "shadowEnabled" to style.shadowEnabled,
            "shadowColorArgb" to style.shadowColorArgb,
            "shadowRadiusDp" to style.shadowRadiusDp.toDouble(),
            "animation" to style.animation.name,
            "position" to style.position.name,
            "verticalOffsetPercent" to style.verticalOffsetPercent.toDouble(),
            "fontSizeSp" to style.fontSizeSp.toDouble(),
            "uppercase" to style.uppercase,
            "showSpanishSubtitle" to style.showSpanishSubtitle,
            "spanishColorArgb" to style.spanishColorArgb,
            "flameEnabled" to style.flameEnabled,
            "flameColorPreset" to style.flameColorPreset.name,
            "flameCustomHexArgb" to style.flameCustomHexArgb,
            "flameIntensity" to style.flameIntensity.toDouble(),
            "flameSpeed" to style.flameSpeed.toDouble(),
            "accentColorArgb" to style.accentColorArgb,
            "textFillStyle" to style.textFillStyle.name,
            "backdropStyle" to style.backdropStyle.name,
            "extrude3dDepthDp" to style.extrude3dDepthDp.toDouble(),
            "skewX" to style.skewX.toDouble(),
            "letterSpacingEm" to style.letterSpacingEm.toDouble(),
            "effectSpeed" to style.effectSpeed.toDouble(),
            "cinematicLyricsJson" to runCatching {
                jsonCodec.encodeToString(CinematicLyricsConfig.serializer(), style.cinematicLyrics)
            }.getOrDefault("{}"),
            "invertedBoldJson" to runCatching {
                jsonCodec.encodeToString(InvertedBoldConfig.serializer(), style.invertedBold)
            }.getOrDefault("{}")
        )

        val phraseList = project.phrases.take(600).map { phrase ->
            val wordsList = phrase.words.map { w ->
                mapOf(
                    "text" to w.text.take(120),
                    "startMs" to w.startMs,
                    "endMs" to w.endMs
                )
            }
            val map = linkedMapOf<String, Any>(
                "id" to phrase.id,
                "text" to phrase.text.take(500),
                "startMs" to phrase.startMs,
                "endMs" to phrase.endMs,
                "words" to wordsList,
                "confidence" to phrase.confidence.toDouble()
            )
            phrase.translationText?.trim()?.takeIf { it.isNotBlank() }?.let { tr ->
                map["translationText"] = tr.take(500)
            }
            map
        }

        return linkedMapOf(
            "name" to project.name.trim().ifBlank { "Proyecto NEXA17" }.take(120),
            "aspectRatio" to project.aspectRatio.name,
            "exportQuality" to project.exportQuality.name,
            "videoFitMode" to project.videoFitMode.name,
            "rawLyrics" to project.rawLyrics.take(30_000),
            "spanishLyrics" to project.spanishLyrics.take(30_000),
            "syncGranularity" to project.syncGranularity.name,
            "syncEngineUsed" to project.syncEngineUsed.name,
            "trimStartMs" to project.trimStartMs.coerceAtLeast(0L),
            "trimEndMs" to project.trimEndMs.coerceAtLeast(0L),
            "audioVolumePercent" to project.audioVolumePercent.coerceIn(0f, 1.5f).toDouble(),
            "audioFadeInMs" to project.audioFadeInMs.coerceIn(0L, 10_000L),
            "audioFadeOutMs" to project.audioFadeOutMs.coerceIn(0L, 10_000L),
            "subtitleStyle" to styleMap,
            "phrases" to phraseList
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun snapshotToVideoProject(doc: DocumentSnapshot, userId: String): VideoProject? {
        if (!doc.exists()) return null
        val projectId = doc.getString("projectId") ?: doc.id
        val name = doc.getString("name")?.takeIf { it.isNotBlank() } ?: return null
        val createdTs = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val updatedTs = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val createdMs = createdTs?.toDate()?.time ?: System.currentTimeMillis()
        val updatedMs = updatedTs?.toDate()?.time ?: createdMs

        val styleMap = doc.get("subtitleStyle") as? Map<String, Any?> ?: emptyMap()
        val preset = parseEnum(styleMap["preset"] as? String, SubtitlePreset.KARAOKE)
        val defaults = SubtitleStyle.forPreset(preset)
        val style = SubtitleStyle(
            preset = preset,
            font = parseEnum(styleMap["font"] as? String, defaults.font),
            primaryColorArgb = (styleMap["primaryColorArgb"] as? Number)?.toLong() ?: defaults.primaryColorArgb,
            highlightColorArgb = (styleMap["highlightColorArgb"] as? Number)?.toLong() ?: defaults.highlightColorArgb,
            outlineEnabled = (styleMap["outlineEnabled"] as? Boolean) ?: defaults.outlineEnabled,
            outlineColorArgb = (styleMap["outlineColorArgb"] as? Number)?.toLong() ?: defaults.outlineColorArgb,
            outlineWidthDp = (styleMap["outlineWidthDp"] as? Number)?.toFloat() ?: defaults.outlineWidthDp,
            shadowEnabled = (styleMap["shadowEnabled"] as? Boolean) ?: defaults.shadowEnabled,
            shadowColorArgb = (styleMap["shadowColorArgb"] as? Number)?.toLong() ?: defaults.shadowColorArgb,
            shadowRadiusDp = (styleMap["shadowRadiusDp"] as? Number)?.toFloat() ?: defaults.shadowRadiusDp,
            animation = parseEnum(styleMap["animation"] as? String, defaults.animation),
            position = parseEnum(styleMap["position"] as? String, defaults.position),
            verticalOffsetPercent = (styleMap["verticalOffsetPercent"] as? Number)?.toFloat() ?: defaults.verticalOffsetPercent,
            fontSizeSp = (styleMap["fontSizeSp"] as? Number)?.toFloat() ?: defaults.fontSizeSp,
            uppercase = (styleMap["uppercase"] as? Boolean) ?: defaults.uppercase,
            showSpanishSubtitle = (styleMap["showSpanishSubtitle"] as? Boolean) ?: defaults.showSpanishSubtitle,
            spanishColorArgb = (styleMap["spanishColorArgb"] as? Number)?.toLong() ?: defaults.spanishColorArgb,
            flameEnabled = (styleMap["flameEnabled"] as? Boolean) ?: defaults.flameEnabled,
            flameColorPreset = parseEnum(styleMap["flameColorPreset"] as? String, defaults.flameColorPreset),
            flameCustomHexArgb = (styleMap["flameCustomHexArgb"] as? Number)?.toLong() ?: defaults.flameCustomHexArgb,
            flameIntensity = (styleMap["flameIntensity"] as? Number)?.toFloat() ?: defaults.flameIntensity,
            flameSpeed = (styleMap["flameSpeed"] as? Number)?.toFloat() ?: defaults.flameSpeed,
            accentColorArgb = (styleMap["accentColorArgb"] as? Number)?.toLong() ?: defaults.accentColorArgb,
            textFillStyle = parseEnum(styleMap["textFillStyle"] as? String, defaults.textFillStyle),
            backdropStyle = parseEnum(styleMap["backdropStyle"] as? String, defaults.backdropStyle),
            extrude3dDepthDp = (styleMap["extrude3dDepthDp"] as? Number)?.toFloat() ?: defaults.extrude3dDepthDp,
            skewX = (styleMap["skewX"] as? Number)?.toFloat() ?: defaults.skewX,
            letterSpacingEm = (styleMap["letterSpacingEm"] as? Number)?.toFloat() ?: defaults.letterSpacingEm,
            effectSpeed = (styleMap["effectSpeed"] as? Number)?.toFloat() ?: defaults.effectSpeed,
            cinematicLyrics = (styleMap["cinematicLyricsJson"] as? String)?.let { raw ->
                runCatching {
                    jsonCodec.decodeFromString(CinematicLyricsConfig.serializer(), raw)
                }.getOrNull()
            } ?: defaults.cinematicLyrics,
            invertedBold = (styleMap["invertedBoldJson"] as? String)?.let { raw ->
                runCatching {
                    jsonCodec.decodeFromString(InvertedBoldConfig.serializer(), raw)
                }.getOrNull()
            } ?: defaults.invertedBold
        )

        val rawPhrases = doc.get("phrases") as? List<Map<String, Any?>> ?: emptyList()
        val phrases = rawPhrases.mapNotNull { pm ->
            val pText = pm["text"] as? String ?: return@mapNotNull null
            val pStart = (pm["startMs"] as? Number)?.toLong() ?: 0L
            val pEnd = (pm["endMs"] as? Number)?.toLong() ?: (pStart + 500L)
            val rawWords = pm["words"] as? List<Map<String, Any?>> ?: emptyList()
            val words = rawWords.mapNotNull { wm ->
                val wText = wm["text"] as? String ?: return@mapNotNull null
                val wStart = (wm["startMs"] as? Number)?.toLong() ?: pStart
                val wEnd = (wm["endMs"] as? Number)?.toLong() ?: pEnd
                WordTiming(text = wText, startMs = wStart, endMs = wEnd)
            }
            val trText = (pm["translationText"] as? String)?.takeIf { it.isNotBlank() }
            val trWords = if (trText != null) {
                com.example.engine.sync.SyncValidator.alignTranslationWordsToPrimary(
                    translationText = trText,
                    primaryWords = words,
                    phraseStartMs = pStart,
                    phraseEndMs = pEnd,
                    confidence = (pm["confidence"] as? Number)?.toFloat() ?: 1f
                )
            } else {
                emptyList()
            }
            LyricPhrase(
                id = (pm["id"] as? String)?.takeIf { it.isNotBlank() } ?: java.util.UUID.randomUUID().toString(),
                text = pText,
                startMs = pStart,
                endMs = pEnd,
                words = words,
                confidence = (pm["confidence"] as? Number)?.toFloat() ?: 1f,
                translationText = trText,
                translationWords = trWords
            )
        }

        return VideoProject(
            id = projectId,
            ownerUid = userId,
            name = name,
            createdAt = createdMs,
            updatedAt = updatedMs,
            trimStartMs = (doc.get("trimStartMs") as? Number)?.toLong() ?: 0L,
            trimEndMs = (doc.get("trimEndMs") as? Number)?.toLong() ?: 0L,
            rawLyrics = doc.getString("rawLyrics").orEmpty(),
            spanishLyrics = doc.getString("spanishLyrics").orEmpty(),
            syncGranularity = parseEnum(doc.getString("syncGranularity"), SyncGranularity.WORD_BY_WORD),
            phrases = phrases,
            syncEngineUsed = parseEnum(doc.getString("syncEngineUsed"), SyncEngineType.NONE),
            subtitleStyle = style,
            aspectRatio = parseEnum(doc.getString("aspectRatio"), AspectRatioFormat.VERTICAL_9_16),
            exportQuality = parseEnum(doc.getString("exportQuality"), ExportQuality.FULL_HD_1080P),
            videoFitMode = parseEnum(doc.getString("videoFitMode"), VideoFitMode.CROP_FILL),
            audioVolumePercent = (doc.get("audioVolumePercent") as? Number)?.toFloat() ?: 1.0f,
            audioFadeInMs = (doc.get("audioFadeInMs") as? Number)?.toLong() ?: 0L,
            audioFadeOutMs = (doc.get("audioFadeOutMs") as? Number)?.toLong() ?: 0L
        )
    }

    private inline fun <reified E : Enum<E>> parseEnum(raw: String?, fallback: E): E {
        if (raw.isNullOrBlank()) return fallback
        return runCatching { enumValueOf<E>(raw) }.getOrDefault(fallback)
    }
}
