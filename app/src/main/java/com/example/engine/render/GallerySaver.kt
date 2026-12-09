package com.example.engine.render

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object GallerySaver {

    suspend fun saveMp4ToGallery(
        context: Context,
        sourceFile: File,
        displayName: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (!sourceFile.exists() || sourceFile.length() == 0L) {
                error("El archivo MP4 exportado no existe o está vacío.")
            }

            val cleanFileName = displayName
                .replace(Regex("[^a-zA-Z0-9 _-]"), "_")
                .trim()
                .ifBlank { "NEXA17_Video" }
                .let { if (it.endsWith(".mp4", ignoreCase = true)) it else "$it.mp4" }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, cleanFileName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/NEXA17")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val uri = resolver.insert(collection, values)
                    ?: error("No se pudo crear el archivo en la galería del dispositivo.")

                resolver.openOutputStream(uri)?.use { out ->
                    sourceFile.inputStream().use { input ->
                        input.copyTo(out)
                    }
                } ?: error("No se pudo escribir el video en MediaStore.")

                val completeValues = ContentValues().apply {
                    put(MediaStore.Video.Media.IS_PENDING, 0)
                }
                resolver.update(uri, completeValues, null, null)
                uri.toString()
            } else {
                // Zero-permission fallback for Android 7–9 (API 24–28): try MediaStore if permitted,
                // otherwise copy to app-external Movies/NEXA17 without requesting broad storage permissions.
                val mediaStoreSaved = runCatching {
                    val resolver = context.contentResolver
                    val values = ContentValues().apply {
                        put(MediaStore.Video.Media.DISPLAY_NAME, cleanFileName)
                        put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    }
                    val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching null
                    resolver.openOutputStream(uri)?.use { out ->
                        sourceFile.inputStream().use { input -> input.copyTo(out) }
                    } ?: return@runCatching null
                    uri.toString()
                }.getOrNull()

                if (mediaStoreSaved != null) {
                    mediaStoreSaved
                } else {
                    val moviesDir = File(
                        context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir,
                        "NEXA17"
                    ).apply { if (!exists()) mkdirs() }
                    val outFile = File(moviesDir, cleanFileName)
                    sourceFile.inputStream().use { input ->
                        outFile.outputStream().use { output -> input.copyTo(output) }
                    }
                    android.media.MediaScannerConnection.scanFile(
                        context,
                        arrayOf(outFile.absolutePath),
                        arrayOf("video/mp4"),
                        null
                    )
                    android.net.Uri.fromFile(outFile).toString()
                }
            }
        }
    }

    fun createShareIntent(context: Context, mp4File: File): Intent =
        createFileShareIntent(
            context = context,
            file = mp4File,
            mimeType = "video/mp4",
            chooserTitle = "Compartir video NEXA17"
        )

    fun createFileShareIntent(
        context: Context,
        file: File,
        mimeType: String,
        chooserTitle: String
    ): Intent {
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, contentUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, chooserTitle)
    }

    suspend fun saveTextFileToDownloads(
        context: Context,
        content: String,
        fileName: String,
        mimeType: String = "text/plain"
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanName = fileName
                .replace(Regex("[^a-zA-Z0-9 ._-]"), "_")
                .trim()
                .ifBlank { "NEXA17_subtitles.srt" }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, cleanName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/NEXA17")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: error("No se pudo crear el archivo en Descargas/NEXA17.")
                resolver.openOutputStream(uri)?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                } ?: error("No se pudo escribir el archivo de subtítulos.")
                val completeValues = ContentValues().apply {
                    put(MediaStore.Downloads.IS_PENDING, 0)
                }
                resolver.update(uri, completeValues, null, null)
                "Descargas/NEXA17/$cleanName"
            } else {
                val dir = File(
                    context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir,
                    "NEXA17"
                ).apply { if (!exists()) mkdirs() }
                val outFile = File(dir, cleanName)
                outFile.writeText(content, Charsets.UTF_8)
                outFile.absolutePath
            }
        }
    }
}
